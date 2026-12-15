package com.nuvio.app.features.livetv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.items
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.NuvioScreen
import com.nuvio.app.core.ui.NuvioScreenHeader
import com.nuvio.app.features.addons.fetchAddonResponseText
import com.nuvio.app.features.profiles.ProfileRepository
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.watchprogress.WatchProgressClock
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

private const val FilmTarEpgUrl = "https://tv-mu-liard.vercel.app/epg.json"

@Serializable
private data class FilmTarEpgPayload(
    val generatedAt: String = "",
    val dates: List<String> = emptyList(),
    val channels: List<FilmTarEpgChannel> = emptyList(),
    val timezone: String = "Europe/Budapest",
)

@Serializable
private data class FilmTarEpgChannel(
    val id: String = "",
    val channelId: String = "",
    val streamId: String = "",
    val name: String = "",
    val logo: String? = null,
    val programs: List<FilmTarEpgProgram> = emptyList(),
)

@Serializable
private data class FilmTarEpgProgram(
    val title: String = "",
    val start: String = "",
    val end: String = "",
    val description: String? = null,
)

@Composable
internal fun LiveTvScreen(
    onChannelClick: (title: String, streamId: String, logo: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var payload by remember { mutableStateOf<FilmTarEpgPayload?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    val profileState by ProfileRepository.state.collectAsStateWithLifecycle()
    val isKidsProfile = profileState.activeProfile?.isKidsProfile == true
    val json = remember { Json { ignoreUnknownKeys = true } }

    LaunchedEffect(Unit) {
        loading = true
        error = null
        try {
            val response = fetchAddonResponseText(FilmTarEpgUrl)
            val loaded = json.decodeFromString<FilmTarEpgPayload>(response)
            payload = loaded
            selectedDate = selectedDate?.takeIf { it in loaded.dates } ?: loaded.dates.firstOrNull()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.message ?: "A műsorújság most nem érhető el."
        } finally {
            loading = false
        }
    }

    val nowMillis = WatchProgressClock.nowEpochMs()
    val dates = payload?.dates.orEmpty()
    val activeDate = selectedDate ?: dates.firstOrNull()

    NuvioScreen(modifier = modifier, horizontalPadding = 16.dp) {
        stickyHeader { NuvioScreenHeader(title = "Élő TV") }
        item(key = "epg_day_selector") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                dates.take(3).forEachIndexed { index, date ->
                    val label = when (index) { 0 -> "Ma"; 1 -> "Holnap"; else -> "Holnapután" }
                    Surface(
                        onClick = { selectedDate = date },
                        shape = RoundedCornerShape(999.dp),
                        color = if (date == activeDate) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                        contentColor = if (date == activeDate) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Text(label, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (loading) {
            item(key = "epg_loading") {
                Text("Műsorújság betöltése…", color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp))
            }
        } else if (error != null && payload == null) {
            item(key = "epg_error") {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 24.dp))
            }
        } else {
            val allChannels = payload?.channels.orEmpty()
            val channels = if (isKidsProfile) allChannels.filter { it.isKidsChannel() } else allChannels
            items(channels, key = { it.id.ifBlank { it.streamId } }) { channel ->
                val programs = channel.programs.filter { it.start.startsWith(activeDate.orEmpty()) }.sortedBy { it.start }
                val current = programs.firstOrNull { program ->
                    val start = runCatching { Instant.parse(program.start).toEpochMilliseconds() }.getOrNull()
                    val end = runCatching { Instant.parse(program.end).toEpochMilliseconds() }.getOrNull()
                    start != null && end != null && nowMillis >= start && nowMillis < end
                }
                val next = programs.filter { program ->
                    val start = runCatching { Instant.parse(program.start).toEpochMilliseconds() }.getOrNull()
                    start != null && start > nowMillis
                }.take(2)
                val startMillis = current?.let { runCatching { Instant.parse(it.start).toEpochMilliseconds() }.getOrNull() }
                val endMillis = current?.let { runCatching { Instant.parse(it.end).toEpochMilliseconds() }.getOrNull() }
                val progress = if (startMillis != null && endMillis != null && endMillis > startMillis)
                    ((nowMillis - startMillis).toFloat() / (endMillis - startMillis)).coerceIn(0f, 1f) else 0f

                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable {
                        val id = channel.streamId.ifBlank { channel.id }
                        if (id.isNotBlank()) onChannelClick(channel.name, id, channel.logo)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.size(width = 72.dp, height = 66.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (!channel.logo.isNullOrBlank()) {
                                AsyncImage(model = channel.logo, contentDescription = channel.name,
                                    modifier = Modifier.size(42.dp), contentScale = ContentScale.Fit)
                            }
                            Text(channel.name, style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (current != null) {
                                Text(current.title, style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("\${current.start.epgTime()} - \${current.end.epgTime()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
                                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                                )
                            } else {
                                Text("Nincs aktuális műsoradat", style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            next.forEach { program ->
                                Text("Következő: \${program.start.epgTime()}  \${program.title}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            if (channels.isEmpty()) {
                item(key = "epg_empty") {
                    Text("Ehhez a naphoz nincs elérhető műsoradat.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp))
                }
            }
        }
    }
}

private fun String.epgTime(): String = substringAfter("T").take(5)

private fun FilmTarEpgChannel.isKidsChannel(): Boolean {
    val channel = name.trim().lowercase()
    val knownKidsChannels = listOf(
        "m2", "minimax", "nickelodeon", "nick jr", "disney channel",
        "cartoon network", "cartoonito", "jimjam", "baby tv", "babytv",
        "duck tv", "ducktv", "boomerang", "tv2 kids", "rtl kockica",
        "kika", "super rtl",
    )
    return knownKidsChannels.any { known ->
        channel == known || channel.startsWith("$known ") || channel.startsWith("$known-") ||
            channel.startsWith("$known.")
    }
}
