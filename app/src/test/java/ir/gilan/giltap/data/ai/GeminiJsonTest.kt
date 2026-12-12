package ir.gilan.giltap.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GeminiJsonTest {

    @Test
    fun extractsPlainObject() {
        assertEquals("""{"headword":"شاو"}""", GeminiJson.extract("""{"headword":"شاو"}"""))
    }

    @Test
    fun stripsMarkdownFence() {
        val reply = "```json\n{\"headword\":\"پیجه\",\"gloss_fa\":\"علف\"}\n```"
        assertEquals(
            "{\"headword\":\"پیجه\",\"gloss_fa\":\"علف\"}",
            GeminiJson.extract(reply),
        )
    }

    @Test
    fun ignoresProseAroundObject() {
        val reply = "حتماً. خروجی:\n{\"headword\":\"واش\"}\nامیدوارم مفید باشد."
        assertEquals("""{"headword":"واش"}""", GeminiJson.extract(reply))
    }

    @Test
    fun rejectsReplyWithoutObject() {
        assertNull(GeminiJson.extract("متأسفم، نمی‌توانم."))
        assertNull(GeminiJson.extract("}"))
        assertNull(GeminiJson.extract("{"))
    }
}
