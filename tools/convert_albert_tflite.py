"""
Convert albert_chinese_tiny to TFLite for text conflict classification.
Requires: Python 3.10-3.12, pip install transformers torch tensorflow tf2onnx
"""
import torch
import tensorflow as tf
from transformers import AlbertTokenizer, AlbertForSequenceClassification
import numpy as np

MODEL_NAME = "voidful/albert_chinese_tiny"
OUTPUT_PATH = "app/src/main/assets/albert_conflict.tflite"
MAX_LEN = 128

def main():
    # Load tokenizer
    tokenizer = AlbertTokenizer.from_pretrained(MODEL_NAME)
    tokenizer.save_pretrained("tools/albert_tokenizer")
    print("Tokenizer saved")
    
    # Create model with conflict classification head (3 classes: normal, complaint, threat)
    model = AlbertForSequenceClassification.from_pretrained(
        MODEL_NAME, num_labels=3,
        id2label={0: "normal", 1: "complaint", 2: "threat"},
        label2id={"normal": 0, "complaint": 1, "threat": 2}
    )
    model.eval()
    
    # Export to ONNX first, then to TFLite
    dummy_input = tokenizer("测试文本", return_tensors="pt", padding="max_length", 
                            max_length=MAX_LEN, truncation=True)
    
    torch.onnx.export(
        model,
        (dummy_input["input_ids"], dummy_input["attention_mask"], dummy_input["token_type_ids"]),
        "tools/albert_conflict.onnx",
        input_names=["input_ids", "attention_mask", "token_type_ids"],
        output_names=["logits"],
        dynamic_axes={
            "input_ids": {0: "batch"},
            "attention_mask": {0: "batch"},
            "token_type_ids": {0: "batch"},
            "logits": {0: "batch"}
        },
        opset_version=13
    )
    print("ONNX exported")
    
    # Convert ONNX to TFLite via tf2onnx
    import subprocess
    subprocess.run([
        "python", "-m", "tf2onnx.convert",
        "--onnx", "tools/albert_conflict.onnx",
        "--output", OUTPUT_PATH,
        "--target", "tflite"
    ])
    print(f"TFLite model saved to {OUTPUT_PATH}")

if __name__ == "__main__":
    main()