import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class Day4 {

    private static final Path INPUT_PATH = Path.of("res/Day4.txt");

    public static void main(String[] args) throws IOException {
        var solver = new Day4();
        System.out.println("result of Day 4 puzzle is: " + solver.solution());
        System.out.println("result of Day 4 Part 2 puzzle is: " + solver.solutionPart2());
    }

    private long solution() throws IOException {
        return sumShortestPatterns(Files.readAllLines(INPUT_PATH));
    }

    private int solutionPart2() throws IOException {
        return combinedShortestPattern(Files.readAllLines(INPUT_PATH));
    }

    long sumShortestPatterns(List<String> rawLines) {
        return rawLines.stream()
                .filter(line -> !line.isBlank())
                .mapToLong(Day4::shortestPatternLength)
                .sum();
    }

    int combinedShortestPattern(List<String> rawLines) {
        String combined = rawLines.stream()
                .filter(line -> !line.isBlank())
                .collect(Collectors.joining());
        return shortestPatternLength(combined);
    }

    static int shortestPatternLength(String barcode) {
        return IntStream.rangeClosed(1, barcode.length())
                .filter(period -> isValidPeriod(barcode, period))
                .findFirst()
                .orElseThrow();
    }

    private static boolean isValidPeriod(String barcode, int period) {
        int n = barcode.length();
        return IntStream.range(0, period)
                .allMatch(offset -> IntStream.iterate(offset, i -> i < n, i -> i + period)
                        .map(barcode::charAt)
                        .filter(c -> c != '?')
                        .distinct()
                        .limit(2)
                        .count() <= 1);
    }
}
