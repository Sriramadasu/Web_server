package com.transform.tracker.data

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.File

val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    coerceInputValues = true
}

/** Stores everything in one JSON file in the app's private storage. Nothing leaves the phone. */
class Repository(context: Context) {
    private val file = File(context.filesDir, "transform.json")

    fun load(): AppData = try {
        if (file.exists()) AppJson.decodeFromString(AppData.serializer(), file.readText())
        else Defaults.data()
    } catch (e: Exception) {
        // Keep the unreadable file aside rather than overwriting it.
        runCatching { file.copyTo(File(file.parentFile, "transform.corrupt.json"), overwrite = true) }
        Defaults.data()
    }

    @Synchronized
    fun save(data: AppData) {
        val tmp = File(file.parentFile, "transform.json.tmp")
        tmp.writeText(AppJson.encodeToString(AppData.serializer(), data))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    fun export(data: AppData): String = AppJson.encodeToString(AppData.serializer(), data)

    fun import(text: String): AppData = AppJson.decodeFromString(AppData.serializer(), text)
}
