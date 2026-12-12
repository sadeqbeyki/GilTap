package ir.gilan.giltap.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickAddParserTest {

    @Test
    fun parsesAllFourFields() {
        val parsed = QuickAddParser.parse("پیجه | علف چریدن | اسم | دام، کشاورزی")
        assertEquals("پیجه", parsed?.headword)
        assertEquals("علف چریدن", parsed?.glossFa)
        assertEquals("اسم", parsed?.pos)
        assertEquals(listOf("دام", "کشاورزی"), parsed?.tags)
    }

    @Test
    fun defaultsPartOfSpeechWhenUnknown() {
        val parsed = QuickAddParser.parse("واش | علف | چیز | ")
        assertEquals("اسم", parsed?.pos)
        assertTrue(parsed?.tags?.isEmpty() == true)
    }

    @Test
    fun rejectsMissingDelimiterOrGloss() {
        assertNull(QuickAddParser.parse("فقط یک واژه"))
        assertNull(QuickAddParser.parse("واش | "))
        assertNull(QuickAddParser.parse(" | علف"))
    }

    @Test
    fun acceptsFullWidthPipeAndKeepsDiacritics() {
        val parsed = QuickAddParser.parse("آتِن｜بافتن｜فعل｜")
        assertEquals("آتِن", parsed?.headword)
        assertEquals("بافتن", parsed?.glossFa)
        assertEquals("فعل", parsed?.pos)
    }

    @Test
    fun collapsesExtraSpacesWithoutStrippingDiacritics() {
        val parsed = QuickAddParser.parse("  گوسِند   |   گوسفند  | اسم")
        assertEquals("گوسِند", parsed?.headword)
        assertEquals("گوسفند", parsed?.glossFa)
    }

    @Test
    fun looksLikeQuickAddRequiresBothDelimiterAndValidBody() {
        assertTrue(QuickAddParser.looksLikeQuickAdd("شاو | بز"))
        assertTrue(!QuickAddParser.looksLikeQuickAdd("شاو بز"))
        assertTrue(!QuickAddParser.looksLikeQuickAdd("شاو | "))
    }
}
