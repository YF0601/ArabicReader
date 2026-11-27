#!/bin/bash
# 下载离线模型到 app/src/main/assets/
# 作用：保证 App 安装后完全离线可用，无需网络、无需密钥
# 用法：在项目根目录执行  bash scripts/download-models.sh

set -e

BASE_DIR="$(cd "$(dirname "$0")/.." && pwd)"
ASSETS="$BASE_DIR/app/src/main/assets"
TTS_DIR="$ASSETS/tts"
TESS_DIR="$ASSETS/tessdata"

echo "=== 下载阿拉伯语离线模型 ==="

mkdir -p "$TTS_DIR" "$TESS_DIR"

# curl 统一参数：跟随重定向、失败报错、超时 10 分钟、进度条（CI 环境自动静默）
CURL_OPTS="-fsSL --retry 3 --retry-delay 5 --max-time 600"
if [ -n "$GITHUB_ACTIONS" ]; then
    CURL_OPTS="$CURL_OPTS -sS"  # CI 环境用静默模式
else
    CURL_OPTS="$CURL_OPTS --progress-bar"
fi

# 1. Tesseract 阿拉伯语语言包 (~4MB)
echo "[1/3] 下载 OCR 语言包 ara.traineddata ..."
curl $CURL_OPTS \
  "https://github.com/tesseract-ocr/tessdata_fast/raw/main/ara.traineddata" \
  -o "$TESS_DIR/ara.traineddata"

# 2. Piper 阿拉伯语 TTS 模型 (sherpa-onnx 预转换包，含 tokens + espeak-ng-data)
echo "[2/3] 下载 TTS 模型 vits-piper-ar_JO-kareem-medium (~60MB) ..."
TMP_TAR="$TTS_DIR/model.tar.bz2"
curl $CURL_OPTS \
  "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-ar_JO-kareem-medium.tar.bz2" \
  -o "$TMP_TAR"

echo "[3/3] 解压并整理模型文件 ..."
tar -xjf "$TMP_TAR" -C "$TTS_DIR"
rm -f "$TMP_TAR"

# 解压后是 vits-piper-ar_JO-kareem-medium/ 目录，把里面的文件移到 tts/ 根下
EXTRACTED="$TTS_DIR/vits-piper-ar_JO-kareem-medium"
if [ -d "$EXTRACTED" ]; then
    mv "$EXTRACTED"/* "$TTS_DIR/" 2>/dev/null || true
    rmdir "$EXTRACTED" 2>/dev/null || true
fi

# 兜底：确保关键文件在预期位置（适配不同版本的包名差异）
if [ ! -f "$TTS_DIR/ar_JO-kareem-medium.onnx" ]; then
    ONNX_FILE=$(find "$TTS_DIR" -name "ar_JO*.onnx" -type f | head -1)
    if [ -n "$ONNX_FILE" ]; then
        mv "$ONNX_FILE" "$TTS_DIR/ar_JO-kareem-medium.onnx"
    fi
fi
if [ ! -f "$TTS_DIR/tokens.txt" ]; then
    TOKENS_FILE=$(find "$TTS_DIR" -name "tokens.txt" -type f | head -1)
    if [ -n "$TOKENS_FILE" ]; then
        mv "$TOKENS_FILE" "$TTS_DIR/tokens.txt"
    fi
fi

# 校验关键文件
for f in "ar_JO-kareem-medium.onnx" "tokens.txt"; do
    if [ ! -f "$TTS_DIR/$f" ]; then
        echo "错误：模型文件 $f 缺失，请检查下载是否完整" >&2
        exit 1
    fi
done
if [ ! -d "$TTS_DIR/espeak-ng-data" ]; then
    echo "警告：espeak-ng-data 目录缺失，阿拉伯语音素化可能失败" >&2
fi

echo ""
echo "=== 下载完成，资产目录结构 ==="
find "$ASSETS" -maxdepth 2 -type f | head -30
echo ""
echo "下一步：用 Android Studio 打开项目，构建 APK 即可。"
echo "提示：模型已预置，App 安装后完全离线，无需联网、无需密钥。"
