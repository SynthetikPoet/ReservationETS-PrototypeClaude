package ca.etsmtl.reservationets.ui.home

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.AreaSummary
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.FilterSelection
import ca.etsmtl.reservationets.domain.RoomFilters
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.SearchResult
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.ui.common.AlertPill
import ca.etsmtl.reservationets.ui.common.CampusMap
import ca.etsmtl.reservationets.ui.common.CrowdingBadge
import ca.etsmtl.reservationets.ui.common.SeatMeter
import ca.etsmtl.reservationets.ui.common.Tile
import ca.etsmtl.reservationets.ui.common.MAX_CONTENT_WIDTH
import ca.etsmtl.reservationets.ui.common.MIN_TOUCH_TARGET
import ca.etsmtl.reservationets.ui.common.RoomRow
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.common.SectionTitle
import ca.etsmtl.reservationets.ui.common.StatusPill
import ca.etsmtl.reservationets.ui.common.Stepper
import ca.etsmtl.reservationets.ui.common.UpdateBar
import ca.etsmtl.reservationets.ui.common.WIDE_LAYOUT_MIN_WIDTH
import ca.etsmtl.reservationets.ui.common.noiseLabel
import ca.etsmtl.reservationets.ui.common.roomCrowding
import ca.etsmtl.reservationets.ui.common.shortStatus
import ca.etsmtl.reservationets.ui.theme.AppTheme
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Rooms shown in the filter results before "Afficher les N salles". */
private const val MATCHING_PREVIEW = 5

/** Width of the crowding color bar on the left edge of a building tile. */
private val CROWDING_BAR_WIDTH = 6.dp

/** Width of the mini-map column on wide screens. */
private val MAP_COLUMN_WIDTH = 340.dp

/** Smallest width of a building card; the grid puts as many columns as fit. */
private val BUILDING_CARD_MIN_WIDTH = 300.dp

/**
 * Shows the home screen: search, live update time, filters, favorites and one card per building (plus the
 * campus mini-map beside the cards on wide screens).
 * @param container The repositories.
 * @param onOpenBuilding Opens a building.
 * @param onOpenRoom Opens a room.
 * @param onOpenAlerts Opens the alert list.
 */
@Composable
fun HomeScreen(
        container: AppContainer,
        onOpenBuilding: (String) -> Unit,
        onOpenRoom: (String) -> Unit,
        onOpenAlerts: () -> Unit) {
    // Factory Method pattern: the lambda is the ViewModelProvider.Factory; it runs only when this screen
    // has no ViewModel yet, so the state survives a rotation. MVVM: this composable is the View.
    val viewModel: HomeViewModel = viewModel { HomeViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val alertCount = state.snapshot.activeAlerts.size

    ScreenScaffold(
            title = stringResource(R.string.app_name),
            breadcrumb = emptyList(),
            onBack = null,
            actions = {
                IconButton(onClick = onOpenAlerts) {
                    BadgedBox(badge = { if (alertCount > 0) Badge { Text(alertCount.toString()) } }) {
                        Icon(
                                Icons.Filled.Notifications,
                                contentDescription = stringResource(R.string.alerts_action_description, alertCount))
                    }
                }
            }) { padding ->
        BoxWithConstraints(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)) {
            val isWide = maxWidth >= WIDE_LAYOUT_MIN_WIDTH
            Row(Modifier.widthIn(max = MAX_CONTENT_WIDTH)) {
                LazyVerticalGrid(
                        columns = GridCells.Adaptive(BUILDING_CARD_MIN_WIDTH),
                        contentPadding = PaddingValues(SCREEN_PADDING),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)) {
                    fullWidth {
                        SearchSection(
                                query = query,
                                results = remember(query) { viewModel.search(query) },
                                onQueryChange = { query = it },
                                onSubmit = { viewModel.exactRoom(query)?.let { onOpenRoom(it.id) } },
                                onOpenRoom = onOpenRoom,
                                onOpenBuilding = onOpenBuilding)
                    }
                    fullWidth { UpdateBar(state.snapshot, onRefresh = viewModel::refresh) }
                    fullWidth { FiltersSection(state.selection, viewModel::updateFilters) }
                    if (!state.selection.isEmpty) {
                        fullWidth { MatchingSection(state.matchingRooms, state.snapshot, onOpenRoom) }
                    }
                    fullWidth { FavoritesSection(state.favorites, state.snapshot, onOpenRoom) }
                    fullWidth { SectionTitle(stringResource(R.string.buildings_title)) }
                    items(state.buildings, key = { it.first.id }) { (building, summary) ->
                        BuildingCard(building, summary, !state.selection.isEmpty) { onOpenBuilding(building.id) }
                    }
                    if (!isWide) {
                        fullWidth { MapSection(state.buildings, onOpenBuilding) }
                    }
                }
                if (isWide) {
                    Column(
                            Modifier
                                .width(MAP_COLUMN_WIDTH)
                                .verticalScroll(rememberScrollState())
                                .padding(top = SCREEN_PADDING, end = SCREEN_PADDING)) {
                        MapSection(state.buildings, onOpenBuilding)
                    }
                }
            }
        }
    }
}

