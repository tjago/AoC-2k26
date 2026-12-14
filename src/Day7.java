import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Day7 {

    private static final Path INPUT_PATH = Path.of("res/Day7.txt");

    private static final Pattern AT_PATTERN =
            Pattern.compile("^([A-Z0-9]+) is at ([+-]?\\d+),([+-]?\\d+)$");
    private static final Pattern FROM_PATTERN =
            Pattern.compile("^([A-Z0-9]+) is ([+-]?\\d+),([+-]?\\d+) from ([A-Z0-9]+)$");
    private static final Pattern BETWEEN_PATTERN =
            Pattern.compile("^([A-Z0-9]+) is between ([A-Z0-9]+) and ([A-Z0-9]+)$");

    private record Rational(BigInteger num, BigInteger den) {
        static final Rational ZERO = new Rational(BigInteger.ZERO, BigInteger.ONE);
        static final Rational ONE = new Rational(BigInteger.ONE, BigInteger.ONE);
        static final Rational TWO = new Rational(BigInteger.TWO, BigInteger.ONE);
        static final Rational NEG_ONE = new Rational(BigInteger.ONE.negate(), BigInteger.ONE);

        static Rational of(long value) {
            return new Rational(BigInteger.valueOf(value), BigInteger.ONE);
        }

        static Rational normalized(BigInteger num, BigInteger den) {
            if (num.signum() == 0) {
                return ZERO;
            }
            if (den.signum() < 0) {
                num = num.negate();
                den = den.negate();
            }
            BigInteger g = num.gcd(den);
            return new Rational(num.divide(g), den.divide(g));
        }

        boolean isZero() {
            return num.signum() == 0;
        }

        Rational add(Rational other) {
            return normalized(num.multiply(other.den).add(other.num.multiply(den)), den.multiply(other.den));
        }

        Rational sub(Rational other) {
            return normalized(num.multiply(other.den).subtract(other.num.multiply(den)), den.multiply(other.den));
        }

        Rational mul(Rational other) {
            return normalized(num.multiply(other.num), den.multiply(other.den));
        }

        Rational div(Rational other) {
            return normalized(num.multiply(other.den), den.multiply(other.num));
        }
    }

    private record Equation(Map<String, Rational> coeffs, Rational rhsX, Rational rhsY) {
        Equation scale(Rational factor) {
            Map<String, Rational> scaled = coeffs.entrySet().stream()
                    .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> e.getValue().mul(factor)));
            return new Equation(scaled, rhsX.mul(factor), rhsY.mul(factor));
        }

        Equation eliminate(String pivotVar, Equation normalizedPivot) {
            Rational factor = coeffs.get(pivotVar);
            if (factor == null) {
                return this;
            }
            Map<String, Rational> merged = Stream.concat(
                            coeffs.keySet().stream(),
                            normalizedPivot.coeffs.keySet().stream())
                    .distinct()
                    .map(v -> Map.entry(
                            v,
                            coeffs.getOrDefault(v, Rational.ZERO)
                                    .sub(normalizedPivot.coeffs.getOrDefault(v, Rational.ZERO).mul(factor))))
                    .filter(e -> !e.getValue().isZero())
                    .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
            return new Equation(
                    merged,
                    rhsX.sub(normalizedPivot.rhsX.mul(factor)),
                    rhsY.sub(normalizedPivot.rhsY.mul(factor)));
        }
    }

    private record ComponentState(Set<String> vars, Set<String> frontier) {}

    private record RrefState(List<Equation> remaining, List<Equation> pivots) {}

    public static void main(String[] args) throws IOException {
        var solver = new Day7();
        System.out.println("result of Day 7 puzzle is: " + solver.solution());
        System.out.println("result of Day 7 Part 2 puzzle is: " + solver.solutionPart2());
    }

    private String solution() throws IOException {
        return solveForTarget(Files.readAllLines(INPUT_PATH), "SHOVEL");
    }

    private String solutionPart2() throws IOException {
        return solveForTarget(Files.readAllLines(INPUT_PATH), "X");
    }

    String solveForTarget(List<String> rawLines, String target) {
        List<Equation> allEquations = rawLines.stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .map(Day7::parseEquation)
                .toList();

        Set<String> componentVars = reachableVariables(allEquations, target);
        List<Equation> componentEqs = allEquations.stream()
                .filter(eq -> eq.coeffs().keySet().stream().anyMatch(componentVars::contains))
                .toList();

        RrefState solved = Stream.iterate(
                        new RrefState(componentEqs, List.of()),
                        state -> !state.remaining().isEmpty(),
                        Day7::pivotStep)
                .reduce((first, second) -> second)
                .orElseThrow();

        // Apply one final step if remaining had 1 equation (the last emitted state still had non-empty remaining)
        RrefState finalState = solved.remaining().isEmpty() ? solved : pivotStep(solved);

        Equation targetEq = finalState.pivots().stream()
                .filter(eq -> eq.coeffs().size() == 1 && eq.coeffs().containsKey(target))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Could not uniquely determine " + target));

        if (!targetEq.rhsX().den().equals(BigInteger.ONE) || !targetEq.rhsY().den().equals(BigInteger.ONE)) {
            throw new IllegalStateException("Non-integer solution for " + target + ": " + targetEq);
        }
        return targetEq.rhsX().num() + "," + targetEq.rhsY().num();
    }

    private static Set<String> reachableVariables(List<Equation> equations, String start) {
        Map<String, Set<String>> adjacency = equations.stream()
                .flatMap(eq -> eq.coeffs().keySet().stream()
                        .flatMap(u -> eq.coeffs().keySet().stream().map(v -> Map.entry(u, v))))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toUnmodifiableSet())));

        return Stream.iterate(
                        new ComponentState(Set.of(start), Set.of(start)),
                        s -> !s.frontier().isEmpty(),
                        s -> {
                            Set<String> nextFrontier = s.frontier().stream()
                                    .flatMap(v -> adjacency.getOrDefault(v, Set.of()).stream())
                                    .filter(v -> !s.vars().contains(v))
                                    .collect(Collectors.toUnmodifiableSet());
                            Set<String> nextVars = Stream.concat(s.vars().stream(), nextFrontier.stream())
                                    .collect(Collectors.toUnmodifiableSet());
                            return new ComponentState(nextVars, nextFrontier);
                        })
                .reduce((first, second) -> second)
                .orElseThrow()
                .vars();
    }

    private static RrefState pivotStep(RrefState state) {
        Equation pivotRaw = state.remaining().stream()
                .min(Comparator.comparingInt(eq -> eq.coeffs().size()))
                .orElseThrow();

        Map<String, Long> varFreq = state.remaining().stream()
                .flatMap(eq -> eq.coeffs().keySet().stream())
                .collect(Collectors.groupingBy(v -> v, Collectors.counting()));

        String pivotVar = pivotRaw.coeffs().keySet().stream()
                .min(Comparator.comparingLong(v -> varFreq.getOrDefault(v, Long.MAX_VALUE)))
                .orElseThrow();

        Equation normalizedPivot = pivotRaw.scale(Rational.ONE.div(pivotRaw.coeffs().get(pivotVar)));

        List<Equation> nextRemaining = state.remaining().stream()
                .filter(eq -> eq != pivotRaw)
                .map(eq -> eq.eliminate(pivotVar, normalizedPivot))
                .filter(eq -> !eq.coeffs().isEmpty())
                .toList();

        List<Equation> nextPivots = Stream.concat(
                        state.pivots().stream().map(eq -> eq.eliminate(pivotVar, normalizedPivot)),
                        Stream.of(normalizedPivot))
                .toList();

        return new RrefState(nextRemaining, nextPivots);
    }

    private static Equation parseEquation(String line) {
        Matcher at = AT_PATTERN.matcher(line);
        if (at.matches()) {
            return new Equation(
                    Map.of(at.group(1), Rational.ONE),
                    Rational.of(Long.parseLong(at.group(2))),
                    Rational.of(Long.parseLong(at.group(3))));
        }

        Matcher from = FROM_PATTERN.matcher(line);
        if (from.matches()) {
            Map<String, Rational> coeffs = combineTerms(
                    Map.entry(from.group(1), Rational.ONE),
                    Map.entry(from.group(4), Rational.NEG_ONE));
            return new Equation(
                    coeffs,
                    Rational.of(Long.parseLong(from.group(2))),
                    Rational.of(Long.parseLong(from.group(3))));
        }

        Matcher between = BETWEEN_PATTERN.matcher(line);
        if (between.matches()) {
            Map<String, Rational> coeffs = combineTerms(
                    Map.entry(between.group(1), Rational.TWO),
                    Map.entry(between.group(2), Rational.NEG_ONE),
                    Map.entry(between.group(3), Rational.NEG_ONE));
            return new Equation(coeffs, Rational.ZERO, Rational.ZERO);
        }

        throw new IllegalArgumentException("Unrecognized line: " + line);
    }

    @SafeVarargs
    private static Map<String, Rational> combineTerms(Map.Entry<String, Rational>... terms) {
        return Stream.of(terms)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, Rational::add))
                .entrySet().stream()
                .filter(e -> !e.getValue().isZero())
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}
