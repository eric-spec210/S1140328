package tw.edu.pu.csim.eric.s1140328

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink
import tw.edu.pu.csim.eric.s1140328.ui.theme.S1140328Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // 固定淺色主題，避免深色模式下看不到黑色筆跡
            S1140328Theme(darkTheme = false, dynamicColor = false) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ExamScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

// 動物資料：圖片、中文名稱、英文名稱
data class Animal(val imageId: Int, val chinese: String, val english: String)

val animals = listOf(
    Animal(R.drawable.fish, "幸福魚", "fish"),
    Animal(R.drawable.sheep, "喜樂羊", "sheep"),
    Animal(R.drawable.dove, "平安鴿", "dove")
)

const val HINT = "請在畫布塗鴉，再按「辨識」"

// 筆跡上的一個點：座標與時間
data class InkPoint(val position: Offset, val time: Long)

@Composable
fun ExamScreen(modifier: Modifier = Modifier) {
    // 目前點選的動物，null 代表尚未點選
    var selected by remember { mutableStateOf<Animal?>(null) }
    // 右上方的提示文字
    var message by remember { mutableStateOf(HINT) }
    // 已完成的筆畫，以及正在畫的這一筆
    val strokes = remember { mutableStateListOf<List<InkPoint>>() }
    val currentStroke = remember { mutableStateListOf<InkPoint>() }

    // 塗鴉辨識模型
    val model = remember {
        val identifier =
            DigitalInkRecognitionModelIdentifier.fromLanguageTag("zxx-Zsym-x-autodraw")!!
        DigitalInkRecognitionModel.builder(identifier).build()
    }
    val modelManager = remember { RemoteModelManager.getInstance() }
    val recognizer = remember {
        DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(model).build())
    }

    // 開啟 App 時先下載模型，離開時釋放辨識器
    DisposableEffect(Unit) {
        modelManager.download(model, DownloadConditions.Builder().build())
        onDispose { recognizer.close() }
    }

    // 辨識塗鴉，並比對是否與題目相符
    fun recognize() {
        if (strokes.isEmpty()) {
            message = "請先塗鴉"
            return
        }
        val target = selected
        if (target == null) {
            message = "請先點選左方動物"
            return
        }

        val drawing = strokes.toList()
        val ink = buildInk(drawing)
        message = "辨識中..."

        modelManager.isModelDownloaded(model)
            .onSuccessTask { downloaded ->
                if (downloaded) {
                    recognizer.recognize(ink)
                } else {
                    message = "模型下載中，請稍候..."
                    modelManager.download(model, DownloadConditions.Builder().build())
                        .onSuccessTask { recognizer.recognize(ink) }
                }
            }
            .addOnSuccessListener { result ->
                // 等待期間若已清除或改畫，就不顯示舊結果
                if (strokes.toList() == drawing) {
                    val answer = result.candidates.firstOrNull()?.text ?: "無法辨識"
                    message = if (answer.equals(target.english, ignoreCase = true)) {
                        "辨識結果: $answer，答對了！"
                    } else {
                        "辨識結果: $answer，與題目不符！"
                    }
                }
            }
            .addOnFailureListener { e ->
                message = "辨識失敗: ${e.message}"
            }
    }

    Row(modifier = modifier.fillMaxSize()) {
        // 左方：標題、題目、可上下捲動的動物圖片
        Column(
            modifier = Modifier
                .weight(0.24f)
                .fillMaxHeight()
        ) {
            Text("動物塗鴉 (鍾明諺)")
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = selected?.let { "請畫出 ${it.chinese} (${it.english})" }
                    ?: "上下捲動，點選動物"
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                animals.forEach { animal ->
                    Image(
                        painter = painterResource(id = animal.imageId),
                        contentDescription = animal.english,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clickable { selected = animal }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // 右方：按鈕、提示文字、畫布
        Column(
            modifier = Modifier
                .weight(0.76f)
                .fillMaxHeight()
                .padding(end = 20.dp, bottom = 16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { recognize() }) {
                    Text("辨識")
                }
                Spacer(modifier = Modifier.width(20.dp))
                Button(
                    onClick = {
                        strokes.clear()
                        currentStroke.clear()
                        message = HINT
                    }
                ) {
                    Text("清除")
                }
                Spacer(modifier = Modifier.width(20.dp))
                Text(message, modifier = Modifier.weight(1f))
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(2.dp, Color(0xFF0000CC))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            // 手指按下：開始新的一筆，並清空提示文字
                            val down = awaitFirstDown()
                            down.consume()
                            message = ""
                            currentStroke.clear()
                            currentStroke.add(InkPoint(down.position, down.uptimeMillis))

                            // 手指移動：持續加入新的點，直到放開
                            while (true) {
                                val change = awaitPointerEvent().changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                currentStroke.add(InkPoint(change.position, change.uptimeMillis))
                                change.consume()
                            }

                            // 手指放開：存成一筆完成的筆畫
                            if (currentStroke.isNotEmpty()) {
                                strokes.add(currentStroke.toList())
                                currentStroke.clear()
                            }
                        }
                    }
            ) {
                strokes.forEach { drawInkStroke(it) }
                drawInkStroke(currentStroke)
            }
        }
    }
}

// 畫出一筆；只有一個點時畫成圓點
fun DrawScope.drawInkStroke(points: List<InkPoint>) {
    if (points.isEmpty()) return
    val penWidth = 4.dp.toPx()
    if (points.size == 1) {
        drawCircle(Color.Black, radius = penWidth / 2, center = points[0].position)
        return
    }
    val path = Path()
    path.moveTo(points[0].position.x, points[0].position.y)
    points.drop(1).forEach { path.lineTo(it.position.x, it.position.y) }
    drawPath(
        path = path,
        color = Color.Black,
        style = Stroke(width = penWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

// 將筆畫轉換成 ML Kit 需要的 Ink 格式
fun buildInk(strokes: List<List<InkPoint>>): Ink {
    val inkBuilder = Ink.builder()
    strokes.forEach { points ->
        val strokeBuilder = Ink.Stroke.builder()
        points.forEach {
            strokeBuilder.addPoint(Ink.Point.create(it.position.x, it.position.y, it.time))
        }
        inkBuilder.addStroke(strokeBuilder.build())
    }
    return inkBuilder.build()
}