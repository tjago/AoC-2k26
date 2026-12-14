import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Day12 {

    private static final Path INPUT_PATH = Path.of("res/Day12.txt");
    private static final char START_ROOM = 'T';
    private static final int EXPANSIONS = 8;

    private enum Side {
        NORTH(-1, 0),
        SOUTH(1, 0),
        WEST(0, -1),
        EAST(0, 1);

        final int dr, dc;

        Side(int dr, int dc) {
            this.dr = dr;
            this.dc = dc;
        }

        Side opposite() {
            return switch (this) {
                case NORTH -> SOUTH;
                case SOUTH -> NORTH;
                case WEST -> EAST;
                case EAST -> WEST;
            };
        }

        Pos doorPos(int k) {
            int mid = k / 2;
            return switch (this) {
                case NORTH -> new Pos(0, mid);
                case SOUTH -> new Pos(k - 1, mid);
                case WEST -> new Pos(mid, 0);
                case EAST -> new Pos(mid, k - 1);
            };
        }
    }

    private record Pos(int row, int col) {
        Pos step(Side side) {
            return new Pos(row + side.dr, col + side.dc);
        }

        boolean inBounds(int k) {
            return row >= 0 && row < k && col >= 0 && col < k;
        }
    }

    private record Room(char name, List<String> recursive, List<String> mundane) {
        int size() {
            return mundane.size();
        }
    }

    private record DoorNode(Pos pos, Side side) {}

    private record BfsState(Map<Pos, Long> dists, Set<Pos> frontier, long depth) {}

    private record WaveState(Map<DoorNode, Long> dists, Set<DoorNode> active) {}

    public static void main(String[] args) throws IOException {
        var solver = new Day12();
        System.out.println("result of Day 12 puzzle is: " + solver.solution());
    }

    private long solution() throws IOException {
        return shortestAcrossWorkshop(Files.readString(INPUT_PATH), START_ROOM, EXPANSIONS);
    }

    long shortestAcrossWorkshop(String rawInput, char startRoom, int expansions) {
        Map<Character, Room> rooms = parseRooms(rawInput);

        Map<Character, Map<Side, Map<Side, Long>>> baseDists = rooms.values().stream()
                .collect(Collectors.toUnmodifiableMap(Room::name, Day12::mundaneDoorDistances));

        Map<Character, Map<Side, Map<Side, Long>>> finalDists = Stream.iterate(
                        baseDists,
                        prev -> expandLevel(rooms, prev))
                .skip(expansions + 1L)
                .findFirst()
                .orElseThrow();

        return finalDists.get(startRoom).get(Side.WEST).get(Side.EAST);
    }

    private static Map<Character, Room> parseRooms(String rawInput) {
        String normalized = rawInput.replace("\r\n", "\n").replace("\r", "\n").trim();
        return Arrays.stream(normalized.split("(?=Room \")"))
                .map(String::trim)
                .filter(block -> block.startsWith("Room \""))
                .map(block -> {
                    char name = block.charAt(6);
                    String[] sections = block.split("\n[ \t]*\n+");
                    List<String> recursive = Arrays.stream(sections[1].split("\n"))
                            .map(String::trim).filter(s -> !s.isEmpty()).toList();
                    List<String> mundane = Arrays.stream(sections[2].split("\n"))
                            .map(String::trim).filter(s -> !s.isEmpty()).toList();
                    return new Room(name, recursive, mundane);
                })
                .collect(Collectors.toUnmodifiableMap(Room::name, r -> r));
    }

    private static Map<Side, Map<Side, Long>> mundaneDoorDistances(Room room) {
        int k = room.size();
        Set<Pos> open = IntStream.range(0, k)
                .boxed()
                .flatMap(r -> IntStream.range(0, k)
                        .filter(c -> room.mundane().get(r).charAt(c) == '.')
                        .mapToObj(c -> new Pos(r, c)))
                .collect(Collectors.toUnmodifiableSet());

        return Arrays.stream(Side.values())
                .collect(Collectors.toUnmodifiableMap(
                        startSide -> startSide,
                        startSide -> {
                            Map<Pos, Long> dists = bfsGrid(open, startSide.doorPos(k));
                            return Arrays.stream(Side.values())
                                    .filter(endSide -> dists.containsKey(endSide.doorPos(k)))
                                    .collect(Collectors.toUnmodifiableMap(
                                            endSide -> endSide,
                                            endSide -> dists.get(endSide.doorPos(k))));
                        }));
    }

    private static Map<Pos, Long> bfsGrid(Set<Pos> open, Pos start) {
        return Stream.iterate(
                        new BfsState(Map.of(start, 0L), Set.of(start), 0L),
                        s -> !s.frontier().isEmpty(),
                        s -> {
                            long nextDepth = s.depth() + 1;
                            Set<Pos> nextFrontier = s.frontier().stream()
                                    .flatMap(p -> Arrays.stream(Side.values()).map(p::step))
                                    .filter(p -> open.contains(p) && !s.dists().containsKey(p))
                                    .collect(Collectors.toUnmodifiableSet());
                            Map<Pos, Long> nextDists = Stream.concat(
                                            s.dists().entrySet().stream(),
                                            nextFrontier.stream().map(p -> Map.entry(p, nextDepth)))
                                    .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
                            return new BfsState(nextDists, nextFrontier, nextDepth);
                        })
                .reduce((first, second) -> second)
                .orElseThrow()
                .dists();
    }

    private static Map<Character, Map<Side, Map<Side, Long>>> expandLevel(
            Map<Character, Room> rooms,
            Map<Character, Map<Side, Map<Side, Long>>> subDists) {
        return rooms.values().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Room::name,
                        room -> expandedDoorDistances(room, subDists)));
    }

    private static Map<Side, Map<Side, Long>> expandedDoorDistances(
            Room room,
            Map<Character, Map<Side, Map<Side, Long>>> subDists) {
        int k = room.size();
        return Arrays.stream(Side.values())
                .collect(Collectors.toUnmodifiableMap(
                        startSide -> startSide,
                        startSide -> {
                            DoorNode start = new DoorNode(startSide.doorPos(k), startSide);
                            Map<DoorNode, Long> dists = relaxShortestPaths(room, subDists, start);
                            return Arrays.stream(Side.values())
                                    .filter(endSide -> dists.containsKey(new DoorNode(endSide.doorPos(k), endSide)))
                                    .collect(Collectors.toUnmodifiableMap(
                                            endSide -> endSide,
                                            endSide -> dists.get(new DoorNode(endSide.doorPos(k), endSide))));
                        }));
    }

    private static Map<DoorNode, Long> relaxShortestPaths(
            Room room,
            Map<Character, Map<Side, Map<Side, Long>>> subDists,
            DoorNode start) {
        int k = room.size();
        return Stream.iterate(
                        new WaveState(Map.of(start, 0L), Set.of(start)),
                        s -> !s.active().isEmpty(),
                        s -> {
                            Map<DoorNode, Long> candidates = s.active().stream()
                                    .flatMap(node -> outgoingEdges(node, s.dists().get(node), room, subDists, k))
                                    .collect(Collectors.toMap(
                                            Map.Entry::getKey,
                                            Map.Entry::getValue,
                                            Math::min));

                            Map<DoorNode, Long> improved = candidates.entrySet().stream()
                                    .filter(e -> e.getValue() < s.dists().getOrDefault(e.getKey(), Long.MAX_VALUE))
                                    .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

                            Map<DoorNode, Long> nextDists = Stream.concat(
                                            s.dists().entrySet().stream(),
                                            improved.entrySet().stream())
                                    .collect(Collectors.toUnmodifiableMap(
                                            Map.Entry::getKey,
                                            Map.Entry::getValue,
                                            Math::min));

                            return new WaveState(nextDists, improved.keySet());
                        })
                .reduce((first, second) -> second)
                .orElseThrow()
                .dists();
    }

    private static Stream<Map.Entry<DoorNode, Long>> outgoingEdges(
            DoorNode node,
            long currentDist,
            Room room,
            Map<Character, Map<Side, Map<Side, Long>>> subDists,
            int k) {
        char subRoom = room.recursive().get(node.pos().row()).charAt(node.pos().col());
        Map<Side, Long> internalTargets = subDists.get(subRoom).get(node.side());

        Stream<Map.Entry<DoorNode, Long>> internal = internalTargets.entrySet().stream()
                .filter(e -> e.getKey() != node.side())
                .map(e -> Map.entry(new DoorNode(node.pos(), e.getKey()), currentDist + e.getValue()));

        Pos nextPos = node.pos().step(node.side());
        Stream<Map.Entry<DoorNode, Long>> external = nextPos.inBounds(k)
                ? Stream.of(Map.entry(new DoorNode(nextPos, node.side().opposite()), currentDist + 1))
                : Stream.empty();

        return Stream.concat(internal, external);
    }
}
