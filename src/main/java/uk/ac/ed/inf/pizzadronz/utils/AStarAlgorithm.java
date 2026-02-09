package uk.ac.ed.inf.pizzadronz.utils;

import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Region;
import uk.ac.ed.inf.pizzadronz.interfaces.LngLatHandler;

import java.util.*;

/**
 * Implementation of the A* algorithm for pathfinding with constraints such as no-fly zones
 * and central area restrictions.
 */
public class AStarAlgorithm {

    private final LngLatHandler lngLatHandler;

    public AStarAlgorithm(LngLatHandler lngLatHandler) {
        this.lngLatHandler = lngLatHandler;
    }

    /**
     * Represents a node in the pathfinding graph.
     */
    private class Node {
        private final LngLat position;
        private final Node parent;
        private final double g; // Cost from start to this node
        private final double h; // Heuristic cost to the goal

        public Node(LngLat position, Node parent, double g, double h) {
            this.position = position;
            this.parent = parent;
            this.g = g;
            this.h = h;
        }

        /**
         * Returns the total cost (f = g + h) for the node.
         */
        private double getF() {
            return g + h;
        }
    }

    /**
     * Finds the optimal path from the start to the goal while avoiding no-fly zones and respecting the central area.
     *
     * @param start       The starting position.
     * @param goal        The goal position.
     * @param noFlyZones  A list of no-fly zones to avoid.
     * @param centralArea The central area region.
     * @return A list of LngLat positions representing the path.
     */
    public List<LngLat> findPath(LngLat start, LngLat goal, List<Region> noFlyZones, Region centralArea) {

        PriorityQueue<Node> openSet = new PriorityQueue<>(
                Comparator.comparingDouble(Node::getF)
                        .thenComparingDouble(n -> n.h)
                        .thenComparingDouble(n -> n.position.lng())
                        .thenComparingDouble(n -> n.position.lat())
        );
        Map<LngLat, Double> gScore = new HashMap<>();
        Set<LngLat> closedSet = new HashSet<>();

        Node startNode = new Node(start, null, 0, calculateHeuristic(start, goal));
        openSet.add(startNode);
        gScore.put(start, 0.0);

        while (!openSet.isEmpty()) {
            Node currentNode = openSet.poll();

            // If the goal is reached, reconstruct the path
            if (lngLatHandler.isCloseTo(currentNode.position, goal)) {
                return reconstructPath(currentNode);
            }

            if (closedSet.contains(currentNode.position)) {
                continue;
            }
            closedSet.add(currentNode.position);

            // Process neighbors
            for (LngLat neighbor : getValidNeighbors(currentNode.position, noFlyZones, centralArea, goal)) {
                if (closedSet.contains(neighbor)) {
                    continue;
                }

                double tentativeG = currentNode.g + lngLatHandler.distanceTo(currentNode.position, neighbor);
                double h = calculateHeuristic(neighbor, goal);

                if (!gScore.containsKey(neighbor) || tentativeG < gScore.get(neighbor)) {
                    gScore.put(neighbor, tentativeG);
                    Node neighborNode = new Node(neighbor, currentNode, tentativeG, h);
                    openSet.add(neighborNode);
                }
            }
        }

        throw new RuntimeException("No valid path found");
    }

    /**
     * Reconstructs the path from the goal node back to the start node.
     *
     * @param node The goal node.
     * @return A list of LngLat positions representing the path.
     */
    public List<LngLat> reconstructPath(Node node) {
        List<LngLat> path = new ArrayList<>();
        while (node != null) {
            path.add(node.position);
            node = node.parent;
        }
        Collections.reverse(path);
        return path;
    }

    /**
     * Calculates the heuristic cost (straight-line distance) from the current position to the goal.
     */
    private double calculateHeuristic(LngLat current, LngLat goal) {
        return lngLatHandler.distanceTo(current, goal);
    }

