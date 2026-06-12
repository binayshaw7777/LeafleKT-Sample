package com.binayshaw7777.leaflektsample.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.binayshaw7777.leaflekt.LeaflektMapStyle
import com.binayshaw7777.leaflektsample.core.api.Prediction
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreSearchBar(
    expanded: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    isLoading: Boolean,
    onClear: () -> Unit,
    predictions: List<Prediction>,
    onSearchPrediction: (Prediction) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp)
            .semantics { isTraversalGroup = true },
    ) {
        SearchBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = if (expanded) 0.dp else 16.dp)
                .semantics { traversalIndex = 0f },
            inputField = {
                SearchBarDefaults.InputField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onSearch = { onExpandedChange(false) },
                    expanded = expanded,
                    onExpandedChange = onExpandedChange,
                    placeholder = { RotatingSearchPlaceholder() },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = { SearchTrailingContent(isLoading, searchQuery, onClear) },
                )
            },
            expanded = expanded,
            onExpandedChange = onExpandedChange,
        ) {
            PredictionList(
                predictions = predictions,
                isLoading = isLoading,
                onPredictionSelected = onSearchPrediction,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacePickerSheet(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    predictions: List<Prediction>,
    isLoading: Boolean,
    onPredictionSelected: (Prediction) -> Unit,
    onDismissRequest: () -> Unit,
    onClear: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp),
            )

            SearchBar(
                modifier = Modifier.fillMaxWidth(),
                inputField = {
                    SearchBarDefaults.InputField(
                        query = query,
                        onQueryChange = onQueryChange,
                        onSearch = {},
                        expanded = true,
                        onExpandedChange = {},
                        placeholder = { RotatingSearchPlaceholder() },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = { SearchTrailingContent(isLoading, query, onClear) },
                    )
                },
                expanded = true,
                onExpandedChange = {},
            ) {
                PredictionList(
                    predictions = predictions,
                    isLoading = isLoading,
                    onPredictionSelected = onPredictionSelected,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MapStyleSheet(
    selectedMapStyle: LeaflektMapStyle,
    onMapStyleSelected: (LeaflektMapStyle) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .navigationBarsPadding(),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LeaflektMapStyle.entries.forEach { mapStyle ->
                    InputChip(
                        shape = RoundedCornerShape(20.dp),
                        selected = mapStyle == selectedMapStyle,
                        onClick = { onMapStyleSelected(mapStyle) },
                        label = { Text(mapStyle.displayLabel()) },
                    )
                }
            }
        }
    }
}

@Composable
fun RotatingSearchPlaceholder(
    cityPrompts: List<String> = listOf(
        "Kolkata", "Bangalore", "Mumbai", "Delhi", "Hyderabad", "Chennai", "Pune",
    ),
    promptHoldDelayMillis: Long = 2400L,
) {
    var activeIndex by remember { mutableIntStateOf(0) }
    var charCount by remember { mutableIntStateOf(0) }
    val activePrompt = cityPrompts[activeIndex]

    LaunchedEffect(cityPrompts, promptHoldDelayMillis) {
        while (true) {
            charCount = 0
            while (charCount < activePrompt.length) {
                delay(55)
                charCount++
            }
            delay(promptHoldDelayMillis)
            activeIndex = (activeIndex + 1) % cityPrompts.size
        }
    }

    AnimatedContent(
        targetState = activePrompt,
        transitionSpec = {
            fadeIn(animationSpec = tween(250)) togetherWith fadeOut(animationSpec = tween(180))
        },
        label = "search-placeholder",
    ) { prompt ->
        Text(
            text = "Try searching ${prompt.take(charCount)}",
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
        )
    }
}

@Composable
private fun SearchTrailingContent(
    isLoading: Boolean,
    searchQuery: String,
    onClear: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.padding(4.dp))
        }
        if (searchQuery.isNotEmpty()) {
            IconButton(onClick = onClear) {
                Icon(Icons.Default.Close, contentDescription = "Clear")
            }
        }
    }
}

@Composable
private fun PredictionList(
    predictions: List<Prediction>,
    isLoading: Boolean,
    onPredictionSelected: (Prediction) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        if (isLoading && predictions.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }
        }
        items(predictions.size) { index ->
            val prediction = predictions[index]
            ListItem(
                headlineContent = {
                    Text(
                        text = prediction.structuredFormatting?.mainText
                            ?: prediction.description,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                supportingContent = {
                    prediction.structuredFormatting?.secondaryText?.let { secondary ->
                        Text(secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                leadingContent = {
                    Icon(Icons.Default.LocationOn, contentDescription = null)
                },
                modifier = Modifier.clickable { onPredictionSelected(prediction) },
            )
            if (index < predictions.lastIndex) {
                HorizontalDivider()
            }
        }
    }
}
