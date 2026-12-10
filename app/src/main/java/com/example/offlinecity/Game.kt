package com.example.offlinecity

import android.content.Context
import android.content.SharedPreferences

enum class Tile(val label: String, val cost: Int) {
    EMPTY("Bulldoze", 0),
    ROAD("Road", 10),
    HOUSE("House", 50),
    FARM("Farm", 80),
    FACTORY("Factory", 150),
    PARK("Park", 60)
}

/**
 * Pure game logic. Everything is stored locally in SharedPreferences,
 * so the game never needs a network connection.
 */
class Game(context: Context) {

    companion object {
        const val COLS = 9
        const val ROWS = 11
        const val TICK_MS = 2000L
        private const val AWAY_TICK_MS = 10_000L
        private const val MAX_AWAY_TICKS = 60
        val GOALS = intArrayOf(10, 25, 50, 100, 200, 400)
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences("offline_city", Context.MODE_PRIVATE)

    val grid = Array(ROWS) { Array(COLS) { Tile.EMPTY } }
    var money = 300
    var population = 0
    var happiness = 50
    var day = 0
    var foodProduced = 0
    var message = "Tap a tool, then tap the map to build."

    init {
        load()
    }

    fun inBounds(r: Int, c: Int) = r in 0 until ROWS && c in 0 until COLS

    fun isConnected(r: Int, c: Int): Boolean {
        val dirs = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        for (d in dirs) {
            val nr = r + d[0]
            val nc = c + d[1]
            if (inBounds(nr, nc) && grid[nr][nc] == Tile.ROAD) return true
        }
        return false
    }

    fun housingCapacity(): Int {
        var cap = 0
        for (r in 0 until ROWS) for (c in 0 until COLS) {
            if (grid[r][c] == Tile.HOUSE && isConnected(r, c)) cap += 4
        }
        return cap
    }

    fun nextGoal(): Int = GOALS.firstOrNull { it > population } ?: GOALS.last()

    fun place(r: Int, c: Int, tool: Tile) {
        if (!inBounds(r, c)) return
        val current = grid[r][c]
        if (tool == Tile.EMPTY) {
            if (current == Tile.EMPTY) return
            money += current.cost / 2
            grid[r][c] = Tile.EMPTY
            message = "Demolished ${current.label} (+${current.cost / 2})"
        } else {
            if (current != Tile.EMPTY) {
                message = "Tile is occupied. Bulldoze it first."
                return
            }
            if (money < tool.cost) {
                message = "Not enough coins for ${tool.label} (${tool.cost})."
                return
            }
            money -= tool.cost
            grid[r][c] = tool
            message = "Built ${tool.label}."
            if (tool != Tile.ROAD && tool != Tile.PARK && !isConnected(r, c)) {
                message = "${tool.label} needs a road next to it to work!"
            }
        }
        save()
    }

    fun tick() {
        day++
        var foodProd = 0
        var factoryIncome = 0
        var parks = 0
        var factories = 0
        for (r in 0 until ROWS) for (c in 0 until COLS) {
            when (grid[r][c]) {
                Tile.FARM -> if (isConnected(r, c)) foodProd += 8
                Tile.FACTORY -> {
                    factories++
                    if (isConnected(r, c)) factoryIncome += 15
                }
                Tile.PARK -> parks++
                else -> {}
            }
        }
        foodProduced = foodProd
        happiness = (50 + parks * 6 - factories * 5).coerceIn(0, 100)

        val capacity = housingCapacity()
        val foodOk = foodProd >= population
        if (foodOk && happiness >= 30 && population < capacity) {
            population++
        } else if (!foodOk || population > capacity) {
            population = maxOf(0, population - 1)
        }

        money += factoryIncome + (population * 3 * happiness) / 100
    }

    fun reset() {
        for (r in 0 until ROWS) for (c in 0 until COLS) grid[r][c] = Tile.EMPTY
        money = 300
        population = 0
        happiness = 50
        day = 0
        message = "New city started."
        save()
    }

    fun save() {
        val sb = StringBuilder()
        for (r in 0 until ROWS) for (c in 0 until COLS) sb.append(grid[r][c].ordinal)
        prefs.edit()
            .putString("grid", sb.toString())
            .putInt("money", money)
            .putInt("population", population)
            .putInt("happiness", happiness)
            .putInt("day", day)
            .putLong("saved_at", System.currentTimeMillis())
            .apply()
    }

    private fun load() {
        val saved = prefs.getString("grid", null) ?: return
        if (saved.length != ROWS * COLS) return
        val tiles = Tile.values()
        for (i in saved.indices) {
            val ord = saved[i] - '0'
            grid[i / COLS][i % COLS] = if (ord in tiles.indices) tiles[ord] else Tile.EMPTY
        }
        money = prefs.getInt("money", 300)
        population = prefs.getInt("population", 0)
        happiness = prefs.getInt("happiness", 50)
        day = prefs.getInt("day", 0)

        // Offline progress: the city keeps earning a little while the app is closed.
        val savedAt = prefs.getLong("saved_at", 0L)
        if (savedAt > 0L) {
            val ticks = ((System.currentTimeMillis() - savedAt) / AWAY_TICK_MS)
                .toInt().coerceIn(0, MAX_AWAY_TICKS)
            if (ticks > 0) {
                val before = money
                repeat(ticks) { tick() }
                message = "Welcome back! Your city earned ${money - before} coins while you were away."
            } else {
                message = "Welcome back, mayor!"
            }
        }
    }
}