private fun LazyGridScope.fullWidth(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun SearchSection(
        query: String,
        results: List<SearchResult>,
        onQueryChange: (String) -> Unit,
        onSubmit: () -> Unit,
        onOpenRoom: (String) -> Unit,
        onOpenBuilding: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.search_label)) },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.search_clear))
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    focusManager.clearFocus()
                    onSubmit()
                }),
                modifier = Modifier.fillMaxWidth())

        if (query.isBlank())
            return@Column
        Tile(Modifier.fillMaxWidth()) {
          Column {
            if (results.isEmpty()) {
                Text(
                        text = stringResource(R.string.search_no_result, query.trim()),
                        modifier = Modifier.padding(SCREEN_PADDING))
            }
            results.forEachIndexed { index, result ->
                if (index > 0) {
                    HorizontalDivider()
                }
                when (result) {
                    is SearchResult.RoomResult -> SearchRow(
                            title = result.room.id,
                            subtitle = result.room.kindLabel,
                            onClick = { onOpenRoom(result.room.id) })
                    is SearchResult.BuildingResult -> SearchRow(
                            title = result.building.name,
                            subtitle = stringResource(R.string.search_building_result),
                            onClick = { onOpenBuilding(result.building.id) })
                }
            }
          }
        }
    }
}

@Composable
private fun SearchRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MIN_TOUCH_TARGET)
                .clickable(onClick = onClick)
                .padding(horizontal = SCREEN_PADDING, vertical = 8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ReservationEtsTheme.extended.inkSoft)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiltersSection(selection: FilterSelection, onChange: ((FilterSelection) -> FilterSelection) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(R.string.filters_title))
        // on a narrow screen the chips wrap; without a vertical gap the rows of chips touch each other
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterToggle(stringResource(R.string.filter_alone), selection.isAlone) {
                onChange { it.copy(isAlone = !it.isAlone) }
            }
            FilterToggle(stringResource(R.string.filter_quiet), selection.isQuiet) {
                onChange { it.copy(isQuiet = !it.isQuiet) }
            }
            FilterToggle(stringResource(R.string.filter_team, selection.teamSize), selection.isTeam) {
                onChange { it.copy(isTeam = !it.isTeam) }
            }
            FilterToggle(stringResource(R.string.filter_outlets), selection.isOutlets) {
                onChange { it.copy(isOutlets = !it.isOutlets) }
            }
        }

        if (selection.isTeam) {
            // label and stepper need about 350 dp side by side; on a narrower screen the stepper goes below
            FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.team_size_label), style = MaterialTheme.typography.bodyMedium)
                Stepper(
                        value = selection.teamSize,
                        range = RoomFilters.MIN_TEAM_SIZE..RoomFilters.MAX_TEAM_SIZE,
                        valueText = stringResource(R.string.team_size_value, selection.teamSize),
                        decreaseDescription = stringResource(R.string.team_size_decrease),
                        increaseDescription = stringResource(R.string.team_size_increase),
                        onChange = { size -> onChange { it.copy(teamSize = size) } })
            }
        }

        // each selected chip says exactly what it guarantees (user 2 was unsure what "Équipe" meant)
        val outletsNeeded = if (selection.isTeam) selection.teamSize else 1
        val explanations = buildList {
            if (selection.isAlone) add(stringResource(R.string.filter_alone_help))
            if (selection.isQuiet) add(stringResource(R.string.filter_quiet_help))
            if (selection.isTeam) add(stringResource(R.string.filter_team_help, selection.teamSize))
            if (selection.isOutlets) add(stringResource(R.string.filter_outlets_help, outletsNeeded))
        }
        for (line in explanations) {
            Text(line, style = MaterialTheme.typography.bodySmall, color = ReservationEtsTheme.extended.inkSoft)
        }
        if (!selection.isEmpty) {
            TextButton(onClick = {
                onChange { FilterSelection(teamSize = it.teamSize) }
            }) {
                Text(stringResource(R.string.filters_clear))
            }
        }
    }
}

