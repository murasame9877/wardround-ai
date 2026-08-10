"""
Convert emotion2vec+ to INT8 quantized ONNX for Android deployment.
Requires: Python 3.10-3.12 (NOT 3.13)
Install:  pip install funasr modelscope onnx onnxruntime torch

Output: app/src/main/assets/emotion2vec_quant.onnx
"""
import os
import sys
import numpy as np
import torch
import onnx
from onnxruntime.quantization import quantize_dynamic, QuantType

MODEL_ID = "iic/emotion2vec_plus_base"
OUTPUT_DIR = "tools/emotion2vec_export"
ONNX_PATH = os.path.join(OUTPUT_DIR, "emotion2vec.onnx")
QUANT_PATH = "app/src/main/assets/emotion2vec_quant.onnx"


def download_model():
    """Download emotion2vec+ base model from ModelScope."""
    from modelscope.hub.snapshot_download import snapshot_download
    print(f"Downloading {MODEL_ID}...")
    local_dir = snapshot_download(MODEL_ID, cache_dir=OUTPUT_DIR)
    print(f"Model downloaded to: {local_dir}")
    return local_dir


def load_funasr_model(model_dir: str):
    """Load the emotion2vec model via FunASR."""
    from funasr.models.emotion2vec.model import Emotion2vecModel
    from funasr.utils import load_config

    config = load_config(os.path.join(model_dir, "config.yaml"))
    model = Emotion2vecModel(
        encoder_dim=config.get("encoder_dim", 768),
        encoder_layers=config.get("encoder_layers", 12),
        encoder_attention_heads=config.get("encoder_attention_heads", 12),
        encoder_ffn_dim=config.get("encoder_ffn_dim", 3072),
        encoder_dropout=config.get("encoder_dropout", 0.1),
        encoder_attention_dropout=config.get("encoder_attention_dropout", 0.1),
        encoder_layerdrop=config.get("encoder_layerdrop", 0.0),
        activation_function=config.get("activation_function", "gelu"),
        activation_dropout=config.get("activation_dropout", 0.0),
        attention_dropout=config.get("attention_dropout", 0.0),
        dropout=config.get("dropout", 0.1),
        layer_norm_eps=config.get("layer_norm_eps", 1e-5),
        mask_time_prob=config.get("mask_time_prob", 0.0),
        mask_time_length=config.get("mask_time_length", 10),
        mask_feature_prob=config.get("mask_feature_prob", 0.0),
        mask_feature_length=config.get("mask_feature_length", 10),
        num_classes=config.get("num_classes", 9),
        talking_head=config.get("talking_head", False),
        zero_infinity=config.get("zero_infinity", False),
        use_conv=config.get("use_conv", False),
        conv_depth=config.get("conv_depth", 5),
        conv_kernel_size=config.get("conv_kernel_size", 31),
        conv_groups=config.get("conv_groups", 16),
        extractor_mode=config.get("extractor_mode", "default"),
        feature_grad_mult=config.get("feature_grad_mult", 1.0),
        layerdrop=config.get("layerdrop", 0.0),
        normalize_waveform=config.get("normalize_waveform", False),
        use_position_embeddings=config.get("use_position_embeddings", True),
        conv_pos_depth=config.get("conv_pos_depth", 5),
        conv_pos_kernel_size=config.get("conv_pos_kernel_size", 128),
        conv_pos_groups=config.get("conv_pos_groups", 16),
        conv_pos_pre_ln=config.get("conv_pos_pre_ln", False),
        use_rel_pos_embeddings=config.get("use_rel_pos_embeddings", False),
        use_rotary_embeddings=config.get("use_rotary_embeddings", False),
        rotary_embedding_base=config.get("rotary_embedding_base", 10000),
    )

    # Load pretrained weights
    ckpt_path = os.path.join(model_dir, "pytorch_model.bin")
    if not os.path.exists(ckpt_path):
        ckpt_path = os.path.join(model_dir, "model.pt")
    if not os.path.exists(ckpt_path):
        # Search for checkpoint
        for root, dirs, files in os.walk(model_dir):
            for f in files:
                if f.endswith(".bin") or f.endswith(".pt") or f.endswith(".pth"):
                    ckpt_path = os.path.join(root, f)
                    break
            if os.path.exists(ckpt_path):
                break

    print(f"Loading checkpoint from: {ckpt_path}")
    state_dict = torch.load(ckpt_path, map_location="cpu", weights_only=True)
    if "model" in state_dict:
        state_dict = state_dict["model"]
    if "state_dict" in state_dict:
        state_dict = state_dict["state_dict"]

    # Remove "module." prefix if present
    new_state_dict = {}
    for k, v in state_dict.items():
        if k.startswith("module."):
            k = k[7:]
        new_state_dict[k] = v

    model.load_state_dict(new_state_dict, strict=False)
    model.eval()
    return model


