package com.example.model

import kotlin.math.abs

sealed class HomeGridItem {
    abstract val id: String
    abstract val page: Int
    abstract val col: Int
    abstract val row: Int

    data class AppCell(
        val app: InstalledApp,
        override val page: Int,
        override val col: Int,
        override val row: Int
    ) : HomeGridItem() {
        override val id: String get() = "app_${app.packageName}"
    }

    data class FolderCell(
        val folder: HomeFolder,
        val memberApps: List<InstalledApp>,
        override val page: Int,
        override val col: Int,
        override val row: Int
    ) : HomeGridItem() {
        override val id: String get() = "folder_${folder.id}"
    }
}

data class GridCoord(val col: Int, val row: Int)

object HomeGridEngine {

    /**
     * Computes all cells occupied by grid-integrated widgets on [page].
     */
    fun widgetOccupiedCells(
        page: Int,
        columns: Int,
        rows: Int,
        widgets: List<HostedWidgetRecord>
    ): Set<GridCoord> {
        val safeCols = columns.coerceIn(3, 6)
        val safeRows = rows.coerceIn(3, 7)
        val set = mutableSetOf<GridCoord>()
        widgets.filter { it.page == page }.forEach { w ->
            val startC = w.gridCol.coerceIn(0, safeCols - 1)
            val startR = w.gridRow.coerceIn(0, safeRows - 1)
            val cSpan = w.colSpan.coerceIn(1, safeCols - startC)
            val rSpan = w.rowSpan.coerceIn(1, safeRows - startR)
            for (r in startR until (startR + rSpan)) {
                for (c in startC until (startC + cSpan)) {
                    set.add(GridCoord(c, r))
                }
            }
        }
        return set
    }

    /**
     * Resolves all items placed on [page] into collision-free cells within [columns] x [rows],
     * respecting grid-integrated widgets so icons never overlap widgets.
     */
    fun resolvePageItems(
        page: Int,
        columns: Int,
        rows: Int,
        placements: List<HomeAppPlacement>,
        folders: List<HomeFolder>,
        appsByPackage: Map<String, InstalledApp>,
        widgets: List<HostedWidgetRecord> = emptyList()
    ): List<HomeGridItem> {
        val safeCols = columns.coerceIn(3, 6)
        val safeRows = rows.coerceIn(3, 7)
        val occupied = widgetOccupiedCells(page, safeCols, safeRows, widgets).toMutableSet()
        val result = mutableListOf<HomeGridItem>()

        folders.filter { it.page == page }.forEach { folder ->
            val members = folder.packageNames.mapNotNull { appsByPackage[it] }
            if (members.isEmpty()) return@forEach
            val target = GridCoord(
                col = folder.gridCol.coerceIn(0, safeCols - 1),
                row = folder.gridRow.coerceIn(0, safeRows - 1)
            )
            val resolved = if (!occupied.contains(target)) {
                target
            } else {
                findNearestEmptyCell(target.col, target.row, safeCols, safeRows, occupied) ?: return@forEach
            }
            occupied.add(resolved)
            result.add(HomeGridItem.FolderCell(folder, members, page, resolved.col, resolved.row))
        }

        val folderPkgs = folders.flatMap { it.packageNames }.toSet()
        placements.filter { it.page == page && !folderPkgs.contains(it.packageName) }.forEach { placement ->
            val app = appsByPackage[placement.packageName] ?: return@forEach
            val target = GridCoord(
                col = placement.gridCol.coerceIn(0, safeCols - 1),
                row = placement.gridRow.coerceIn(0, safeRows - 1)
            )
            val resolved = if (!occupied.contains(target)) {
                target
            } else {
                findNearestEmptyCell(target.col, target.row, safeCols, safeRows, occupied) ?: return@forEach
            }
            occupied.add(resolved)
            result.add(HomeGridItem.AppCell(app, page, resolved.col, resolved.row))
        }

        return result
    }

    fun findNearestEmptyCell(
        targetCol: Int,
        targetRow: Int,
        columns: Int,
        rows: Int,
        occupied: Set<GridCoord>,
        preferBottom: Boolean = false
    ): GridCoord? {
        val safeCols = columns.coerceIn(3, 6)
        val safeRows = rows.coerceIn(3, 7)
        var best: GridCoord? = null
        var bestScore = Int.MAX_VALUE
        for (r in 0 until safeRows) {
            for (c in 0 until safeCols) {
                val coord = GridCoord(c, r)
                if (occupied.contains(coord)) continue
                val dist = abs(c - targetCol) + abs(r - targetRow)
                val tieBreaker = if (preferBottom) (safeRows - 1 - r) * 10 + c else r * 10 + c
                val score = dist * 100 + tieBreaker
                if (score < bestScore) {
                    bestScore = score
                    best = coord
                }
            }
        }
        return best
    }

