package io.legado.app.ui.config.themeConfig

import android.content.ComponentName
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.legado.app.R
import io.legado.app.ui.main.Launcher0
import io.legado.app.ui.main.Launcher1
import io.legado.app.ui.main.Launcher2
import io.legado.app.ui.main.Launcher3
import io.legado.app.ui.main.Launcher4
import io.legado.app.ui.main.Launcher5
import io.legado.app.ui.main.Launcher6
import io.legado.app.ui.main.LauncherW
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.resolveOverlayGlassTileColor
import io.legado.app.ui.theme.resolveVideoGlassBorderBrush
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.getCompatDrawable
import splitties.init.appCtx

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherIconPickerSheet(
    show: Boolean,
    selectedValue: String,
    customIconPath: String = "",
    onDismissRequest: () -> Unit,
    onValueChange: (String) -> Unit,
    onRequestCustomIcon: () -> Unit = {},
) {
    val context = LocalContext.current
    val icons = LauncherIcons.list
    val effectiveSelected = remember(selectedValue) {
        if (LauncherIcons.find(selectedValue) != null) selectedValue else icons.first().value
    }
    val globalGlass = isGlobalGlassBlurActive()
    val glassBorderBrush = resolveVideoGlassBorderBrush()

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.change_icon),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val tileShape = MaterialTheme.shapes.large
            icons.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { item ->
                        val isSelected = item.value == effectiveSelected
                        val drawable = remember(item.resId) {
                            context.getCompatDrawable(item.resId)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.05f)
                                .clip(tileShape)
                                .background(resolveOverlayGlassTileColor(selected = isSelected))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 1.8.dp,
                                            color = LegadoTheme.colorScheme.primary,
                                            shape = tileShape,
                                        )
                                    } else if (globalGlass) {
                                        Modifier.border(
                                            width = 0.85.dp,
                                            brush = glassBorderBrush,
                                            shape = tileShape,
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    onValueChange(item.value)
                                    onDismissRequest()
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        ImageView(ctx).apply {
                                            scaleType = ImageView.ScaleType.FIT_CENTER
                                        }
                                    },
                                    update = { imageView ->
                                        imageView.setImageDrawable(drawable)
                                    },
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                                AppText(
                                    text = item.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        LegadoTheme.colorScheme.primary
                                    } else {
                                        LegadoTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            AppText(
                text = "直接切换应用本体桌面图标（不会创建额外快捷方式），切换后桌面约 1~2 秒自动刷新",
                fontSize = 11.5.sp,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

data class LauncherIconItem(
    val value: String,
    val label: String,
    val resId: Int,
    val component: ComponentName
)

object LauncherIcons {

    val list = listOf(
        LauncherIconItem(
            value = "ic_launcher",
            label = "默认",
            resId = R.mipmap.ic_launcher,
            component = ComponentName(appCtx, io.legado.app.ui.main.MainActivity::class.java)
        ),
        LauncherIconItem(
            value = "launcherw",
            label = "素白",
            resId = R.mipmap.launcherw,
            component = ComponentName(appCtx, LauncherW::class.java)
        ),
        LauncherIconItem(
            value = "launcher0",
            label = "暗夜",
            resId = R.mipmap.launcher0,
            component = ComponentName(appCtx, Launcher0::class.java)
        ),
        LauncherIconItem(
            value = "launcher1",
            label = "墨灰",
            resId = R.mipmap.launcher1,
            component = ComponentName(appCtx, Launcher1::class.java)
        ),
        LauncherIconItem(
            value = "launcher2",
            label = "白书",
            resId = R.mipmap.launcher2,
            component = ComponentName(appCtx, Launcher2::class.java)
        ),
        LauncherIconItem(
            value = "launcher3",
            label = "星月",
            resId = R.mipmap.launcher3,
            component = ComponentName(appCtx, Launcher3::class.java)
        ),
        LauncherIconItem(
            value = "launcher4",
            label = "素笺",
            resId = R.mipmap.launcher4,
            component = ComponentName(appCtx, Launcher4::class.java)
        ),
        LauncherIconItem(
            value = "launcher5",
            label = "靛蓝",
            resId = R.mipmap.launcher5,
            component = ComponentName(appCtx, Launcher5::class.java)
        ),
        LauncherIconItem(
            value = "launcher6",
            label = "极简",
            resId = R.mipmap.launcher6,
            component = ComponentName(appCtx, Launcher6::class.java)
        ),
    )

    fun find(value: String?): LauncherIconItem? {
        return list.find { it.value == value }
    }
}
