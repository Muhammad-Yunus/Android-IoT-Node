package com.example.network

import com.example.model.HttpAuthType
import com.example.model.NodeConfig
import com.example.telemetry.NodeLogger
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class HttpTelemetryClient {
  private val client =
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  fun send(config: NodeConfig, jsonBody: String): Result<Long> {
    val startNs = System.nanoTime()
    return try {
      val rawUrl = config.resolvedHttpUrl()
      val parsedUrl =
        rawUrl.toHttpUrlOrNull()
          ?: throw IllegalArgumentException("Invalid HTTP endpoint URL: '$rawUrl'")

      val requestBuilder =
        Request.Builder()
          .url(parsedUrl)
          .post(jsonBody.toRequestBody(jsonMediaType))
          .header("Content-Type", "application/json")
          .header("X-Device-ID", config.deviceId.ifBlank { "android-node-01" })

      when (config.httpAuthType) {
        HttpAuthType.NONE -> Unit
        HttpAuthType.API_KEY -> {
          val headerName = config.httpApiKeyHeader.trim().ifEmpty { "X-API-Key" }
          if (config.httpApiKeyValue.isBlank()) {
            NodeLogger.w(TAG, "API Key auth selected but key value is empty")
          } else {
            requestBuilder.header(headerName, config.httpApiKeyValue)
          }
        }
        HttpAuthType.BEARER -> {
          if (config.httpBearerToken.isBlank()) {
            NodeLogger.w(TAG, "Bearer auth selected but token is empty")
          } else {
            requestBuilder.header("Authorization", "Bearer ${config.httpBearerToken.trim()}")
          }
        }
        HttpAuthType.BASIC -> {
          if (config.httpBasicUsername.isBlank()) {
            NodeLogger.w(TAG, "Basic auth selected with empty username")
          }
          val credential =
            Credentials.basic(config.httpBasicUsername, config.httpBasicPassword)
          requestBuilder.header("Authorization", credential)
        }
      }

      val payloadBytes = jsonBody.toByteArray(Charsets.UTF_8).size
      NodeLogger.d(
        TAG,
        "POST $parsedUrl ($payloadBytes bytes, auth=${config.httpAuthType.displayName})",
      )

      client.newCall(requestBuilder.build()).execute().use { response ->
        val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        if (response.isSuccessful) {
          NodeLogger.i(TAG, "HTTP ${response.code} OK in ${latencyMs}ms ($payloadBytes B)")
          Result.success(latencyMs)
        } else {
          val msg = response.message.ifBlank { "HTTP Error" }
          val err = IOException("HTTP ${response.code} $msg")
          NodeLogger.e(TAG, "HTTP request failed: ${response.code} $msg (${latencyMs}ms)")
          Result.failure(err)
        }
      }
    } catch (e: Exception) {
      NodeLogger.e(TAG, "HTTP send exception", e)
      Result.failure(e)
    }
  }

  companion object {
    private const val TAG = "HttpClient"
  }
}
