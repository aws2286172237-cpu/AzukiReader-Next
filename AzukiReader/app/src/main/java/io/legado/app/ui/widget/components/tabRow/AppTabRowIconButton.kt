package io.legado.app.ui.widget.components.tabRow

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalMiuixBarBackdrop
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.theme.isMiuixHyperOs4Enabled
import io.legado.app.ui.widget.components.button.series.SmallOutlinedButton
import io.legado.app.ui.widget.components.button.series.SmallToggleButton
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.mochi.keyboardClick
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.theme.LocalContentColor as MochiContentColor

@Composable
fun AppTabRowIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    checked: Boolean? = null,
) {
    val buttonModifier = modifier.semantics {
        if (checked != null) selected = checked
    }
    when (LegadoTheme.composeEngine) {
        ComposeEngine.Coui -> if (ThemeResolver.isCouiSupported()) {
            CouiTabIconButton(icon, contentDescription, onClick, buttonModifier, checked == true)
            return
        }
        ComposeEngine.Miuix -> {
            val colors = MiuixTheme.colorScheme
            val content: @Composable () -> Unit = {
                AppIcon(
                    icon, contentDescription, Modifier.size(20.dp),
                    tint = if (checked == true) colors.primary else colors.onSurface,
                )
            }
            if (isMiuixHyperOs4Enabled()) {
                GlassIconButton(
                    onClick = onClick,
                    modifier = buttonModifier.semantics { role = Role.Button },
                    backdrop = LocalMiuixBarBackdrop.current,
                    size = 36.dp,
                    content = content,
                )
            } else {
                MiuixIconButton(
                    onClick = onClick,
                    modifier = buttonModifier,
                    holdDownState = checked == true,
                    backgroundColor = colors.surfaceContainer,
                    minWidth = 36.dp,
                    minHeight = 36.dp,
                    content = content,
                )
            }
            return
        }
        ComposeEngine.Mochi -> {
            MochiIconButton(
                onClick = onClick,
                size = 36.dp,
                style = if (checked == true) MochiButtonStyle.Filled else MochiButtonStyle.Outlined,
                modifier = buttonModifier.keyboardClick(true, onClick).semantics(mergeDescendants = true) {
                    this.contentDescription = contentDescription
                    role = Role.Button
                },
            ) {
                AppIcon(icon, null, Modifier.size(20.dp), MochiContentColor.current)
            }
            return
        }
        ComposeEngine.Material -> Unit
    }
    if (checked == null) {
        SmallOutlinedButton(onClick, buttonModifier, icon = icon, contentDescription = contentDescription)
    } else {
        SmallToggleButton(checked, { onClick() }, buttonModifier, icon = icon, contentDescription = contentDescription)
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
private fun CouiTabIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier,
    checked: Boolean,
) {
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val containerColor = if (isDark) Color(0xFF222224) else Color.White
    val iconColor = when {
        checked -> LegadoTheme.colorScheme.primary
        isDark -> Color.White
        else -> Color(0xFF111111)
    }
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.24f else 0.07f)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(36.dp)
            .then(
                if (flatUi) {
                    Modifier.border(0.5.dp, LegadoTheme.colorScheme.outline, CircleShape)
                } else {
                    Modifier
                        .shadow(
                            elevation = 3.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = shadowColor,
                            spotColor = shadowColor,
                        )
                        .border(
                            width = 0.5.dp,
                            color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.04f),
                            shape = CircleShape,
                        )
                }
            )
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .clickable(interactionSource, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(icon, contentDescription, Modifier.size(19.dp), iconColor)
    }
}
