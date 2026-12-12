package ir.gilan.giltap.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersianTextTest {

    @Test
    fun `arabic letters map to persian ones`() {
        assertEquals("کتاب", PersianText.normalize("كتاب"))
        assertEquals("می", PersianText.normalize("مى"))
        assertEquals("می\u200Cروم", PersianText.normalize("مي\u200Cروم").replace(' ', '\u200C'))
    }

    @Test
    fun `alef madda and hamza collapse to plain alef`() {
        assertEquals("اب", PersianText.normalize("آب"))
        assertEquals("امدن", PersianText.normalize("أمدن"))
        assertEquals("ایمان", PersianText.normalize("إيمان"))
    }

    @Test
    fun `diacritics and tatweel are removed`() {
        assertEquals("گوسند", PersianText.normalize("گوسِند"))
        assertEquals("شاو", PersianText.normalize("شاوْ"))
        assertEquals("باتم", PersianText.normalize("باتـِم"))
    }

    @Test
    fun `zero width non joiner becomes a space`() {
        assertEquals("ویل هکردن", PersianText.normalize("ویل\u200Cهکردن"))
    }

    @Test
    fun `digits are unified to ascii`() {
        assertEquals("123", PersianText.normalize("۱۲۳"))
        assertEquals("123", PersianText.normalize("١٢٣"))
        assertEquals("۱۲۳", PersianText.toPersianDigits("123"))
    }

    @Test
    fun `whitespace is collapsed and trimmed`() {
        assertEquals("واژه تازه", PersianText.normalize("  واژه   تازه  "))
    }

    @Test
    fun `search matches ignoring diacritics and letter variants`() {
        assertTrue(PersianText.matches("گوسِند", "گوسند"))
        assertTrue(PersianText.matches("كتاب", "کتاب"))
        assertTrue(PersianText.matches("آب", "اب"))
        assertTrue(PersianText.matches("ویل هَکِردَن", "ویل هکردن"))
    }

    @Test
    fun `search requires every token`() {
        assertTrue(PersianText.matches("نوعی پُتک چکش چوبی", "پتک چوبی"))
        assertFalse(PersianText.matches("نوعی پُتک", "پتک فلزی"))
    }

    @Test
    fun `empty query matches everything`() {
        assertTrue(PersianText.matches("هرچیز", ""))
        assertTrue(PersianText.matches("هرچیز", "   "))
    }
}
