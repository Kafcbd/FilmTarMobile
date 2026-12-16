package com.nuvio.app.features.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KidsContentFilterTest {
    @Test
    fun `blocks adult certifications and genres`() {
        assertFalse(preview("R").isAllowedForKidsProfile())
        assertFalse(preview("TV-MA").isAllowedForKidsProfile())
        assertFalse(preview("18+").isAllowedForKidsProfile())
        assertFalse(preview(null, "Horror").isAllowedForKidsProfile())
        assertFalse(preview(null, "Thriller").isAllowedForKidsProfile())
        assertFalse(preview(null, "Drama").isAllowedForKidsProfile())
        assertFalse(preview("PG-13").isAllowedForKidsProfile())
        assertFalse(preview("TV-14").isAllowedForKidsProfile())
        assertTrue(preview("PG", "Family").isAllowedForKidsProfile())
        assertTrue(preview("TV-Y7").isAllowedForKidsProfile())
        assertTrue(preview("12+").isAllowedForKidsProfile())
    }

    @Test
    fun `family and animation titles are sorted first`() {
        val result = listOf(
            preview("PG", "Drama", id = "drama"),
            preview("G", "Animation", id = "animation"),
        ).forKidsProfile()
        assertEquals(listOf("animation", "drama"), result.map { it.id })
    }

    private fun preview(rating: String?, genre: String = "Drama", id: String = "item") =
        MetaPreview(id = id, type = "movie", name = id, ageRating = rating, genres = listOf(genre))
}
