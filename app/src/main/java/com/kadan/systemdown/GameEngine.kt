package com.kadan.systemdown

import kotlin.random.Random

data class Device(val name: String, val issue: String, val fix: String, val distractors: List<String>, val severity: Int)
data class Ticket(val device: Int, var remaining: Int)

class GameEngine(private val random: Random = Random.Default) {
    val devices = listOf(
        Device("Core server", "Service stopped responding", "Restart failed service", listOf("Replace printer paper", "Disable all backups"), 3),
        Device("App server", "Service overheating", "Reduce workload and check cooling", listOf("Increase workload", "Clear browser cookies"), 3),
        Device("Database", "Storage is nearly full", "Free verified temporary space", listOf("Delete production records", "Change monitor brightness"), 3),
        Device("File server", "Shared folder unavailable", "Check share permissions", listOf("Remove all access controls", "Replace keyboard"), 2),
        Device("Wi-Fi", "Access point offline", "Check access point power", listOf("Disable encryption", "Reinstall spreadsheet app"), 2),
        Device("Printer", "Print queue stalled", "Clear stuck job and restart spooler", listOf("Restart database", "Disable firewall"), 1),
        Device("Help desk", "Workstation frozen", "Restart unresponsive application", listOf("Delete user profile", "Unplug network switch"), 1)
    )
    val tickets = mutableListOf<Ticket>()
    var seconds = 90; var health = 100; var score = 0; var fixed = 0; var missed = 0; var errors = 0; var streak = 0; var spawned = 0
    var cheatUsed = false
    val ended get() = seconds <= 0 || health <= 0
    val won get() = seconds <= 0 && health >= 70
    val level get() = when { seconds > 60 -> 1; seconds > 30 -> 2; else -> 3 }
    fun start() { if (tickets.isEmpty() && spawned == 0) { spawn(5); spawn(4) } }
    fun spawn(index: Int? = null) {
        val available = devices.indices.filter { id -> tickets.none { it.device == id } }
        if (available.isEmpty()) return
        val id = index?.takeIf { it in available } ?: available.random(random)
        tickets.add(Ticket(id, 23 - devices[id].severity * 2 - (level - 1) * 2)); spawned++
    }
    fun tick() {
        if (ended) return
        seconds--
        tickets.forEach { it.remaining-- }
        val expired = tickets.filter { it.remaining <= 0 }
        expired.forEach { health = (health - devices[it.device].severity * 8).coerceAtLeast(0); missed++; streak = 0 }
        tickets.removeAll(expired.toSet())
        val interval = when(level) { 1 -> 8; 2 -> 6; else -> 4 }
        if (!ended && seconds % interval == 0) spawn()
    }
    fun repair(id: Int, correct: Boolean): Int {
        if (ended) return 0
        val ticket = tickets.firstOrNull { it.device == id } ?: return 0
        if (!correct) { errors++; streak = 0; health = (health - 5).coerceAtLeast(0); return -5 }
        tickets.remove(ticket); fixed++; streak++
        val points = devices[id].severity * 100 + ticket.remaining * 5 + (streak - 1).coerceAtMost(5) * 25
        score += points; health = (health + 3).coerceAtMost(100); return points
    }
    fun cheat(): Boolean { if (cheatUsed || ended) return false; cheatUsed = true; health = 100; return true }
}
