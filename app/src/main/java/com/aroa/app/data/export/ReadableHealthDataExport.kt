package com.aroa.app.data.export

import java.io.IOException
import java.io.OutputStream

internal fun writeReadableHealthDataExport(json: String?, openDestination: () -> OutputStream?) {
    val payload = json ?: throw IOException("Export data is unavailable")
    val destination = openDestination() ?: throw IOException("Export destination is unavailable")
    destination.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
}
