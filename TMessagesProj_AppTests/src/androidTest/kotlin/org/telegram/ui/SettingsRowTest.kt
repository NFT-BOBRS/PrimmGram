package org.telegram.ui

import android.view.View.MeasureSpec
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.telegram.messenger.AndroidUtilities.dp
import org.telegram.messenger.R

class SettingsRowTest {
    @Test
    fun recycledRowsFillTheSectionRegardlessOfTitleAndValue() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val row = SettingsActivity.SettingCell(instrumentation.targetContext, null)
            val height = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            for (width in listOf(dp(296f), dp(388f), dp(600f))) {
                val spec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST)
                fun checkRow(title: String, subtitle: String? = null, value: String? = null) {
                    row.set(0xff8855cc.toInt(), 0xff663399.toInt(), R.drawable.msg_palette, title, subtitle, value)
                    row.measure(spec, height)
                    row.layout(0, 0, row.measuredWidth, row.measuredHeight)
                    assertEquals(title, width, row.width)
                }
                checkRow("Язык", "Русский")
                checkRow("Telegram Premium")
                checkRow("Звёзды Telegram", value = "1")
                checkRow("Отправить подарок")
            }
        }
    }
}
