package ir.gilan.giltap.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional Gemini structuring. The call only happens when the user explicitly
 * taps «ساختاردهی با Gemini» and has saved their own API key. The result is
 * always shown in the editable review form — nothing is saved automatically.
 */
class GeminiClient {

    @Serializable
    data class AiDraft(
        val headword: String? = null,
        val roman: String? = null,
        val pos: String? = null,
        @SerialName("gloss_fa") val glossFa: String? = null,
        @SerialName("gloss_en") val glossEn: String? = null,
        @SerialName("definition_fa") val definitionFa: String? = null,
        val plural: String? = null,
        val english: List<String>? = null,
        val tags: List<String>? = null,
        val note: String? = null,
        val examples: List<AiExample>? = null,
    )

    @Serializable
    data class AiExample(
        val dialect: String? = null,
        @SerialName("fa") val fa: String? = null,
    )

    suspend fun structure(
        apiKey: String,
        model: String,
        rawText: String,
    ): Result<AiDraft> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "کلید API تنظیم نشده است" }
            require(rawText.isNotBlank()) { "متنی برای ساختاردهی وجود ندارد" }
            val url = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/" +
                    "${model.trim()}:generateContent?key=$apiKey"
            )
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            val body = requestBody(rawText).toString()
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException(httpError(code, response))
            }
            parseResponse(response)
        }
    }

    private fun requestBody(rawText: String): JsonObject {
        val prompt = """
            تو ویراستار یک فرهنگ لغت دوهزاری (گیلکی گیلان) هستی.
            متن خام گویشور را به یک واژهٔ ساختاریافته تبدیل کن و فقط JSON برگردان.
            اگر بخشی در متن نبود، آن را null یا آرایهٔ خالی بگذار و چیزی از خودت نساز.
            مقولهٔ دستوری فقط یکی از این‌ها: اسم، فعل، صفت، قید، ضمیر، حرف، عبارت.
            معنی فارسی کوتاه و روشن باشد. آوانگاری لاتین فقط اگر خودِ متن گفته باشد.

            قالب JSON:
            {
              "headword": "واژهٔ دوهزاری",
              "roman": "آوانگاری یا null",
              "pos": "اسم",
              "gloss_fa": "معنی فارسی",
              "gloss_en": "English gloss or null",
              "definition_fa": "توضیح یک‌جمله‌ای یا null",
              "plural": "جمع یا null",
              "english": ["word"],
              "tags": ["دام", "کشاورزی"],
              "note": "کاربرد/نکته یا null",
              "examples": [{"dialect":"جملهٔ گویشی","fa":"ترجمه"}]
            }

            متن خام:
            «$rawText»
        """.trimIndent()

        return buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", prompt) })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", 0.2)
                put("responseMimeType", "application/json")
            })
        }
    }

    private fun parseResponse(response: String): AiDraft {
        val root = Json.parseToJsonElement(response).jsonObject
        val candidates = root["candidates"]?.jsonArray
            ?: throw IllegalStateException("پاسخ خالی از Gemini")
        val text = candidates.firstOrNull()
            ?.jsonObject?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray
            ?.mapNotNull { part -> part.jsonObject["text"]?.jsonPrimitive?.content }
            ?.joinToString("")
            .orEmpty()
        if (text.isBlank()) throw IllegalStateException("پاسخ Gemini متن قابل‌خواندن نداشت")
        val json = GeminiJson.extract(text) ?: throw IllegalStateException("JSON معتبر برنگشت")
        return JSON.decodeFromString(AiDraft.serializer(), json)
    }

    private fun httpError(code: Int, body: String): String {
        val message = runCatching {
            Json.parseToJsonElement(body)
                .jsonObject["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
        }.getOrNull()
        val hint = when (code) {
            400 -> "درخواست پذیرفته نشد؛ متن یا نام مدل را بررسی کنید"
            401, 403 -> "کلید API معتبر نیست یا دسترسی ندارد"
            404 -> "مدل انتخاب‌شده پیدا نشد"
            429 -> "سهمیهٔ API تمام شده است"
            else -> if (code >= 500) "سرویس Gemini موقتاً پاسخ نمی‌دهد" else "خطای Gemini"
        }
        return if (message.isNullOrBlank()) "$hint (کد $code)" else "$hint (کد $code): $message"
    }

    companion object {
        private val JSON = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
}

/**
 * Pulls the first JSON object out of a model reply. Gemini sometimes wraps the
 * payload in a Markdown fence or adds a sentence before/after it; we keep only
 * the object so parsing never depends on prose.
 */
internal object GeminiJson {

    fun extract(reply: String): String? {
        val cleaned = reply.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return cleaned.substring(start, end + 1)
    }
}
