package io.legado.app.help

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
    private val componentNames = arrayListOf(
        ComponentName(appCtx, LauncherW::class.java.name),
        ComponentName(appCtx, Launcher0::class.java.name),
        ComponentName(appCtx, Launcher1::class.java.name),
        ComponentName(appCtx, Launcher2::class.java.name),
        ComponentName(appCtx, Launcher3::class.java.name),
        ComponentName(appCtx, Launcher4::class.java.name),
        ComponentName(appCtx, Launcher5::class.java.name),
        ComponentName(appCtx, Launcher6::class.java.name)
    )

    fun changeIcon(icon: String?) {
        if (icon.isNullOrEmpty() || icon == CUSTOM_ICON_VALUE) return
        var hasEnabled = false
        componentNames.forEach {
            if (icon.equals(it.className.substringAfterLast("."), true)) {
                hasEnabled = true
                //启用
                packageManager.setComponentEnabledSetting(
                    it,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            } else {
                //禁用
                packageManager.setComponentEnabledSetting(
                    it,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
        if (hasEnabled) {
            packageManager.setComponentEnabledSetting(
                ComponentName(appCtx, MainActivity::class.java.name),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        } else {
            packageManager.setComponentEnabledSetting(
                ComponentName(appCtx, MainActivity::class.java.name),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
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
