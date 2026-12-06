import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class Day1 {
    public static void main(String[] args) throws IOException {

        System.out.println("Solution for Day 1 part 1 result: " + new Day1().solution(true) );
        System.out.println("Solution for Day 1 part 2 result: " + new Day1().solution(false) );
    }

    private int solution(boolean orderDescending) throws IOException {
        return Files
                .lines(Path.of("res/Day1.txt"))
                .map(Integer::parseInt)
                .collect(Collectors.groupingBy(integer -> integer, Collectors.counting()))
                .entrySet()
                .stream()
                .sorted(orderDescending ? Map.Entry.<Integer, Long>comparingByValue().reversed()
                        : Map.Entry.comparingByValue() //standard ascending order
                )
                .limit(3)
                .map(Map.Entry::getKey)
                .reduce((integer, integer2) -> integer * integer2)
                .get();
    }
}