    /**
     * Gets all valid neighbors of the current position that do not violate constraints.
     */
    private List<LngLat> getValidNeighbors(LngLat current, List<Region> noFlyZones, Region centralArea, LngLat goal) {
        List<LngLat> neighbors = new ArrayList<>();

        for (double angle = 0; angle < 360; angle += 45) {
            LngLat neighbor = lngLatHandler.nextPosition(current, angle);
            if (!isValidNeighbor(current, neighbor, noFlyZones, centralArea)) {
                continue;
            }
            neighbors.add(neighbor);
        }
        return neighbors;
    }

    /**
     * Checks if a neighbor is valid (not in no-fly zones, valid transitions).
     */
    private boolean isValidNeighbor(LngLat current, LngLat neighbor, List<Region> noFlyZones, Region centralArea) {
        // Ensure neighbor is not in a no-fly zone
        if (isInNoFlyZone(neighbor, noFlyZones)) {
            return false;
        }

        // Ensure the path between current and neighbor does not pass through a no-fly zone
        for (Region zone : noFlyZones) {
            if (doesLineIntersectNoFlyZone(current, neighbor, zone)) {
                return false;
            }
        }

        boolean currentInCentral = lngLatHandler.isInRegion(current, centralArea);
        boolean neighborInCentral = lngLatHandler.isInRegion(neighbor, centralArea);

        // Ensure transitions between areas are allowed
        if (currentInCentral && !neighborInCentral) {
            return false;
        }

        return true;
    }

    /**
     * Checks if the line segment between two positions intersects with a no-fly zone.
     */
    private boolean doesLineIntersectNoFlyZone(LngLat start, LngLat end, Region noFlyZone) {
        List<LngLat> vertices = noFlyZone.vertices();
        int n = vertices.size();
        for (int i = 0; i < n; i++) {
            LngLat vertex1 = vertices.get(i);
            LngLat vertex2 = vertices.get((i + 1) % n);

            if (doLineSegmentsIntersect(start, end, vertex1, vertex2)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if two line segments intersect.
     */
    public boolean doLineSegmentsIntersect(LngLat p1, LngLat q1, LngLat p2, LngLat q2) {
        int o1 = orientation(p1, q1, p2);
        int o2 = orientation(p1, q1, q2);
        int o3 = orientation(p2, q2, p1);
        int o4 = orientation(p2, q2, q1);

        // General case: intersect if orientations are different
        if (o1 != o2 && o3 != o4) return true;

        // Special cases: check for collinearity
        if (o1 == 0 && isOnSegment(p1, p2, q1)) return true;
        if (o2 == 0 && isOnSegment(p1, q2, q1)) return true;
        if (o3 == 0 && isOnSegment(p2, p1, q2)) return true;
        if (o4 == 0 && isOnSegment(p2, q1, q2)) return true;

        return false;
    }

    /**
     * Determines the orientation of the triplet (p, q, r).
     *
     * @return 0 if collinear, 1 if clockwise, -1 if counterclockwise.
     */
    private int orientation(LngLat p, LngLat q, LngLat r) {
        double val = (q.lat() - p.lat()) * (r.lng() - q.lng()) -
                (q.lng() - p.lng()) * (r.lat() - q.lat());

        if (Math.abs(val) < 1e-10) return 0; // Collinear
        return (val > 0) ? 1 : -1; // Clockwise or Counterclockwise
    }

    /**
     * Checks if a point q lies on the line segment pr.
     */
    private boolean isOnSegment(LngLat p, LngLat q, LngLat r) {
        return q.lng() <= Math.max(p.lng(), r.lng()) && q.lng() >= Math.min(p.lng(), r.lng()) &&
                q.lat() <= Math.max(p.lat(), r.lat()) && q.lat() >= Math.min(p.lat(), r.lat());
    }

    /**
     * Checks if a position is inside any of the given no-fly zones.
     */
    public boolean isInNoFlyZone(LngLat position, List<Region> noFlyZones) {
        for (Region zone : noFlyZones) {
            if (lngLatHandler.isInRegion(position, zone)) {
                return true;
            }
        }
        return false;
    }
}
