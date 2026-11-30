package com.example.agent

import java.util.Locale

/**
 * M47 — 3D floor plan export.
 *
 * Turns a list of rooms into a real Wavefront OBJ file: one floor quad plus
 * four walls (2.6 m high) per room, grouped per room ("g <name>").
 * Pure string building, no dependencies.
 */
object JarvisObjExporter {

    /** One rectangular room. [x]/[z] are the floor-plan origin (metres), y is up. */
    data class RoomRect(
        val name: String,
        val x: Float,
        val z: Float,
        val width: Float,
        val depth: Float
    )

    private const val WALL_HEIGHT = 2.6f

    fun roomsToObj(rooms: List<RoomRect>): String {
        val safeRooms = if (rooms.isEmpty()) {
            listOf(RoomRect(name = "Room", x = 0f, z = 0f, width = 4f, depth = 4f))
        } else {
            rooms
        }
        val out = StringBuilder()
        out.appendLine("# Jarvis 3D floor plan")
        out.appendLine("# Wavefront OBJ — open in any 3D viewer")
        out.appendLine("# ${safeRooms.size} room(s), wall height ${formatNumber(WALL_HEIGHT)} m")
        var vertexBase = 0 // number of vertices already emitted (0-based count)
        for (room in safeRooms) {
            val name = sanitizeName(room.name)
            val w = room.width.coerceAtLeast(0.1f)
            val d = room.depth.coerceAtLeast(0.1f)
            val x0 = room.x
            val x1 = room.x + w
            val z0 = room.z
            val z1 = room.z + d
            out.appendLine()
            out.appendLine("g $name")
            // Floor corners (y = 0), then the matching top corners (y = wall height).
            // v1..v4 floor, v5..v8 wall tops — indices below are 1-based OBJ indices.
            val corners = listOf(
                Pair(x0, z0),
                Pair(x1, z0),
                Pair(x1, z1),
                Pair(x0, z1)
            )
            for ((cx, cz) in corners) {
                out.appendLine("v ${formatNumber(cx)} 0.00 ${formatNumber(cz)}")
            }
            for ((cx, cz) in corners) {
                out.appendLine("v ${formatNumber(cx)} ${formatNumber(WALL_HEIGHT)} ${formatNumber(cz)}")
            }
            val b = vertexBase // 0-based base; OBJ indices are b+1 .. b+8
            // Floor quad.
            out.appendLine("f ${b + 1} ${b + 2} ${b + 3} ${b + 4}")
            // Four walls: south (z0), east (x1), north (z1), west (x0).
            out.appendLine("f ${b + 1} ${b + 2} ${b + 6} ${b + 5}")
            out.appendLine("f ${b + 2} ${b + 3} ${b + 7} ${b + 6}")
            out.appendLine("f ${b + 3} ${b + 4} ${b + 8} ${b + 7}")
            out.appendLine("f ${b + 4} ${b + 1} ${b + 5} ${b + 8}")
            vertexBase += 8
        }
        return out.toString()
    }

    private fun sanitizeName(raw: String): String {
        val cleaned = raw.trim().ifEmpty { "Room" }
            .map { ch -> if (ch.isLetterOrDigit() || ch == '_' || ch == '-') ch else '_' }
            .joinToString("")
        return cleaned.ifEmpty { "Room" }
    }

    private fun formatNumber(value: Float): String =
        String.format(Locale.US, "%.2f", value)
}
