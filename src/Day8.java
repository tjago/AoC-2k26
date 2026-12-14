import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

public class Day8 {

    private static final Path INPUT_PATH = Path.of("res/Day8.txt");
    private static final long PART2_OFFSET = 100_000_000_000_000L;

    public static void main(String[] args) throws IOException {
        var solver = new Day8();
        System.out.println("result of Day 8 puzzle is: " + solver.solution());
        System.out.println("result of Day 8 Part 2 puzzle is: " + solver.solutionPart2());
    }

    private String solution() throws IOException {
        return extractPassword(Files.readAllLines(INPUT_PATH), 0L);
    }

    private String solutionPart2() throws IOException {
        return extractPassword(Files.readAllLines(INPUT_PATH), PART2_OFFSET);
    }

    String extractPassword(List<String> rawLines, long startOffset) {
        Map<String, String> params = rawLines.stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .map(line -> line.split(":\\s*", 2))
                .collect(Collectors.toUnmodifiableMap(parts -> parts[0], parts -> parts[1]));

        String seed = params.get("Seed");
        long start = Long.parseLong(params.get("Password start")) + startOffset;
        int length = Integer.parseInt(params.get("Password length"));

        return LongStream.range(start, start + length)
                .mapToObj(pos -> String.valueOf(charAt(seed, pos)))
                .collect(Collectors.joining());
    }

    private static char charAt(String seed, long oneBasedPos) {
        long len = seed.length();
        long reducedPos = LongStream.iterate(oneBasedPos, p -> prevPos(p, len))
                .dropWhile(p -> p > len)
                .findFirst()
                .orElseThrow();
        return seed.charAt((int) (reducedPos - 1));
    }

    private static long prevPos(long p, long seedLen) {
        long k = p - seedLen;
        long approx = (long) Math.floor((Math.sqrt(1.0 + 8.0 * k) - 1.0) / 2.0);
        long n = LongStream.iterate(Math.max(1L, approx - 1), x -> x + 1)
                .filter(x -> x * (x + 1) / 2 >= k)
                .findFirst()
                .orElseThrow();
        long offset = k - (n - 1) * n / 2;
        return 2 * n - offset;
    }
}
