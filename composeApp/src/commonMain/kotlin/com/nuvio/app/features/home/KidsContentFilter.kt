package com.nuvio.app.features.home

private val kidsPreferredGenres = listOf(
    "family", "csaladi", "családi", "család", "animation", "animacio", "animáció",
    "animated", "kids", "gyerek", "gyermek", "children", "cartoon", "16", "10751", "10762",
)
private val kidsBlockedGenres = listOf("horror", "thriller", "crime", "bűnügyi", "krimi")
private val kidsAllowedRatings = setOf("G", "PG", "TV-Y", "TV-Y7", "TV-G", "TV-PG", "0", "6", "7", "12")

fun MetaPreview.isAllowedForKidsProfile(): Boolean {
    val genreText = genres.joinToString(" ").lowercase()
    if (kidsBlockedGenres.any(genreText::contains)) return false

    val rating = ageRating.orEmpty().trim().uppercase()
    if (rating.isNotBlank()) {
        if (rating in setOf("R", "NC-17", "TV-MA", "16+", "18+", "TV-14", "PG-13")) return false
        if (!Regex("^(G|PG|TV-Y|TV-Y7|TV-G|TV-PG|0|6|7|12)\\+?$").matches(rating)) return false
        return true
    }

    // TMDB list responses may omit certification. In that case only explicitly
    // family/animation/kids genres are trusted; unknown or adult genres stay hidden.
    return kidsPreferredGenres.any(genreText::contains)
}

fun List<MetaPreview>.forKidsProfile(catalogId: String? = null): List<MetaPreview> =
    filter { item ->
        val trustedKidsCatalog = catalogId.orEmpty().lowercase().startsWith("kids-")
        item.isAllowedForKidsProfile() ||
            (trustedKidsCatalog && item.ageRating.isNullOrBlank() &&
                kidsPreferredGenres.any { genre -> item.genres.joinToString(" ").lowercase().contains(genre) } &&
                kidsBlockedGenres.none { genre -> item.genres.joinToString(" ").lowercase().contains(genre) })
    }.sortedByDescending { item ->
        kidsPreferredGenres.any(item.genres.joinToString(" ").lowercase()::contains)
    }
