package com.nuvio.app.features.home

private val kidsBlockedGenres = listOf(
    "horror", "thriller", "erotic", "erotikus", "adult", "felnott", "felnőtt",
    "porn", "szex", "slasher", "gore",
)
private val kidsPreferredGenres = listOf(
    "family", "csaladi", "családi", "animation", "animacio", "animáció",
    "children", "kids", "gyerek", "cartoon",
)
private val kidsBlockedRatings = setOf("R", "NC-17", "X", "AO", "TV-MA", "TV-14", "16", "16+", "18", "18+", "15", "15+")

fun MetaPreview.isAllowedForKidsProfile(): Boolean {
    val rating = ageRating.orEmpty().trim().uppercase()
    val ratingTokens = Regex("[A-Z]+-[A-Z]+|[A-Z]+|[0-9]{1,2}\\+?")
        .findAll(rating).map { it.value }.toSet()
    if (ratingTokens.any { it in kidsBlockedRatings }) return false
    val normalizedGenres = genres.joinToString(" ").lowercase()
    if (kidsBlockedGenres.any { normalizedGenres.contains(it) }) return false
    return true
}

fun List<MetaPreview>.forKidsProfile(): List<MetaPreview> =
    filter { it.isAllowedForKidsProfile() }
        .sortedByDescending { item ->
            val genres = item.genres.joinToString(" ").lowercase()
            kidsPreferredGenres.any(genres::contains)
        }
