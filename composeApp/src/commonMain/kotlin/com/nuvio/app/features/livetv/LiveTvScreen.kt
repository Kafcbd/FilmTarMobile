package com.nuvio.app.features.livetv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import com.nuvio.app.core.ui.NuvioScreen
import com.nuvio.app.core.ui.NuvioScreenHeader
import com.nuvio.app.features.catalog.CatalogTarget

private const val FilmTarHuManifestUrl = "https://tv-mu-liard.vercel.app/manifest.json"

private data class LiveTvCategory(
    val id: String,
    val title: String,
    val description: String,
)

private val liveTvCategories = listOf(
    LiveTvCategory("hu-live-orszagos", "Országos és kereskedelmi", "RTL, TV2, M1, Duna és további országos csatornák."),
    LiveTvCategory("hu-live-film", "Film és sorozat", "Film+, Mozi+, Cool TV, AMC, HBO és sorozatcsatornák."),
    LiveTvCategory("hu-live-doksi", "Ismeretterjesztő és dokumentum", "Természet, történelem, tudomány és dokumentumfilmek."),
    LiveTvCategory("hu-live-sport", "Sport, zene és életmód", "M4 Sport, Spíler, Sport 1–2 és további csatornák."),
    LiveTvCategory("hu-live-gyerek", "Gyerek és rajzfilm", "Gyermek-, animációs és ifjúsági csatornák."),
    LiveTvCategory("hu-live-helyi", "Helyi és városi TV-k", "Magyar városok és térségek helyi televíziói."),
)

@Composable
internal fun LiveTvScreen(
    onCatalogClick: (title: String, subtitle: String, target: CatalogTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val filteredCategories = remember(query) {
        val normalized = query.trim().lowercase()
        liveTvCategories.filter { category ->
            normalized.isBlank() ||
                category.title.lowercase().contains(normalized) ||
                category.description.lowercase().contains(normalized)
        }
    }

    NuvioScreen(
        modifier = modifier,
        horizontalPadding = 16.dp,
    ) {
        stickyHeader {
            NuvioScreenHeader(title = "Élő TV")
        }
        item(key = "live_tv_search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                singleLine = true,
                label = { Text("Csatornakategória keresése") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            )
        }
        items(filteredCategories, key = LiveTvCategory::id) { category ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clickable {
                        onCatalogClick(
                            category.title,
                            category.description,
                            CatalogTarget.Addon(
                                manifestUrl = FilmTarHuManifestUrl,
                                contentType = "movie",
                                catalogId = category.id,
                                supportsPagination = true,
                            ),
                        )
                    },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(category.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        category.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (filteredCategories.isEmpty()) {
            item(key = "live_tv_no_results") {
                Text(
                    text = "Nincs ilyen kategória.",
                    modifier = Modifier.padding(vertical = 24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
