package com.umrefill.app.util.pathfinding;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.umrefill.app.data.fake.FakeRefillPointRepository;
import com.umrefill.app.data.entity.EntryKind;
import com.umrefill.app.data.entity.EntryPoint;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillPoint;

import org.junit.Test;

import java.io.File;
import java.io.FileReader;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Unit tests for Dijkstra corridor pathfinding, orthogonal corridor-edge snapping,
 * working-point selection, and exit filtering by EntryKind (FR3.2).
 */
public class PathFinderTest {

    private static FloorGraph buildSampleLShapedCorridorGraph() {
        FloorGraph graph = new FloorGraph();
        graph.nodes.add(new GraphNode("n1", 0.10f, 0.80f, "West Entrance"));
        graph.nodes.add(new GraphNode("n2", 0.50f, 0.80f, "Corner Junction"));
        graph.nodes.add(new GraphNode("n3", 0.50f, 0.20f, "North Corridor End"));

        graph.edges.add(new GraphEdge("n1", "n2", 0.40f));
        graph.edges.add(new GraphEdge("n2", "n3", 0.60f));
        return graph;
    }

    private static FloorGraph loadGraphFromFile(String assetPath) {
        File primaryFile = new File("src/main/assets/" + assetPath);
        File file = primaryFile.exists() ? primaryFile : new File("app/src/main/assets/" + assetPath);
        assertTrue("Asset file must exist: " + assetPath, file.exists());
        try (FileReader reader = new FileReader(file)) {
            FloorGraph graph = new Gson().fromJson(reader, FloorGraph.class);
            assertNotNull("Parsed graph must not be null for " + assetPath, graph);
            return graph;
        } catch (Exception e) {
            throw new RuntimeException("Failed to read graph: " + assetPath, e);
        }
    }

    @Test
    public void computeShortestPath_returnsOrderedCorridorNodes() {
        FloorGraph graph = buildSampleLShapedCorridorGraph();
        List<GraphNode> path = Pathfinder.computeShortestPath(graph, "n1", "n3");

        assertEquals(3, path.size());
        assertEquals("n1", path.get(0).id);
        assertEquals("n2", path.get(1).id);
        assertEquals("n3", path.get(2).id);
    }

    @Test
    public void snapEntryToCorridor_projectsOffCorridorTapOntoNearestEdge() {
        FloorGraph graph = buildSampleLShapedCorridorGraph();
        EntryPoint rawTap = new EntryPoint(-999L, 6L, "Tapped Position", EntryKind.CORRIDOR, 0.30f, 0.92f);

        EntryPoint snapped = Pathfinder.snapEntryToCorridor(rawTap, graph);
        assertEquals(0.30f, snapped.xPct, 0.001f);
        assertEquals(0.80f, snapped.yPct, 0.001f);
    }

    @Test
    public void findRouteToNearestWorking_skipsBrokenPointAndRoutesToWorkingPoint() {
        FloorGraph graph = buildSampleLShapedCorridorGraph();
        EntryPoint start = new EntryPoint(1L, 6L, "West Entrance", EntryKind.ENTRANCE, 0.10f, 0.80f);

        RefillPoint brokenCloser = new RefillPoint(
                10L, 6L, "Closer Broken Dispenser", PointType.FILTERED, PointStatus.BROKEN,
                0.25f, 0.80f, "Near West Entrance", 1000L, "UMR-TEST-01", true);
        RefillPoint workingFarther = new RefillPoint(
                11L, 6L, "Farther Working Cooler", PointType.COLD, PointStatus.WORKING,
                0.50f, 0.20f, "North End", 1000L, "UMR-TEST-02", true);

        Pathfinder.RouteResult route = Pathfinder.findRouteToNearestWorking(
                start, Arrays.asList(brokenCloser, workingFarther), graph);

        assertNotNull(route.targetPoint);
        assertEquals(11L, route.targetPoint.pointId);
        assertFalse(route.path.isEmpty());
        assertFalse(route.hasUnreachableWorkingPoints);
    }

    @Test
    public void findRouteToNearestWorking_flagsUnreachableWorkingPointOnDisconnectedGraph() {
        FloorGraph disconnectedGraph = new FloorGraph();
        disconnectedGraph.nodes.add(new GraphNode("a1", 0.10f, 0.80f, "Island A1"));
        disconnectedGraph.nodes.add(new GraphNode("a2", 0.20f, 0.80f, "Island A2"));
        disconnectedGraph.nodes.add(new GraphNode("b1", 0.80f, 0.20f, "Island B1"));
        disconnectedGraph.nodes.add(new GraphNode("b2", 0.90f, 0.20f, "Island B2"));
        disconnectedGraph.edges.add(new GraphEdge("a1", "a2", 0.10f));
        disconnectedGraph.edges.add(new GraphEdge("b1", "b2", 0.10f));

        EntryPoint start = new EntryPoint(1L, 6L, "West Stairs", EntryKind.STAIRS, 0.10f, 0.80f);
        RefillPoint unreachableWorking = new RefillPoint(
                12L, 6L, "Isolated Cooler", PointType.COLD, PointStatus.WORKING,
                0.85f, 0.20f, "Isolated Wing", 1000L, "UMR-TEST-03", true);

        Pathfinder.RouteResult route = Pathfinder.findRouteToNearestWorking(
                start, Collections.singletonList(unreachableWorking), disconnectedGraph);

        assertNull(route.targetPoint);
        assertTrue(route.hasUnreachableWorkingPoints);
    }

