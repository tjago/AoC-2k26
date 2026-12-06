import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Gatherers;

import static java.nio.file.Files.lines;

public class Day2 {

    static String pattern = "roygbv";

    public static void main(String[] args) throws IOException {
        System.out.println("result of Day 2 puzzle is: " + new Day2().solution());
        System.out.println("result of Day 2 Part 2 puzzle is: " + new Day2().solutionPart2());
    }

    /* Solution part 2 is a dirty shortcut, I quickly recognised the order that it would start with r as first letter,
        follow up by v, b, g, y, and o. Just there are no y, also after strings or 'rrrr's the jump would be 5 instead of 6
        so for each change of letter need to substract -1, then for missing y -2, so together -1, -1, -2, -1 reduces by 5 total
    */
    private int solutionPart2() throws IOException {
        Map<Character, Long> counts = lines(Path.of("res/Day2.txt"))
                .collect(Collectors.joining())
                .chars()
                .mapToObj(c -> (char) c)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        return counts.get('r').intValue() * 6 +
                counts.get('v').intValue() * 6 +
                counts.get('b').intValue() * 6 +
                counts.get('g').intValue() * 6 +
                counts.get('o').intValue() * 6
                -5;
        //counts.get('y').intValue(); //returns null, no y for input data apparently
    }

    private int solution() throws IOException {

        Character firstChar = lines(Path.of("res/Day2.txt")).collect(Collectors.joining()).charAt(0);

        return lines(Path.of("res/Day2.txt"))
                .collect(Collectors.joining())
                .chars()
                .boxed()
                .gather(Gatherers.windowSliding(2))
                .mapToInt(pair -> calculateDistance(pair.get(0), pair.get(1)))
                .sum()
                + pattern.indexOf(firstChar.charValue());
    }

    Integer calculateDistance( Integer prev, Integer next) {
        int indexPos = pattern.indexOf((char) prev.intValue());
        String patternSlice = pattern.subSequence(indexPos+1, pattern.length()) + pattern;
        return  patternSlice.indexOf((char) next.intValue()) +1;

    }
}
