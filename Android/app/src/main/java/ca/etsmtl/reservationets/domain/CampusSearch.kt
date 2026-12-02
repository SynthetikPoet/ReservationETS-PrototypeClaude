package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Campus
import ca.etsmtl.reservationets.domain.model.Room

import java.text.Normalizer
import java.util.Locale

/**
 * Responsibility: one line of the search suggestions: a room or a building.
 */
sealed interface SearchResult {
    /**
     * Responsibility: a room found by id, number or kind.
     * @property room The room.
     */
    data class RoomResult(val room: Room) : SearchResult

    /**
     * Responsibility: a building found by name.
     * @property building The building.
     */
    data class BuildingResult(val building: Building) : SearchResult
}

/**
 * Responsibility: find rooms and buildings from what the user types ("B-2504", "2504", "biblio", "labo").
 */
object CampusSearch {
    private const val SCORE_EXACT = 0
    private const val SCORE_PREFIX = 1
    private const val SCORE_BUILDING = 2
    private const val SCORE_CONTAINS = 3
    private const val SCORE_KIND = 4

    private val ACCENTS = Regex("\\p{Mn}+")
    private val NOT_ALPHANUMERIC = Regex("[^a-z0-9]")
    private val SPACES = Regex("\\s+")

    /**
     * Searches the campus.
     * @param campus The static data.
     * @param query What the user typed.
     * @param limit Most results to return.
     * @return The results, best first (empty for a blank query).
     */
    fun search(campus: Campus, query: String, limit: Int): List<SearchResult> {
        val text = normalizeText(query)
        if (text.isEmpty())
            return emptyList()
        val compact = compact(query)

        val scored = ArrayList<Pair<Int, SearchResult>>()
        for (building in campus.buildings) {
            val score = scoreBuilding(building, text)
            if (score != null) {
                scored.add(score to SearchResult.BuildingResult(building))
            }
        }
        for (room in campus.rooms) {
            val score = scoreRoom(room, text, compact)
            if (score != null) {
                scored.add(score to SearchResult.RoomResult(room))
            }
        }

        return scored
            .sortedWith(compareBy<Pair<Int, SearchResult>> { it.first }.thenBy { sortKey(it.second) })
            .take(limit)
            .map { it.second }
    }

    /**
     * Finds the one room the user means, to jump to it directly.
     * @param campus The static data.
     * @param query What the user typed.
     * @return The room whose id or number matches exactly, or null when there is none or several.
     */
    fun findExactRoom(campus: Campus, query: String): Room? {
        val compact = compact(query)
        if (compact.isEmpty())
            return null
        val matches = campus.rooms.filter { compact(it.id) == compact || it.number == compact }
        return matches.singleOrNull()
    }

    private fun scoreBuilding(building: Building, text: String): Int? {
        val name = normalizeText(building.name)
        val shortName = normalizeText(building.shortName)
        if (text == name || text == shortName)
            return SCORE_EXACT
        if (name.contains(text))
            return SCORE_BUILDING
        return null
    }

    private fun scoreRoom(room: Room, text: String, compact: String): Int? {
        val id = compact(room.id)
        if (compact.isNotEmpty()) {
            if (id == compact || room.number == compact)
                return SCORE_EXACT
            if (id.startsWith(compact) || room.number.startsWith(compact))
                return SCORE_PREFIX
            if (id.contains(compact))
                return SCORE_CONTAINS
        }
        if (normalizeText(room.kindLabel).contains(text))
            return SCORE_KIND
        return null
    }

    private fun sortKey(result: SearchResult): String = when (result) {
        is SearchResult.BuildingResult -> result.building.id
        is SearchResult.RoomResult -> result.room.id
    }

    /**
     * Lowercases, removes accents and collapses spaces: "Bibliothèque  " becomes "bibliotheque".
     * @param value The text.
     * @return The normalized text.
     */
    fun normalizeText(value: String): String {
        val decomposed = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return ACCENTS.replace(decomposed, "").replace(SPACES, " ").trim()
    }

    /**
     * Keeps only letters and digits, so "B-2504", "b 2504" and "B2504" compare equal.
     * @param value The text.
     * @return The compact text.
     */
    fun compact(value: String): String = NOT_ALPHANUMERIC.replace(normalizeText(value), "")
}