    @Test
    public void findRouteToNearestExitStairs_usesKindNotName() {
        FloorGraph graph = buildSampleLShapedCorridorGraph();
        EntryPoint currentPos = new EntryPoint(-999L, 8L, "Custom Position", EntryKind.CORRIDOR, 0.15f, 0.80f);

        // Names are deliberately misleading: only the kind decides what leads to another floor.
        EntryPoint entranceNamedStairs = new EntryPoint(81L, 8L, "Main Entrance Stairs (Lobi)", EntryKind.ENTRANCE, 0.18f, 0.80f);
        EntryPoint corridor = new EntryPoint(85L, 8L, "Perpustakaan Corridor", EntryKind.CORRIDOR, 0.20f, 0.80f);
        EntryPoint bridgeWithoutKeyword = new EntryPoint(72L, 8L, "Laluan Keluar", EntryKind.BRIDGE, 0.50f, 0.20f);

        Pathfinder.RouteResult exitRoute = Pathfinder.findRouteToNearestExitStairs(
                currentPos, Arrays.asList(entranceNamedStairs, corridor, bridgeWithoutKeyword), graph);

        assertNotNull(exitRoute.targetExitStairs);
        assertEquals(72L, exitRoute.targetExitStairs.entryId);
    }

    @Test
    public void snapEntryToCorridor_keepsKind() {
        EntryPoint stairs = new EntryPoint(82L, 8L, "North Stairs", EntryKind.STAIRS, 0.52f, 0.30f);
        EntryPoint snapped = Pathfinder.snapEntryToCorridor(stairs, buildSampleLShapedCorridorGraph());
        assertEquals(EntryKind.STAIRS, snapped.kind);
    }

    @Test
    public void entryKind_onlyStairsLiftAndBridgeLeadToAnotherFloor() {
        assertTrue(EntryKind.leadsToAnotherFloor(EntryKind.STAIRS));
        assertTrue(EntryKind.leadsToAnotherFloor(EntryKind.LIFT));
        assertTrue(EntryKind.leadsToAnotherFloor(EntryKind.BRIDGE));
        assertFalse(EntryKind.leadsToAnotherFloor(EntryKind.ENTRANCE));
        assertFalse(EntryKind.leadsToAnotherFloor(EntryKind.CORRIDOR));
        assertFalse(EntryKind.leadsToAnotherFloor(null));
    }

    @Test
    public void countSignificantTurns_ignoresOneCellBitmapMicroJogs() {
        // Mirrors Bakawali Floor 1: down from East Stairs, then left along a straight corridor with 1-cell grid jogs.
        List<GraphNode> bitmapStylePath = Arrays.asList(
                new GraphNode("p0", 0.890f, 0.385f, null),
                new GraphNode("p1", 0.890f, 0.470f, null),
                new GraphNode("p2", 0.640f, 0.470f, null),
                new GraphNode("p3", 0.630f, 0.460f, null),
                new GraphNode("p4", 0.490f, 0.460f, null),
                new GraphNode("p5", 0.480f, 0.470f, null),
                new GraphNode("p6", 0.138f, 0.462f, null)
        );

        assertEquals(1, Pathfinder.countSignificantTurns(bitmapStylePath));
    }

    @Test
    public void countSignificantTurns_preservesMultipleRealCorridorTurns() {
        // U-shaped corridor with two genuine 90-degree turns.
        List<GraphNode> uShapedPath = Arrays.asList(
                new GraphNode("u0", 0.20f, 0.20f, null),
                new GraphNode("u1", 0.20f, 0.80f, null),
                new GraphNode("u2", 0.80f, 0.80f, null),
                new GraphNode("u3", 0.80f, 0.20f, null)
        );

        assertEquals(2, Pathfinder.countSignificantTurns(uShapedPath));
    }

