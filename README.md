# 阿拉伯语阅读器（Android 离线版）

给老人学习阿拉伯语用的安卓 App。**完全离线、零密钥、零费用** — 安装后不需要网络，不需要申请任何云服务账号。

## 功能

| 功能 | 操作 |
|------|------|
| 读整篇 | 首页点「拍整篇文章」→ 拍照 → OCR 转文字 → 单击整行朗读（用当前选定语速）；双击单个词，固定 0.5 倍速读 2 遍，间隔 0.8 秒 |
| 读单词 | 首页点「拍单个词」→ 拍照 → 点识别出的词 → 自动 0.5 倍速读 2 遍 |
| 语速选择 | 页面顶部：更慢阅读 0.3 / 慢速阅读 0.5（默认）/ 缓慢阅读 0.7 / 正常阅读 1.0 |
| 文字纠错 | 点「修改文字」直接编辑识别结果 |
| 适老设计 | 大字体（28sp+）、大按钮、高对比度、阿拉伯语从右到左排版 |

## 技术方案

- **OCR**：tesseract4android 4.9.0 + `ara.traineddata`（本地识别）
- **TTS**：sherpa-onnx v1.13.5 + Piper `ar_JO-kareem-medium` 模型（本地合成）
  > 注：锁定 v1.13.5 是因为该版本仍用 `espeak-ng-data` 做音素化；v2.x 起改为需额外集成 piper-phonemize，配置更复杂。
- **拍照**：系统相机 Intent + FileProvider
- **UI**：Kotlin + Jetpack Compose，Material 3

## 构建步骤（需要在你自己的电脑上完成）

### 前置要求
- Android Studio（Hedgehog 2023.1 或更新版本）
- JDK 17（Android Studio 自带）
- Android SDK 34

### 第一步：下载离线模型

```bash
cd ArabicReader
bash scripts/download-models.sh
```

这个脚本会下载约 65MB 的模型文件到 `app/src/main/assets/`：
- `tessdata/ara.traineddata` — OCR 语言包（~4MB）
- `tts/ar_JO-kareem-medium.onnx` — TTS 模型（~60MB）
- `tts/tokens.txt` + `tts/espeak-ng-data/` — 音素化数据

> 下载完成后模型会打进 APK，App 首次启动会复制到私有目录（约需几秒），之后完全离线运行。

### 第二步：构建 APK

**方式 A：GitHub Actions 云端编译（推荐，本机无需安装任何东西）**

1. 在 GitHub 新建一个空仓库（例如 `ArabicReader`）
2. 在项目目录执行以下命令把代码推送上去：
   ```bash
   cd ArabicReader
   git init
   git add .
   git commit -m "Initial commit"
   git remote add origin https://github.com/你的用户名/ArabicReader.git
   git push -u origin main
   ```
   > 模型文件已加入 `.gitignore`，不用上传（CI 会自动下载）
3. 打开 GitHub 仓库页面 → 「Actions」标签 → 左侧点「Build Arabic Reader APK」→ 右侧点「Run workflow」→ 再点绿色按钮「Run workflow」
4. 等待约 10-20 分钟（首次会下载 Gradle 和依赖）
5. 构建完成后，在本次运行的页面底部「Artifacts」区域，点击 `ArabicReader-APK` 下载 zip，解压后就是 `app-debug.apk`

**方式 B：本地 Android Studio 编译**

1. 用 Android Studio 打开 `ArabicReader` 目录
2. 等待 Gradle 同步完成（首次会下载依赖，需要联网）
3. 菜单 `Build → Build Bundle(s) / APK(s) → Build APK(s)`
4. APK 生成在 `app/build/outputs/apk/debug/app-debug.apk`

### 第三步：安装到老人手机

把 APK 传到手机（微信/USB/二维码均可），点击安装。
- 安卓手机需要在「设置 → 安全」里允许「安装未知来源应用」
- 首次打开会花几秒初始化模型，之后正常使用

## 已知限制

1. **无法在此环境编译验证** — 当前开发环境没有 Java/Android SDK，代码为完整编写但未实机编译。首次构建如遇到 API 签名不匹配（尤其是 sherpa-onnx 的 `OfflineTtsVitsModelConfig` 构造函数），按 Android Studio 的报错提示微调参数名即可，逻辑无需改动。
2. **APK 体积较大** — 约 70-80MB（含模型），属正常现象。
3. **手写体识别率有限** — Tesseract 对印刷体阿拉伯语效果较好，手写体识别率较低。
4. **0.3 倍语速** — 通过 sherpa-onnx speed 参数实现，极低语速下音质可能略有变化。

## 项目结构

```
ArabicReader/
├── app/src/main/java/com/elder/arabicreader/
│   ├── MainActivity.kt          # 主入口，串联界面 + 拍照 + OCR + TTS
│   ├── ocr/OcrEngine.kt         # 离线 OCR 引擎
│   ├── tts/TtsEngine.kt         # 离线 TTS 引擎（语速/停顿/两遍朗读）
│   ├── ui/Screens.kt            # 所有 Compose 界面
│   └── ui/theme/Theme.kt        # 适老配色和字体
├── app/src/main/assets/         # 离线模型（由下载脚本填充）
├── scripts/download-models.sh   # 模型下载脚本
└── app/build.gradle.kts         # 依赖和构建配置
```
