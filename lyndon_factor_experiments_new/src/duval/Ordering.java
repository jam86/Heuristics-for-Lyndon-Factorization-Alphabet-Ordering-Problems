package duval;

import org.apache.commons.graph.model.DirectedMutableGraph;

import java.util.*;

public class Ordering implements Cloneable {
    private final DirectedMutableGraph<Byte, Integer> graph = new DirectedMutableGraph<>();
    private int numEdges = 0;
    private HashMap<Byte, HashSet<Byte>> cachedOrderings;
    private boolean allowUpdatingCache;

    private Ordering(DirectedMutableGraph<Byte, Integer> otherGraph) {
        this.allowUpdatingCache = false;
        for(Byte c : otherGraph.getVertices()) {
            for(Byte o : otherGraph.getOutbound(c)) {
                this.assign(c, o);
            }
        }
        this.allowUpdatingCache = true;
        updateOrderingCache();
    }

    public Ordering() {
        //
        this.allowUpdatingCache = true;
        updateOrderingCache();
    }

    /**
     * Assign the character a to be less than b
     * The method should not be called if an assignment exists between b and a
     * @param a
     * @param b
     */
    public void assign(byte a, byte b) {
        if (!graph.containsVertex(a)) {
            graph.addVertex(a);
        }
        if (!graph.containsVertex(b)) {
            graph.addVertex(b);
        }

        graph.addEdge(a, numEdges, b);
        numEdges += 1;

        updateOrderingCache();
    }

    /**
     * Return if no assignment exists between the characters a and b.
     * I.E, neither a < b or a > b. Assignments are transitive:
     * If a < b and b < c then a < c
     * @param a
     * @param b
     * @return If no assignment exists between the characters
     */
    public boolean isNotAssignedUncached(byte a, byte b) {
        if (!graph.containsVertex(a) || !graph.containsVertex(b)) {
            return true;
        }
        if (a == b) {
            return true;
        }

        Deque<Byte> visitedA = new LinkedList<>();
        _dfs(a, visitedA);
        Deque<Byte> visitedB = new LinkedList<>();
        _dfs(b, visitedB);
        return !visitedA.contains(b) && !visitedB.contains(a);
        //return graph.getEdge(a, b) == null && graph.getEdge(b, a) == null;
    }

    public boolean isNotAssigned(Byte a, Byte b) {
        if (!this.allowUpdatingCache) {
            return this.isNotAssignedUncached(a, b);
        }

        if (Objects.equals(a, b)) {
            return true;
        }

        HashSet<Byte> aList = cachedOrderings.get(a);
        if (aList == null) {
            return true;
        }

        if (aList.contains(b)) {
            return false;
        }

        HashSet<Byte> bList = cachedOrderings.get(b);
        if (bList == null) {
            return true;
        }

        return !bList.contains(a);
    }

    /**
     * Return if a is assigned to be less than b lexicographically
     * Assignments are transitive: If a < b and b < c then a < c
     * @param a
     * @param b
     * @return If a < b
     */
    public boolean isLessThanUncached(byte a, byte b) {
        if (!graph.containsVertex(a)) {
            return false;
        }
        if (!graph.containsVertex(b)) {
            return false;
        }
        if (a == b) {
            return false;
        }

        Deque<Byte> visitedA = new LinkedList<>();
        _dfs(a, visitedA);
        return visitedA.contains(b);
        //return graph.getEdge(a, b) != null;
    }

    /**
     * Return if a is assigned to be less than b lexicographically
     * Assignments are transitive: If a < b and b < c then a < c
     * @param a
     * @param b
     * @return If a < b
     */
    public boolean isLessThan(Byte a, Byte b) {
        if (!this.allowUpdatingCache) {
            return this.isLessThanUncached(a, b);
        }

        if (Objects.equals(a, b)) {
            return false;
        }

        HashSet<Byte> aList = cachedOrderings.get(a);
        if (aList == null) {
            return false;
        }

        return aList.contains(b);
    }

