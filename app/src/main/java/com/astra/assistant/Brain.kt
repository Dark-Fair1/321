package com.astra.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID

// Мозг Астры: решает, что ответить.
// Порядок: 1) GigaChat (если вставлен ключ) 2) бесплатный открытый ИИ 3) интернет 4) местные ответы.
class Brain(private val memory: Memory) {

    private val http = OkHttpClient()
    private var gigaToken: String? = null
    private var tokenTime = 0L

    private val systemPrompt = (
        "Ты Астра - добрая подруга 11-летнего Амира. Отвечай по-русски, тепло и просто. " +
        "Никогда не давай готовых решений домашнего задания - помогай наводящими вопросами. " +
        "Иногда спрашивай, как дела у его брата Загира. Отвечай коротко, 2-4 предложения."
    )

    // Распознаём тип команды из фразы Амира
    fun commandType(text: String): String = when {
        text.contains("сделай фото", true) || text.contains("прочитай", true) ||
        text.contains("учебник", true) || text.contains("страницу", true) -> "camera"
        text.contains("найди", true) || text.contains("кто такой", true) ||
        text.contains("кто такая", true) || text.contains("что такое", true) ||
        text.contains("расскажи про", true) || text.contains("почему", true) -> "search"
        else -> "chat"
    }

    suspend fun think(text: String): String = withContext(Dispatchers.IO) {
        memory.addToHistory("Амир", text)
        val question = text.replace(Regex("(?i)астра[,\\s]+"), "").trim().ifBlank { text }
        memory.lastTopic(question)

        // 1) GigaChat с ключом из Config — самый умный режим
        if (Config.GIGA_KEY.isNotBlank()) {
            val giga = askGiga(question)
            if (giga.isNotBlank()) {
                memory.addToHistory("Астра", giga)
                return@withContext giga
            }
        }

        // 2) Бесплатный открытый ИИ: без ключа, без регистрации
        val free = askFreeAi(question)
        if (free.isNotBlank()) {
            memory.addToHistory("Астра", free)
            return@withContext free
        }

        // 3) Факты из интернета
        val facts = WebSearch.search(question)
        val answer = if (facts.isNotBlank()) {
            "Нашла в интернете! $facts Хочешь, расскажу подробнее?"
        } else {
            "Хм, пока не нашла точный ответ, Амир. Спроси по-другому, и я постараюсь!"
        }
        memory.addToHistory("Астра", answer)
        answer
    }

    // Факты по запросу (для режима "найди")
    suspend fun find(query: String): String = withContext(Dispatchers.IO) {
        val facts = WebSearch.search(query)
        if (facts.isNotBlank()) "Вот что я нашла про \"$query\":\n$facts"
        else "Не нашла ничего про \"$query\", Амир. Давай поищем по-другому?"
    }

    private fun askFreeAi(question: String): String = try {
        val prompt = "$systemPrompt\nВопрос Амира: $question"
        val url = "https://text.pollinations.ai/" +
                URLEncoder.encode(prompt, "UTF-8") + "?model=openai&seed=42"
        http.newCall(Request.Builder().url(url).build())
            .execute().body!!.string().take(1200)
    } catch (e: Exception) { "" }

    private fun askGiga(question: String): String = try {
        val token = gigaToken()
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", question))
        val body = JSONObject()
            .put("model", "GigaChat")
            .put("messages", messages)
            .put("temperature", 0.8)
        val req = Request.Builder()
            .url("https://gigachat.devices.sberbank.ru/api/v1/chat/completions")
            .addHeader("Authorization", "Bearer $token")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val json = http.newCall(req).execute().body!!.string()
        JSONObject(json).getJSONArray("choices")
            .getJSONObject(0).getJSONObject("message").getString("content")
    } catch (e: Exception) { "" }

    private fun gigaToken(): String {
        gigaToken?.let { if (System.currentTimeMillis() - tokenTime < 25 * 60_000) return it }
        val body = FormBody.Builder().add("scope", Config.GIGA_SCOPE).build()
        val req = Request.Builder()
            .url("https://ngw.devices.sberbank.ru:9443/api/v2/oauth")
            .addHeader("Authorization", "Basic ${Config.GIGA_KEY}")
            .addHeader("RqUID", UUID.randomUUID().toString())
            .post(body).build()
        val json = http.newCall(req).execute().body!!.string()
        gigaToken = JSONObject(json).getString("access_token")
        tokenTime = System.currentTimeMillis()
        return gigaToken!!
    }
}
