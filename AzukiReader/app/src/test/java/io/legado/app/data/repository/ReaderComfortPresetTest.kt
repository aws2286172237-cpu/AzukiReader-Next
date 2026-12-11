package io.legado.app.data.repository

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class ReaderComfortPresetTest {
    @Test fun `shipped presets contain exactly default tomato weread qidian and match protected count`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val configs = context.assets.open("defaultData/readConfig.json").bufferedReader().use {
            GSON.fromJsonArray<ReadBookConfig.Config>(it.readText()).getOrThrow()
        }
        assertEquals(listOf("默认", "番茄", "微信读书", "起点"), configs.map { it.name })
        assertEquals("#E0EDDC", configs[0].bgStr)
        assertEquals("#E8E3CF", configs[1].bgStr)
        assertEquals("#F8F8FA", configs[2].bgStr)
        assertEquals(18, configs[2].textSize)
        assertEquals(15, configs[2].lineSpacingExtra)
        assertEquals(11, configs[2].paragraphSpacing)
        assertEquals("", configs[2].paragraphIndent)
        assertEquals(500, configs[2].titleBold)
        assertEquals(40, configs[2].titleTopSpacing)
        assertEquals(56, configs[2].titleBottomSpacing)
        assertEquals(2, configs[2].titleSegType)
        assertEquals(io.legado.app.constant.ReadTipType.tipPage, configs[2].tipFooterRight)
        assertEquals(-7434605, configs[2].tipFooterColor)
        assertEquals(1, configs[3].bgType)
        assertEquals("qidian_paper.jpg", configs[3].bgStr)
        assertEquals(0, io.legado.app.domain.model.settings.ReadSettings().readStyleSelect)
        assertEquals(io.legado.app.domain.model.settings.READ_STYLE_PRESET_COUNT, configs.size)
        context.assets.open("bg/qidian_paper.jpg").use { stream ->
            assertTrue(stream.readBytes().isNotEmpty())
        }
    }

    @Test fun `shipped preset and fallback use requested typography and margins`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val shipped = context.assets.open("defaultData/readConfig.json").bufferedReader().use {
            GSON.fromJsonArray<ReadBookConfig.Config>(it.readText()).getOrThrow().first()
        }
        for (config in listOf(shipped, ReadBookConfig.Config())) {
            assertEquals("#354231", config.getTextColor())
            assertEquals(22, config.textSize)
            assertEquals(.1f, config.letterSpacing, .0001f)
            assertEquals(.2f, (config.lineSpacingExtra - 10) / 10f, .0001f)
            assertEquals(.3f, config.paragraphSpacing / 10f, .0001f)
            assertEquals(io.legado.app.help.BUNDLED_READING_FONT, config.textFont)
            assertEquals(900, config.titleBold)
            assertTrue(config.isTitleSizeRelative())
            assertEquals(0, config.titleSize)
            assertEquals(22, config.resolvedTitleSizeSp())
            assertEquals(io.legado.app.constant.ReadTipType.tipChapterTitle, config.tipFooterLeft)
            assertEquals(listOf(6,6,16,16), listOf(config.paddingTop,config.paddingBottom,config.paddingLeft,config.paddingRight))
            assertEquals(listOf(6,6,16,16), listOf(config.headerPaddingTop,config.headerPaddingBottom,config.headerPaddingLeft,config.headerPaddingRight))
            assertEquals(listOf(6,6,16,16), listOf(config.footerPaddingTop,config.footerPaddingBottom,config.footerPaddingLeft,config.footerPaddingRight))
        }
        // Old imported absolute sizes must retain the legacy auto-detection rule.
        assertFalse(ReadBookConfig.Config(titleSize = 30).isTitleSizeRelative())
    }

    @Test fun `upgrade preserves layout custom backgrounds and all indices`() {
        val old = ReadBookConfig.Config(name = "微信读书", bgStr = "#ffc0edc6", bgType = 0, textSize = 31)
        val custom = old.copy(name = "我的排版", bgStr = "#123456")
        val upgraded = upgradeDefaultReadingBackground(listOf(old, custom))
        assertEquals(old.copy(name = "浅绿护眼", bgStr = "#E0EDDC"), upgraded.first())
        assertEquals(custom, upgraded[1])
        assertEquals(listOf(custom, old), upgradeDefaultReadingBackground(listOf(custom, old)))
        assertEquals(upgraded, upgradeDefaultReadingBackground(upgraded))
        assertEquals(listOf(old.copy(bgStr = "#ffffff")), upgradeDefaultReadingBackground(listOf(old.copy(bgStr = "#ffffff"))))
    }

    @Test fun `preset migration refreshes legacy slots and keeps user custom styles`() {
        val legacy = listOf(
            ReadBookConfig.Config(name = "浅绿护眼"),
            ReadBookConfig.Config(name = "预设1"),
            ReadBookConfig.Config(name = "预设2"),
            ReadBookConfig.Config(name = "预设3"),
            ReadBookConfig.Config(name = "预设4"),
            ReadBookConfig.Config(name = "预设5"),
            ReadBookConfig.Config(name = "我的自定义", bgStr = "#123456"),
        )
        val bundled = listOf(
            ReadBookConfig.Config(name = "默认"),
            ReadBookConfig.Config(name = "番茄"),
            ReadBookConfig.Config(name = "微信读书"),
            ReadBookConfig.Config(name = "起点"),
        )
        val migrated = migrateBundledReadConfigs(legacy, bundled)
        assertEquals(listOf("默认", "番茄", "微信读书", "起点", "我的自定义"), migrated.map { it.name })
    }
}
