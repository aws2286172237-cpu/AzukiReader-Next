package io.legado.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * SignalP5ZzzShowcasePreview — P5R×ZZZ 主题完整样板（新版组件集）
 *
 * 覆盖参考图中可见的所有视觉元素：
 *   1. 白底 + 左侧大字斜体装饰文字 + 红/黑斜切色块（SETTING/BOOKSHELF 背景装饰）
 *   2. SignalValueRow：设置页「标签 + 黄绿值块」行
 *   3. SignalProgress：进度条（黑框 + lime 填充）
 *   4. SignalSticker：贴纸标签（-3° 倾斜，lime 底黑字）
 *   5. SignalBadge：序号角标（01/02 黄绿底黑字）
 *   6. SignalNavBar + SignalNavItem：黑底底栏，选中项红底白字
 *   7. 阅读区：柔和纸色，不受主题干扰
 *
 * 注意：与 SignalThemeComponents.kt 中的旧版 SignalStylePreview 区分命名，
 * 避免同名顶层函数导致重载解析歧义。
 */
@Composable
internal fun SignalP5ZzzShowcasePreview(modifier: Modifier = Modifier) {
    SignalShell(dark = false) {
        Column(
            modifier.background(SignalDesign.paper),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {

            // ── 页面顶部：背景装饰层 + 页面标题 ─────────────────────────────
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .background(Color.White)
                    // 左侧大字斜体装饰（P5R 页眉特征：竖排灰色 "BOOKSHELF"）
                    .drawBehind {
                        // 左上红色三角斜切装饰块
                        val tri = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width * 0.38f, 0f)
                            lineTo(size.width * 0.28f, size.height)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(tri, SignalDesign.scarlet)
                        // 黑色细斜线装饰（P5R 右上角斜线组）
                        val lx = size.width * 0.72f
                        for (i in 0..2) {
                            val offset = i * 10.dp.toPx()
                            drawLine(
                                color       = SignalDesign.ink.copy(alpha = 0.18f),
                                start       = androidx.compose.ui.geometry.Offset(lx + offset, 0f),
                                end         = androidx.compose.ui.geometry.Offset(lx + offset + size.height * 0.6f, size.height),
                                strokeWidth = 3.dp.toPx()
                            )
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // 左侧大字 + 副标题（参考图左上角"书架 / BOOKSHELF"）
                    Column {
                        Text(
                            "书架",
                            color      = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize   = 28.sp,
                            letterSpacing = (-0.5).sp,
                            fontStyle  = FontStyle.Italic
                        )
                        Text(
                            "/ BOOKSHELF /",
                            color      = Color.White.copy(alpha = 0.72f),
                            fontWeight = FontWeight.Bold,
                            fontSize   = 10.sp,
                            letterSpacing = 1.2.sp
                        )
                    }
                    // 右侧标签（P5×ZZZ 副标题）
                    Column(horizontalAlignment = Alignment.End) {
                        Text("P5 × ZZZ", color = SignalDesign.lime, fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = 1.sp)
                    }
                }
            }

            // ── 顶部红线分割 ─────────────────────────────────────────────────
            Box(Modifier.fillMaxWidth().height(3.dp).background(SignalDesign.scarlet))

            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // ── 书架卡片行（带 Badge 序号） ───────────────────────────────
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // 卡片 01：带网点纹理 + 进度条 + 贴纸
                    Box(Modifier.weight(1f)) {
                        SignalPanel(textured = true, onClick = {}) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "夜色藏锋，故事开场。",
                                    style      = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                SignalProgress(.68f)
                            }
                        }
                        // 左上角序号角标
                        SignalBadge("01", Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 4.dp))
                    }
                    // 卡片 02
                    Box(Modifier.weight(1f)) {
                        SignalPanel(onClick = {}) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "新艾利都的黎明。",
                                    style      = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                SignalProgress(.32f)
                            }
                        }
                        SignalBadge("02", Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 4.dp))
                    }
                }

                // ── READING NOW 贴纸示例 ──────────────────────────────────────
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SignalSticker("READING NOW ⚡")
                    SignalSticker("P5 × ZZZ")
                }

                // ── 设置页：SignalValueRow 行组 ──────────────────────────────
                Text(
                    "SOUND  声音",
                    fontWeight = FontWeight.Black,
                    fontSize   = 20.sp,
                    fontStyle  = FontStyle.Italic,
                    color      = SignalDesign.ink,
                    letterSpacing = (-0.3).sp
                )
                SignalValueRow("音乐音量", "70")
                SignalValueRow("音效音量", "80")
                SignalValueRow("字幕", "开")
                SignalValueRow("震动", "开")
                SignalValueRow("屏幕震动", "关")

                // ── 阅读区（柔和纸色，不受主题干扰）────────────────────────
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEFEBDE))
                        .padding(16.dp)
                ) {
                    Text(
                        "阅读区维持柔和纸色与原字级，波普风格不入侵正文。",
                        color = SignalDesign.ink,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            // ── 底栏预览（黑底 + 红线 + 选中红底） ─────────────────────────
            Box(Modifier.fillMaxWidth().height(3.dp).background(SignalDesign.scarlet))
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(SignalDesign.ink)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 选中项：红底 + 白字 + 黄绿小点
                Box(
                    Modifier
                        .width(80.dp)
                        .height(44.dp)
                        .drawBehind {
                            val outline = androidx.compose.foundation.shape.CutCornerShape(
                                topEnd = 10.dp, bottomStart = 5.dp
                            ).createOutline(size, layoutDirection, this)
                            translate(4.dp.toPx(), 4.dp.toPx()) {
                                drawOutline(outline, SignalDesign.ink.copy(alpha = 0.5f))
                            }
                        }
                        .background(SignalDesign.scarlet, androidx.compose.foundation.shape.CutCornerShape(topEnd = 10.dp, bottomStart = 5.dp))
                        .then(Modifier.drawBehind {
                            drawRect(SignalDesign.ink, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("■", color = Color.White, fontSize = 14.sp)
                        Text("书架", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    }
                }
                // 未选中项
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("◎", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                    Text("发现", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("✦", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                    Text("设置", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                }
            }
        }
    }
}
