package com.example.baism_cw_5_51779_hubert_banach.model

import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import java.security.PublicKey

object Api {
    private val BASE_URL = "http://10.0.2.2:8000"

    fun registerKey(publicKey: String): String =
        request("/register-key", JSONObject().put("public_key", publicKey)).getString("status")

    fun getSecret(): String = request("/get-secret").getString("encrypted_secret")

    fun getMessage(): String = request("/get-message").getString("ciphertext")

    fun postMessage(cipherText: String): String = request("/send-message", JSONObject().put("ciphertext", cipherText)).getString("received")

    private fun request(path: String, body: JSONObject? = null): JSONObject {
        val connection = URL(BASE_URL + path).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            check(code in 200..299) { "HTTP $code: $text" }
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }
}