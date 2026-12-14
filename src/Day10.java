import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Day10 {

    private static final Path INPUT_PATH = Path.of("res/Day10.txt");
    private static final int[] DR = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, -1, 1};
    private static final int PAIR_PDB_LIMIT = 50_000;
    private static final int UNREACHABLE = 1_000_000_000;

    private record Pos(int row, int col) {
        Pos step(int dir) {
            return new Pos(row + DR[dir], col + DC[dir]);
        }
    }

    private record BfsState(Set<Pos> visited, Set<Pos> frontier) {}

    private record Compartment(int size, int goalIdx, int[][] next, List<List<List<Integer>>> rev) {}

    private record AStarNode(int f, int g, long key) {}

    public static void main(String[] args) throws IOException {
        var solver = new Day10();
        System.out.println("result of Day 10 puzzle is: " + solver.solution());
        System.out.println("result of Day 10 Part 2 puzzle is: " + solver.solutionPart2());
    }

    private long solution() throws IOException {
        return solveRegions(Files.readString(INPUT_PATH), false);
    }

    private long solutionPart2() throws IOException {
        return solveRegions(Files.readString(INPUT_PATH), true);
    }

    long solveRegions(String rawInput, boolean broadcastMode) {
        String normalized = rawInput.replace("\r\n", "\n").replace("\r", "\n").trim();
        return Arrays.stream(normalized.split("\n[ \t]*\n+"))
                .map(region -> Arrays.stream(region.split("\n"))
                        .map(String::trim)
                        .filter(line -> !line.isEmpty())
                        .toList())
                .filter(lines -> !lines.isEmpty())
                .mapToLong(lines -> broadcastMode ? solveRegionBroadcast(lines) : solveRegionIndependent(lines))
                .reduce(1L, Math::multiplyExact);
    }

    static long solveRegionIndependent(List<String> grid) {
        List<Compartment> comps = extractCompartments(grid);
        return comps.stream()
                .mapToLong(comp -> reverseBfs1(comp)[0])
                .sum();
    }

    static long solveRegionBroadcast(List<String> grid) {
        List<Compartment> comps = extractCompartments(grid);
        int k = comps.size();

        int[][] dist1 = comps.stream().map(Day10::reverseBfs1).toArray(int[][]::new);
        int[][][] dist2 = IntStream.range(0, k)
                .mapToObj(i -> IntStream.range(0, k)
                        .mapToObj(j -> j > i && (long) comps.get(i).size() * comps.get(j).size() <= PAIR_PDB_LIMIT
                                ? reverseBfs2(comps.get(i), comps.get(j))
                                : null)
                        .toArray(int[][]::new))
                .toArray(int[][][]::new);

        int maxSz = comps.stream().mapToInt(Compartment::size).max().orElseThrow();
        int bits = IntStream.iterate(1, b -> b + 1)
                .filter(b -> (1 << b) > maxSz)
                .findFirst()
                .orElseThrow();
        long mask = (1L << bits) - 1;

        long startKey = 0L;
        long goalKey = IntStream.range(0, k)
                .mapToLong(b -> ((long) comps.get(b).goalIdx()) << (b * bits))
                .reduce(0L, (a, b) -> a | b);

        ToIntFunction<Long> heuristic = key -> IntStream.range(0, k)
                .map(i -> {
                    int ui = (int) ((key >>> (i * bits)) & mask);
                    int h1 = dist1[i][ui];
                    int h2 = IntStream.range(i + 1, k)
                            .filter(j -> dist2[i][j] != null)
                            .map(j -> {
                                int uj = (int) ((key >>> (j * bits)) & mask);
                                int v = dist2[i][j][ui * comps.get(j).size() + uj];
                                return v < 0 ? UNREACHABLE : v;
                            })
                            .max()
                            .orElse(0);
                    return Math.max(h1, h2);
                })
                .max()
                .orElse(0);

        var gScore = new HashMap<Long, Integer>();
        var pq = new PriorityQueue<AStarNode>(Comparator.comparingInt(AStarNode::f));
        gScore.put(startKey, 0);
        pq.add(new AStarNode(heuristic.applyAsInt(startKey), 0, startKey));

        return Stream.generate(pq::poll)
                .takeWhile(Objects::nonNull)
                .filter(node -> node.g() == gScore.get(node.key()))
                .peek(node -> {
                    if (node.key() != goalKey) {
                        int ng = node.g() + 1;
                        IntStream.range(0, 4).forEach(d -> {
                            long nk = IntStream.range(0, k)
                                    .mapToLong(b -> {
                                        int u = (int) ((node.key() >>> (b * bits)) & mask);
                                        return ((long) comps.get(b).next()[u][d]) << (b * bits);
                                    })
                                    .reduce(0L, (a, b) -> a | b);
                            Integer prev = gScore.get(nk);
                            if (prev == null || ng < prev) {
                                int h = heuristic.applyAsInt(nk);
                                if (h < UNREACHABLE) {
                                    gScore.put(nk, ng);
                                    pq.add(new AStarNode(ng + h, ng, nk));
                                }
                            }
                        });
                    }
                })
                .filter(node -> node.key() == goalKey)
                .mapToLong(AStarNode::g)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No broadcast path found"));
    }

    private static List<Compartment> extractCompartments(List<String> grid) {
        int rows = grid.size();
        int cols = grid.getFirst().length();
        Set<Pos> open = IntStream.range(0, rows)
                .boxed()
                .flatMap(r -> IntStream.range(0, cols)
                        .filter(c -> grid.get(r).charAt(c) != '#')
                        .mapToObj(c -> new Pos(r, c)))
                .collect(Collectors.toUnmodifiableSet());

        return open.stream()
                .filter(p -> grid.get(p.row()).charAt(p.col()) == '@')
                .sorted(Comparator.comparingInt(Pos::row).thenComparingInt(Pos::col))
                .map(robot -> buildCompartment(robot, grid, open))
                .toList();
    }

    private static Compartment buildCompartment(Pos start, List<String> grid, Set<Pos> open) {
        Set<Pos> reachable = Stream.iterate(
                        new BfsState(Set.of(start), Set.of(start)),
                        s -> !s.frontier().isEmpty(),
                        s -> {
                            Set<Pos> nextFrontier = s.frontier().stream()
                                    .flatMap(p -> IntStream.range(0, 4).mapToObj(p::step))
                                    .filter(p -> open.contains(p) && !s.visited().contains(p))
                                    .collect(Collectors.toUnmodifiableSet());
                            Set<Pos> nextVisited = Stream.concat(s.visited().stream(), nextFrontier.stream())
                                    .collect(Collectors.toUnmodifiableSet());
                            return new BfsState(nextVisited, nextFrontier);
                        })
                .reduce((first, second) -> second)
                .orElseThrow()
                .visited();

        // Put start at index 0 for clean initial state key = 0
        List<Pos> cells = Stream.concat(
                        Stream.of(start),
                        reachable.stream().filter(p -> !p.equals(start)))
                .toList();

        Map<Pos, Integer> posToId = IntStream.range(0, cells.size())
                .boxed()
                .collect(Collectors.toUnmodifiableMap(cells::get, i -> i));

        int sz = cells.size();
        int goalIdx = IntStream.range(0, sz)
                .filter(i -> grid.get(cells.get(i).row()).charAt(cells.get(i).col()) == 'S')
                .findFirst()
                .orElseThrow();

        int[][] next = IntStream.range(0, sz)
                .mapToObj(u -> IntStream.range(0, 4)
                        .map(d -> posToId.getOrDefault(cells.get(u).step(d), u))
                        .toArray())
                .toArray(int[][]::new);

        List<List<List<Integer>>> rev = IntStream.range(0, sz)
                .mapToObj(v -> IntStream.range(0, 4)
                        .mapToObj(d -> (List<Integer>) new ArrayList<Integer>())
                        .toList())
                .toList();

        IntStream.range(0, sz).forEach(u ->
                IntStream.range(0, 4).forEach(d -> rev.get(next[u][d]).get(d).add(u)));

        return new Compartment(sz, goalIdx, next, rev);
    }

    private static int[] reverseBfs1(Compartment comp) {
        int[] dist = IntStream.generate(() -> -1).limit(comp.size()).toArray();
        dist[comp.goalIdx()] = 0;
        var queue = new java.util.ArrayDeque<Integer>();
        queue.add(comp.goalIdx());
        Stream.generate(queue::poll)
                .takeWhile(Objects::nonNull)
                .forEach(v -> {
                    int nd = dist[v] + 1;
                    IntStream.range(0, 4).forEach(d ->
                            comp.rev().get(v).get(d).stream()
                                    .filter(u -> dist[u] == -1)
                                    .forEach(u -> {
                                        dist[u] = nd;
                                        queue.add(u);
                                    }));
                });
        return dist;
    }

    private static int[] reverseBfs2(Compartment ci, Compartment cj) {
        int si = ci.size();
        int sj = cj.size();
        int[] dist = IntStream.generate(() -> -1).limit((long) si * sj).toArray();
        int goal = ci.goalIdx() * sj + cj.goalIdx();
        dist[goal] = 0;
        var queue = new java.util.ArrayDeque<Integer>();
        queue.add(goal);
        Stream.generate(queue::poll)
                .takeWhile(Objects::nonNull)
                .forEach(cur -> {
                    int vi = cur / sj;
                    int vj = cur % sj;
                    int nd = dist[cur] + 1;
                    IntStream.range(0, 4).forEach(d ->
                            ci.rev().get(vi).get(d).forEach(ui -> {
                                int base = ui * sj;
                                cj.rev().get(vj).get(d).forEach(uj -> {
                                    int u = base + uj;
                                    if (dist[u] == -1) {
                                        dist[u] = nd;
                                        queue.add(u);
                                    }
                                });
                            }));
                });
        return dist;
    }
}
