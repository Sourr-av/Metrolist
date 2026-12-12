package com.metrolist.shared.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CollectionLoadingPlaceholder(modifier: Modifier = Modifier) {
    LoadingScreen(modifier)
}

@Composable
fun CollectionSongsLoadingPlaceholder(modifier: Modifier = Modifier) {
    LoadingScreen(modifier.fillMaxWidth().height(160.dp))
}