@Composable
private fun FilterToggle(label: String, isSelected: Boolean, onClick: () -> Unit) {
    FilterChip(
            selected = isSelected,
            onClick = onClick,
            label = { Text(label, style = MaterialTheme.typography.labelLarge) },
            shape = CircleShape,
            leadingIcon = if (isSelected) {
                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
            } else {
                null
            },
            colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondary),
            border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outline,
                    selectedBorderColor = MaterialTheme.colorScheme.secondary,
                    borderWidth = OutlineWidth,
                    selectedBorderWidth = OutlineWidth),
            modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET))
}

@Composable
private fun MatchingSection(rooms: List<RoomState>, snapshot: CampusSnapshot, onOpenRoom: (String) -> Unit) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Tile(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            SectionTitle(stringResource(R.string.matching_title))
            Text(
                    text = pluralStringResource(R.plurals.matching_rooms, rooms.size, rooms.size),
                    style = MaterialTheme.typography.bodyMedium)
            if (rooms.isEmpty()) {
                Text(
                        text = stringResource(R.string.matching_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ReservationEtsTheme.extended.inkSoft,
                        modifier = Modifier.padding(top = 8.dp))
                return@Column
            }
            val shown = if (isExpanded) rooms else rooms.take(MATCHING_PREVIEW)
            for (room in shown) {
                RoomRow(room, snapshot, onClick = { onOpenRoom(room.room.id) }, showPlace = true)
            }
            if (rooms.size > MATCHING_PREVIEW) {
                TextButton(onClick = { isExpanded = !isExpanded }) {
                    Text(
                            if (isExpanded) {
                                stringResource(R.string.matching_show_less)
                            } else {
                                stringResource(R.string.matching_show_all, rooms.size)
                            })
                }
            }
        }
    }
}

@Composable
private fun FavoritesSection(favorites: List<RoomState>, snapshot: CampusSnapshot, onOpenRoom: (String) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Favorite, contentDescription = null)
            SectionTitle(stringResource(R.string.favorites_title))
        }
        if (favorites.isEmpty()) {
            Text(
                    text = stringResource(R.string.favorites_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ReservationEtsTheme.extended.inkSoft)
            return@Column
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(favorites, key = { it.room.id }) { favorite ->
                FavoriteCard(favorite, snapshot) { onOpenRoom(favorite.room.id) }
            }
        }
    }
}

@Composable
private fun FavoriteCard(state: RoomState, snapshot: CampusSnapshot, onClick: () -> Unit) {
    val colors = if (state.isAvailable) {
        AppTheme.crowdingColor(roomCrowding(state, snapshot.campus.rules))
    } else {
        AppTheme.statusColors.unavailable
    }
    Tile(
            onClick = onClick,
            modifier = Modifier
                .width(200.dp)
                .semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(state.room.id, style = MaterialTheme.typography.headlineMedium)
            Text(state.room.kindLabel, style = MaterialTheme.typography.bodySmall, color = ReservationEtsTheme.extended.inkSoft)
            StatusPill(shortStatus(state), colors.container, colors.onContainer)
            Text(
                    text = "${stringResource(R.string.plan_seats, state.freeSeats)} · ${noiseLabel(state.noiseLevel)}",
                    style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun BuildingCard(building: Building, summary: AreaSummary, hasFilters: Boolean, onClick: () -> Unit) {
    val barColor = AppTheme.crowdingColor(summary.crowding.level).accent
    Tile(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            // the crowding color as a 6 dp bar on the left edge of the tile
            Box(
                    Modifier
                        .width(CROWDING_BAR_WIDTH)
                        .fillMaxHeight()
                        .background(barColor))
            Column(
                    Modifier
                        .weight(1f)
                        .padding(SCREEN_PADDING),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // the name beside it already says the letter, so screen readers skip it
                    Text(
                            text = building.shortName,
                            style = MaterialTheme.typography.displayLarge,
                            maxLines = 1,
                            modifier = Modifier.clearAndSetSemantics {})
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(building.name, style = MaterialTheme.typography.titleMedium)
                        CrowdingBadge(summary.crowding)
                        AlertPill(summary.activeAlerts)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
                SeatMeter(summary.crowding.ratio, summary.crowding.level)
                val countText = if (hasFilters) {
                    pluralStringResource(R.plurals.matching_rooms, summary.matchingCount, summary.matchingCount)
                } else {
                    pluralStringResource(R.plurals.free_rooms, summary.matchingCount, summary.matchingCount)
                }
                Text(
                        text = "$countText ${stringResource(R.string.rooms_out_of, summary.roomCount)}",
                        style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

@Composable
private fun MapSection(buildings: List<Pair<Building, AreaSummary>>, onOpenBuilding: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.LocationOn, contentDescription = null)
            SectionTitle(stringResource(R.string.map_title))
        }
        Box(Modifier.widthIn(max = 480.dp)) {
            CampusMap(buildings, onOpenBuilding)
        }
    }
}
