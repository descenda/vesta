package org.des.vesta.fonts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.text.font.FontFamily
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.des.vesta.network.createHttpClient
import org.des.vesta.platform.createDynamicFontFamily
import org.des.vesta.platform.ioDispatcher
import org.des.vesta.platform.readCachedFont
import org.des.vesta.platform.writeCachedFont

const val MAX_PROFILE_BIO_LENGTH = 190

data class GoogleFontOption(
    val key: String,
    val displayName: String = key
)

/**
 * Curated catalog of Google Fonts available for profile customization. Only
 * the family name is persisted in the profile; the font file itself is
 * resolved and downloaded on demand from the Google Fonts CSS API.
 */
val googleFontCatalog: List<GoogleFontOption> = listOf(
    GoogleFontOption("Poppins"),
    GoogleFontOption("Montserrat"),
    GoogleFontOption("Nunito"),
    GoogleFontOption("Lora"),
    GoogleFontOption("Playfair Display"),
    GoogleFontOption("Merriweather"),
    GoogleFontOption("Lobster"),
    GoogleFontOption("Pacifico"),
    GoogleFontOption("Caveat"),
    GoogleFontOption("Press Start 2P"),
    GoogleFontOption("Bebas Neue"),
    GoogleFontOption("Oswald"),
    GoogleFontOption("Comfortaa"),
    GoogleFontOption("JetBrains Mono"),
    GoogleFontOption("Russo One"),
    GoogleFontOption("Comic Neue")
)

sealed interface DynamicFontState {
    /** No profile font selected, or the key is invalid. */
    data object Idle : DynamicFontState

    data object Loading : DynamicFontState

    data class Loaded(val family: FontFamily) : DynamicFontState

    data object Failed : DynamicFontState
}

/** Normalizes a stored Google Font family name; returns null when invalid. */
fun normalizeFontKey(raw: String?): String? {
    val cleaned = raw
        ?.trim()
        ?.replace(Regex("\\s+"), " ")
        ?: return null
    if (cleaned.isEmpty() || cleaned.length > 64) return null
    if (!Regex("[A-Za-z0-9][A-Za-z0-9 -]*").matches(cleaned)) return null
    return cleaned
}

fun buildGoogleFontsCssUrl(family: String): String {
    val query = family.replace(" ", "+")
    return "https://fonts.googleapis.com/css2?family=$query&display=swap"
}

/** Extracts the TrueType font URL from a Google Fonts CSS2 response. */
fun extractTruetypeUrl(css: String): String? {
    val match = Regex("""url\(['"]?(https://fonts\.gstatic\.com/[^)'"]+\.ttf)['"]?\)""")
        .find(css) ?: return null
    return match.groupValues[1]
}

/** Cheap sanity check rejecting HTML error pages or unsupported container formats. */
fun isLikelyTrueType(bytes: ByteArray): Boolean {
    if (bytes.size < 64) return false
    val b0 = bytes[0].toInt() and 0xFF
    val b1 = bytes[1].toInt() and 0xFF
    val b2 = bytes[2].toInt() and 0xFF
    val b3 = bytes[3].toInt() and 0xFF
    return (b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00) || // TrueType outlines
        (b0 == 0x4F && b1 == 0x54 && b2 == 0x54 && b3 == 0x4F) || // OTTO / OpenType CFF
        (b0 == 0x74 && b1 == 0x72 && b2 == 0x75 && b3 == 0x65) || // 'true'
        (b0 == 0x74 && b1 == 0x74 && b2 == 0x63 && b3 == 0x66) // 'ttcf'
}

/**
 * Downloads Google Fonts at runtime, caches the font files on disk and keeps
 * loaded Compose families in memory for the rest of the session.
 */
class GoogleFontsRepository(
    private val client: HttpClient = createHttpClient(Json { ignoreUnknownKeys = true })
) {
    private val mutex = Mutex()
    private val families = mutableMapOf<String, FontFamily>()

    fun cachedFamily(fontKey: String?): FontFamily? {
        val normalized = normalizeFontKey(fontKey) ?: return null
        return families[normalized]
    }

    suspend fun loadFont(fontKey: String?): FontFamily? {
        val normalized = normalizeFontKey(fontKey) ?: return null
        families[normalized]?.let { return it }
        return mutex.withLock {
            families[normalized]?.let { return@withLock it }
            val family = withContext(ioDispatcher) {
                val cachedBytes = readCachedFont(normalized)
                val bytes = cachedBytes?.takeIf(::isLikelyTrueType)
                    ?: downloadFontBytes(normalized)?.also { writeCachedFont(normalized, it) }
                    ?: return@withContext null
                createDynamicFontFamily(normalized, bytes)
            }
            if (family != null) families[normalized] = family
            family
        }
    }

    private suspend fun downloadFontBytes(family: String): ByteArray? {
        return runCatching {
            val cssResponse = client.get(buildGoogleFontsCssUrl(family)) {
                header(HttpHeaders.UserAgent, "Vesta/1.0")
            }
            if (!cssResponse.status.isSuccess()) return@runCatching null
            val css = cssResponse.bodyAsText()
            val fontUrl = extractTruetypeUrl(css) ?: return@runCatching null
            val fontResponse = client.get(fontUrl) {
                header(HttpHeaders.UserAgent, "Vesta/1.0")
            }
            if (!fontResponse.status.isSuccess()) return@runCatching null
            val bytes = fontResponse.bodyAsBytes()
            if (isLikelyTrueType(bytes)) bytes else null
        }.getOrNull()
    }
}

@Composable
fun rememberDynamicFontFamily(
    fontKey: String?,
    repository: GoogleFontsRepository,
    attempt: Int = 0
): DynamicFontState {
    val normalized = normalizeFontKey(fontKey)
    val state by produceState<DynamicFontState>(
        initialValue = if (normalized == null) DynamicFontState.Idle else DynamicFontState.Loading,
        normalized,
        repository,
        attempt
    ) {
        if (normalized == null) {
            value = DynamicFontState.Idle
        } else {
            value = DynamicFontState.Loading
            val family = repository.loadFont(normalized)
            value = if (family != null) {
                DynamicFontState.Loaded(family)
            } else {
                DynamicFontState.Failed
            }
        }
    }
    return state
}
