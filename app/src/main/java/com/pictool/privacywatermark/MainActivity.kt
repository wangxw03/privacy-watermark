package com.pictool.privacywatermark

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 图片来源：相册 Uri 或调试用的本地文件，统一按“每次打开一条新流”的方式消费。 */
private class ImageSource(
    val displayName: String?,
    val open: () -> InputStream?
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 仅 Debug 生效：方便自动化验收（带图、带文案直接启动）
        val debugFile = if (BuildConfig.DEBUG) {
            intent?.getStringExtra("debug_file")?.let(::File)
        } else null
        val debugText = if (BuildConfig.DEBUG) intent?.getStringExtra("debug_text") else null
        setContent {
            PrivacyWatermarkTheme {
                WatermarkScreen(debugFile, debugText)
            }
        }
    }
}

private fun contentSource(context: Context, uri: Uri): ImageSource {
    val name = try {
        context.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
    return ImageSource(name) { context.contentResolver.openInputStream(uri) }
}

private const val DEFAULT_TEXT = "仅供xx办理使用，他用无效"

/** 可选水印颜色：灰、黑、白、红、蓝。深浅统一由渲染器控制。 */
private data class ColorOption(val name: String, val rgb: Int)

private val COLOR_OPTIONS = listOf(
    ColorOption("灰", 0x808080),
    ColorOption("黑", 0x000000),
    ColorOption("白", 0xFFFFFF)
)

/** 字号三档，值为字号占图片宽度的比例。 */
private data class TextSizeOption(val name: String, val ratio: Float)

private val TEXT_SIZE_OPTIONS = listOf(
    TextSizeOption("小", 0.024f),
    TextSizeOption("中", WatermarkRenderer.DEFAULT_TEXT_SIZE_RATIO),
    TextSizeOption("大", 0.046f)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatermarkScreen(debugFile: File?, debugText: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var source by remember { mutableStateOf<ImageSource?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var watermarkText by remember {
        mutableStateOf(
            TextFieldValue(
                text = debugText ?: DEFAULT_TEXT,
                selection = if (debugText == null) {
                    val start = DEFAULT_TEXT.indexOf("xx")
                    TextRange(start, start + 2)
                } else {
                    TextRange(0)
                }
            )
        )
    }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }
    var savedResult by remember { mutableStateOf<Pair<Bitmap, String>?>(null) }
    var watermarkColor by remember { mutableStateOf(COLOR_OPTIONS[0]) }
    var textSizeOption by remember { mutableStateOf(TEXT_SIZE_OPTIONS[1]) }
    var watermarkAlpha by remember { mutableStateOf(WatermarkRenderer.DEFAULT_ALPHA) }

    fun loadPreview(src: ImageSource) {
        source = src
        loading = true
        hint = null
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching { ImageProcessor.decode(src.open, 2048) }.getOrNull()
            }
            previewBitmap = loaded
            loading = false
            if (loaded == null) hint = "这张图片读取失败，换一张试试"
        }
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) loadPreview(contentSource(context, uri))
    }

    fun openPicker() {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun save() {
        val src = source ?: return
        val content = watermarkText.text.trim()
        if (content.isEmpty()) {
            hint = "请先输入水印文案"
            return
        }
        val color = watermarkColor.rgb
        val sizeRatio = textSizeOption.ratio
        val alpha = watermarkAlpha
        focusManager.clearFocus()
        saving = true
        hint = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    var export = ImageProcessor.decode(src.open, 4096)
                        ?: throw IllegalStateException("图片读取失败")
                    try {
                        val mutable = export.copy(Bitmap.Config.ARGB_8888, true)
                            ?: throw IllegalStateException("内存不足")
                        if (mutable !== export) export.recycle()
                        export = mutable
                        val canvas = AndroidCanvas(mutable)
                        WatermarkRenderer.draw(
                            canvas, mutable.width, mutable.height, content, color, sizeRatio, alpha
                        )
                        val name = ImageSaver.buildName(src.displayName)
                        ImageSaver.save(context, mutable, name)
                        // 留一张小图给结果弹窗确认
                        val longest = maxOf(mutable.width, mutable.height)
                        val thumbScale = 720f / longest
                        val thumb = Bitmap.createScaledBitmap(
                            mutable,
                            (mutable.width * thumbScale).toInt().coerceAtLeast(1),
                            (mutable.height * thumbScale).toInt().coerceAtLeast(1),
                            true
                        )
                        thumb to name
                    } finally {
                        export.recycle()
                    }
                }
            }
            saving = false
            result.onSuccess { (thumb, name) ->
                savedResult = thumb to name
            }.onFailure {
                hint = "保存失败：${it.message ?: it.javaClass.simpleName}"
            }
        }
    }

    if (debugFile != null) {
        LaunchedEffect(Unit) {
            loadPreview(ImageSource(debugFile.name) { FileInputStream(debugFile) })
        }
    }

    // 提示几秒后自动消失，免得「已保存」一直挂在界面上
    LaunchedEffect(hint) {
        if (hint != null) {
            kotlinx.coroutines.delay(5000)
            hint = null
        }
    }

    savedResult?.let { (thumb, name) ->
        AlertDialog(
            onDismissRequest = { savedResult = null },
            title = { Text("已保存") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = "成品预览",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "已存到 相册/Pictures/隐私水印",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { savedResult = null }) { Text("好") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("隐私水印", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    Text(
                        "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .imePadding()
        ) {
            PreviewArea(
                bitmap = previewBitmap,
                text = watermarkText.text,
                color = watermarkColor.rgb,
                textSizeRatio = textSizeOption.ratio,
                alpha = watermarkAlpha,
                loading = loading,
                onClick = { openPicker() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = watermarkText,
                onValueChange = {
                    if (it.text.length <= 40) {
                        watermarkText = it
                        hint = null
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        // 一进来就选中 xx，直接打字即可替换
                        if (focusState.isFocused && watermarkText.selection.collapsed) {
                            val text = watermarkText.text
                            val start = text.indexOf("xx")
                            if (start >= 0) {
                                watermarkText = watermarkText.copy(
                                    selection = TextRange(start, start + 2)
                                )
                            }
                        }
                    },
                singleLine = true,
                label = { Text("水印文案") },
                placeholder = { Text("例如：仅供张三办理XX使用") },
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )

            Spacer(Modifier.height(12.dp))

            // 第一行：颜色 + 字号
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColorPicker(
                    selected = watermarkColor,
                    onSelect = {
                        watermarkColor = it
                        hint = null
                    }
                )
                Spacer(Modifier.weight(1f))
                TextSizePicker(
                    selected = textSizeOption,
                    onSelect = {
                        textSizeOption = it
                        hint = null
                    }
                )
            }

            Spacer(Modifier.height(4.dp))

            // 第二行：透明度
            AlphaSlider(
                alpha = watermarkAlpha,
                onChange = {
                    watermarkAlpha = it
                    hint = null
                }
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { save() },
                enabled = previewBitmap != null && watermarkText.text.isNotBlank() && !saving && !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (saving) "保存中…" else "保存", fontSize = 16.sp)
            }

            val message = hint
            Text(
                text = message ?: "",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = if (message != null && (message.startsWith("保存失败") || message.startsWith("这张") || message.startsWith("请先")))
                    MaterialTheme.colorScheme.error
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ColorPicker(selected: ColorOption, onSelect: (ColorOption) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        COLOR_OPTIONS.forEach { option ->
            val isSelected = option.name == selected.name
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF000000.toInt() or option.rgb))
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    option.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (option.rgb == 0xFFFFFF || option.rgb > 0xBBBBBB) Color.Black else Color.White
                )
            }
        }
    }
}

@Composable
private fun TextSizePicker(selected: TextSizeOption, onSelect: (TextSizeOption) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TEXT_SIZE_OPTIONS.forEach { option ->
            val isSelected = option.name == selected.name
            Box(
                modifier = Modifier
                    .size(width = 34.dp, height = 32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    option.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AlphaSlider(alpha: Float, onChange: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "透明度",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = alpha,
            onValueChange = onChange,
            valueRange = 0.08f..1f,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        )
        Text(
            "${(alpha * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun PreviewArea(
    bitmap: Bitmap?,
    text: String,
    color: Int,
    textSizeRatio: Float,
    alpha: Float,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when {
            loading -> CircularProgressIndicator()

            bitmap == null -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    "点击选择照片",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "选好后输入文案，水印会铺满整张图",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            else -> Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                val k = minOf(
                    size.width / bitmap.width.toFloat(),
                    size.height / bitmap.height.toFloat()
                )
                val shownWidth = bitmap.width * k
                val shownHeight = bitmap.height * k
                val dx = (size.width - shownWidth) / 2f
                val dy = (size.height - shownHeight) / 2f

                val native = drawContext.canvas.nativeCanvas
                native.save()
                native.clipRect(dx, dy, dx + shownWidth, dy + shownHeight)
                native.translate(dx, dy)
                native.scale(k, k)
                native.drawBitmap(bitmap, 0f, 0f, null)
                WatermarkRenderer.draw(
                    native, bitmap.width, bitmap.height, text, color, textSizeRatio, alpha
                )
                native.restore()
            }
        }
    }
}