    fun findNextOpenCell(
        page: Int,
        columns: Int,
        rows: Int,
        placements: List<HomeAppPlacement>,
        folders: List<HomeFolder>,
        widgets: List<HostedWidgetRecord> = emptyList(),
        preferBottom: Boolean = true
    ): GridCoord? {
        val safeCols = columns.coerceIn(3, 6)
        val safeRows = rows.coerceIn(3, 7)
        val occupied = widgetOccupiedCells(page, safeCols, safeRows, widgets).toMutableSet()
        placements.filter { it.page == page }.forEach {
            occupied.add(GridCoord(it.gridCol.coerceIn(0, safeCols - 1), it.gridRow.coerceIn(0, safeRows - 1)))
        }
        folders.filter { it.page == page }.forEach {
            occupied.add(GridCoord(it.gridCol.coerceIn(0, safeCols - 1), it.gridRow.coerceIn(0, safeRows - 1)))
        }
        val rowOrder = if (preferBottom) (safeRows - 1 downTo 0) else (0 until safeRows)
        for (r in rowOrder) {
            for (c in 0 until safeCols) {
                val coord = GridCoord(c, r)
                if (!occupied.contains(coord)) return coord
            }
        }
        return null
    }

    /**
     * Finds the best top-left origin for a new widget of size [colSpan] x [rowSpan] on [page].
     */
    fun findWidgetOrigin(
        page: Int,
        columns: Int,
        rows: Int,
        colSpan: Int,
        rowSpan: Int,
        placements: List<HomeAppPlacement>,
        folders: List<HomeFolder>,
        widgets: List<HostedWidgetRecord>
    ): GridCoord {
        val safeCols = columns.coerceIn(3, 6)
        val safeRows = rows.coerceIn(3, 7)
        val cSpan = colSpan.coerceIn(1, safeCols)
        val rSpan = rowSpan.coerceIn(1, safeRows)
        val occupied = widgetOccupiedCells(page, safeCols, safeRows, widgets).toMutableSet()
        placements.filter { it.page == page }.forEach {
            occupied.add(GridCoord(it.gridCol.coerceIn(0, safeCols - 1), it.gridRow.coerceIn(0, safeRows - 1)))
        }
        folders.filter { it.page == page }.forEach {
            occupied.add(GridCoord(it.gridCol.coerceIn(0, safeCols - 1), it.gridRow.coerceIn(0, safeRows - 1)))
        }
        for (r in 0..(safeRows - rSpan)) {
            for (c in 0..(safeCols - cSpan)) {
                var fits = true
                outer@ for (dr in 0 until rSpan) {
                    for (dc in 0 until cSpan) {
                        if (occupied.contains(GridCoord(c + dc, r + dr))) {
                            fits = false
                            break@outer
                        }
                    }
                }
                if (fits) return GridCoord(c, r)
            }
        }
        return GridCoord(0, 0)
    }

    fun moveAppToCell(
        packageName: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        columns: Int,
        rows: Int,
        placements: List<HomeAppPlacement>,
        folders: List<HomeFolder>,
        widgets: List<HostedWidgetRecord> = emptyList()
    ): Pair<List<HomeAppPlacement>, List<HomeFolder>> {
        val safeCols = columns.coerceIn(3, 6)
        val safeRows = rows.coerceIn(3, 7)
        val col = targetCol.coerceIn(0, safeCols - 1)
        val row = targetRow.coerceIn(0, safeRows - 1)

        val widgetCells = widgetOccupiedCells(targetPage, safeCols, safeRows, widgets)
        if (widgetCells.contains(GridCoord(col, row))) {
            return placements to folders
        }

        val current = placements.firstOrNull { it.packageName == packageName }
        val updatedPlacements = placements.toMutableList()
        val updatedFolders = folders.toMutableList()

        val occupyingAppIdx = updatedPlacements.indexOfFirst {
            it.packageName != packageName && it.page == targetPage && it.gridCol == col && it.gridRow == row
        }
        val occupyingFolderIdx = updatedFolders.indexOfFirst {
            it.page == targetPage && it.gridCol == col && it.gridRow == row
        }

        if (occupyingAppIdx >= 0) {
            val other = updatedPlacements[occupyingAppIdx]
            if (current != null) {
                updatedPlacements[occupyingAppIdx] = other.copy(
                    page = current.page,
                    gridCol = current.gridCol,
                    gridRow = current.gridRow
                )
            } else {
                val fallback = findNextOpenCell(targetPage, safeCols, safeRows, updatedPlacements, updatedFolders, widgets)
                if (fallback != null) {
                    updatedPlacements[occupyingAppIdx] = other.copy(gridCol = fallback.col, gridRow = fallback.row)
                }
            }
        } else if (occupyingFolderIdx >= 0) {
            val otherFolder = updatedFolders[occupyingFolderIdx]
            if (current != null) {
                updatedFolders[occupyingFolderIdx] = otherFolder.copy(
                    page = current.page,
                    gridCol = current.gridCol,
                    gridRow = current.gridRow
                )
            } else {
                val fallback = findNextOpenCell(targetPage, safeCols, safeRows, updatedPlacements, updatedFolders, widgets)
                if (fallback != null) {
                    updatedFolders[occupyingFolderIdx] = otherFolder.copy(gridCol = fallback.col, gridRow = fallback.row)
                }
            }
        }

        val selfIdx = updatedPlacements.indexOfFirst { it.packageName == packageName }
        val newEntry = HomeAppPlacement(packageName = packageName, page = targetPage, gridCol = col, gridRow = row)
        if (selfIdx >= 0) {
            updatedPlacements[selfIdx] = newEntry
        } else {
            updatedPlacements.add(newEntry)
        }

        return updatedPlacements to updatedFolders
    }

