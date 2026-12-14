import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Day9 {

    private static final Path INPUT_PATH = Path.of("res/Day9.txt");

    // Direction bits: N=1, S=2, E=4, W=8
    private static final int[] DR = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, 1, -1};
    private static final int[] BIT = {1, 2, 4, 8};
    private static final int[] OPP = {2, 1, 8, 4};

    // Pipe shapes: 0:'|', 1:'-', 2:'F', 3:'7', 4:'L', 5:'J'
    private static final int[] PIPE_MASK = {1 | 2, 4 | 8, 2 | 4, 2 | 8, 1 | 4, 1 | 8};
    private static final char[] PIPE_CHAR = {'|', '-', 'F', '7', 'L', 'J'};
    private static final long[] BASE_TIME = {2, 3, 5, 7, 11, 13};
    private static final int ALL_PIPES = 0b111111;

    private record Board(int rows, int cols, int totalPipes, int[] dom) {
        int idx(int r, int c) {
            return r * cols + c;
        }

        boolean inBounds(int r, int c) {
            return r >= 0 && r < rows && c >= 0 && c < cols;
        }
    }

    private record StepResult(int[] dom, boolean changed, boolean valid) {}

    private record Components(int[] parent, int[] size) {
        int find(int x) {
            int p = parent[x];
            if (p == x) {
                return x;
            }
            int root = find(p);
            parent[x] = root;
            return root;
        }

        boolean unionCheckLoop(int a, int b, int totalPipes) {
            int ra = find(a);
            int rb = find(b);
            if (ra == rb) {
                return size[ra] == totalPipes;
            }
            parent[ra] = rb;
            size[rb] += size[ra];
            return true;
        }
    }

    public static void main(String[] args) throws IOException {
        var solver = new Day9();
        System.out.println("result of Day 9 puzzle is: " + solver.solution());
        System.out.println("result of Day 9 Part 2 puzzle is: " + solver.solutionPart2());
    }

    private long solution() throws IOException {
        return calculatePrintTime(Files.readAllLines(INPUT_PATH), false);
    }

    private long solutionPart2() throws IOException {
        return calculatePrintTime(Files.readAllLines(INPUT_PATH), true);
    }

    long calculatePrintTime(List<String> rawLines, boolean singleLoop) {
        Board board = parseBoard(rawLines);
        int[] resolved = singleLoop
                ? solveSingleLoop(board, board.dom()).orElseThrow(() -> new IllegalStateException("No single-loop solution"))
                : arcConsistent(board, board.dom()).dom();
        return score(board, resolved);
    }

    private static Board parseBoard(List<String> rawLines) {
        List<String> lines = rawLines.stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .toList();
        int rows = lines.size();
        int cols = lines.getFirst().length();
        int[] dom = IntStream.range(0, rows * cols)
                .map(i -> initialMask(lines.get(i / cols).charAt(i % cols)))
                .toArray();
        int totalPipes = (int) Arrays.stream(dom).filter(m -> m != 0).count();
        return new Board(rows, cols, totalPipes, dom);
    }

    private static int initialMask(char ch) {
        if (ch == '#') {
            return 0;
        }
        if (ch == '.') {
            return ALL_PIPES;
        }
        return IntStream.range(0, 6)
                .filter(i -> PIPE_CHAR[i] == ch)
                .map(i -> 1 << i)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unexpected tile: " + ch));
    }

    private static StepResult arcConsistent(Board board, int[] initial) {
        return Stream.iterate(
                        new StepResult(initial, true, true),
                        s -> s.valid() && s.changed(),
                        s -> arcStep(board, s.dom()))
                .reduce((first, second) -> second)
                .map(s -> s.valid() && s.changed() ? arcStep(board, s.dom()) : s)
                .orElseThrow();
    }

    private static StepResult arcStep(Board board, int[] dom) {
        int[] next = IntStream.range(0, dom.length)
                .map(idx -> dom[idx] == 0 ? 0 : refineCell(board, dom, idx))
                .toArray();
        boolean valid = IntStream.range(0, dom.length)
                .noneMatch(i -> dom[i] != 0 && next[i] == 0);
        boolean changed = !Arrays.equals(dom, next);
        return new StepResult(next, changed, valid);
    }

    private static int refineCell(Board board, int[] dom, int idx) {
        int old = dom[idx];
        int r = idx / board.cols();
        int c = idx % board.cols();
        return IntStream.range(0, 6)
                .filter(i -> (old & (1 << i)) != 0)
                .filter(i -> IntStream.range(0, 4).allMatch(d -> isDirCompatible(board, dom, r, c, i, d)))
                .map(i -> 1 << i)
                .reduce(0, (a, b) -> a | b);
    }

    private static boolean isDirCompatible(Board board, int[] dom, int r, int c, int pipeIdx, int d) {
        boolean connects = (PIPE_MASK[pipeIdx] & BIT[d]) != 0;
        int nr = r + DR[d];
        int nc = c + DC[d];
        int ndom = board.inBounds(nr, nc) ? dom[board.idx(nr, nc)] : 0;
        if (ndom == 0) {
            return !connects;
        }
        boolean anyOpp = IntStream.range(0, 6)
                .anyMatch(j -> (ndom & (1 << j)) != 0 && (PIPE_MASK[j] & OPP[d]) != 0);
        boolean allOpp = IntStream.range(0, 6)
                .filter(j -> (ndom & (1 << j)) != 0)
                .allMatch(j -> (PIPE_MASK[j] & OPP[d]) != 0);
        return (!connects || anyOpp) && (connects || !allOpp);
    }

    private static boolean definitelyConnects(int mask, int dir) {
        return mask != 0 && IntStream.range(0, 6)
                .filter(i -> (mask & (1 << i)) != 0)
                .allMatch(i -> (PIPE_MASK[i] & BIT[dir]) != 0);
    }

    private static StepResult propagateWithLoopRule(Board board, int[] initial) {
        return Stream.iterate(
                        new StepResult(initial, true, true),
                        s -> s.valid() && s.changed(),
                        s -> loopPropagationStep(board, s.dom()))
                .reduce((first, second) -> second)
                .map(s -> s.valid() && s.changed() ? loopPropagationStep(board, s.dom()) : s)
                .orElseThrow();
    }

    private static StepResult loopPropagationStep(Board board, int[] startDom) {
        StepResult ac = arcConsistent(board, startDom);
        if (!ac.valid()) {
            return ac;
        }
        int[] dom = ac.dom();
        int n = dom.length;
        int[] parent = IntStream.range(0, n).toArray();
        int[] size = IntStream.generate(() -> 1).limit(n).toArray();
        var comps = new Components(parent, size);

        // Union definite South (d=1) and East (d=2) edges; fail if premature loop closes
        boolean noPrematureLoop = IntStream.range(0, n)
                .filter(idx -> dom[idx] != 0)
                .allMatch(idx -> IntStream.of(1, 2).allMatch(d -> {
                    int r = idx / board.cols();
                    int c = idx % board.cols();
                    int nr = r + DR[d];
                    int nc = c + DC[d];
                    if (!board.inBounds(nr, nc) || dom[board.idx(nr, nc)] == 0 || !definitelyConnects(dom[idx], d)) {
                        return true;
                    }
                    return comps.unionCheckLoop(idx, board.idx(nr, nc), board.totalPipes());
                }));

        if (!noPrematureLoop) {
            return new StepResult(dom, false, false);
        }

        int[] next = IntStream.range(0, n)
                .map(idx -> Integer.bitCount(dom[idx]) <= 1 ? dom[idx] : filterPrematureLoops(board, dom, comps, idx))
                .toArray();
        boolean valid = IntStream.range(0, n)
                .noneMatch(i -> dom[i] != 0 && next[i] == 0);
        boolean changed = !Arrays.equals(dom, next);
        return new StepResult(next, changed, valid);
    }

    private static int filterPrematureLoops(Board board, int[] dom, Components comps, int idx) {
        int old = dom[idx];
        int r = idx / board.cols();
        int c = idx % board.cols();
        int rc = comps.find(idx);
        return IntStream.range(0, 6)
                .filter(i -> (old & (1 << i)) != 0)
                .filter(i -> {
                    int[] dirs = IntStream.range(0, 4)
                            .filter(d -> (PIPE_MASK[i] & BIT[d]) != 0)
                            .toArray();
                    int d1 = dirs[0], d2 = dirs[1];
                    int n1 = board.idx(r + DR[d1], c + DC[d1]);
                    int n2 = board.idx(r + DR[d2], c + DC[d2]);
                    boolean def1 = definitelyConnects(old, d1);
                    boolean def2 = definitelyConnects(old, d2);
                    int r1 = comps.find(n1);
                    int r2 = comps.find(n2);
                    if (!def1 && rc == r1 && comps.size()[rc] < board.totalPipes()) {
                        return false;
                    }
                    if (!def2 && rc == r2 && comps.size()[rc] < board.totalPipes()) {
                        return false;
                    }
                    if (!def1 && !def2 && r1 == r2
                            && (comps.size()[r1] + (rc == r1 ? 0 : comps.size()[rc])) < board.totalPipes()) {
                        return false;
                    }
                    return true;
                })
                .map(i -> 1 << i)
                .reduce(0, (a, b) -> a | b);
    }

    private static Optional<int[]> solveSingleLoop(Board board, int[] startDom) {
        StepResult prop = propagateWithLoopRule(board, startDom);
        if (!prop.valid()) {
            return Optional.empty();
        }
        int[] dom = prop.dom();
        Optional<Integer> branchIdx = IntStream.range(0, dom.length)
                .filter(i -> Integer.bitCount(dom[i]) > 1)
                .boxed()
                .min((a, b) -> Integer.compare(Integer.bitCount(dom[a]), Integer.bitCount(dom[b])));

        if (branchIdx.isEmpty()) {
            return Optional.of(dom);
        }

        int idx = branchIdx.get();
        int mask = dom[idx];
        return IntStream.range(0, 6)
                .filter(i -> (mask & (1 << i)) != 0)
                .mapToObj(i -> {
                    int[] copy = dom.clone();
                    copy[idx] = 1 << i;
                    return solveSingleLoop(board, copy);
                })
                .flatMap(Optional::stream)
                .findFirst();
    }

    private static long score(Board board, int[] dom) {
        return IntStream.range(0, dom.length)
                .filter(idx -> Integer.bitCount(dom[idx]) == 1)
                .mapToLong(idx -> {
                    int pipeIdx = Integer.numberOfTrailingZeros(dom[idx]);
                    int r = idx / board.cols();
                    int c = idx % board.cols();
                    return BASE_TIME[pipeIdx] * (1L + r + 1000L * c);
                })
                .sum();
    }
}