def export_to_onnx(model, onnx_path: str):
    """Export the emotion2vec model to ONNX format."""
    print("Exporting to ONNX...")

    # emotion2vec expects raw waveform input: [batch, audio_samples]
    # Using 3 seconds of audio at 16kHz as dynamic input
    dummy_input = torch.randn(1, 48000, dtype=torch.float32)

    torch.onnx.export(
        model,
        dummy_input,
        onnx_path,
        input_names=["input"],
        output_names=["output"],
        dynamic_axes={
            "input": {0: "batch", 1: "audio_samples"},
            "output": {0: "batch"},
        },
        opset_version=17,
        do_constant_folding=True,
        export_params=True,
    )
    print(f"ONNX model saved to: {onnx_path}")

    # Validate ONNX model
    onnx_model = onnx.load(onnx_path)
    onnx.checker.check_model(onnx_model)
    print("ONNX model validated successfully.")


def quantize_onnx(onnx_path: str, quant_path: str):
    """Apply INT8 dynamic quantization to the ONNX model."""
    print("Applying INT8 dynamic quantization...")

    os.makedirs(os.path.dirname(quant_path), exist_ok=True)

    quantize_dynamic(
        model_input=onnx_path,
        model_output=quant_path,
        weight_type=QuantType.QUInt8,
        extra_options={"ActivationSymmetric": True},
    )

    # Check size reduction
    original_size = os.path.getsize(onnx_path) / (1024 * 1024)
    quantized_size = os.path.getsize(quant_path) / (1024 * 1024)
    print(f"Original size:  {original_size:.1f} MB")
    print(f"Quantized size: {quantized_size:.1f} MB")
    print(f"Reduction:      {(1 - quantized_size / original_size) * 100:.1f}%")
    print(f"Quantized model saved to: {quant_path}")


def test_inference(quant_path: str):
    """Test inference with the quantized model using onnxruntime."""
    try:
        import onnxruntime as ort
    except ImportError:
        print("onnxruntime not installed, skipping inference test.")
        return

    print("Testing inference with quantized model...")
    session = ort.InferenceSession(quant_path, providers=["CPUExecutionProvider"])

    input_name = session.get_inputs()[0].name
    output_name = session.get_outputs()[0].name

    # Test with 3 seconds of random audio
    test_input = np.random.randn(1, 48000).astype(np.float32)
    outputs = session.run([output_name], {input_name: test_input})

    print(f"Input shape:  {test_input.shape}")
    print(f"Output shape: {outputs[0].shape}")
    print(f"Output (first 5): {outputs[0][0][:5]}")
    print("Inference test passed!")


def main():
    print("=" * 60)
    print("emotion2vec+ ONNX Conversion Pipeline")
    print("=" * 60)

    # Step 1: Download model
    model_dir = download_model()

    # Step 2: Load model via FunASR
    model = load_funasr_model(model_dir)

    # Step 3: Export to ONNX
    export_to_onnx(model, ONNX_PATH)

    # Step 4: INT8 dynamic quantization
    quantize_onnx(ONNX_PATH, QUANT_PATH)

    # Step 5: Test inference
    test_inference(QUANT_PATH)

    print("\n" + "=" * 60)
    print("Done! Copy the quantized model to your Android assets:")
    print(f"  {QUANT_PATH}")
    print("=" * 60)


if __name__ == "__main__":
    main()