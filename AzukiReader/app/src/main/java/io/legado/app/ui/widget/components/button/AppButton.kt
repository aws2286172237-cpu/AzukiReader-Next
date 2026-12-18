package io.legado.app.ui.widget.components.button

import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import io.legado.app.core.designsystem.wenku8.effects.wenku8Press
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LegadoTheme.composeEngine
import io.legado.app.ui.widget.components.mochi.AppMochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Text as MiuixText

@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: String
) {
    if (LegadoTheme.isEInk) {
        val dark = LegadoTheme.isDark
        val ink = io.legado.app.ui.theme.EinkDesign.ink(dark)
        val paper = io.legado.app.ui.theme.EinkDesign.paper(dark)
        Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = ink,
                contentColor = paper,
                disabledContainerColor = ink.copy(alpha = 0.35f),
                disabledContentColor = paper,
            ),
            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        ) {
            Text(text = text, style = LegadoTheme.typography.labelLarge)
        }
        return
    }
    val interactions = remember { MutableInteractionSource() }
    when (composeEngine) {
        ComposeEngine.Miuix -> {
            MiuixButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                colors = MiuixButtonDefaults.buttonColorsPrimary()
            ) {
                MiuixText(text = text, style = LegadoTheme.typography.labelLarge)
            }
        }
        ComposeEngine.Mochi -> {
            AppMochiButton(onClick, modifier, enabled, text, MochiButtonStyle.Filled)
        }
        ComposeEngine.Material, ComposeEngine.Coui -> {
            Button(
                onClick = onClick,
                modifier = modifier.wenku8Press(interactions),
                interactionSource = interactions,
                shape = if (LegadoTheme.isWenku8) RoundedCornerShape(4.dp) else androidx.compose.material3.ButtonDefaults.shape,
                enabled = enabled,
            ) {
                Text(text = text, style = LegadoTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: String
) {
    if (LegadoTheme.isEInk) {
        val dark = LegadoTheme.isDark
        val flatUi = io.legado.app.ui.theme.LocalFlatUiEnabled.current
        val ink = io.legado.app.ui.theme.EinkDesign.ink(dark)
        val paper = io.legado.app.ui.theme.EinkDesign.paper(dark)
        val border = io.legado.app.ui.theme.EinkDesign.border(dark)
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            border = if (flatUi) null else androidx.compose.foundation.BorderStroke(1.dp, border),
            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                containerColor = if (flatUi) io.legado.app.ui.theme.EinkDesign.paperAlt(dark) else paper,
                contentColor = ink,
            ),
        ) {
            Text(text = text, style = LegadoTheme.typography.labelLarge)
        }
        return
    }
    val interactions = remember { MutableInteractionSource() }
    when (composeEngine) {
        ComposeEngine.Miuix -> {
            MiuixButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                colors = MiuixButtonDefaults.buttonColors()
            ) {
                MiuixText(text = text,style = LegadoTheme.typography.labelLarge)
            }
        }
        ComposeEngine.Mochi -> {
            AppMochiButton(onClick, modifier, enabled, text, MochiButtonStyle.Outlined)
        }
        ComposeEngine.Material, ComposeEngine.Coui -> {
            OutlinedButton(
                onClick = onClick,
                modifier = modifier.wenku8Press(interactions),
                interactionSource = interactions,
                shape = if (LegadoTheme.isWenku8) RoundedCornerShape(4.dp) else androidx.compose.material3.ButtonDefaults.shape,
                enabled = enabled,
            ) {
                Text(text = text, style = LegadoTheme.typography.labelLarge)
            }
        }
    }
}
