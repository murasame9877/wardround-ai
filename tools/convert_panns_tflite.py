"""
Convert PANNs CNN6 to TFLite for audio event classification.
Requires: Python 3.10-3.12, pip install torch torchaudio tensorflow onnx tf2onnx
"""
import torch
import torch.nn as nn
import numpy as np

# PANNs CNN6 architecture (simplified for mobile)
class Cnn6(nn.Module):
    def __init__(self, classes_num=527):
        super().__init__()
        self.bn0 = nn.BatchNorm2d(64)
        
        self.conv1 = nn.Conv2d(1, 64, 3, 1, 1, bias=False)
        self.bn1 = nn.BatchNorm2d(64)
        self.conv2 = nn.Conv2d(64, 64, 3, 1, 1, bias=False)
        self.bn2 = nn.BatchNorm2d(64)
        self.conv3 = nn.Conv2d(64, 128, 3, 1, 1, bias=False)
        self.bn3 = nn.BatchNorm2d(128)
        self.conv4 = nn.Conv2d(128, 128, 3, 1, 1, bias=False)
        self.bn4 = nn.BatchNorm2d(128)
        self.conv5 = nn.Conv2d(128, 256, 3, 1, 1, bias=False)
        self.bn5 = nn.BatchNorm2d(256)
        self.conv6 = nn.Conv2d(256, 256, 3, 1, 1, bias=False)
        self.bn6 = nn.BatchNorm2d(256)
        
        self.fc1 = nn.Linear(256, classes_num, bias=True)
        self.pool = nn.AvgPool2d(2)
        self.relu = nn.ReLU()

    def forward(self, x):
        x = x.unsqueeze(1)  # Add channel dim
        x = self.relu(self.bn1(self.conv1(x)))
        x = self.pool(x)
        x = self.relu(self.bn2(self.conv2(x)))
        x = self.pool(x)
        x = self.relu(self.bn3(self.conv3(x)))
        x = self.pool(x)
        x = self.relu(self.bn4(self.conv4(x)))
        x = self.pool(x)
        x = self.relu(self.bn5(self.conv5(x)))
        x = self.pool(x)
        x = self.relu(self.bn6(self.conv6(x)))
        x = self.pool(x)
        x = x.mean(dim=2).mean(dim=2)  # Global average pooling
        x = self.fc1(x)
        return x

def extract_logmel(audio, sample_rate=16000, n_fft=1024, hop_length=320, n_mels=64):
    """Extract log-mel spectrogram from audio waveform"""
    import torchaudio
    mel_transform = torchaudio.transforms.MelSpectrogram(
        sample_rate=sample_rate, n_fft=n_fft, hop_length=hop_length,
        n_mels=n_mels, f_min=50, f_max=8000
    )
    mel = mel_transform(audio)
    return torch.log(mel + 1e-8)

def main():
    # Download pre-trained CNN6 weights
    model = Cnn6(classes_num=527)
    checkpoint_url = "https://zenodo.org/record/3987831/files/Cnn6_mAP%3D0.343.pth"
    
    import urllib.request
    print("Downloading PANNs CNN6 checkpoint...")
    urllib.request.urlretrieve(checkpoint_url, "tools/Cnn6_checkpoint.pth")
    
    checkpoint = torch.load("tools/Cnn6_checkpoint.pth", map_location="cpu")
    model.load_state_dict(checkpoint["model"], strict=False)
    model.eval()
    
    # Export to ONNX
    dummy_input = torch.randn(1, 64, 101)  # [batch, mel_bins, time_frames]
    
    torch.onnx.export(
        model, dummy_input,
        "tools/panns_cnn6.onnx",
        input_names=["logmel"],
        output_names=["scores"],
        dynamic_axes={"logmel": {0: "batch", 2: "time"}},
        opset_version=13
    )
    print("ONNX exported")
    
    # Convert to TFLite
    import subprocess
    subprocess.run([
        "python", "-m", "tf2onnx.convert",
        "--onnx", "tools/panns_cnn6.onnx",
        "--output", "app/src/main/assets/panns_cnn6.tflite",
        "--target", "tflite"
    ])
    print("TFLite model saved")

if __name__ == "__main__":
    main()