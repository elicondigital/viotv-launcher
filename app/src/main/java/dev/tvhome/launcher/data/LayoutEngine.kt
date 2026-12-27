package dev.tvhome.launcher.data

object LayoutEngine {
    fun defaults(use24HourClock: Boolean = false): LayoutState {
        return LayoutState(
            rows = DefaultRows.builtIn,
            assignments = emptyMap(),
            order = emptyMap(),
            hidden = emptySet(),
            use24HourClock = use24HourClock,
        )
    }

    fun resolveRowId(state: LayoutState, app: AppRecord): String {
        val assigned = state.assignments[app.packageName]
        if (assigned != null && state.rows.any { it.id == assigned }) {
            return assigned
        }
        return if (state.rows.any { it.id == app.autoRowId }) {
            app.autoRowId
        } else {
            DefaultRows.OTHER
        }
    }

    fun visibleRows(state: LayoutState, apps: List<AppRecord>): List<VisibleRow> {
        val visibleApps = apps.filter { it.packageName !in state.hidden }
        return state.rows.mapNotNull { row ->
            val rowApps = visibleApps.filter { resolveRowId(state, it) == row.id }
            val ordered = sortApps(state, row.id, rowApps)
            if (ordered.isEmpty()) null else VisibleRow(row, ordered)
        }
    }

    fun sortApps(state: LayoutState, rowId: String, apps: List<AppRecord>): List<AppRecord> {
        val customOrder = state.order[rowId]
        if (customOrder.isNullOrEmpty()) {
            return apps.sortedBy { it.label.lowercase() }
        }
        val byPackage = apps.associateBy { it.packageName }
        val ordered = customOrder.mapNotNull { byPackage[it] }
        val remaining = apps
            .filter { it.packageName !in customOrder }
            .sortedBy { it.label.lowercase() }
        return ordered + remaining
    }

    fun moveLeft(state: LayoutState, apps: List<AppRecord>, packageName: String): LayoutState {
        return moveBy(state, apps, packageName, delta = -1)
    }

    fun moveRight(state: LayoutState, apps: List<AppRecord>, packageName: String): LayoutState {
        return moveBy(state, apps, packageName, delta = 1)
    }

    fun moveToRow(state: LayoutState, packageName: String, rowId: String): LayoutState {
        if (state.rows.none { it.id == rowId }) return state
        val assignments = state.assignments.toMutableMap()
        assignments[packageName] = rowId
        val order = state.order.mapValues { (_, packages) ->
            packages.filterNot { it == packageName }
        }.toMutableMap()
        val targetOrder = (order[rowId] ?: emptyList()).toMutableList()
        if (packageName !in targetOrder) {
            targetOrder.add(packageName)
        }
        order[rowId] = targetOrder
        return state.copy(assignments = assignments, order = order)
    }

    fun hide(state: LayoutState, packageName: String): LayoutState {
        return state.copy(hidden = state.hidden + packageName)
    }

    fun unhide(state: LayoutState, packageName: String): LayoutState {
        return state.copy(hidden = state.hidden - packageName)
    }

    fun moveRow(state: LayoutState, rowId: String, delta: Int): LayoutState {
        val index = state.rows.indexOfFirst { it.id == rowId }
        if (index < 0) return state
        val target = index + delta
        if (target !in state.rows.indices) return state
        val rows = state.rows.toMutableList()
        val row = rows.removeAt(index)
        rows.add(target, row)
        return state.copy(rows = rows)
    }

    fun renameRow(state: LayoutState, rowId: String, title: String): LayoutState {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return state
        return state.copy(
            rows = state.rows.map { row ->
                if (row.id == rowId) row.copy(title = trimmed) else row
            },
        )
    }

    fun createRow(state: LayoutState, title: String, id: String): LayoutState {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return state
        if (state.rows.any { it.id == id }) return state
        return state.copy(rows = state.rows + RowDef(id = id, title = trimmed, builtIn = false))
    }

    fun deleteRow(state: LayoutState, rowId: String): LayoutState {
        val row = state.rows.find { it.id == rowId } ?: return state
        if (row.builtIn) return state
        val assignments = state.assignments.filterValues { it != rowId }
        val order = state.order.toMutableMap().apply { remove(rowId) }
        return state.copy(
            rows = state.rows.filterNot { it.id == rowId },
            assignments = assignments,
            order = order,
        )
    }

    fun resetLayout(state: LayoutState): LayoutState {
        return defaults(use24HourClock = state.use24HourClock)
    }

    fun setUse24HourClock(state: LayoutState, use24HourClock: Boolean): LayoutState {
        return state.copy(use24HourClock = use24HourClock)
    }

    fun prune(state: LayoutState, installedPackages: Set<String>): LayoutState {
        return state.copy(
            assignments = state.assignments.filterKeys { it in installedPackages },
            hidden = state.hidden.filter { it in installedPackages }.toSet(),
            order = state.order.mapValues { (_, packages) ->
                packages.filter { it in installedPackages }
            },
        )
    }

    /**
     * Inserts any missing built-in rows at their default relative position.
     * Used when upgrading from v1 so the new TV row appears first without
     * rewriting a user's custom row order.
     */
    fun ensureBuiltInRows(state: LayoutState): LayoutState {
        val rows = state.rows.toMutableList()
        DefaultRows.builtIn.forEachIndexed { defaultIndex, builtIn ->
            if (rows.none { it.id == builtIn.id }) {
                val laterIds = DefaultRows.builtIn.drop(defaultIndex + 1).map { it.id }.toSet()
                val insertAt = rows.indexOfFirst { it.id in laterIds }.let { index ->
                    if (index < 0) rows.size else index
                }
                rows.add(insertAt, builtIn)
            }
        }
        return if (rows == state.rows) state else state.copy(rows = rows)
    }

    private fun moveBy(
        state: LayoutState,
        apps: List<AppRecord>,
        packageName: String,
        delta: Int,
    ): LayoutState {
        val app = apps.find { it.packageName == packageName } ?: return state
        val rowId = resolveRowId(state, app)
        val rowApps = visibleRows(state, apps).find { it.row.id == rowId }?.apps ?: return state
        val index = rowApps.indexOfFirst { it.packageName == packageName }
        if (index < 0) return state
        val target = index + delta
        if (target !in rowApps.indices) return state
        val packages = rowApps.map { it.packageName }.toMutableList()
        val moved = packages.removeAt(index)
        packages.add(target, moved)
        return state.copy(order = state.order + (rowId to packages))
    }
}
