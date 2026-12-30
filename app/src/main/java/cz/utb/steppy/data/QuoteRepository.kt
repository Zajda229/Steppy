package cz.utb.steppy.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

data class Quote(val text: String, val author: String)

private val Context.quoteDataStore by preferencesDataStore(name = "quote")

/** Quote of the day from ZenQuotes. It is downloaded once a day and cached for offline use. */
class QuoteRepository(private val context: Context) {

    /** Returns null when the download fails and nothing is cached yet. */
    suspend fun getQuote(): Quote? {
        val today = LocalDate.now().toString()
        val cache = context.quoteDataStore.data.first()
        val text = cache[TEXT]
        val author = cache[AUTHOR]
        val cached = if (text != null && author != null) Quote(text, author) else null
        if (cached != null && cache[DATE] == today) return cached

        val downloaded = try {
            download()
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            null
        }
        if (downloaded == null) return cached

        context.quoteDataStore.edit {
            it[TEXT] = downloaded.text
            it[AUTHOR] = downloaded.author
            it[DATE] = today
        }
        return downloaded
    }

    private suspend fun download(): Quote = withContext(Dispatchers.IO) {
        val connection = URL(QUOTE_URL).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Unexpected response ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            // The response is an array with one item: q = quote, a = author
            val item = JSONArray(body).getJSONObject(0)
            Quote(text = item.getString("q").trim(), author = item.getString("a").trim())
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val QUOTE_URL = "https://zenquotes.io/api/today"
        const val TIMEOUT_MS = 10_000
        val TEXT = stringPreferencesKey("text")
        val AUTHOR = stringPreferencesKey("author")
        val DATE = stringPreferencesKey("date")
    }
}
