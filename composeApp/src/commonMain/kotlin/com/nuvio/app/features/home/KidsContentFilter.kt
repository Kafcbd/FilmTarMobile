package com.nuvio.app.features.home

private val kidsPreferredGenres = listOf(
    "family", "csaladi", "családi", "család", "animation", "animacio", "animáció",
    "animated", "kids", "gyerek", "gyermek", "children", "cartoon", "16", "10751", "10762",
)
private val kidsAllowedRatings = setOf("G", "PG", "TV-Y", "TV-Y7", "TV-G", "0", "6", "7", "12")

fun MetaPreview.isAllowedForKidsProfile(): Boolean {
    val genres = genres.joinToString(" ").lowercase()
    val isExplicitlyKidsGenre = kidsPreferredGenres.any(genres::contains)
    if (isExplicitlyKidsGenre) return true

    val rating = ageRating.orEmpty().trim().uppercase()
    if (rating.isBlank()) return false
    return Regex("^(G|PG|TV-Y|TV-Y7|TV-G|0|6|7|12)\\+?$").matches(rating)
}

fun List<MetaPreview>.forKidsProfile(catalogId: String? = null): List<MetaPreview> =
    filter { item ->
        val rating = item.ageRating.orEmpty().trim()
        val trustedFamilyCatalog = catalogId.orEmpty().lowercase().let { id ->
            id.contains("family") || id.contains("kids") || id.contains("children")
        }
        item.isAllowedForKidsProfile() || (trustedFamilyCatalog && rating.isBlank())
    }
        .sortedByDescending { item ->
            val genres = item.genres.joinToString(" ").lowercase()
            kidsPreferredGenres.any(genres::contains)
        }
