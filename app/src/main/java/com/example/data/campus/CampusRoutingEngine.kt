package com.example.data.campus

import java.util.PriorityQueue
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class ComputedRoute(
    val label: String,
    val buildingIds: List<String>,
    val buildings: List<CampusBuildingEntity>,
    val pathways: List<CampusPathwayEntity>,
    val totalDistanceMeters: Int,
    val estimatedMinutes: Int,
    val isStepFree: Boolean,
    val instructions: List<String>
)

object CampusRoutingEngine {
    const val CAMPUS_CENTER_LAT: Double = CampusSeedData.CAMPUS_CENTER_LAT
    const val CAMPUS_CENTER_LNG: Double = CampusSeedData.CAMPUS_CENTER_LNG

    fun walkingDistanceMeters(
        from: CampusBuildingEntity,
        to: CampusBuildingEntity,
        pathFactor: Double = 1.18
    ): Int {
        val straightMeters = haversineMeters(from.latitude, from.longitude, to.latitude, to.longitude)
        return (straightMeters * pathFactor).roundToInt().coerceAtLeast(15)
    }

    /**
     * Projects real device GPS coordinates onto normalized [0..1] interactive campus canvas space
     * when the user is within 800m of the verified campus center.
     */
    fun projectGpsToMapNormalized(
        latitude: Double,
        longitude: Double,
        buildings: List<CampusBuildingEntity>
    ): Pair<Float, Float>? {
        if (buildings.isEmpty()) return null
        val distFromCenter = haversineMeters(latitude, longitude, CAMPUS_CENTER_LAT, CAMPUS_CENTER_LNG)
        if (distFromCenter > 800.0) return null

        val minLat = buildings.minOf { it.latitude }
        val maxLat = buildings.maxOf { it.latitude }
        val minLng = buildings.minOf { it.longitude }
        val maxLng = buildings.maxOf { it.longitude }
        val minMapX = buildings.minOf { it.mapX }
        val maxMapX = buildings.maxOf { it.mapX }
        val minMapY = buildings.minOf { it.mapY }
        val maxMapY = buildings.maxOf { it.mapY }

        val latSpan = (maxLat - minLat).coerceAtLeast(0.0001)
        val lngSpan = (maxLng - minLng).coerceAtLeast(0.0001)

        val normX = ((longitude - minLng) / lngSpan).toFloat().coerceIn(0f, 1f)
        // Higher latitude is north (smaller Y on canvas)
        val normY = ((maxLat - latitude) / latSpan).toFloat().coerceIn(0f, 1f)

        val canvasX = (minMapX + normX * (maxMapX - minMapX)).coerceIn(0.05f, 0.95f)
        val canvasY = (minMapY + normY * (maxMapY - minMapY)).coerceIn(0.05f, 0.95f)
        return canvasX to canvasY
    }

    /**
     * Computes primary route plus up to 1 distinct alternative route (when available).
     * Strictly avoids admin-blocked pathways and avoids stairs when accessibilityMode is enabled.
     */
    fun computeRoutes(
        startId: String,
        endId: String,
        buildings: List<CampusBuildingEntity>,
        pathways: List<CampusPathwayEntity>,
        accessibilityMode: Boolean
    ): List<ComputedRoute> {
        if (startId == endId) return emptyList()
        val buildingMap = buildings.associateBy { it.id }
        if (startId !in buildingMap || endId !in buildingMap) return emptyList()

        val activeEdges = pathways.filter { p ->
            !p.isBlocked && (!accessibilityMode || (!p.hasStairs || p.hasRampOrElevator))
        }

        val primary = dijkstra(
            startId = startId,
            endId = endId,
            buildingMap = buildingMap,
            edges = activeEdges,
            penalizedEdgeIds = emptySet(),
            label = if (accessibilityMode) "Step-Free Recommended" else "Fastest Route"
        ) ?: return emptyList()

        val results = mutableListOf(primary)

        // Compute an alternative route by penalizing primary route edges
        val primaryEdgeIds = primary.pathways.map { it.id }.toSet()
        val alt = dijkstra(
            startId = startId,
            endId = endId,
            buildingMap = buildingMap,
            edges = activeEdges,
            penalizedEdgeIds = primaryEdgeIds,
            label = if (accessibilityMode) "Alternative Step-Free" else "Alternative Route"
        )
        if (alt != null && alt.buildingIds != primary.buildingIds) {
            results.add(alt)
        }

        return results
    }

