package com.nuvio.app.features.settings

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.runtime.Composable
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.settingsRootContent(
    isTablet: Boolean,
    onPageClick: (SettingsPage) -> Unit,
    onSwitchProfileClick: (() -> Unit)? = null,
    onWatchPartyClick: (() -> Unit)? = null,
    category: SettingsCategory? = null,
) {
    item(key = "filmtar_streaming_settings") {
        SettingsGroup(isTablet = isTablet) {
            SettingsPageRow(
                page = SettingsPage.Appearance,
                description = Res.string.settings_appearance_description,
                isTablet = isTablet,
                onPageClick = onPageClick,
            )
            SettingsGroupDivider(isTablet = isTablet)
            SettingsPageRow(
                page = SettingsPage.Playback,
                description = Res.string.settings_playback_subtitle,
                isTablet = isTablet,
                onPageClick = onPageClick,
            )
            SettingsGroupDivider(isTablet = isTablet)
            SettingsPageRow(
                page = SettingsPage.Advanced,
                description = Res.string.settings_advanced_clear_cw_cache_subtitle,
                isTablet = isTablet,
                onPageClick = onPageClick,
            )
        }
    }
}

@Composable
private fun SettingsPageRow(
    page: SettingsPage,
    description: StringResource,
    isTablet: Boolean,
    onPageClick: (SettingsPage) -> Unit,
) {
    SettingsNavigationRow(
        title = stringResource(page.titleRes),
        description = stringResource(description),
        icon = page.icon,
        isTablet = isTablet,
        onClick = { onPageClick(page) },
    )
}