    fun moveFolderToCell(
        folderId: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        columns: Int,
        rows: Int,
        placements: List<HomeAppPlacement>,
        folders: List<HomeFolder>,
        widgets: List<HostedWidgetRecord> = emptyList()
    ): Pair<List<HomeAppPlacement>, List<HomeFolder>> {
        val safeCols = columns.coerceIn(3, 6)
        val safeRows = rows.coerceIn(3, 7)
        val col = targetCol.coerceIn(0, safeCols - 1)
        val row = targetRow.coerceIn(0, safeRows - 1)

        val widgetCells = widgetOccupiedCells(targetPage, safeCols, safeRows, widgets)
        if (widgetCells.contains(GridCoord(col, row))) {
            return placements to folders
        }

        val selfIdx = folders.indexOfFirst { it.id == folderId }
        if (selfIdx < 0) return placements to folders
        val current = folders[selfIdx]

        val updatedPlacements = placements.toMutableList()
        val updatedFolders = folders.toMutableList()

        val occupyingAppIdx = updatedPlacements.indexOfFirst {
            it.page == targetPage && it.gridCol == col && it.gridRow == row
        }
        val occupyingFolderIdx = updatedFolders.indexOfFirst {
            it.id != folderId && it.page == targetPage && it.gridCol == col && it.gridRow == row
        }

        if (occupyingAppIdx >= 0) {
            val other = updatedPlacements[occupyingAppIdx]
            updatedPlacements[occupyingAppIdx] = other.copy(
                page = current.page,
                gridCol = current.gridCol,
                gridRow = current.gridRow
            )
        } else if (occupyingFolderIdx >= 0) {
            val other = updatedFolders[occupyingFolderIdx]
            updatedFolders[occupyingFolderIdx] = other.copy(
                page = current.page,
                gridCol = current.gridCol,
                gridRow = current.gridRow
            )
        }

        updatedFolders[selfIdx] = current.copy(page = targetPage, gridCol = col, gridRow = row)
        return updatedPlacements to updatedFolders
    }

    fun alignPageToBottomRows(
        page: Int,
        columns: Int,
        rows: Int,
        placements: List<HomeAppPlacement>,
        folders: List<HomeFolder>,
        widgets: List<HostedWidgetRecord> = emptyList()
    ): Pair<List<HomeAppPlacement>, List<HomeFolder>> {
        val safeCols = columns.coerceIn(3, 6)
        val safeRows = rows.coerceIn(3, 7)
        val pageFolders = folders.filter { it.page == page }
        val pageApps = placements.filter { it.page == page }
        val total = pageFolders.size + pageApps.size
        if (total == 0) return placements to folders

        val widgetCells = widgetOccupiedCells(page, safeCols, safeRows, widgets)
        val availableSlots = mutableListOf<GridCoord>()
        for (r in safeRows - 1 downTo 0) {
            for (c in 0 until safeCols) {
                val coord = GridCoord(c, r)
                if (!widgetCells.contains(coord)) availableSlots.add(coord)
            }
        }
        // Order slots bottom-most rows first, reading left-to-right within each row top-to-bottom
        val selectedSlots = availableSlots.take(total).sortedWith(compareBy<GridCoord> { it.row }.thenBy { it.col })
        if (selectedSlots.isEmpty()) return placements to folders

        val updatedFolders = folders.toMutableList()
        val updatedPlacements = placements.toMutableList()

        var idx = 0
        pageFolders.forEach { folder ->
            val slot = selectedSlots.getOrElse(idx) { selectedSlots.last() }
            val fIdx = updatedFolders.indexOfFirst { it.id == folder.id }
            if (fIdx >= 0) updatedFolders[fIdx] = updatedFolders[fIdx].copy(gridCol = slot.col, gridRow = slot.row)
            idx++
        }
        pageApps.forEach { app ->
            val slot = selectedSlots.getOrElse(idx) { selectedSlots.last() }
            val aIdx = updatedPlacements.indexOfFirst { it.packageName == app.packageName }
            if (aIdx >= 0) updatedPlacements[aIdx] = updatedPlacements[aIdx].copy(gridCol = slot.col, gridRow = slot.row)
            idx++
        }
        return updatedPlacements to updatedFolders
    }
}
