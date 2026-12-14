import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Day6 {

    private static final Path INPUT_PATH = Path.of("res/Day6.txt");
    private static final Map<Integer, Coord> PART2_ANCHORS = Map.of(
            1, new Coord(47, 30),
            2, new Coord(29, 59),
            3, new Coord(56, 35)
    );
    private static final int PART2_TARGET = 2026;

    private static final List<UnaryOperator<Coord>> DIHEDRAL_SYMMETRIES = List.of(
            p -> new Coord(p.x(), p.y()),
            p -> new Coord(-p.y(), p.x()),
            p -> new Coord(-p.x(), -p.y()),
            p -> new Coord(p.y(), -p.x()),
            p -> new Coord(-p.x(), p.y()),
            p -> new Coord(p.x(), -p.y()),
            p -> new Coord(p.y(), p.x()),
            p -> new Coord(-p.y(), -p.x())
    );

    record Coord(int x, int y) {}

    private record BfsState(Map<Integer, Integer> dists, Set<Integer> frontier, int depth) {}

    public static void main(String[] args) throws IOException {
        var solver = new Day6();
        System.out.println("result of Day 6 puzzle is: " + solver.solution());
        System.out.println("result of Day 6 Part 2 puzzle is: " + solver.solutionPart2());
    }

    private int solution() throws IOException {
        return findCenter(Files.readAllLines(INPUT_PATH));
    }

    private String solutionPart2() throws IOException {
        return locateTarget(Files.readAllLines(INPUT_PATH), PART2_ANCHORS, PART2_TARGET);
    }

    int findCenter(List<String> rawLines) {
        Map<Integer, Coord> grid = reconstructGrid(rawLines);
        int mid = (gridSide(grid.size()) - 1) / 2;
        var center = new Coord(mid, mid);
        return grid.entrySet().stream()
                .filter(e -> e.getValue().equals(center))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow();
    }

    String locateTarget(List<String> rawLines, Map<Integer, Coord> anchors, int targetId) {
        Map<Integer, Coord> grid = reconstructGrid(rawLines);
        Map.Entry<Integer, Coord> originAnchor = anchors.entrySet().iterator().next();
        Coord localOrigin = grid.get(originAnchor.getKey());
        Coord targetLocal = grid.get(targetId);

        return DIHEDRAL_SYMMETRIES.stream()
                .map(sym -> {
                    Coord rotatedOrigin = sym.apply(localOrigin);
                    int dx = originAnchor.getValue().x() - rotatedOrigin.x();
                    int dy = originAnchor.getValue().y() - rotatedOrigin.y();
                    UnaryOperator<Coord> transform = p -> {
                        Coord r = sym.apply(p);
                        return new Coord(r.x() + dx, r.y() + dy);
                    };
                    return transform;
                })
                .filter(transform -> anchors.entrySet().stream()
                        .allMatch(e -> transform.apply(grid.get(e.getKey())).equals(e.getValue())))
                .map(transform -> transform.apply(targetLocal))
                .map(c -> c.x() + "," + c.y())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No matching grid orientation for anchors"));
    }

    Map<Integer, Coord> reconstructGrid(List<String> rawLines) {
        Map<Integer, Set<Integer>> adj = parseGraph(rawLines);
        int n = gridSide(adj.size());

        List<Integer> corners = adj.entrySet().stream()
                .filter(e -> e.getValue().size() == 2)
                .map(Map.Entry::getKey)
                .sorted()
                .toList();

        int c0 = corners.getFirst();
        Map<Integer, Integer> d0 = bfsDistances(adj, c0);

        int c1 = corners.stream()
                .filter(c -> d0.get(c) == n - 1)
                .findFirst()
                .orElseThrow();
        Map<Integer, Integer> d1 = bfsDistances(adj, c1);

        return adj.keySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        node -> node,
                        node -> {
                            int a = d0.get(node);
                            int b = d1.get(node);
                            int x = (a - b + (n - 1)) / 2;
                            int y = (a + b - (n - 1)) / 2;
                            return new Coord(x, y);
                        }));
    }

    private static int gridSide(int nodeCount) {
        int n = (int) Math.round(Math.sqrt(nodeCount));
        if (n * n != nodeCount) {
            throw new IllegalStateException("Expected square grid, got " + nodeCount + " nodes");
        }
        return n;
    }

    private static Map<Integer, Set<Integer>> parseGraph(List<String> rawLines) {
        return rawLines.stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .flatMap(line -> {
                    String[] parts = line.split("-");
                    int u = Integer.parseInt(parts[0]);
                    return Arrays.stream(parts[1].split(","))
                            .map(Integer::parseInt)
                            .flatMap(v -> Stream.of(Map.entry(u, v), Map.entry(v, u)));
                })
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toUnmodifiableSet())));
    }

    private static Map<Integer, Integer> bfsDistances(Map<Integer, Set<Integer>> adj, int start) {
        return Stream.iterate(
                        new BfsState(Map.of(start, 0), Set.of(start), 0),
                        s -> !s.frontier().isEmpty(),
                        s -> {
                            int nextDepth = s.depth() + 1;
                            Set<Integer> nextFrontier = s.frontier().stream()
                                    .flatMap(u -> adj.get(u).stream())
                                    .filter(v -> !s.dists().containsKey(v))
                                    .collect(Collectors.toUnmodifiableSet());
                            Map<Integer, Integer> nextDists = Stream.concat(
                                            s.dists().entrySet().stream(),
                                            nextFrontier.stream().map(v -> Map.entry(v, nextDepth)))
                                    .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
                            return new BfsState(nextDists, nextFrontier, nextDepth);
                        })
                .reduce((first, second) -> second)
                .orElseThrow()
                .dists();
    }
}
