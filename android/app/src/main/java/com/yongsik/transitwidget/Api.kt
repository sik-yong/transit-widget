package com.yongsik.transitwidget

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** 베타 서버(Cloudflare Workers) 호출. 공공 API 키는 서버에만 있다. 네트워크 스레드에서 호출할 것. */
object Api {
    const val SERVER = "https://transit-widget-keytest.transit-widget-server.workers.dev"

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    fun get(path: String): JSONObject = request("GET", path, null)

    fun post(path: String, body: String): JSONObject = request("POST", path, body)

    private fun request(method: String, path: String, body: String?): JSONObject {
        val c = URL(SERVER + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 5000
            c.readTimeout = 8000
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            if (c.responseCode != 200) throw IllegalStateException("http ${c.responseCode}")
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }
}
