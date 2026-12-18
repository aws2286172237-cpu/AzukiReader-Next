package io.legado.app.ui.config

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.ui.theme.SignalDesign

internal data class P3rMenuEntry(
    val code: String,
    val title: String,
    val description: String,
    val onClick: () -> Unit,
)

/**
 * Persona 3 Reload Pause Menu inspired Settings Screen (matching reference image 2):
 * - Luminous cobalt/ocean-blue backdrop with underwater caustic ripples & diagonal white silhouette shard
 * - -7.5° tilted stacked display menu with glowing electric cyan typography
 * - Highlighted/active item pops forward in a skewed white-and-crimson parallelogram slash (like "SKILL")
 * - Bottom-right P3R command legend showing active item's Chinese description
 */
@Composable
internal fun P3rSettingsScreen(
    onBackClick: () -> Unit,
    onNavigateToOther: () -> Unit,
    onNavigateToRead: () -> Unit,
    onNavigateToManga: () -> Unit,
    onNavigateToReadAloud: () -> Unit,
    onNavigateToCover: () -> Unit,
    onNavigateToTheme: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToAi: () -> Unit,
    onNavigateToDownloadCache: () -> Unit,
    onNavigateToTranslation: () -> Unit,
    onNavigateToLab: () -> Unit,
    onNavigateToPrivate: () -> Unit,
    onNavigateToBubble: () -> Unit,
    onSearchSettings: () -> Unit,
    onNavigateToPerformance: () -> Unit,
) {
    val entries = listOf(
        P3rMenuEntry("THEME", stringResource(R.string.theme_setting), "主题配色、界面风格、字体、图标与导航栏", onNavigateToTheme),
        P3rMenuEntry("READING", stringResource(R.string.read_config), "翻页方式、点击区域、排版与阅读习惯", onNavigateToRead),
        P3rMenuEntry("MANGA", stringResource(R.string.manga_config), "条漫/翻页模式、缩放与画质设置", onNavigateToManga),
        P3rMenuEntry("AUDIO", stringResource(R.string.aloud_config), "朗读引擎、多角色配音与听书控制条", onNavigateToReadAloud),
        P3rMenuEntry("COVER", stringResource(R.string.cover_config), "默认封面、显示样式与省流加载", onNavigateToCover),
        P3rMenuEntry("AI CORE", stringResource(R.string.ai_config), "配置模型、章节总结与阅读提示词", onNavigateToAi),
        P3rMenuEntry("TRANSLATE", stringResource(R.string.translation_config), "选择翻译服务与目标语言", onNavigateToTranslation),
        P3rMenuEntry("SPEED", stringResource(R.string.wenku8_performance_title), "玻璃模糊强度、屏幕刷新率与流畅模式", onNavigateToPerformance),
        P3rMenuEntry("BUBBLE", stringResource(R.string.bubble_config), stringResource(R.string.bubble_config_entry_summary), onNavigateToBubble),
        P3rMenuEntry("CACHE", stringResource(R.string.download_cache_config), "预下载章节、并发数与清理缓存", onNavigateToDownloadCache),
        P3rMenuEntry("BACKUP", stringResource(R.string.backup_restore), "WebDAV 云端同步与本地备份恢复", onNavigateToBackup),
        P3rMenuEntry("PRIVACY", stringResource(R.string.privacy), "私密书架密码锁、指纹验证与权限", onNavigateToPrivate),
        P3rMenuEntry("OTHER", stringResource(R.string.other_setting), "应用语言、自动刷新与高级杂项", onNavigateToOther),
        P3rMenuEntry("LAB", stringResource(R.string.lab_setting), "墨水屏显示等前沿实验功能", onNavigateToLab),
    )

    var activeIndex by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val activeEntry = entries.getOrElse(activeIndex) { entries.first() }

    P3rReloadBackdrop(modifier = Modifier.fillMaxSize()) {
        // ── Top HUD Bar (P3R minimal white-framed tag + angled back & search) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Back button (P3R angled white/ink plate)
                val backShape = CutCornerShape(topEnd = 8.dp, bottomStart = 8.dp)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(backShape)
                        .background(Color.White)
                        .border(2.dp, SignalDesign.ink, backShape)
                        .clickable(onClick = onBackClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = SignalDesign.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Image-2 top-left minimal white rectangular HUD plate
                Column(
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.94f))
                        .border(1.5.dp, SignalDesign.ink)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "SYSTEM // %02d".format(entries.size),
                        color = SignalDesign.ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = "AZUKI RELOAD MENU",
                        color = SignalDesign.p3rCobalt,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                    )
                }
            }

            // Search button (scarlet angled pill)
            val searchShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)
            Row(
                modifier = Modifier
                    .clip(searchShape)
                    .background(SignalDesign.scarlet)
                    .border(2.dp, Color.White, searchShape)
                    .clickable(onClick = onSearchSettings)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.settings_search_title),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "搜索",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                )
            }
        }

        // ── Centerpiece: P3R Iconic -7.5° Diagonal Cascading Menu List ──
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 66.dp, bottom = 92.dp),
            contentPadding = PaddingValues(top = 18.dp, bottom = 64.dp, start = 34.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(entries, key = { _, item -> item.code }) { index, entry ->
                // Subtle diagonal stagger like Image 2's cascading vertical flow
                val staggerDp = ((index % 5) * 6).dp
                P3rDiagonalMenuItem(
                    entry = entry,
                    index = index,
                    selected = index == activeIndex,
                    staggerStart = staggerDp,
                    onClick = {
                        activeIndex = index
                        entry.onClick()
                    },
                )
            }
        }

        // ── Bottom-Right P3R Command Legend Bar (like Image 2's 使用技能 / 确定 / 关闭) ──
        P3rBottomLegendBar(
            entry = activeEntry,
            onEnterClick = activeEntry.onClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
        )
    }
}

