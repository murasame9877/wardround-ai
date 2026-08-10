package com.example.wardround.domain.analyzer

import android.content.Context
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * 基于 ALBERT-Chinese-Tiny 的文本语义冲突检测
 * 三分类: normal(0) / complaint(1) / threat(2)
 */
class TextSemanticAnalyzer(context: Context) {
    companion object {
        private const val TAG = "TextSemantic"
        private const val MODEL_FILE = "albert_conflict.tflite"
        private const val VOCAB_FILE = "albert_vocab.txt"
        private const val MAX_LEN = 128
    }

    data class SemanticResult(
        val label: String,          // normal / complaint / threat
        val confidence: Float,
        val conflictScore: Float,   // 0-1, complaint=0.6 threat=0.9
        val scores: FloatArray      // 3-class raw logits
    )

    private var interpreter: Interpreter? = null
    private var vocab: Map<String, Int> = emptyMap()
    var isLoaded: Boolean = false
        private set

    init {
        try {
            loadVocab(context)
            loadModel(context)
        } catch (e: Exception) {
            Log.w(TAG, "ALBERT model not available, semantic analysis disabled: ${e.message}")
        }
    }

    private fun loadVocab(context: Context) {
        try {
            vocab = context.assets.open(VOCAB_FILE).use { stream ->
                stream.bufferedReader().readLines()
                    .mapIndexed { idx, token -> token.trim() to idx }
                    .toMap()
            }
            Log.d(TAG, "Vocabulary loaded: ${vocab.size} tokens")
        } catch (e: Exception) {
            Log.w(TAG, "Vocabulary not found, using character-level tokenization")
        }
    }

    private fun loadModel(context: Context) {
        try {
            val modelFile = context.assets.openFd(MODEL_FILE)
            val inputStream = FileInputStream(modelFile.fileDescriptor)
            val fileChannel = inputStream.channel
            val startOffset = modelFile.startOffset
            val declaredLength = modelFile.declaredLength
            val modelBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
            
            interpreter = Interpreter(modelBuffer)
            isLoaded = true
            Log.d(TAG, "ALBERT TFLite model loaded (${declaredLength / 1024} KB)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load ALBERT model: ${e.message}")
            isLoaded = false
        }
    }

    /**
     * 对中文文本进行冲突语义分析
     */
    fun analyze(text: String): SemanticResult? {
        if (!isLoaded || text.isBlank()) return null
        try {
            val tokenIds = tokenize(text)
            val attentionMask = IntArray(MAX_LEN) { if (it < tokenIds.size) 1 else 0 }
            val tokenTypeIds = IntArray(MAX_LEN) { 0 }
            
            // 填充到 MAX_LEN
            val paddedIds = IntArray(MAX_LEN) { tokenIds.getOrElse(it) { 0 } }
            
            val inputBuffer = ByteBuffer.allocateDirect(MAX_LEN * 4).apply {
                order(ByteOrder.nativeOrder())
                asIntBuffer().put(paddedIds)
            }
            val maskBuffer = ByteBuffer.allocateDirect(MAX_LEN * 4).apply {
                order(ByteOrder.nativeOrder())
                asIntBuffer().put(attentionMask)
            }
            val typeBuffer = ByteBuffer.allocateDirect(MAX_LEN * 4).apply {
                order(ByteOrder.nativeOrder())
                asIntBuffer().put(tokenTypeIds)
            }
            
            val outputScores = Array(1) { FloatArray(3) }
            interpreter?.runForMultipleInputsOutputs(
                arrayOf(inputBuffer, maskBuffer, typeBuffer),
                mapOf(0 to outputScores)
            )
            
            val scores = outputScores[0]
            val bestIdx = scores.indices.maxByOrNull { scores[it] } ?: 0
            val labels = arrayOf("normal", "complaint", "threat")
            val conflictScore = when (bestIdx) {
                0 -> 0f
                1 -> 0.6f
                2 -> 0.9f
                else -> 0f
            }
            
            return SemanticResult(labels[bestIdx], scores[bestIdx], conflictScore, scores)
        } catch (e: Exception) {
            Log.e(TAG, "Inference error: ${e.message}")
            return null
        }
    }

    private fun tokenize(text: String): IntArray {
        if (vocab.isNotEmpty()) {
            // WordPiece tokenization (simplified)
            val tokens = mutableListOf<Int>()
            tokens.add(vocab["[CLS]"] ?: 101)  // CLS token
            
            var i = 0
            while (i < text.length) {
                var found = false
                // Try longest match
                for (len in minOf(text.length - i, 10) downTo 1) {
                    val sub = text.substring(i, i + len)
                    val id = vocab[sub]
                    if (id != null) {
                        tokens.add(id)
                        i += len
                        found = true
                        break
                    }
                }
                if (!found) {
                    // Character-level fallback
                    val char = text[i].toString()
                    tokens.add(vocab[char] ?: vocab["[UNK]"] ?: 100)
                    i++
                }
            }
            
            tokens.add(vocab["[SEP]"] ?: 102)  // SEP token
            return tokens.toIntArray()
        }
        
        // Fallback: simple character-level encoding
        val result = IntArray(minOf(text.length + 2, MAX_LEN))
        result[0] = 101  // CLS
        for (i in 0 until minOf(text.length, MAX_LEN - 2)) {
            result[i + 1] = text[i].code
        }
        result[minOf(text.length + 1, MAX_LEN - 1)] = 102  // SEP
        return result
    }

    fun close() {
        interpreter?.close()
        interpreter = null
        isLoaded = false
    }
}