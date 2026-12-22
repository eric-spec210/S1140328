package tw.edu.pu.csim.eric.s1140328

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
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

@Composable
fun ExamScreen(modifier: Modifier = Modifier) {
    // 目前點選的動物，null 代表尚未點選
    var selected by remember { mutableStateOf<Animal?>(null) }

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
                Button(onClick = { }) {
                    Text("辨識")
                }
                Spacer(modifier = Modifier.width(20.dp))
                Button(onClick = { }) {
                    Text("清除")
                }
                Spacer(modifier = Modifier.width(20.dp))
                Text(HINT, modifier = Modifier.weight(1f))
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(2.dp, Color(0xFF0000CC))
            ) {
                // 第四題再加入塗鴉功能
            }
        }
    }
}