@Composable
private fun P3rReloadBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .drawWithCache {
                val w = size.width
                val h = size.height

                // Deep ocean-to-cobalt P3R gradient
                val bgBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF009BFF),
                        0.18f to Color(0xFF005CF0),
                        0.56f to Color(0xFF002EC2),
                        1.00f to Color(0xFF04103B),
                    )
                )

                // Underwater surface caustic glow at top-right (matching Image 2 sunlit ripples)
                val causticGlow = Brush.radialGradient(
                    colors = listOf(
                        Color(0xBB8CF7FF),
                        Color(0x5500D8FF),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.76f, h * 0.06f),
                    radius = w * 0.90f,
                )

                // Left-side sweeping diagonal white/ice silhouette shard (Image 2 bright white left contrast!)
                val whiteShard = Path().apply {
                    moveTo(0f, h * 0.04f)
                    lineTo(w * 0.24f, h * 0.01f)
                    lineTo(w * 0.09f, h * 0.42f)
                    lineTo(w * 0.14f, h * 0.62f)
                    lineTo(0f, h * 0.70f)
                    close()
                }
                val iceSubShard = Path().apply {
                    moveTo(0f, h * 0.08f)
                    lineTo(w * 0.30f, h * 0.03f)
                    lineTo(w * 0.14f, h * 0.46f)
                    lineTo(0f, h * 0.56f)
                    close()
                }
                // Crimson + Ink kinetic ribbon streaks slicing diagonally behind top-left shard (Image 2 scarf streak!)
                val inkRibbon = Path().apply {
                    moveTo(w * 0.02f, h * 0.125f)
                    lineTo(w * 0.40f, h * 0.042f)
                    lineTo(w * 0.38f, h * 0.065f)
                    lineTo(0f, h * 0.165f)
                    close()
                }
                val crimsonRibbon = Path().apply {
                    moveTo(w * 0.04f, h * 0.145f)
                    lineTo(w * 0.44f, h * 0.055f)
                    lineTo(w * 0.41f, h * 0.092f)
                    lineTo(w * 0.01f, h * 0.205f)
                    close()
                }
                val darkAccentSlash = Path().apply {
                    moveTo(w * 0.0f, h * 0.76f)
                    lineTo(w * 1.0f, h * 0.64f)
                    lineTo(w * 1.0f, h * 1.0f)
                    lineTo(0f, h * 1.0f)
                    close()
                }

                // Translucent water ripple arcs
                val rippleA = Path().apply {
                    moveTo(w * 0.22f, h * 0.08f)
                    cubicTo(w * 0.46f, h * 0.04f, w * 0.72f, h * 0.12f, w * 1.05f, h * 0.06f)
                }
                val rippleB = Path().apply {
                    moveTo(w * 0.30f, h * 0.13f)
                    cubicTo(w * 0.56f, h * 0.09f, w * 0.80f, h * 0.17f, w * 1.05f, h * 0.11f)
                }
                val rippleC = Path().apply {
                    moveTo(w * 0.18f, h * 0.20f)
                    cubicTo(w * 0.50f, h * 0.16f, w * 0.75f, h * 0.23f, w * 1.05f, h * 0.18f)
                }

                onDrawBehind {
                    drawRect(bgBrush)
                    drawRect(causticGlow)

                    // Subtle geometric P3R lunar clock circle
                    drawCircle(
                        color = SignalDesign.p3rCyan.copy(alpha = 0.11f),
                        radius = w * 0.46f,
                        center = Offset(w * 0.78f, h * 0.46f),
                        style = Stroke(width = 2.5f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.07f),
                        radius = w * 0.36f,
                        center = Offset(w * 0.78f, h * 0.46f),
                        style = Stroke(width = 1.5f),
                    )

                    // Water ripples
                    drawPath(rippleA, SignalDesign.p3rIce.copy(alpha = 0.38f), style = Stroke(width = 6f))
                    drawPath(rippleB, SignalDesign.p3rCyan.copy(alpha = 0.28f), style = Stroke(width = 4f))
                    drawPath(rippleC, Color.White.copy(alpha = 0.18f), style = Stroke(width = 2f))

                    // Diagonal deep-navy lower anchor band
                    drawPath(darkAccentSlash, Color(0x66020A24))

                    // Left silhouette light shard + ink/crimson kinetic ribbons
                    drawPath(iceSubShard, SignalDesign.p3rCyan.copy(alpha = 0.42f))
                    drawPath(whiteShard, Color.White.copy(alpha = 0.52f))
                    drawPath(inkRibbon, SignalDesign.ink.copy(alpha = 0.88f))
                    drawPath(crimsonRibbon, SignalDesign.scarlet.copy(alpha = 0.90f))

                    // Subtle diagonal speed stripes
                    val stripeCount = 12
                    for (i in 0 until stripeCount) {
                        val y = h * (0.28f + i * 0.048f)
                        drawLine(
                            color = SignalDesign.p3rCyan.copy(alpha = 0.06f),
                            start = Offset(w * 0.45f, y),
                            end = Offset(w, y - h * 0.05f),
                            strokeWidth = 1.2f,
                        )
                    }
                }
            },
        content = content,
    )
}

