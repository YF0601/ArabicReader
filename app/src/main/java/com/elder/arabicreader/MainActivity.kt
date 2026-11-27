package com.elder.arabicreader

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.elder.arabicreader.ocr.OcrEngine
import com.elder.arabicreader.tts.TtsEngine
import com.elder.arabicreader.ui.HomeScreen
import com.elder.arabicreader.ui.TextResultScreen
import com.elder.arabicreader.ui.theme.AppTypography
import com.elder.arabicreader.ui.theme.ColorScheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var ocrEngine: OcrEngine
    private lateinit var ttsEngine: TtsEngine
    private var photoFile: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ocrEngine = OcrEngine(this)
        ttsEngine = TtsEngine(this)

        // 后台预热引擎，避免首次点击时等待
        scope.launch {
            withContext(Dispatchers.IO) { ocrEngine.init() }
            withContext(Dispatchers.IO) { ttsEngine.init() }
        }

        setContent {
            androidx.compose.material3.MaterialTheme(
                colorScheme = ColorScheme,
                typography = AppTypography,
            ) {
                AppContent()
            }
        }
    }

    private enum class Screen { HOME, ARTICLE, WORD }

    @androidx.compose.runtime.Composable
    private fun AppContent() {
        var screen by remember { mutableStateOf(Screen.HOME) }
        var speed by remember { mutableFloatStateOf(0.5f) }
        var lines by remember { mutableStateOf<List<String>>(emptyList()) }
        var isLoading by remember { mutableStateOf(false) }
        var isSpeaking by remember { mutableStateOf(false) }

        // 拍照 launcher：拍照成功后回调处理
        val takePhotoLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val file = photoFile
                if (file != null && file.exists()) {
                    isLoading = true
                    scope.launch {
                        val bitmap = withContext(Dispatchers.IO) {
                            BitmapFactory.decodeFile(file.absolutePath)
                        }
                        if (bitmap != null) {
                            val recognized = ocrEngine.recognize(bitmap)
                            lines = recognized
                            if (recognized.isEmpty()) {
                                Toast.makeText(this@MainActivity, "未识别到文字，请重新拍照", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            Toast.makeText(this@MainActivity, "照片读取失败，请重试", Toast.LENGTH_LONG).show()
                        }
                        isLoading = false
                    }
                }
            }
        }

        fun launchCamera() {
            val file = File(cacheDir, "photo_${System.currentTimeMillis()}.jpg")
            photoFile = file
            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            takePhotoLauncher.launch(intent)
        }

        when (screen) {
            Screen.HOME -> {
                HomeScreen(
                    onReadArticle = {
                        lines = emptyList()
                        screen = Screen.ARTICLE
                    },
                    onReadWord = {
                        lines = emptyList()
                        screen = Screen.WORD
                    },
                )
            }

            Screen.ARTICLE, Screen.WORD -> {
                TextResultScreen(
                    lines = lines,
                    speed = speed,
                    isLoading = isLoading,
                    isSpeaking = isSpeaking,
                    onSpeedChange = { speed = it },
                    onLineClick = { line ->
                        ttsEngine.stop()
                        isSpeaking = true
                        scope.launch {
                            ttsEngine.speakLine(line, speed)
                            isSpeaking = false
                        }
                    },
                    onWordDoubleClick = { word ->
                        ttsEngine.stop()
                        isSpeaking = true
                        scope.launch {
                            // 双击单词：固定 0.5 倍，读 2 遍，间隔 0.8 秒
                            ttsEngine.speakWordTwice(word)
                            isSpeaking = false
                        }
                    },
                    onTakePhoto = { launchCamera() },
                    onEditLines = { newLines -> lines = newLines },
                    onBack = {
                        ttsEngine.stop()
                        isSpeaking = false
                        screen = Screen.HOME
                    },
                    wordMode = screen == Screen.WORD,
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsEngine.release()
    }
}
