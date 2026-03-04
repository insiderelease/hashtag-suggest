package com.hashtagsuggest.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hashtagsuggest.app.viewmodel.ResultsViewModel
import com.hashtagsuggest.data.model.user.InstagramUser
import com.hashtagsuggest.data.model.user.UserFilters
import com.hashtagsuggest.ui.theme.RatioExcellent
import com.hashtagsuggest.ui.theme.RatioGood
import com.hashtagsuggest.ui.theme.RatioPoor

/**
 * Schermata dei risultati con lista utenti e filtri.
 * 
 * @param viewModel ViewModel per la gestione dei risultati
 * @param onNavigateBack Callback per tornare indietro
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    viewModel: ResultsViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    
    var showSortMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Risultati (${state.filteredUsers.size})") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    // Toggle view mode
                    IconButton(onClick = { viewModel.toggleViewMode() }) {
                        Icon(
                            if (state.viewMode == ResultsViewModel.ViewMode.LIST) 
                                Icons.Default.GridView 
                            else 
                                Icons.Default.List,
                            contentDescription = "Cambia vista"
                        )
                    }
                    
                    // Sort
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Default.Sort, contentDescription = "Ordina")
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Ratio (decrescente)") },
                            onClick = {
                                viewModel.setSortType(ResultsViewModel.SortType.RATIO_DESC)
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Followers (decrescente)") },
                            onClick = {
                                viewModel.setSortType(ResultsViewModel.SortType.FOLLOWERS_DESC)
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ultimo post (recente)") },
                            onClick = {
                                viewModel.setSortType(ResultsViewModel.SortType.LAST_POST_RECENT)
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Username (A-Z)") },
                            onClick = {
                                viewModel.setSortType(ResultsViewModel.SortType.USERNAME_ASC)
                                showSortMenu = false
                            }
                        )
                    }
                    
                    // Filters
                    BadgedBox(
                        badge = {
                            // Mostra badge se filtri attivi
                        }
                    ) {
                        IconButton(onClick = { viewModel.showFiltersDialog() }) {
                            Icon(Icons.Default.FilterList, contentDescription = "Filtri")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.filteredUsers.isEmpty()) {
                EmptyResultsView()
            } else {
                when (state.viewMode) {
                    ResultsViewModel.ViewMode.LIST -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            items(state.filteredUsers, key = { it.id }) { user ->
                                UserListItem(
                                    user = user,
                                    onOpenProfile = {
                                        val intent = viewModel.openInstagramProfile(user.username)
                                        context.startActivity(intent)
                                    },
                                    ratioColor = viewModel.getRatioColor(user.getFollowbackRatio())
                                )
                            }
                        }
                    }
                    ResultsViewModel.ViewMode.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            items(state.filteredUsers, key = { it.id }) { user ->
                                UserGridItem(
                                    user = user,
                                    onOpenProfile = {
                                        val intent = viewModel.openInstagramProfile(user.username)
                                        context.startActivity(intent)
                                    },
                                    ratioColor = viewModel.getRatioColor(user.getFollowbackRatio())
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog filtri
    if (state.showFiltersDialog) {
        FiltersDialog(
            filters = state.filters,
            onFiltersChange = viewModel::updateFilters,
            onDismiss = viewModel::hideFiltersDialog
        )
    }
}

@Composable
private fun UserListItem(
    user: InstagramUser,
    onOpenProfile: () -> Unit,
    ratioColor: ResultsViewModel.RatioColor
) {
    val badgeColor = when (ratioColor) {
        ResultsViewModel.RatioColor.EXCELLENT -> RatioExcellent
        ResultsViewModel.RatioColor.GOOD -> RatioGood
        ResultsViewModel.RatioColor.POOR -> RatioPoor
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Foto profilo
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(user.profilePicUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "@${user.username}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    
                    // Badge ratio
                    Badge(
                        containerColor = badgeColor,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            text = "${(user.getFollowbackRatio() * 100).toInt()}%",
                            color = androidx.compose.ui.graphics.Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                
                if (user.fullName.isNotBlank()) {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${user.getFormattedFollowers()} follower",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "${user.getFormattedFollowing()} following",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                
                user.getDaysSinceLastPost()?.let { days ->
                    Text(
                        text = "Ultimo post: $days giorni fa",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onOpenProfile) {
                Icon(
                    Icons.Default.OpenInNew,
                    contentDescription = "Apri profilo",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun UserGridItem(
    user: InstagramUser,
    onOpenProfile: () -> Unit,
    ratioColor: ResultsViewModel.RatioColor
) {
    val badgeColor = when (ratioColor) {
        ResultsViewModel.RatioColor.EXCELLENT -> RatioExcellent
        ResultsViewModel.RatioColor.GOOD -> RatioGood
        ResultsViewModel.RatioColor.POOR -> RatioPoor
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onOpenProfile
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Foto profilo
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(user.profilePicUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "@${user.username}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Badge ratio
            Badge(containerColor = badgeColor) {
                Text(
                    text = "${(user.getFollowbackRatio() * 100).toInt()}%",
                    color = androidx.compose.ui.graphics.Color.White,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${user.getFormattedFollowers()} follower",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun EmptyResultsView() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Nessun risultato",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Prova a modificare i filtri per vedere più risultati",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FiltersDialog(
    filters: UserFilters,
    onFiltersChange: (UserFilters) -> Unit,
    onDismiss: () -> Unit
) {
    var localFilters by remember { mutableStateOf(filters) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filtri") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Min followers
                Column {
                    Text("Min Followers: ${localFilters.minFollowers}")
                    Slider(
                        value = localFilters.minFollowers.toFloat(),
                        onValueChange = { 
                            localFilters = localFilters.copy(minFollowers = it.toInt()) 
                        },
                        valueRange = 0f..10000f,
                        steps = 20
                    )
                }

                // Max following
                Column {
                    Text("Max Following: ${localFilters.maxFollowing}")
                    Slider(
                        value = localFilters.maxFollowing.toFloat(),
                        onValueChange = { 
                            localFilters = localFilters.copy(maxFollowing = it.toInt()) 
                        },
                        valueRange = 100f..10000f,
                        steps = 20
                    )
                }

                // Min ratio
                Column {
                    Text("Min Ratio: ${(localFilters.minRatio * 100).toInt()}%")
                    Slider(
                        value = localFilters.minRatio,
                        onValueChange = { 
                            localFilters = localFilters.copy(minRatio = it) 
                        },
                        valueRange = 0f..1f,
                        steps = 10
                    )
                }

                // Max days last post
                Column {
                    Text("Max giorni ultimo post: ${localFilters.maxDaysLastPost}")
                    Slider(
                        value = localFilters.maxDaysLastPost.toFloat(),
                        onValueChange = { 
                            localFilters = localFilters.copy(maxDaysLastPost = it.toInt()) 
                        },
                        valueRange = 1f..60f,
                        steps = 20
                    )
                }

                // Exclude business
                FilterChip(
                    selected = localFilters.excludeBusiness,
                    onClick = { 
                        localFilters = localFilters.copy(excludeBusiness = !localFilters.excludeBusiness) 
                    },
                    label = { Text("Escludi Business") }
                )

                // Exclude verified
                FilterChip(
                    selected = localFilters.excludeVerified,
                    onClick = { 
                        localFilters = localFilters.copy(excludeVerified = !localFilters.excludeVerified) 
                    },
                    label = { Text("Escludi Verificati") }
                )
            }
        },
        confirmButton = {
            Button(onClick = { onFiltersChange(localFilters) }) {
                Text("Applica")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annulla")
            }
        }
    )
}
