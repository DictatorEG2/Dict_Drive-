package com.drdisagree.teledrive.presentation.files

import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.json.putJsonArray

private const val DICT_DRIVE_FIREBASE_API_KEY = "AIzaSyCtLLZX0jJDsWKLyl7weHasMimo1drly54"
private const val DICT_DRIVE_FIREBASE_PROJECT_ID = "dictdrive"
private const val DICT_DRIVE_SHARE_BASE_URL = "https://dictdrive-cfa73.web.app/s/"

actual suspend fun createPermanentShareLink(
    name: String,
    mimeType: String,
    sizeBytes: Long,
    telegramUsername: String,
    messageId: String
): String = withContext(Dispatchers.IO) {
    require(name.isNotBlank() && name.length <= 240) { "اسم الملف غير صالح" }
    val username = telegramUsername.trim().removePrefix("@")
    require(Regex("^[A-Za-z][A-Za-z0-9_]{4,31}$").matches(username)) { "اسم قناة التخزين العامة غير صالح" }
    val message = messageId.toLongOrNull()?.takeIf { it > 0 }
        ?: throw IllegalArgumentException("رقم رسالة Telegram غير صالح")

    val random = ByteArray(24).also(SecureRandom()::nextBytes)
    val token = Base64.getUrlEncoder().withoutPadding().encodeToString(random)

    fun request(url: String, method: String, body: String, bearer: String? = null): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15000
            connection.readTimeout = 20000
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            if (bearer != null) connection.setRequestProperty("Authorization", "Bearer $bearer")
            connection.doOutput = true
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("Firebase request failed ($code): $response")
            return response
        } finally {
            connection.disconnect()
        }
    }

    val authResponse = request(
        "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$DICT_DRIVE_FIREBASE_API_KEY",
        "POST",
        """{"returnSecureToken":true}"""
    )
    val idToken = kotlinx.serialization.json.Json.parseToJsonElement(authResponse)
        .jsonObject["idToken"]?.jsonPrimitive?.content
        ?: error("Firebase anonymous sign-in did not return an ID token")

    val body = buildJsonObject {
        putJsonArray("writes") {
            add(buildJsonObject {
                putJsonObject("update") {
                    put("name", "projects/$DICT_DRIVE_FIREBASE_PROJECT_ID/databases/(default)/documents/shares/$token")
                    putJsonObject("fields") {
                        putJsonObject("name") { put("stringValue", name) }
                        putJsonObject("mimeType") { put("stringValue", mimeType) }
                        putJsonObject("sizeBytes") { put("integerValue", sizeBytes.toString()) }
                        putJsonObject("telegramUsername") { put("stringValue", username) }
                        putJsonObject("messageId") { put("integerValue", message.toString()) }
                    }
                }
                putJsonArray("updateTransforms") {
                    add(buildJsonObject {
                        put("fieldPath", "createdAt")
                        putJsonObject("setToServerValue") { put("value", "REQUEST_TIME") }
                    })
                }
            })
        }
    }

    request(
        "https://firestore.googleapis.com/v1/projects/$DICT_DRIVE_FIREBASE_PROJECT_ID/databases/(default)/documents:commit",
        "POST",
        body.toString(),
        idToken
    )
    DICT_DRIVE_SHARE_BASE_URL + token
}
