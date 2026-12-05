package com.example.data

/**
 * Supported social platforms and external portals for Riders, Stores,
 * Service Centres, Showrooms, Online Portals, Riding Circles, and Events.
 */
enum class SocialPlatform(
    val key: String,
    val label: String,
    val shortLabel: String,
    val placeholder: String,
    val baseUrl: String
) {
    INSTAGRAM(
        key = "instagram",
        label = "Instagram",
        shortLabel = "IG",
        placeholder = "@handle or instagram.com/...",
        baseUrl = "https://instagram.com/"
    ),
    WHATSAPP(
        key = "whatsapp",
        label = "WhatsApp",
        shortLabel = "WA",
        placeholder = "+91 98450... or wa.me/...",
        baseUrl = "https://wa.me/"
    ),
    YOUTUBE(
        key = "youtube",
        label = "YouTube",
        shortLabel = "YT",
        placeholder = "@channel or youtube.com/...",
        baseUrl = "https://youtube.com/"
    ),
    STRAVA(
        key = "strava",
        label = "Strava",
        shortLabel = "Strava",
        placeholder = "Athlete ID or strava.com/...",
        baseUrl = "https://www.strava.com/athletes/"
    ),
    FACEBOOK(
        key = "facebook",
        label = "Facebook",
        shortLabel = "FB",
        placeholder = "page name or facebook.com/...",
        baseUrl = "https://facebook.com/"
    ),
    X(
        key = "x",
        label = "X (Twitter)",
        shortLabel = "X",
        placeholder = "@handle or x.com/...",
        baseUrl = "https://x.com/"
    ),
    TELEGRAM(
        key = "telegram",
        label = "Telegram",
        shortLabel = "TG",
        placeholder = "@group or t.me/...",
        baseUrl = "https://t.me/"
    ),
    MAPS(
        key = "maps",
        label = "Google Maps",
        shortLabel = "Maps",
        placeholder = "maps.app.goo.gl/... or place link",
        baseUrl = "https://maps.google.com/?q="
    ),
    WEBSITE(
        key = "website",
        label = "Website / Portal",
        shortLabel = "Web",
        placeholder = "https://yourportal.in",
        baseUrl = "https://"
    );

    companion object {
        fun fromKey(key: String): SocialPlatform? =
            entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) }

        val riderPlatforms: List<SocialPlatform> = listOf(
            INSTAGRAM, YOUTUBE, STRAVA, WHATSAPP, X, FACEBOOK, WEBSITE
        )

        val partnerPlatforms: List<SocialPlatform> = listOf(
            WHATSAPP, INSTAGRAM, YOUTUBE, WEBSITE, FACEBOOK, X, MAPS
        )

        val groupPlatforms: List<SocialPlatform> = listOf(
            INSTAGRAM, WHATSAPP, TELEGRAM, YOUTUBE, FACEBOOK, WEBSITE
        )

        val eventPlatforms: List<SocialPlatform> = listOf(
            INSTAGRAM, WHATSAPP, WEBSITE, YOUTUBE, MAPS
        )
    }
}

/**
 * Normalizes and validates user/partner social handles and links into safe HTTPS URLs.
 * Rejects unsafe schemes (javascript:, data:, file:, content:, intent:, etc.).
 */
object SocialLinkUtils {
    private val blockedSchemes = listOf(
        "javascript:", "data:", "file:", "content:", "intent:", "vbscript:", "blob:"
    )

    fun normalizeUrl(platform: SocialPlatform, rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        if (blockedSchemes.any { lower.startsWith(it) }) return null

        val candidate = when {
            lower.startsWith("https://") -> trimmed
            lower.startsWith("http://") -> "https://" + trimmed.substring(7)
            platform == SocialPlatform.WHATSAPP -> {
                if (lower.contains("wa.me/") || lower.contains("chat.whatsapp.com/") || lower.contains("whatsapp.com/")) {
                    "https://" + trimmed.removePrefix("www.")
                } else {
                    val digits = trimmed.filter { it.isDigit() }
                    if (digits.length < 7) return null
                    val intl = if (digits.length == 10) "91$digits" else digits
                    "https://wa.me/$intl"
                }
            }
            platform == SocialPlatform.MAPS -> {
                if (lower.contains("maps.google.") || lower.contains("maps.app.goo.gl") || lower.contains("goo.gl/maps")) {
                    "https://$trimmed"
                } else {
                    "https://maps.google.com/?q=${trimmed.replace(" ", "+")}"
                }
            }
            platform == SocialPlatform.WEBSITE -> {
                if (!trimmed.contains('.') || trimmed.contains(' ')) return null
                "https://$trimmed"
            }
            trimmed.contains('.') && !trimmed.startsWith("@") && !trimmed.contains(' ') -> {
                "https://$trimmed"
            }
            else -> {
                val handle = trimmed.removePrefix("@").trim().replace(" ", "")
                if (handle.isEmpty()) return null
                when (platform) {
                    SocialPlatform.YOUTUBE -> "https://youtube.com/@$handle"
                    else -> "${platform.baseUrl}$handle"
                }
            }
        }

        if (!candidate.startsWith("https://", ignoreCase = true)) return null
        if (candidate.length > 250 || candidate.any { it.isWhitespace() }) return null
        val afterScheme = candidate.substring(8)
        if (afterScheme.isBlank() || !afterScheme.contains('.')) return null
        return candidate
    }

    fun sanitizeLinksMap(raw: Map<String, String>): Map<String, String> {
        val clean = LinkedHashMap<String, String>()
        raw.entries.forEach { (k, v) ->
            if (clean.size >= 10) return@forEach
            val platform = SocialPlatform.fromKey(k) ?: return@forEach
            val normalized = normalizeUrl(platform, v) ?: return@forEach
            clean[platform.key] = normalized
        }
        return clean
    }

    fun mergeWithWebsite(
        socialLinks: Map<String, String>,
        websiteUrl: String
    ): Map<String, String> {
        val merged = LinkedHashMap(sanitizeLinksMap(socialLinks))
        if (!merged.containsKey(SocialPlatform.WEBSITE.key) && websiteUrl.isNotBlank()) {
            normalizeUrl(SocialPlatform.WEBSITE, websiteUrl)?.let {
                merged[SocialPlatform.WEBSITE.key] = it
            }
        }
        return merged
    }

    fun displayLabel(platform: SocialPlatform, url: String): String {
        val clean = url.removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/')
        return when (platform) {
            SocialPlatform.WHATSAPP -> "WhatsApp"
            SocialPlatform.MAPS -> "Google Maps"
            SocialPlatform.WEBSITE -> clean.substringBefore('/').take(22).ifBlank { platform.label }
            else -> {
                val segment = clean.substringAfterLast('/').substringBefore('?')
                if (segment.isNotBlank() && segment.length <= 18 && !segment.contains('.')) {
                    if (segment.startsWith("@")) segment else "@$segment"
                } else {
                    platform.label
                }
            }
        }
    }
}
