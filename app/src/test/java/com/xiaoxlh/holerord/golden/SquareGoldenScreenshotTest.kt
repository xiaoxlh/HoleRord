package com.xiaoxlh.holerord.golden

import androidx.compose.ui.test.junit4.createComposeRule
import com.xiaoxlh.holerord.golden.GoldenTestFixtures.RenderByIndex
import com.xiaoxlh.holerord.golden.GoldenTestFixtures.captureScreen
import com.xiaoxlh.holerord.golden.GoldenTestFixtures.openFolderDropdown
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "zh-rCN-w240dp-h240dp-notround-xhdpi")
class SquareGoldenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val prefix = "square"

    @Test fun s01_starter_brand() = captureScreen(composeRule, prefix, "01_starter_brand") { RenderByIndex(1, it) }
    @Test fun s02_starter_guide() = captureScreen(composeRule, prefix, "02_starter_guide") { RenderByIndex(2, it) }
    @Test fun s03_starter_terms() = captureScreen(composeRule, prefix, "03_starter_terms") { RenderByIndex(3, it) }
    @Test fun s04_starter_ready() = captureScreen(composeRule, prefix, "04_starter_ready") { RenderByIndex(4, it) }
    @Test fun s05_inbox() = captureScreen(composeRule, prefix, "05_inbox") { RenderByIndex(5, it) }
    @Test fun s06_inbox_folder_dropdown() = captureScreen(composeRule, prefix, "06_inbox_folder_dropdown", afterSetContent = ::openFolderDropdown) { RenderByIndex(6, it) }
    @Test fun s07_inbox_spam() = captureScreen(composeRule, prefix, "07_inbox_spam") { RenderByIndex(7, it) }
    @Test fun s08_reader() = captureScreen(composeRule, prefix, "08_reader") { RenderByIndex(8, it) }
    @Test fun s09_compose() = captureScreen(composeRule, prefix, "09_compose") { RenderByIndex(9, it) }
    @Test fun s10_compose_rich_editor() = captureScreen(composeRule, prefix, "10_compose_rich_editor") { RenderByIndex(10, it) }
    @Test fun s11_media_picker() = captureScreen(composeRule, prefix, "11_media_picker") { RenderByIndex(11, it) }
    @Test fun s12_file_picker() = captureScreen(composeRule, prefix, "12_file_picker") { RenderByIndex(12, it) }
    @Test fun s13_more_accounts() = captureScreen(composeRule, prefix, "13_more_accounts") { RenderByIndex(13, it) }
    @Test fun s14_search() = captureScreen(composeRule, prefix, "14_search") { RenderByIndex(14, it) }
    @Test fun s15_add_account_providers() = captureScreen(composeRule, prefix, "15_add_account_providers") { RenderByIndex(15, it) }
    @Test fun s16_oauth_qr() = captureScreen(composeRule, prefix, "16_oauth_qr", pauseClock = true) { RenderByIndex(16, it) }
    @Test fun s17_settings() = captureScreen(composeRule, prefix, "17_settings") { RenderByIndex(17, it) }
    @Test fun s18_accent_color() = captureScreen(composeRule, prefix, "18_accent_color") { RenderByIndex(18, it) }
    @Test fun s19_storage() = captureScreen(composeRule, prefix, "19_storage") { RenderByIndex(19, it) }
    @Test fun s20_about() = captureScreen(composeRule, prefix, "20_about") { RenderByIndex(20, it) }
    @Test fun s21_licenses() = captureScreen(composeRule, prefix, "21_licenses") { RenderByIndex(21, it) }
}
