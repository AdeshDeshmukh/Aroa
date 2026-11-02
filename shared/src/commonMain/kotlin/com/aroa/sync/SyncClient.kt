package com.aroa.sync

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess

data class SyncBlob(
    val id: String,
    val deviceId: String,
    val payload: String, // Base64 encrypted ciphertext
    val version: Long
)

class SyncClient(
    httpClient: HttpClient? = null,
    private val serverBaseUrl: String = "http://127.0.0.1:8080"
) {
    private val httpClient: HttpClient by lazy {
        httpClient ?: HttpClient()
    }
    suspend fun checkHealth(): Boolean {
        return try {
            val response = httpClient.get("$serverBaseUrl/api/v1/health")
            response.status.isSuccess()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun registerDevice(deviceId: String, publicKey: String): Boolean {
        return try {
            val json = """{"device_id":"$deviceId","public_key":"$publicKey"}"""
            val response = httpClient.post("$serverBaseUrl/api/v1/device/register") {
                header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                setBody(json)
            }
            response.status.isSuccess()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun pushEncryptedBlob(blob: SyncBlob): Boolean {
        return try {
            val json = """{"id":"${blob.id}","device_id":"${blob.deviceId}","payload":"${blob.payload}","version":${blob.version}}"""
            val response = httpClient.post("$serverBaseUrl/api/v1/sync/push") {
                header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                setBody(json)
            }
            response.status.isSuccess()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun pullEncryptedBlob(deviceId: String): String? {
        return try {
            val response = httpClient.get("$serverBaseUrl/api/v1/sync/pull") {
                parameter("device_id", deviceId)
            }
            if (response.status.isSuccess()) {
                response.bodyAsText()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}

