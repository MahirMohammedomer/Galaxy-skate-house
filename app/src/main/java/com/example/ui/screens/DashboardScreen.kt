package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppMode
import com.example.model.Rental
import com.example.model.RentalStats
import com.example.ui.components.InventoryOverviewCards
import com.example.ui.components.RentalCard
import com.example.ui.theme.SkateCyan
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    activeRentals: List<Rental>,
    stats: RentalStats,
    currentTime: Long,
    currentMode: AppMode,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onRequestNewRental: () -> Unit,
    onRequestReturn: (Rental) -> Unit,
    onTogglePause: (Rental) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var filterOverdueOnly by remember { mutableStateOf(false) }

    val displayedRentals = remember(activeRentals, filterOverdueOnly, currentTime) {
        if (filterOverdueOnly) {
            activeRentals.filter { it.isOverdue(currentTime) }
        } else {
            activeRentals
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // Summary Metric Cards
            item {
                InventoryOverviewCards(
                    stats = stats,
                    showRevenue = (currentMode == AppMode.ADMIN)
                )
            }

            // Search & Filter Bar
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_search_input"),
                        placeholder = { Text("Search by customer name or skate #...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Filter Chips Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = !filterOverdueOnly,
                            onClick = { filterOverdueOnly = false },
                            label = { Text("All Active (${activeRentals.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SkateCyan,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("filter_all_chip")
                        )

                        val overdueCount = activeRentals.count { it.isOverdue(currentTime) }
                        FilterChip(
                            selected = filterOverdueOnly,
                            onClick = { filterOverdueOnly = true },
                            label = { Text("Overdue ($overdueCount)") },
                            leadingIcon = if (overdueCount > 0) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (filterOverdueOnly) Color.White else StatusOverdue
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StatusOverdue,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("filter_overdue_chip")
                        )
                    }
                }
            }

            // Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (filterOverdueOnly) "Overdue Sessions" else "Active Sessions",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    )

                    Text(
                        text = "${displayedRentals.size} rented",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            // Active Rentals List
            if (displayedRentals.isEmpty()) {
                item {
                    EmptyActiveState(
                        isFiltered = filterOverdueOnly || searchQuery.isNotEmpty(),
                        currentMode = currentMode,
                        onRequestNewRental = onRequestNewRental
                    )
                }
            } else {
                items(
                    items = displayedRentals,
                    key = { it.id }
                ) { rental ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        RentalCard(
                            rental = rental,
                            currentTime = currentTime,
                            currentMode = currentMode,
                            onRequestReturn = onRequestReturn,
                            onTogglePause = onTogglePause
                        )
                    }
                }
            }
        }

        // Floating Action Button for Staff Mode
        if (currentMode == AppMode.STAFF) {
            ExtendedFloatingActionButton(
                onClick = onRequestNewRental,
                containerColor = SkateCyan,
                contentColor = Color.White,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Rental"
                    )
                },
                text = {
                    Text(
                        text = "New Rental",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("new_rental_fab")
            )
        }
    }
}

@Composable
fun EmptyActiveState(
    isFiltered: Boolean,
    currentMode: AppMode,
    onRequestNewRental: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SkateCyan.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsRun,
                    contentDescription = null,
                    tint = SkateCyan,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (isFiltered) "No matching active rentals" else "No active skate rentals",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isFiltered) {
                    "Try adjusting your search terms or filter."
                } else {
                    "All skates are in the rack and ready to go!"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!isFiltered && currentMode == AppMode.STAFF) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onRequestNewRental,
                    colors = ButtonDefaults.buttonColors(containerColor = SkateCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("start_first_rental_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Start First Rental",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