    /**
     * Compare a and b lexicographically
     * @param a
     * @param b
     * @return 0 if a == b, -1 if a < b, 1 if a > b
     */
    public int compare(byte a, byte b) {
        if (isLessThan(a, b)) {
            return -1;
        } else if (isLessThan(b, a)) {
            return 1;
        } else {
            return 0;
        }
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");

        boolean hasPrevious = false;
        for (Byte vertex : this.graph.getVertices()) {
            if (hasPrevious) {
                sb.append(", ");
            }
            sb.append(Bytes.byteToRepresentableHex(vertex));
            sb.append("=");
            hasPrevious = true;

            ArrayList<String> outboundList = new ArrayList<>();
            for (Byte outbound : this.graph.getOutbound(vertex)) {
                outboundList.add(Bytes.byteToRepresentableHex(outbound));
            }
            sb.append(outboundList);
        }

        sb.append("}");
        return sb.toString();
    }

    public Iterable<Byte> getAssignedCharacters() {
        return graph.getVertices();
    }

    @Override
    public Ordering clone() {
        return new Ordering(this.graph);
    }

    /**
     * Flatten the partial order into a total order where every character has a fixed position
     * This is achieved with a topological sort using the DFS method
     * @return A total ordering from the partial order
     */
    public ArrayList<Byte> flatten() {
        Deque<Byte> visited = new LinkedList<>();
        ArrayList<Byte> nodes = new ArrayList<>((Collection<? extends Byte>) graph.getVertices());

        for(Byte c : nodes) {
            if (!visited.contains(c)) {
                _dfs(c, visited);
            }
        }

        return new ArrayList<>(visited);
    }

    private void _dfs(Byte node, Deque<Byte> visited) {
        ArrayList<Byte> outgoing = new ArrayList<>((Collection<? extends Byte>)
                graph.getOutbound(node));
        if (!outgoing.isEmpty()) {
            for(Byte c : outgoing) {
                if (!visited.contains(c)) {
                    _dfs(c, visited);
                }
            }
        }
        visited.addFirst(node);
    }

    public DirectedMutableGraph<Byte, Integer> getGraphRepresentation() {
        return this.graph;
    }

    public ArrayList<Byte> getAssignedCharactersArray() {
        return new ArrayList<>((Collection<? extends Byte>) this.getAssignedCharacters());
    }

    private void updateOrderingCache() {
        if (!this.allowUpdatingCache) {
            return;
        }

        cachedOrderings = new HashMap<>(numEdges);
        for (Byte c : getAssignedCharactersArray()) {
            Deque<Byte> visited = new LinkedList<>();
            _dfs(c, visited);
            cachedOrderings.put(c, new HashSet<>(visited));
        }
    }

    public boolean totalOrderIsValid(ArrayList<Byte> currentOrdering) {
        for (int i = 0; i < currentOrdering.size(); i++) {
            for (int j = i + 1; j < currentOrdering.size(); j++) {
                if (!isNotAssigned(currentOrdering.get(i), currentOrdering.get(j))) {
                    if (isLessThan(currentOrdering.get(j), currentOrdering.get(i))) {
                        return false;
                    }
                }
            }
            for (int j = i - 1; j >= 0; j--) {
                if (!isNotAssigned(currentOrdering.get(i), currentOrdering.get(j))) {
                    if (isLessThan(currentOrdering.get(i), currentOrdering.get(j))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public boolean compatibleWith(Ordering other) {
        // edges are to values larger than itself
        /// TODO: check fully for transitive properties of adding
        for (Byte v : this.graph.getVertices()) {
            for (Byte e : this.graph.getOutbound(v)) {
                if (!other.isNotAssigned(v, e) && isLessThan(e, v)) {
                    return false;
                }
            }
        }

        return true;
    }

    public void merge(Ordering other) {
        this.allowUpdatingCache = false;
        for (Byte b : other.getAssignedCharacters()) {
            for (Byte lesser : other.getGraphRepresentation().getOutbound(b)) {
                this.assign(lesser, b);
            }
        }

        this.allowUpdatingCache = true;
        this.updateOrderingCache();
    }
}