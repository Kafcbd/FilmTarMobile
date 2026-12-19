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

    // For general/popular shelves without a certification, require explicit
    // family, animation or kids genre metadata.
    return kidsPreferredGenres.any(genreText::contains)
}

fun List<MetaPreview>.forKidsProfile(catalogId: String? = null): List<MetaPreview> =
    filter { item ->
        val genres = item.genres.joinToString(" ").lowercase()
        val catalog = catalogId.orEmpty().lowercase()
        val trustedKidsCatalog = catalog.startsWith("kids-")
        val trustedFamilyShelf = catalog.contains("-family-movies") ||
            catalog.contains("-animation-movies")
        val safeUnratedCatalogItem = item.ageRating.isNullOrBlank() &&
            (trustedKidsCatalog || trustedFamilyShelf) &&
            kidsBlockedGenres.none(genres::contains) &&
            !Regex("\\b(16\\+|18\\+|R|NC-17|TV-MA)\\b", RegexOption.IGNORE_CASE)
                .containsMatchIn(item.name)
        item.isAllowedForKidsProfile() || safeUnratedCatalogItem
    }.sortedByDescending { item ->
        kidsPreferredGenres.any(item.genres.joinToString(" ").lowercase()::contains)
    }
