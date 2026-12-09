package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import com.example.model.WebSearchSnippet
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class WebSearchClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String): List<WebSearchSnippet> = withContext(Dispatchers.IO) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return@withContext emptyList()

        val results = mutableListOf<WebSearchSnippet>()
        val encoded = URLEncoder.encode(cleaned, "UTF-8")

        // 1. DuckDuckGo Instant Answer API
        runCatching {
            val ddgUrl = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val req = Request.Builder()
                .url(ddgUrl)
                .header("User-Agent", "SuperJarvisAndroid/1.0")
                .build()
            client.newCall(req).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        val abstractText = json.optString("AbstractText")
                        val heading = json.optString("Heading").ifBlank { cleaned }
                        val abstractUrl = json.optString("AbstractURL")
                        if (abstractText.isNotBlank()) {
                            results += WebSearchSnippet(
                                title = heading,
                                summary = abstractText,
                                url = abstractUrl.ifBlank { "https://duckduckgo.com/?q=$encoded" }
                            )
                        }
                        val related = json.optJSONArray("RelatedTopics")
                        if (related != null) {
                            for (i in 0 until minOf(related.length(), 4)) {
                                val item = related.optJSONObject(i) ?: continue
                                val text = item.optString("Text")
                                val url = item.optString("FirstURL")
                                if (text.isNotBlank()) {
                                    results += WebSearchSnippet(
                                        title = text.substringBefore(" - ").take(64),
                                        summary = text,
                                        url = url.ifBlank { "https://duckduckgo.com/?q=$encoded" }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Wikipedia OpenSearch fallback for rich factual grounding
        if (results.size < 3) {
            runCatching {
                val wikiUrl = "https://en.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=4&namespace=0&format=json"
                val req = Request.Builder()
                    .url(wikiUrl)
                    .header("User-Agent", "SuperJarvisAndroid/1.0")
                    .build()
                client.newCall(req).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        if (body.startsWith("[")) {
                            val root = JSONArray(body)
                            val titles = root.optJSONArray(1)
                            val descriptions = root.optJSONArray(2)
                            val urls = root.optJSONArray(3)
                            if (titles != null && descriptions != null && urls != null) {
                                for (i in 0 until titles.length()) {
                                    val title = titles.optString(i)
                                    val desc = descriptions.optString(i)
                                    val url = urls.optString(i)
                                    if (title.isNotBlank()) {
                                        results += WebSearchSnippet(
                                            title = title,
                                            summary = desc.ifBlank { "Wikipedia reference entry for $title" },
                                            url = url
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        results.distinctBy { it.title }.take(5)
    }
}
