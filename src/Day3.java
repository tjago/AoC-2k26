import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

public class Day3 {

    private static final Path INPUT_PATH = Path.of("res/Day3.txt");

    private record Point(int row, int col) {}

    public static void main(String[] args) throws IOException {
        var solver = new Day3();
        System.out.println("result of Day 3 puzzle is: " + solver.solution());
        System.out.println("result of Day 3 Part 2 puzzle is: " + solver.solutionPart2());
    }

    private long solution() throws IOException {
        return countSquares(Files.readAllLines(INPUT_PATH), false);
    }

    private long solutionPart2() throws IOException {
        return countSquares(Files.readAllLines(INPUT_PATH), true);
    }

    long countSquares(List<String> rawLines, boolean includeTilted) {
        List<Point> trees = parseTrees(rawLines);
        Set<Point> treeSet = Set.copyOf(trees);

        return IntStream.range(0, trees.size())
                .mapToLong(i -> {
                    Point a = trees.get(i);
                    var candidates = IntStream.range(i + 1, trees.size())
                            .mapToObj(trees::get);
                    var validPairs = includeTilted
                            ? candidates.filter(b -> b.col() > a.col())
                            : candidates.takeWhile(b -> b.row() == a.row());
                    return validPairs
                            .filter(b -> hasRemainingCorners(a, b, treeSet))
                            .count();
                })
                .sum();
    }

    private static List<Point> parseTrees(List<String> rawLines) {
        List<String> lines = rawLines.stream()
                .filter(line -> !line.isBlank())
                .toList();

        return IntStream.range(0, lines.size())
                .boxed()
                .flatMap(r -> IntStream.range(0, lines.get(r).length())
                        .filter(c -> lines.get(r).charAt(c) == '#')
                        .mapToObj(c -> new Point(r, c)))
                .toList();
    }

    private static boolean hasRemainingCorners(Point a, Point b, Set<Point> treeSet) {
        int dr = b.row() - a.row();
        int dc = b.col() - a.col();
        return treeSet.contains(new Point(a.row() + dc, a.col() - dr))
                && treeSet.contains(new Point(b.row() + dc, b.col() - dr));
    }
}