@Composable
private fun P3rDiagonalMenuItem(
    entry: P3rMenuEntry,
    index: Int,
    selected: Boolean,
    staggerStart: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val highlighted = selected || pressed

    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 1.09f
            selected -> 1.05f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "P3rItemScale",
    )
    val shiftX by animateDpAsState(
        targetValue = if (highlighted) 12.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 580f),
        label = "P3rItemShift",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = staggerStart)
            .offset(x = shiftX)
            .graphicsLayer {
                rotationZ = if (highlighted) -6.5f else -7.5f
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = if (highlighted) 5.dp else 3.dp),
    ) {
        if (highlighted) {
            // ── Active "SKILL"-style white & crimson skewed parallelogram slash ──
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .drawWithCache {
                        val skew = 18.dp.toPx()
                        val w = size.width
                        val h = size.height
                        val slash = Path().apply {
                            moveTo(skew, 0f)
                            lineTo(w, 0f)
                            lineTo(w - skew, h)
                            lineTo(0f, h)
                            close()
                        }
                        val inkShiftX = 8.dp.toPx()
                        val inkShiftY = 7.dp.toPx()
                        val redShiftX = 4.dp.toPx()
                        val redShiftY = 4.dp.toPx()
                        onDrawBehind {
                            // Layer 1: deep ink shadow
                            drawPath(
                                path = Path().apply {
                                    addPath(slash, Offset(inkShiftX, inkShiftY))
                                },
                                color = Color(0xDD040814),
                            )
                            // Layer 2: vivid P5/P3R crimson kinetic offset slash
                            drawPath(
                                path = Path().apply {
                                    addPath(slash, Offset(redShiftX, redShiftY))
                                },
                                color = SignalDesign.scarlet,
                            )
                            // Layer 3: razor-crisp pure white banner
                            drawPath(slash, Color.White)
                            // Thin electric cyan leading edge accent
                            drawLine(
                                color = SignalDesign.p3rCyan,
                                start = Offset(skew + 2f, 2f),
                                end = Offset(2f, h - 2f),
                                strokeWidth = 5f,
                            )
                        }
                    }
                    .padding(start = 24.dp, end = 22.dp, top = 8.dp, bottom = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = entry.title,
                        style = TextStyle(
                            color = SignalDesign.scarlet,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = (-0.8).sp,
                            shadow = Shadow(
                                color = SignalDesign.ink,
                                offset = Offset(2.5f, 2.5f),
                                blurRadius = 0f,
                            ),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.code,
                        color = SignalDesign.ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 1.0.sp,
                        modifier = Modifier
                            .background(SignalDesign.p3rIce, CutCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        } else {
            // ── Inactive P3R Electric Cyan bold italic menu item ──
            Row(
                modifier = Modifier.padding(start = 18.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Text(
                    text = entry.title,
                    style = TextStyle(
                        color = SignalDesign.p3rCyan,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = (-0.6).sp,
                        shadow = Shadow(
                            color = Color(0xCC020B2A),
                            offset = Offset(3.5f, 3.5f),
                            blurRadius = 2f,
                        ),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.code,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 0.9.sp,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun P3rBottomLegendBar(
    entry: P3rMenuEntry,
    onEnterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(Color(0xCC030B26))
            .drawWithCache {
                onDrawBehind {
                    drawRect(
                        color = SignalDesign.p3rCyan,
                        topLeft = Offset.Zero,
                        size = Size(size.width, 2.dp.toPx()),
                    )
                }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = entry.code,
                    color = SignalDesign.p3rCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                )
                Text(
                    text = entry.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = entry.description,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val btnShape = CutCornerShape(topEnd = 8.dp, bottomStart = 8.dp)
        Box(
            modifier = Modifier
                .clip(btnShape)
                .background(SignalDesign.scarlet)
                .border(1.5.dp, Color.White, btnShape)
                .clickable(onClick = onEnterClick)
                .padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Text(
                text = "进入 ▶",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
            )
        }
    }
}
