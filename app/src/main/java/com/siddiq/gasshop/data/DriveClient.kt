package com.siddiq.gasshop.data

import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Minimal Google Drive client. The backup lives in this app's private Drive "appDataFolder". */
object DriveClient {
    const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val FILE_NAME = "siddiq-gas-backup.json"
    private const val API = "https://www.googleapis.com"

    fun authRequest(): AuthorizationRequest =
        AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE))).build()

    /** Access token if the user already allowed Drive; null when the user still has to approve. Blocking. */
    fun token(ctx: Context): String? {
        val res = Tasks.await(Identity.getAuthorizationClient(ctx).authorize(authRequest()))
        return if (res.hasResolution()) null else res.accessToken
    }

    private fun request(
        method: String, url: String, token: String,
        body: ByteArray? = null, contentType: String? = null, override: String? = null
    ): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 20000
        conn.readTimeout = 40000
        conn.setRequestProperty("Authorization", "Bearer $token")
        if (override != null) conn.setRequestProperty("X-HTTP-Method-Override", override)
        if (body != null) {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", contentType ?: "application/json")
            conn.outputStream.use { it.write(body) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        if (code !in 200..299) throw IOException("Drive error $code: $text")
        return text
    }

    fun findFileId(token: String): String? {
        val q = URLEncoder.encode("name='$FILE_NAME'", "UTF-8")
        val text = request("GET", "$API/drive/v3/files?spaces=appDataFolder&fields=files(id)&q=$q", token)
        val files = JSONObject(text).optJSONArray("files") ?: return null
        return if (files.length() > 0) files.getJSONObject(0).getString("id") else null
    }

    fun upload(token: String, json: String) {
        val id = findFileId(token)
        val data = json.toByteArray(Charsets.UTF_8)
        if (id != null) {
            request(
                "POST", "$API/upload/drive/v3/files/$id?uploadType=media", token,
                data, "application/json", override = "PATCH"
            )
        } else {
            val boundary = "siddiqboundary7391"
            val meta = JSONObject().put("name", FILE_NAME).put("parents", org.json.JSONArray().put("appDataFolder")).toString()
            val head = ("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n" +
                "--$boundary\r\nContent-Type: application/json\r\n\r\n").toByteArray(Charsets.UTF_8)
            val tail = "\r\n--$boundary--".toByteArray(Charsets.UTF_8)
            val full = head + data + tail
            request(
                "POST", "$API/upload/drive/v3/files?uploadType=multipart", token,
                full, "multipart/related; boundary=$boundary"
            )
        }
    }

    /** The backup JSON stored in Drive, or null if none exists. */
    fun download(token: String): String? {
        val id = findFileId(token) ?: return null
        return request("GET", "$API/drive/v3/files/$id?alt=media", token)
    }
}