    fun findNearestEmergencyTarget(
        fromBuildingId: String,
        buildings: List<CampusBuildingEntity>,
        pathways: List<CampusPathwayEntity>,
        findMedical: Boolean,
        accessibilityMode: Boolean
    ): Pair<CampusBuildingEntity, ComputedRoute>? {
        val candidates = buildings.filter { b ->
            if (findMedical) b.isMedicalStation else b.isEmergencyExit
        }
        var best: Pair<CampusBuildingEntity, ComputedRoute>? = null
        for (target in candidates) {
            if (target.id == fromBuildingId) {
                val trivial = ComputedRoute(
                    label = if (findMedical) "You are at First-Aid" else "You are at Nearest Exit",
                    buildingIds = listOf(target.id),
                    buildings = listOf(target),
                    pathways = emptyList(),
                    totalDistanceMeters = 0,
                    estimatedMinutes = 0,
                    isStepFree = true,
                    instructions = listOf("You are already located at ${target.name}.")
                )
                return target to trivial
            }
            val routes = computeRoutes(fromBuildingId, target.id, buildings, pathways, accessibilityMode)
            val fastest = routes.firstOrNull()
            if (fastest != null) {
                if (best == null || fastest.totalDistanceMeters < best.second.totalDistanceMeters) {
                    best = target to fastest
                }
            }
        }
        return best
    }

    fun findNearestBuildingToGps(
        latitude: Double,
        longitude: Double,
        buildings: List<CampusBuildingEntity>
    ): Pair<CampusBuildingEntity, Double>? {
        if (buildings.isEmpty()) return null
        return buildings
            .map { b -> b to haversineMeters(latitude, longitude, b.latitude, b.longitude) }
            .minByOrNull { it.second }
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun dijkstra(
        startId: String,
        endId: String,
        buildingMap: Map<String, CampusBuildingEntity>,
        edges: List<CampusPathwayEntity>,
        penalizedEdgeIds: Set<String>,
        label: String
    ): ComputedRoute? {
        val adj = mutableMapOf<String, MutableList<Pair<String, CampusPathwayEntity>>>()
        edges.forEach { e ->
            adj.getOrPut(e.fromBuildingId) { mutableListOf() }.add(e.toBuildingId to e)
            adj.getOrPut(e.toBuildingId) { mutableListOf() }.add(e.fromBuildingId to e)
        }

        val dist = mutableMapOf<String, Int>().withDefault { Int.MAX_VALUE }
        val prevNode = mutableMapOf<String, String>()
        val prevEdge = mutableMapOf<String, CampusPathwayEntity>()
        val pq = PriorityQueue<Pair<String, Int>>(compareBy { it.second })

        dist[startId] = 0
        pq.add(startId to 0)

        while (pq.isNotEmpty()) {
            val (u, d) = pq.poll() ?: break
            if (d > dist.getValue(u)) continue
            if (u == endId) break

            for ((v, edge) in adj[u].orEmpty()) {
                val penalty = if (edge.id in penalizedEdgeIds) 180 else 0
                val weight = edge.distanceMeters + penalty
                val nd = d + weight
                if (nd < dist.getValue(v)) {
                    dist[v] = nd
                    prevNode[v] = u
                    prevEdge[v] = edge
                    pq.add(v to nd)
                }
            }
        }

        if (endId !in prevNode) return null

        val nodePath = mutableListOf<String>()
        val edgePath = mutableListOf<CampusPathwayEntity>()
        var curr = endId
        while (curr != startId) {
            nodePath.add(curr)
            prevEdge[curr]?.let { edgePath.add(it) }
            curr = prevNode[curr] ?: return null
        }
        nodePath.add(startId)
        nodePath.reverse()
        edgePath.reverse()

        val resolvedBuildings = nodePath.mapNotNull { buildingMap[it] }
        val totalDist = edgePath.sumOf { it.distanceMeters }
        val walkingSpeedMPerMin = 75.0 // ~4.5 km/h accessible campus pace
        val estMin = (totalDist / walkingSpeedMPerMin).roundToInt().coerceAtLeast(1)
        val stepFree = edgePath.all { !it.hasStairs || it.hasRampOrElevator }

        val instructions = buildList {
            add("Start at ${resolvedBuildings.first().name}.")
            edgePath.forEachIndexed { index, edge ->
                val nextBuilding = resolvedBuildings.getOrNull(index + 1)
                if (nextBuilding != null) {
                    val accessNote = when {
                        edge.hasRampOrElevator && !edge.hasStairs -> "via step-free accessible corridor"
                        edge.hasRampOrElevator -> "via ramp/elevator walkway"
                        else -> "via direct pathway (includes stairs)"
                    }
                    add("Walk ${edge.distanceMeters} m $accessNote to ${nextBuilding.name}.")
                }
            }
            add("Arrive at ${resolvedBuildings.last().name}.")
        }

        return ComputedRoute(
            label = label,
            buildingIds = nodePath,
            buildings = resolvedBuildings,
            pathways = edgePath,
            totalDistanceMeters = totalDist,
            estimatedMinutes = estMin,
            isStepFree = stepFree,
            instructions = instructions
        )
    }
}
