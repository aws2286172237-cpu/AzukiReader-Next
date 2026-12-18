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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import io.legado.app.R
import io.legado.app.help.LauncherIconHelp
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
import java.io.File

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
    val defaultIcon = LauncherIcons.list.first()
    val isCustomSelected = selectedValue == LauncherIconHelp.CUSTOM_ICON_VALUE
    val isDefaultSelected = !isCustomSelected
    val hasCustomFile = remember(customIconPath) {
        customIconPath.isNotBlank() && File(customIconPath).exists()
    }
    val globalGlass = isGlobalGlassBlurActive()
    val glassBorderBrush = resolveVideoGlassBorderBrush()
    val defaultDrawable = remember(defaultIcon.resId) {
        context.getCompatDrawable(defaultIcon.resId)
    }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.change_icon)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 精简保留「默认图标」+「自定义」两项，与液态玻璃底栏风格保持统一通透质感
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val tileShape = MaterialTheme.shapes.large
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1.15f)
                        .clip(tileShape)
                        .background(resolveOverlayGlassTileColor(selected = isDefaultSelected))
                        .then(
                            if (isDefaultSelected) {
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
                            onValueChange(defaultIcon.value)
                            onDismissRequest()
                        }
                        .padding(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                ImageView(ctx).apply {
                                    scaleType = ImageView.ScaleType.FIT_CENTER
                                }
                            },
                            update = { imageView ->
                                imageView.setImageDrawable(defaultDrawable)
                            },
                            modifier = Modifier.size(52.dp),
                        )
                        AppText(
                            text = "默认图标",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDefaultSelected) {
                                LegadoTheme.colorScheme.primary
                            } else {
                                LegadoTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1.15f)
                        .clip(tileShape)
                        .background(resolveOverlayGlassTileColor(selected = isCustomSelected))
                        .then(
                            if (isCustomSelected) {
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
                            onRequestCustomIcon()
                            onDismissRequest()
                        }
                        .padding(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (hasCustomFile) {
                            AsyncImage(
                                model = File(customIconPath),
                                contentDescription = "自定义图标",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "自定义图标",
                                tint = LegadoTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                        AppText(
                            text = "自定义",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isCustomSelected) {
                                LegadoTheme.colorScheme.primary
                            } else {
                                LegadoTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            AppText(
                text = "点击「自定义」可从相册选图并添加到桌面快捷图标",
                fontSize = 11.5.sp,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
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
            label = "iconMain",
            resId = R.mipmap.ic_launcher,
            component = ComponentName(appCtx, io.legado.app.ui.main.MainActivity::class.java)
        ),
        LauncherIconItem(
            value = "launcherw",
            label = "iconWhite",
            resId = R.mipmap.launcherw,
            component = ComponentName(appCtx, LauncherW::class.java)
        ),
        LauncherIconItem(
            value = "launcher0",
            label = "icon0",
            resId = R.mipmap.launcher0,
            component = ComponentName(appCtx, Launcher0::class.java)
        ),
        LauncherIconItem(
            value = "launcher1",
            label = "icon1",
            resId = R.mipmap.launcher1,
            component = ComponentName(appCtx, Launcher1::class.java)
        ),
        LauncherIconItem(
            value = "launcher2",
            label = "icon2",
            resId = R.mipmap.launcher2,
            component = ComponentName(appCtx, Launcher2::class.java)
        ),
        LauncherIconItem(
            value = "launcher3",
            label = "icon3",
            resId = R.mipmap.launcher3,
            component = ComponentName(appCtx, Launcher3::class.java)
        ),
        LauncherIconItem(
            value = "launcher4",
            label = "icon4",
            resId = R.mipmap.launcher4,
            component = ComponentName(appCtx, Launcher4::class.java)
        ),
        LauncherIconItem(
            value = "launcher5",
            label = "icon5",
            resId = R.mipmap.launcher5,
            component = ComponentName(appCtx, Launcher5::class.java)
        ),
        LauncherIconItem(
            value = "launcher6",
            label = "icon6",
            resId = R.mipmap.launcher6,
            component = ComponentName(appCtx, Launcher6::class.java)
        ),
    )

    fun find(value: String?): LauncherIconItem? {
        return list.find { it.value == value }
    }
}