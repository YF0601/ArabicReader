package com.elder.arabicreader.ocr

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 离线阿拉伯语 OCR 引擎。
 * 使用 tesseract4android + ara.traineddata，全部在本地运行，无网络、无密钥。
 */
class OcrEngine(private val context: Context) {

    private var initialized = false
    private val tessBaseDir: File
        get() = File(context.filesDir, "tesseract")

    /** 将 assets 中的语言包复制到 app 私有目录（仅首次） */
    private fun prepareTrainedData() {
        val tessDataDir = File(tessBaseDir, "tessdata")
        if (!tessDataDir.exists()) tessDataDir.mkdirs()

        val target = File(tessDataDir, "ara.traineddata")
        if (target.exists() && target.length() > 0) return

        context.assets.open("tessdata/ara.traineddata").use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        }
    }

    /** 初始化引擎（耗时操作，请在后台线程调用） */
    suspend fun init(): Boolean = withContext(Dispatchers.IO) {
        if (initialized) return@withContext true
        return@withContext try {
            prepareTrainedData()
            val api = TessBaseAPI()
            val ok = api.init(tessBaseDir.absolutePath, "ara")
            api.recycle()
            initialized = ok
            ok
        } catch (e: Exception) {
            initialized = false
            false
        }
    }

    /**
     * 识别图片中的阿拉伯语文字。
     * @return 按行分割的文本列表（已过滤空行和空白）
     */
    suspend fun recognize(bitmap: Bitmap): List<String> = withContext(Dispatchers.IO) {
        if (!initialized && !init()) return@withContext emptyList()

        val api = TessBaseAPI()
        try {
            if (!api.init(tessBaseDir.absolutePath, "ara")) return@withContext emptyList()
            api.setImage(bitmap)
            val text = api.getUTF8Text() ?: ""
            text.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        } catch (e: Exception) {
            emptyList()
        } finally {
            api.recycle()
        }
    }
}
