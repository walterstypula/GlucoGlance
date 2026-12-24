package dev.personal.glucoseglance

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Sign-in was refused. Retrying with the same details could lock the account. */
class SignInException(message: String) : Exception(message)

/** The session expired and a new one is needed. */
class SessionException : Exception()

/** Minimal client for Dexcom Share, the service behind the Dexcom Follow app. Unofficial. */
class ShareClient(private val baseUrl: String = US_URL) {

    fun accountId(username: String, password: String): String =
        id(
            post(
                "General/AuthenticatePublisherAccount",
                JSONObject()
                    .put("accountName", username)
                    .put("password", password)
                    .put("applicationId", APP_ID),
            ),
        )

    fun sessionId(accountId: String, password: String): String =
        id(
            post(
                "General/LoginPublisherAccountById",
                JSONObject()
                    .put("accountId", accountId)
                    .put("password", password)
                    .put("applicationId", APP_ID),
            ),
        )

    /** Readings from the last 3 hours, oldest first. Empty if there aren't any. */
    fun recent(sessionId: String): List<Reading> {
        val minutes = Reading.HISTORY_MS / 60_000
        // One spare, because readings aren't exactly 5 minutes apart.
        val count = Reading.HISTORY_MS / Reading.INTERVAL_MS + 1
        val path = "Publisher/ReadPublisherLatestGlucoseValues" +
            "?sessionId=$sessionId&minutes=$minutes&maxCount=$count"
        return parseReadings(post(path, JSONObject()))
    }

    private fun post(path: String, body: JSONObject): String {
        val connection = URL(baseUrl + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }

            val status = connection.responseCode
            if (status in 200..299) {
                return connection.inputStream.bufferedReader().use { it.readText() }
            }
            val error = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            throw toException(status, error)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val US_URL = "https://share2.dexcom.com/ShareWebServices/Services/"
        private const val APP_ID = "d89443d2-327c-4a6f-89e5-496bbb0317db"
        private const val EMPTY_ID = "00000000-0000-0000-0000-000000000000"
        private const val TIMEOUT_MS = 6_000
        private val UUID = Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")
        private val EPOCH_MS = Regex("""Date\((\d+)""")

        private fun id(response: String): String {
            val value = response.trim().trim('"')
            if (value == EMPTY_ID) throw SignInException("Dexcom didn't accept that sign-in.")
            if (!UUID.matches(value)) throw IOException("Unexpected reply from Dexcom")
            return value
        }

        fun parseReadings(response: String): List<Reading> {
            try {
                val list = JSONArray(response)
                return List(list.length()) { index ->
                    val item = list.getJSONObject(index)
                    val time = EPOCH_MS.find(item.getString("WT"))?.groupValues?.get(1)?.toLong()
                        ?: throw IOException("Unexpected time from Dexcom")
                    Reading.create(item.getInt("Value"), item.get("Trend").toString(), time)
                }.sortedBy { it.timeMs }
            } catch (e: JSONException) {
                throw IOException("Unexpected reply from Dexcom", e)
            }
        }

        private fun toException(status: Int, body: String): Exception {
            val json = try {
                JSONObject(body)
            } catch (e: JSONException) {
                JSONObject()
            }
            val code = json.optString("Code")
            val message = json.optString("Message")
            return when {
                code == "SessionIdNotFound" || code == "SessionNotValid" -> SessionException()
                code == "AccountPasswordInvalid" ||
                    (code == "SSO_InternalError" && "Cannot Authenticate" in message) ||
                    (code == "InvalidArgument" &&
                        ("accountName" in message || "password" in message)) ->
                    SignInException("Wrong username or password.")
                code == "SSO_AuthenticateMaxAttemptsExceeded" ->
                    SignInException("Too many sign-in attempts. Wait a while, then try again.")
                else -> IOException("Dexcom error $status $code".trim())
            }
        }
    }
}
