package app.swipegallery.domain

import app.swipegallery.domain.format.Formatters
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    private val ru = Locale.forLanguageTag("ru-RU")
    private val en = Locale.US

    @Test
    fun sizes() {
        assertEquals("0 МБ", Formatters.size(0, "МБ", "ГБ", ru))
        assertEquals("3,2 МБ", Formatters.size(3_200_000, "МБ", "ГБ", ru))
        assertEquals("186 МБ", Formatters.size(186_000_000, "МБ", "ГБ", ru))
        assertEquals("2,4 ГБ", Formatters.size(2_400_000_000, "МБ", "ГБ", ru))
        assertEquals("2.4 GB", Formatters.size(2_400_000_000, "MB", "GB", en))
    }

    @Test
    fun countUsesGrouping() {
        assertEquals("2,652", Formatters.count(2652, en))
        assertEquals("2652", Formatters.count(2652, ru).filter(Char::isDigit))
    }

    @Test
    fun duration() {
        assertEquals("0:24", Formatters.duration(24_000))
        assertEquals("1:12", Formatters.duration(72_400))
    }
}
