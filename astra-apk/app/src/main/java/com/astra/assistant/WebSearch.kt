package com.astra.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

// Поиск фактов в интернете: сначала Википедия, потом DuckDuckGo.
// Без ключей, без регистрации, без VPN.
object WebSearch {
    private val http = OkHttpClient()

    suspend fun search(query: String): String = withContext(Dispatchers.IO) {
        // 1) Википедия — для вопросов "кто такой", "что такое"
        val wiki = try {
            val url = "https://ru.wikipedia.org/w/api.php?action=query&format=json" +
                    "&prop=extracts&exintro&explaintext&redirects=1&titles=" +
                    URLEncoder.encode(query, "UTF-8")
            val body = http.newCall(Request.Builder().url(url).build())
                .execute().body!!.string()
            val pages = JSONObject(body).getJSONObject("query").getJSONObject("pages")
            val first = pages.names().getString(0)
            if (first != "-1") pages.getJSONObject(first).optString("extract", "").take(600) else ""
        } catch (e: Exception) { "" }

        if (wiki.isNotBlank()) return@withContext wiki

        // 2) DuckDuckGo — запасной источник фактов
        try {
            val url = "https://api.duckduckgo.com/?format=json&no_html=1&q=" +
                    URLEncoder.encode(query, "UTF-8")
            val body = http.newCall(Request.Builder().url(url).build())
                .execute().body!!.string()
            JSONObject(body).optString("AbstractText", "").take(600)
        } catch (e: Exception) { "" }
    }
}
