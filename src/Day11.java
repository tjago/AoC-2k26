import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class Day11 {

    private static final Path INPUT_PATH = Path.of("res/Day11.txt");
    private static final BigInteger TARGET = BigInteger.valueOf(2026);

    private static final Pattern INSTR_PATTERN = Pattern.compile(
            "^acc = (?:(acc) \\+ (-?\\d+)|(-?\\d+) - acc)(?: if acc ([<>]) (-?\\d+))?$");

    record Interval(BigInteger lo, BigInteger hi) {
        Optional<Interval> clampAtMost(BigInteger max) {
            BigInteger newHi = hi.min(max);
            return lo.compareTo(newHi) <= 0 ? Optional.of(new Interval(lo, newHi)) : Optional.empty();
        }

        Optional<Interval> clampAtLeast(BigInteger min) {
            BigInteger newLo = lo.max(min);
            return newLo.compareTo(hi) <= 0 ? Optional.of(new Interval(newLo, hi)) : Optional.empty();
        }

        BigInteger size() {
            return hi.subtract(lo).add(BigInteger.ONE);
        }
    }

    private record Instruction(boolean isAdd, BigInteger constant, String cmp, BigInteger threshold) {
        BigInteger applyForward(BigInteger acc) {
            boolean cond = cmp == null
                    || (cmp.equals("<") ? acc.compareTo(threshold) < 0 : acc.compareTo(threshold) > 0);
            if (!cond) {
                return acc;
            }
            return isAdd ? acc.add(constant) : constant.subtract(acc);
        }

        private Interval invertAction(Interval iv) {
            return isAdd
                    ? new Interval(iv.lo().subtract(constant), iv.hi().subtract(constant))
                    : new Interval(constant.subtract(iv.hi()), constant.subtract(iv.lo()));
        }

        List<Interval> preimage(List<Interval> targets) {
            if (cmp == null) {
                return mergeIntervals(targets.stream().map(this::invertAction).toList());
            }
            boolean isLess = cmp.equals("<");
            BigInteger trueBound = isLess ? threshold.subtract(BigInteger.ONE) : threshold.add(BigInteger.ONE);

            Stream<Interval> fromTrue = targets.stream()
                    .map(this::invertAction)
                    .map(iv -> isLess ? iv.clampAtMost(trueBound) : iv.clampAtLeast(trueBound))
                    .flatMap(Optional::stream);

            Stream<Interval> fromFalse = targets.stream()
                    .map(iv -> isLess ? iv.clampAtLeast(threshold) : iv.clampAtMost(threshold))
                    .flatMap(Optional::stream);

            return mergeIntervals(Stream.concat(fromTrue, fromFalse).toList());
        }
    }

    public static void main(String[] args) throws IOException {
        var solver = new Day11();
        System.out.println("result of Day 11 puzzle is: " + solver.solution());
        System.out.println("result of Day 11 Part 2 puzzle is: " + solver.solutionPart2());
    }

    private BigInteger solution() throws IOException {
        return runProgram(Files.readAllLines(INPUT_PATH), TARGET);
    }

    private BigInteger solutionPart2() throws IOException {
        return countPreimages(Files.readAllLines(INPUT_PATH), TARGET);
    }

    BigInteger runProgram(List<String> rawLines, BigInteger initialAcc) {
        return parseInstructions(rawLines).stream()
                .reduce(initialAcc, (acc, instr) -> instr.applyForward(acc), (a, b) -> b);
    }

    BigInteger countPreimages(List<String> rawLines, BigInteger targetOutput) {
        return preimageIntervals(rawLines, targetOutput).stream()
                .map(Interval::size)
                .reduce(BigInteger.ZERO, BigInteger::add);
    }

    List<Interval> preimageIntervals(List<String> rawLines, BigInteger targetOutput) {
        List<Instruction> reversed = parseInstructions(rawLines).reversed();
        return reversed.stream()
                .reduce(
                        List.of(new Interval(targetOutput, targetOutput)),
                        (intervals, instr) -> instr.preimage(intervals),
                        (a, b) -> b);
    }

    private static List<Instruction> parseInstructions(List<String> rawLines) {
        return rawLines.stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .map(Day11::parseInstruction)
                .toList();
    }

    private static Instruction parseInstruction(String line) {
        Matcher m = INSTR_PATTERN.matcher(line);
        if (!m.matches()) {
            throw new IllegalArgumentException("Unrecognized instruction: " + line);
        }
        boolean isAdd = m.group(1) != null;
        BigInteger constant = new BigInteger(isAdd ? m.group(2) : m.group(3));
        String cmp = m.group(4);
        BigInteger threshold = cmp == null ? null : new BigInteger(m.group(5));
        return new Instruction(isAdd, constant, cmp, threshold);
    }

    private static List<Interval> mergeIntervals(List<Interval> raw) {
        return raw.stream()
                .sorted(Comparator.comparing(Interval::lo).thenComparing(Interval::hi))
                .collect(
                        java.util.ArrayList<Interval>::new,
                        (acc, iv) -> {
                            if (acc.isEmpty()) {
                                acc.add(iv);
                                return;
                            }
                            Interval last = acc.getLast();
                            if (iv.lo().compareTo(last.hi().add(BigInteger.ONE)) <= 0) {
                                acc.set(acc.size() - 1, new Interval(last.lo(), last.hi().max(iv.hi())));
                            } else {
                                acc.add(iv);
                            }
                        },
                        java.util.ArrayList::addAll);
    }
}
