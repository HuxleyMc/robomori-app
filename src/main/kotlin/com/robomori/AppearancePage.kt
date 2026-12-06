package com.robomori

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.composeunstyled.AnchorAlignment
import com.robomori.components.*

private val appearanceLabels = mapOf(
    Appearance.System to "Match System",
    Appearance.Light to "Light",
    Appearance.Dark to "Dark",
)

@Composable
fun AppearancePage(state: AppState) {
    SettingsPageScaffold(SettingsSection.Appearance.title, "AppearancePage") {
        Card(contentPadding = PaddingValues(horizontal = 16.dp)) {
            SelectRow("Appearance", null, appearanceLabels.getValue(state.appearance), appearanceLabels.values.toList(),
                "AppAppearance", menuAlignment = AnchorAlignment.End) { label ->
                appearanceLabels.entries.firstOrNull { it.value == label }?.let { state.changeAppearance(it.key) }
            }
        }
    }
}
