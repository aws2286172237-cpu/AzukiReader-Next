package io.legado.app.help

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.legado.app.R
import io.legado.app.ui.main.Launcher0
import io.legado.app.ui.main.Launcher1
import io.legado.app.ui.main.Launcher2
import io.legado.app.ui.main.Launcher3
import io.legado.app.ui.main.Launcher4
import io.legado.app.ui.main.Launcher5
import io.legado.app.ui.main.Launcher6
import io.legado.app.ui.main.LauncherW
import io.legado.app.ui.main.MainActivity
import splitties.init.appCtx
import java.io.File
import java.io.FileOutputStream

/**
 * Created by GKF on 2018/2/27.
 * 更换图标（支持内置图标切换与相册图片自定义桌面图标）
 */
object LauncherIconHelp {
    const val CUSTOM_ICON_VALUE = "custom"

    private val packageManager: PackageManager = appCtx.packageManager
    private val mainComponent = ComponentName(appCtx, MainActivity::class.java.name)
    private val aliasComponents = arrayListOf(
        ComponentName(appCtx, LauncherW::class.java.name),
        ComponentName(appCtx, Launcher0::class.java.name),
        ComponentName(appCtx, Launcher1::class.java.name),
        ComponentName(appCtx, Launcher2::class.java.name),
        ComponentName(appCtx, Launcher3::class.java.name),
        ComponentName(appCtx, Launcher4::class.java.name),
        ComponentName(appCtx, Launcher5::class.java.name),
        ComponentName(appCtx, Launcher6::class.java.name)
    )
    private val allLauncherComponents = arrayListOf<ComponentName>().apply {
        add(mainComponent)
        addAll(aliasComponents)
    }

    private fun isEffectivelyEnabled(component: ComponentName): Boolean {
        return when (packageManager.getComponentEnabledSetting(component)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
            else -> component == mainComponent
        }
    }

    fun reconcileEnabledLauncher(savedIcon: String?) {
        runCatching {
            val enabled = allLauncherComponents.filter { isEffectivelyEnabled(it) }
            if (enabled.size == 1) return
            val targetIcon = savedIcon?.takeIf {
                it.isNotBlank() && it != CUSTOM_ICON_VALUE
            } ?: if (enabled.size == 1) {
                enabled.first().className.substringAfterLast(".")
            } else {
                "ic_launcher"
            }
            changeIcon(targetIcon)
        }
    }

    fun changeIcon(icon: String?) {
        if (icon.isNullOrEmpty() || icon == CUSTOM_ICON_VALUE) return
        val targetComponent = aliasComponents.firstOrNull {
            icon.equals(it.className.substringAfterLast("."), true)
        } ?: mainComponent

        val updates = ArrayList<Pair<ComponentName, Int>>(allLauncherComponents.size)
        for (component in allLauncherComponents) {
            val desiredState = if (component == targetComponent) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            val currentState = packageManager.getComponentEnabledSetting(component)
            if (currentState != desiredState) {
                updates.add(component to desiredState)
            }
        }
        if (updates.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val settings = updates.map { (component, state) ->
                PackageManager.ComponentEnabledSetting(
                    component,
                    state,
                    PackageManager.DONT_KILL_APP,
                )
            }
            packageManager.setComponentEnabledSettings(settings)
        } else {
            // 先禁用非目标入口，再启用目标入口，避免桌面同时出现两个图标
            updates.filter { it.second == PackageManager.COMPONENT_ENABLED_STATE_DISABLED }
                .forEach { (component, state) ->
                    packageManager.setComponentEnabledSetting(
                        component,
                        state,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            updates.filter { it.second == PackageManager.COMPONENT_ENABLED_STATE_ENABLED }
                .forEach { (component, state) ->
                    packageManager.setComponentEnabledSetting(
                        component,
                        state,
                        PackageManager.DONT_KILL_APP,
                    )
                }
        }
    }

    /**
     * 将相册所选图片居中裁切为 192×192 方图并保存，同时通过系统固定快捷方式接口向桌面发送自定义图标。
     */
    fun saveAndPinCustomIcon(context: Context, imageUri: Uri): Pair<String, Boolean>? {
        val rawBitmap = context.contentResolver.openInputStream(imageUri)?.use { input ->
            BitmapFactory.decodeStream(input)
        } ?: return null

        val size = minOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
        val x = (rawBitmap.width - size) / 2
        val y = (rawBitmap.height - size) / 2
        val square = Bitmap.createBitmap(rawBitmap, x, y, size, size)
        if (square !== rawBitmap) rawBitmap.recycle()

        val scaled = Bitmap.createScaledBitmap(square, 192, 192, true)
        if (scaled !== square) square.recycle()

        val iconFile = File(context.filesDir, "custom_launcher_icon_${System.currentTimeMillis()}.png")
        // 清理旧的自定义图标文件，避免缓存路径相同导致界面不刷新
        context.filesDir.listFiles { f ->
            f.name.startsWith("custom_launcher_icon_") && f.name.endsWith(".png")
        }?.forEach { it.delete() }

        FileOutputStream(iconFile).use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val pinned = if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val shortcut = ShortcutInfoCompat.Builder(
                context,
                "azuki_custom_icon_${System.currentTimeMillis()}",
            )
                .setShortLabel(context.getString(R.string.app_name))
                .setLongLabel(context.getString(R.string.app_name))
                .setIcon(IconCompat.createWithBitmap(scaled))
                .setIntent(launchIntent)
                .build()
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        } else {
            false
        }
        scaled.recycle()
        return iconFile.absolutePath to pinned
    }
}
