package com.example.data

import android.content.Context
import com.example.astronomy.OmmGpElement
import com.example.astronomy.SatelliteGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

data class SatelliteFetchResult(
    val group: SatelliteGroup,
    val elements: List<OmmGpElement>,
    val syncedEpochMs: Long,
    val isFromCache: Boolean
)

/**
 * Fetches real-time NORAD GP/OMM orbital elements from CelesTrak (no API key required)
 * and caches the latest synced orbital elements locally for dark-sky offline propagation.
 */
class SatelliteRepository(private val context: Context) {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val json: Json by lazy {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }

    suspend fun fetchGroupElements(
        group: SatelliteGroup,
        forceRefresh: Boolean = false
    ): Result<SatelliteFetchResult> = withContext(Dispatchers.IO) {
        val cacheFile = File(context.filesDir, "celestrak_${group.name.lowercase()}.json")
        val cacheMaxAgeMs = 4 * 3_600_000L // 4 hours orbital element freshness

        if (!forceRefresh && cacheFile.exists()) {
            val age = System.currentTimeMillis() - cacheFile.lastModified()
            if (age in 0..cacheMaxAgeMs) {
                parseCachedFile(group, cacheFile)?.let {
                    return@withContext Result.success(it)
                }
            }
        }

        val url = "https://celestrak.org/NORAD/elements/gp.php?${group.query}"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AetherSky-Android/1.0")
            .build()

        try {
            val response = client.newCall(request).execute()
            response.use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("CelesTrak HTTP ${resp.code}")
                }
                val body = resp.body?.string()
                    ?: throw IllegalStateException("Empty CelesTrak response")

                val parsed = selectRepresentativeElements(group, json.decodeFromString<List<OmmGpElement>>(body))
                if (parsed.isEmpty()) {
                    throw IllegalStateException("No orbital elements returned")
                }

                // Persist selected compact JSON to local cache
                runCatching {
                    cacheFile.writeText(json.encodeToString(parsed))
                }
                Result.success(
                    SatelliteFetchResult(
                        group = group,
                        elements = parsed,
                        syncedEpochMs = System.currentTimeMillis(),
                        isFromCache = false
                    )
                )
            }
        } catch (e: Exception) {
            // Fall back to last real CelesTrak orbital elements if cached on disk
            if (cacheFile.exists()) {
                parseCachedFile(group, cacheFile)?.let { cached ->
                    return@withContext Result.success(cached)
                }
            }
            Result.failure(e)
        }
    }

    private fun parseCachedFile(group: SatelliteGroup, file: File): SatelliteFetchResult? {
        return runCatching {
            val list = json.decodeFromString<List<OmmGpElement>>(file.readText())
            if (list.isEmpty()) null
            else SatelliteFetchResult(
                group = group,
                elements = list,
                syncedEpochMs = file.lastModified(),
                isFromCache = true
            )
        }.getOrNull()
    }

    private fun selectRepresentativeElements(
        group: SatelliteGroup,
        raw: List<OmmGpElement>
    ): List<OmmGpElement> {
        return when (group) {
            SatelliteGroup.STATIONS -> {
                // Prioritize ISS (25544) and CSS Tiangong (48274) at top
                raw.sortedBy {
                    when (it.noradCatId) {
                        25544 -> 0
                        48274 -> 1
                        else -> 2
                    }
                }.take(30)
            }
            SatelliteGroup.STARLINK -> {
                // Take a diverse sample across Starlink shells/planes so 24h prediction stays instant
                val step = (raw.size / 65).coerceAtLeast(1)
                raw.filterIndexed { index, _ -> index % step == 0 }.take(65)
            }
            SatelliteGroup.VISUAL -> raw.take(65)
        }
    }
}
