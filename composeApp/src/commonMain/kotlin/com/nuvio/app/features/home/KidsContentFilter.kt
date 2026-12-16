package com.nuvio.app.features.home

private val kidsPreferredGenres = listOf(
    "family", "csaladi", "családi", "animation", "animacio", "animáció",
    "kids", "gyerek", "children", "cartoon",
)
private val kidsAllowedRatings = setOf("G", "PG", "TV-Y", "TV-Y7", "TV-G", "0", "6", "7", "12")

fun MetaPreview.isAllowedForKidsProfile(): Boolean {
    val genres = genres.joinToString(" ").lowercase()
    val isExplicitlyKidsGenre = kidsPreferredGenres.any(genres::contains)
    if (isExplicitlyKidsGenre) return true

    val rating = ageRating.orEmpty().trim().uppercase()
    if (rating.isBlank()) return false
    val ratingTokens = Regex("TV-Y7|TV-Y|TV-G|PG|G|[0-9]{1,2}\\+?")
        .findAll(rating)
        .map { it.value.removeSuffix("+") }
        .toSet()
    return ratingTokens.any { it in kidsAllowedRatings }
}

fun List<MetaPreview>.forKidsProfile(): List<MetaPreview> =
    filter { it.isAllowedForKidsProfile() }
        .sortedByDescending { item ->
            val genres = item.genres.joinToString(" ").lowercase()
            kidsPreferredGenres.any(genres::contains)
        }