    @Test
    public void resolveAssetPath_resolvesAllSixFsktmFloorGraphs() {
        assertEquals("maps/fsktm/fsktm_blk_a_g_graph.json", Pathfinder.resolveAssetPath("map_fsktm_blk_a_ground"));
        assertEquals("maps/fsktm/fsktm_blk_a_g_graph.json", Pathfinder.resolveAssetPath("fsktm_blk_a_g"));

        assertEquals("maps/fsktm/fsktm_blk_a_f1_graph.json", Pathfinder.resolveAssetPath("map_fsktm_blk_a_floor1"));
        assertEquals("maps/fsktm/fsktm_blk_a_f1_graph.json", Pathfinder.resolveAssetPath("fsktm_blk_a_f1"));

        assertEquals("maps/fsktm/fsktm_blk_a_f2_graph.json", Pathfinder.resolveAssetPath("map_fsktm_blk_a_floor2"));
        assertEquals("maps/fsktm/fsktm_blk_a_f2_graph.json", Pathfinder.resolveAssetPath("fsktm_blk_a_f2"));

        assertEquals("maps/fsktm/fsktm_blk_b_g_graph.json", Pathfinder.resolveAssetPath("map_fsktm_blk_b_ground"));
        assertEquals("maps/fsktm/fsktm_blk_b_g_graph.json", Pathfinder.resolveAssetPath("fsktm_blk_b_g"));

        assertEquals("maps/fsktm/fsktm_blk_b_f1_graph.json", Pathfinder.resolveAssetPath("map_fsktm_blk_b_floor1"));
        assertEquals("maps/fsktm/fsktm_blk_b_f1_graph.json", Pathfinder.resolveAssetPath("fsktm_blk_b_f1"));

        assertEquals("maps/fsktm/fsktm_blk_b_f2_graph.json", Pathfinder.resolveAssetPath("map_fsktm_blk_b_floor2"));
        assertEquals("maps/fsktm/fsktm_blk_b_f2_graph.json", Pathfinder.resolveAssetPath("fsktm_blk_b_f2"));
    }

    @Test
    public void loadAssetGraphs_validatesFsktmGraphIntegrity() {
        String[] fsktmAssetPaths = {
                "maps/fsktm/fsktm_blk_a_g_graph.json",
                "maps/fsktm/fsktm_blk_a_f1_graph.json",
                "maps/fsktm/fsktm_blk_a_f2_graph.json",
                "maps/fsktm/fsktm_blk_b_g_graph.json",
                "maps/fsktm/fsktm_blk_b_f1_graph.json",
                "maps/fsktm/fsktm_blk_b_f2_graph.json"
        };

        for (String assetPath : fsktmAssetPaths) {
            FloorGraph graph = loadGraphFromFile(assetPath);
            assertNotNull("Graph must not be null: " + assetPath, graph);
            assertNotNull("Nodes must not be null: " + assetPath, graph.nodes);
            assertFalse("Nodes must not be empty: " + assetPath, graph.nodes.isEmpty());

            Set<String> nodeIds = new HashSet<>();
            for (GraphNode node : graph.nodes) {
                assertNotNull("Node ID must not be null in " + assetPath, node.id);
                assertTrue("Duplicate node ID '" + node.id + "' in " + assetPath, nodeIds.add(node.id));
            }

            assertNotNull("Edges must not be null: " + assetPath, graph.edges);
            for (GraphEdge edge : graph.edges) {
                assertTrue("Edge weight must be positive in " + assetPath, edge.weight > 0f);
                assertTrue("Edge 'from' node '" + edge.from + "' must exist in " + assetPath, nodeIds.contains(edge.from));
                assertTrue("Edge 'to' node '" + edge.to + "' must exist in " + assetPath, nodeIds.contains(edge.to));
            }
        }
    }

    @Test
    public void findRouteToNearestWorking_allFsktmEntryPointsCanReachDispensers() {
        FakeRefillPointRepository repo = new FakeRefillPointRepository();

        long[] floorsWithDispensers = { 1L, 3L, 10L, 11L };
        long[] expectedDispenserIds = { 101L, 102L, 103L, 104L };

        for (int i = 0; i < floorsWithDispensers.length; i++) {
            long floorId = floorsWithDispensers[i];
            long expectedPointId = expectedDispenserIds[i];

            Floor floor = repo.getFloor(floorId);
            assertNotNull("Floor must exist for ID " + floorId, floor);

            String assetPath = Pathfinder.resolveAssetPath(floor.planImage);
            assertNotNull("Asset path must resolve for floor " + floor.label, assetPath);

            FloorGraph graph = loadGraphFromFile(assetPath);
            List<EntryPoint> entryPoints = repo.getEntryPoints(floorId);
            List<RefillPoint> refillPoints = repo.getPoints(floorId);

            assertFalse("Entry points must not be empty for " + floor.label, entryPoints.isEmpty());
            assertFalse("Refill points must not be empty for " + floor.label, refillPoints.isEmpty());

            for (EntryPoint startEntry : entryPoints) {
                Pathfinder.RouteResult route = Pathfinder.findRouteToNearestWorking(
                        startEntry, refillPoints, graph);

                assertNotNull("Target point must not be null from entry '" + startEntry.name + "' on " + floor.label, route.targetPoint);
                assertEquals("Target point ID must match expected dispenser for " + floor.label, expectedPointId, route.targetPoint.pointId);
                assertFalse("Route must not report unreachable working points from entry '" + startEntry.name + "' on " + floor.label, route.hasUnreachableWorkingPoints);
                assertTrue("Path must contain at least 2 nodes from entry '" + startEntry.name + "' on " + floor.label, route.path.size() >= 2);
                assertTrue("Estimated meters must be positive from entry '" + startEntry.name + "' on " + floor.label, route.estimatedMeters > 0);
            }
        }
    }
}
