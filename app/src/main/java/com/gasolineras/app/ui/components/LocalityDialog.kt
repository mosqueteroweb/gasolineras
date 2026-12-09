package com.gasolineras.app.ui.components

import com.gasolineras.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gasolineras.app.ui.home.HomeUiState
import com.gasolineras.app.ui.home.HomeViewModel
import java.text.Normalizer

@Composable
fun LocalityDialog(state: HomeUiState, viewModel: HomeViewModel, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    fun normalized(value: String) = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(java.util.Locale.ROOT)
    val index = remember(state.localityChoices) {
        state.localityChoices.map { Triple(it, normalized(it.municipality), normalized("${it.municipality} ${it.province}")) }
    }
    val results = remember(query, index) {
        val text = normalized(query.trim())
        index.filter { text.isNotBlank() && it.third.contains(text) }
            .sortedBy { if (it.second == text) 0 else if (it.second.startsWith(text)) 1 else 2 }
            .map { it.first }
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.menu_choose_town)) },
        text = {
            Column {
                Text(stringResource(R.string.locality_hint))
                OutlinedTextField(value = query, onValueChange = { query = it.take(100) }, label = { Text(stringResource(R.string.locality_field)) }, singleLine = true)
                if (state.isLoadingLocalities) CircularProgressIndicator()
                LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(results, key = { "${it.municipality}/${it.province}" }) { station ->
                        TextButton(onClick = {
                            viewModel.useManualLocation(station.latitude, station.longitude, "${station.municipality}, ${station.province}")
                            onDismiss()
                        }) { Text("${station.municipality}, ${station.province}") }
                    }
                    if (!state.isLoadingLocalities && query.isNotBlank() && results.isEmpty()) item { Text(stringResource(R.string.locality_no_match)) }
                }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } })
}
