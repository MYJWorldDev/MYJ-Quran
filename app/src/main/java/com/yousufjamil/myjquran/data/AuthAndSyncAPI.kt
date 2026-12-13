package com.yousufjamil.myjquran.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import kotlin.time.Duration.Companion.milliseconds

data class PendingVerification(
    val userId: String,
    val email: String,
    val type: String
)

object AuthAndSyncAPI {
    private const val BASE_URL = "https://myj-world.onrender.com"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Mobile Safari/537.36 MYJ World Android Apps."
    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private class RenderWakeupException(message: String) : Exception(message)

    /**
     * Optional warm-up ping you can fire in LaunchedEffect when AccountsScreen opens
     * so Render starts waking up while the user types their email & password.
     */
    suspend fun pingWarmup() = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(BASE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                setRequestProperty("User-Agent", USER_AGENT)
                connectTimeout = 5_000
                readTimeout = 5_000
            }
            conn.responseCode
            conn.disconnect()
        }
    }

    suspend fun login(
        email: String,
        password: String,
        onStatusUpdate: (String?) -> Unit = {}
    ): Result<PendingVerification> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("email", email.trim())
            put("password", password)
        }

        requestWithWakeupRetry(
            method = "POST",
            endpoint = "$BASE_URL/apis/auth/login",
            payload = payload,
            onStatusUpdate = onStatusUpdate
        ).mapCatching { body ->
            if (!body.trimStart().startsWith("{")) {
                throw Exception(body.trim().removeSurrounding("\""))
            }
            val json = JSONObject(body)
            PendingVerification(
                userId = json.getString("userId"),
                email = json.getString("email"),
                type = json.optString("type", "LOGIN")
            )
        }
    }

    suspend fun verify(
        pending: PendingVerification,
        code: String,
        onStatusUpdate: (String?) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("userId", pending.userId)
            put("email", pending.email)
            put("type", pending.type)
            put("code", code.trim())
        }

        requestWithWakeupRetry(
            method = "POST",
            endpoint = "$BASE_URL/apis/auth/verify",
            payload = payload,
            onStatusUpdate = onStatusUpdate
        ).mapCatching { body ->
            val session = body.trim().removeSurrounding("\"")
            require(session.isNotEmpty()) { "Empty session returned" }
            session
        }
    }

    suspend fun loginWithGoogle(
        idToken: String,
        onStatusUpdate: (String?) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("idToken", idToken)
        }

        requestWithWakeupRetry(
            method = "POST",
            endpoint = "$BASE_URL/apis/auth/login/google",
            payload = payload,
            onStatusUpdate = onStatusUpdate
        ).mapCatching { body ->
            val session = body.trim().removeSurrounding("\"")
            require(session.isNotEmpty()) { "Empty session returned" }
            session
        }.recoverCatching { err ->
            if (err.message?.contains("500") == true) {
                throw Exception("Account already created by email")
            }
            throw err
        }
    }

    suspend fun retrieveUserID(
        sessionUUID: String
    ): Result<String> = withContext(Dispatchers.IO) {
        requestWithWakeupRetry(
            method = "GET",
            endpoint = "$BASE_URL/apis/auth/user-details",
            headers = mapOf("Session-UUID" to sessionUUID)
        ).mapCatching { body ->
            val data = JSONObject(body)
            data.getString("id")
        }.recoverCatching { _ ->
            throw Exception("Invalid Session ID")
        }
    }

    suspend fun updateData(
        sessionUUID: String,
        quranSyncData: QuranSyncData
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val payload = JSONObject(Json.encodeToString(quranSyncData))

        requestWithWakeupRetry(
            method = "POST",
            endpoint = "$BASE_URL/apis/myj-quran/update-data",
            headers = mapOf("Session-ID" to sessionUUID),
            payload = payload
        ).map { body ->
            return@map body != "Invalid Session-ID header"
        }
    }

    suspend fun retrieveData(
        sessionUUID: String
    ): Result<QuranSyncData> = withContext(Dispatchers.IO) {
        requestWithWakeupRetry(
            method = "GET",
            endpoint = "$BASE_URL/apis/myj-quran/get-data",
            headers = mapOf("Session-ID" to sessionUUID)
        ).map { body ->
            when (val cleanBody = body.trim().removeSurrounding("\"")) {
                "Invalid Session-ID header" -> {
                    throw Exception("Invalid Session-ID")
                }
                "No data found for user" -> {
                    throw Exception("No data found")
                }
                else -> {
                    try {
                        jsonConfig.decodeFromString<QuranSyncData>(cleanBody)
                    } catch (_: Exception) {
                        throw Exception("Error retrieving data")
                    }
                }
            }
        }
    }

    suspend fun logout(sessionUUID: String): Result<Unit> = withContext(Dispatchers.IO) {
        singleRequest(
            method = "POST",
            endpoint = "$BASE_URL/apis/auth/logout",
            headers = mapOf("Session-UUID" to sessionUUID),
            connectTimeoutMs = 10_000,
            readTimeoutMs = 10_000
        ).map { }
    }

    /**
     * Retries up to ~105 seconds if Render is cold-starting (timeouts or HTTP 502/503/504),
     * but fails immediately on real 400/401/200 auth errors.
     */
    private suspend fun requestWithWakeupRetry(
        method: String,
        endpoint: String,
        payload: JSONObject? = null,
        headers: Map<String, String> = emptyMap(),
        onStatusUpdate: (String?) -> Unit = {}
    ): Result<String> {
        val maxAttempts = 4
        val startTime = System.currentTimeMillis()

        for (attempt in 1..maxAttempts) {
            if (attempt > 1) {
                val elapsedSec = (System.currentTimeMillis() - startTime) / 1000
                onStatusUpdate("Server is waking up… retrying ($attempt/$maxAttempts,${elapsedSec}s elapsed)")
            }

            val result = singleRequest(
                method = method,
                endpoint = endpoint,
                payload = payload,
                headers = headers,
                connectTimeoutMs = 35_000,
                readTimeoutMs = 35_000
            )

            val error = result.exceptionOrNull()
            if (result.isSuccess || error !is RenderWakeupException || attempt == maxAttempts) {
                onStatusUpdate(null)
                return result
            }

            onStatusUpdate("Server is starting up (usually ~90s)… next retry in 5s")
            delay(5_000.milliseconds)
        }

        onStatusUpdate(null)
        return Result.failure(Exception("Server took too long to wake up. Please try again."))
    }

    private fun singleRequest(
        method: String,
        endpoint: String,
        payload: JSONObject? = null,
        headers: Map<String, String> = emptyMap(),
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): Result<String> {
        return try {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                setRequestProperty("Accept", "application/json, text/plain")
                setRequestProperty("User-Agent", USER_AGENT)
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs

                if (payload != null) {
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    doOutput = true
                }
            }

            if (payload != null) {
                conn.outputStream.use { os ->
                    os.write(payload.toString().toByteArray(Charsets.UTF_8))
                }
            }

            val statusCode = conn.responseCode
            val stream = if (statusCode in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            when {
                statusCode in 200..299 -> Result.success(body)
                statusCode in listOf(502, 503, 504) ->
                    Result.failure(RenderWakeupException("Server waking up (HTTP $statusCode)"))

                else -> {
                    val message = body.trim().removeSurrounding("\"")
                        .ifBlank { "Request failed (HTTP $statusCode)" }
                    Result.failure(Exception(message))
                }
            }
        } catch (_: SocketTimeoutException) {
            Result.failure(RenderWakeupException("Connection timed out while server wakes up"))
        } catch (_: IOException) {
            Result.failure(RenderWakeupException("Server unreachable while starting up"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

@Serializable
data class QuranPreferences(
    @SerialName("last_read_surah") val lastReadSurah: String,
    @SerialName("last_read_verse") val lastReadVerse: String,
    @SerialName("fav_font") val favFont: String,
    @SerialName("preferred_qari") val preferredQari: String
)

@Serializable
data class QuranBookmark(
    val bookmarkName: String,
    val surahNo: Int,
    val verseNo: Int,
    val bookmarkTime: Long
)

@Serializable
data class QuranLanguage(
    val languageName: String,
    val languageCode: String
)

@Serializable
data class QuranBackupData(
    val preferences: QuranPreferences,
    val bookmarks: List<QuranBookmark>,
    val languages: List<QuranLanguage>
) {
    init {
        require(languages.size == 1) {
            "1 language can be there only"
        }
    }
}

@Serializable
data class QuranSyncData(
    @SerialName("user_id") val userId: String,
    @SerialName("backup_data") val backupData: QuranBackupData
)