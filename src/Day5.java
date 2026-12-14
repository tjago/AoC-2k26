import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Day5 {

    private static final Path INPUT_PATH = Path.of("res/Day5.txt");
    private static final int MAX_DISPLAY = 9_999;

    private record BfsState(Set<Integer> visited, Set<Integer> frontier) {}

    public static void main(String[] args) throws IOException {
        var solver = new Day5();
        System.out.println("result of Day 5 puzzle is: " + solver.solution());
        System.out.println("result of Day 5 Part 2 puzzle is: " + solver.solutionPart2());
    }

    private long solution() throws IOException {
        return sumReachableInPresses(Files.readString(INPUT_PATH), 3);
    }

    private long solutionPart2() throws IOException {
        return sumAllReachable(Files.readString(INPUT_PATH));
    }

    long sumReachableInPresses(String input, int maxPresses) {
        List<IntUnaryOperator> buttons = parseButtons(input);
        return Stream.iterate(new BfsState(Set.of(0), Set.of(0)), s -> step(s, buttons))
                .skip(maxPresses)
                .findFirst()
                .orElseThrow()
                .visited()
                .stream()
                .mapToLong(Integer::longValue)
                .sum();
    }

    long sumAllReachable(String input) {
        List<IntUnaryOperator> buttons = parseButtons(input);
        return Stream.iterate(
                        new BfsState(Set.of(0), Set.of(0)),
                        s -> !s.frontier().isEmpty(),
                        s -> step(s, buttons))
                .reduce((first, second) -> second)
                .orElseThrow()
                .visited()
                .stream()
                .mapToLong(Integer::longValue)
                .sum();
    }

    private static BfsState step(BfsState state, List<IntUnaryOperator> buttons) {
        Set<Integer> nextFrontier = state.frontier().stream()
                .flatMap(v -> buttons.stream().map(op -> op.applyAsInt(v)))
                .filter(v -> v >= 0 && v <= MAX_DISPLAY && !state.visited().contains(v))
                .collect(Collectors.toUnmodifiableSet());
        Set<Integer> nextVisited = Stream.concat(state.visited().stream(), nextFrontier.stream())
                .collect(Collectors.toUnmodifiableSet());
        return new BfsState(nextVisited, nextFrontier);
    }

    private static List<IntUnaryOperator> parseButtons(String input) {
        return Arrays.stream(input.trim().split("\\s+"))
                .filter(token -> token.startsWith("[") && token.endsWith("]"))
                .map(token -> token.substring(1, token.length() - 1))
                .map(Day5::toOperation)
                .toList();
    }

    private static IntUnaryOperator toOperation(String spec) {
        if (spec.equals("oct")) {
            return v -> Integer.parseInt(Integer.toOctalString(v));
        }
        if (spec.equals("bksp")) {
            return v -> v / 10;
        }
        if (spec.startsWith("*")) {
            int factor = Integer.parseInt(spec.substring(1));
            return v -> v * factor;
        }
        if (spec.startsWith("/")) {
            int divisor = Integer.parseInt(spec.substring(1));
            return v -> v / divisor;
        }
        if (spec.contains("->")) {
            char from = spec.charAt(0);
            char to = spec.charAt(spec.length() - 1);
            return v -> Integer.parseInt(String.valueOf(v).replace(from, to));
        }
        int digit = Integer.parseInt(spec);
        return v -> v * 10 + digit;
    }
}
