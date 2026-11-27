package com.elder.arabicreader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elder.arabicreader.ui.theme.AppColors

/** 语速档位定义 */
data class SpeedOption(val label: String, val value: Float)

val SPEED_OPTIONS = listOf(
    SpeedOption("更慢阅读", 0.3f),
    SpeedOption("慢速阅读", 0.5f),
    SpeedOption("缓慢阅读", 0.7f),
    SpeedOption("正常阅读", 1.0f),
)

/** 首页：两个大按钮 */
@Composable
fun HomeScreen(
    onReadArticle: () -> Unit,
    onReadWord: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "阿拉伯语阅读器",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "请选择要使用的功能",
            fontSize = 22.sp,
            color = AppColors.TextSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(48.dp))

        // 大按钮 1：读整篇
        BigButton(
            text = "拍整篇文章",
            subtitle = "拍照后逐行朗读",
            onClick = onReadArticle,
        )

        Spacer(modifier = Modifier.height(32.dp))

        // 大按钮 2：读单词
        BigButton(
            text = "拍单个词",
            subtitle = "点词后慢速读两遍",
            onClick = onReadWord,
        )
    }
}

@Composable
private fun BigButton(text: String, subtitle: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, fontSize = 16.sp, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

/** 语速选择栏 */
@Composable
fun SpeedSelector(currentSpeed: Float, onSpeedChange: (Float) -> Unit) {
    Column {
        Text(
            text = "朗读速度",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SPEED_OPTIONS.forEach { option ->
                val selected = currentSpeed == option.value
                Button(
                    onClick = { onSpeedChange(option.value) },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) AppColors.Primary else AppColors.CardBackground,
                        contentColor = if (selected) Color.White else AppColors.TextPrimary,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = if (selected) null else BorderStroke(2.dp, AppColors.Border),
                ) {
                    Text(text = option.label, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** 识别结果页 —— 单列文本，单击行读整行，双击词读单词 */
@Composable
fun TextResultScreen(
    lines: List<String>,
    speed: Float,
    isLoading: Boolean,
    isSpeaking: Boolean,
    onSpeedChange: (Float) -> Unit,
    onLineClick: (String) -> Unit,
    onWordDoubleClick: (String) -> Unit,
    onTakePhoto: () -> Unit,
    onEditLines: (List<String>) -> Unit,
    onBack: () -> Unit,
    wordMode: Boolean = false,
) {
    var editing by remember { mutableStateOf(false) }
    var editedText by remember { mutableStateOf(lines.joinToString("\n")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(16.dp),
    ) {
        // 顶部：返回 + 标题 + 拍照 + 修改
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier.height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.CardBackground),
            ) {
                Text("返回", fontSize = 18.sp, color = AppColors.TextPrimary)
            }
            Text(
                text = if (wordMode) "读单词" else "读整篇",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onTakePhoto,
                modifier = Modifier.height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
            ) {
                Text("拍照", fontSize = 18.sp, color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 语速选择（单词模式固定 0.5 倍，不显示选择器）
        if (!wordMode) {
            SpeedSelector(currentSpeed = speed, onSpeedChange = onSpeedChange)
            Spacer(modifier = Modifier.height(12.dp))
        } else {
            Text(
                text = "点一下文字，慢速读两遍",
                fontSize = 18.sp,
                color = AppColors.TextSecondary,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 修改文字按钮
        if (lines.isNotEmpty() && !isLoading) {
            OutlinedButton(
                onClick = {
                    if (editing) {
                        onEditLines(editedText.lines().filter { it.isNotBlank() })
                    } else {
                        editedText = lines.joinToString("\n")
                    }
                    editing = !editing
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(if (editing) "完成修改" else "修改文字", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        when {
            isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = AppColors.Primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("正在识别文字，请稍候…", fontSize = 20.sp)
                }
            }

            editing -> {
                TextField(
                    value = editedText,
                    onValueChange = { editedText = it },
                    modifier = Modifier.fillMaxSize(),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 24.sp,
                        lineHeight = 36.sp,
                        textAlign = TextAlign.Right,
                    ),
                )
            }

            lines.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "请点击下方「拍照」按钮",
                        fontSize = 24.sp,
                        color = AppColors.TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            else -> {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(2.dp, AppColors.Border, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(lines) { index, line ->
                            TextLineItem(
                                line = line,
                                isSpeaking = isSpeaking,
                                onClick = { onLineClick(line) },
                                onWordDoubleClick = onWordDoubleClick,
                                wordMode = wordMode,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 底部拍照大按钮
        Button(
            onClick = onTakePhoto,
            modifier = Modifier.fillMaxWidth().height(64.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("拍照识别", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** 单行文本：阿拉伯语从右到左显示，单击读整行，双击读单词 */
@Composable
private fun TextLineItem(
    line: String,
    isSpeaking: Boolean,
    onClick: () -> Unit,
    onWordDoubleClick: (String) -> Unit,
    wordMode: Boolean,
) {
    val background = if (isSpeaking) AppColors.Surface else Color.White

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppColors.Border, RoundedCornerShape(8.dp))
            .pointerInput(line) {
                // 行内空白处单击：读整行
                detectTapGestures(onTap = { onClick() })
            },
        colors = CardDefaults.cardColors(containerColor = background),
        shape = RoundedCornerShape(8.dp),
    ) {
        // 按空格分词，每个词独立响应单击/双击（detectTapGestures 内置双击判定，
        // 双击时不会触发 onTap，避免重复朗读）
        val words = line.split(Regex("\\s+")).filter { it.isNotBlank() }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.End, // 阿拉伯语从右到左
        ) {
            if (words.isEmpty()) {
                Text(
                    text = line,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    textAlign = TextAlign.Right,
                )
            } else {
                for (word in words) {
                    Text(
                        text = word,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary,
                        textAlign = TextAlign.Right,
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .pointerInput(word) {
                                detectTapGestures(
                                    onTap = {
                                        if (wordMode) onWordDoubleClick(word) else onClick()
                                    },
                                    onDoubleTap = { onWordDoubleClick(word) },
                                )
                            },
                    )
                }
            }
        }
    }
}
