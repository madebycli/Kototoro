package org.skepsun.kototoro.core.github

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.network.BaseHttpClient
import org.skepsun.kototoro.parsers.exception.TooManyRequestExceptions
import org.skepsun.kototoro.parsers.util.await
import org.skepsun.kototoro.parsers.util.json.mapJSONNotNull
import org.skepsun.kototoro.parsers.util.parseJsonArray
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val REQUEST_TIMEOUT_SECONDS = 12L

/** One published release: its name and its notes as Markdown. */
data class ReleaseNotes(
    val name: String,
    val notes: String,
)

/**
 * Reads the release notes for the changelog page. The fork has no in-app updater: this only lists what
 * was released, it never compares versions, downloads or installs anything.
 */
@Singleton
class ReleaseNotesRepository @Inject constructor(
    @BaseHttpClient okHttp: OkHttpClient,
    @ApplicationContext context: Context,
) {

    private val repository = context.getString(R.string.github_updates_repo)
    private val http = okHttp.newBuilder()
        .connectTimeout(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    suspend fun getReleaseNotes(): List<ReleaseNotes> {
        val url = "https://api.github.com/repos/$repository/releases?page=1&per_page=10"
        val releases = http.newCall(Request.Builder().get().url(url).build()).await().use { response ->
            if (response.code == 403 && response.body.string().contains("API rate limit exceeded", ignoreCase = true)) {
                throw TooManyRequestExceptions(url, 0L)
            }
            check(response.isSuccessful) { "HTTP error ${response.code}" }
            response.parseJsonArray()
        }
        return parseReleaseNotes(releases)
    }
}

internal fun parseReleaseNotes(releases: JSONArray): List<ReleaseNotes> = releases.mapJSONNotNull { json ->
    val name = json.optString("name").ifBlank { json.optString("tag_name") }.removePrefix("v")
    if (name.isBlank()) null else ReleaseNotes(name = name, notes = json.optString("body"))
}
