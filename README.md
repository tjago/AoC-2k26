# Advent of Code 2026 — Java 23 Solutions

Modern **Java 23** solutions for all 12 days of [Advent of Code 2026](https://adventofcode.com/2026), written in a functional **Java Streams** style (using `record`s, `IntStream`/`LongStream`/`Stream`, `Stream.iterate`, pattern-matching `switch`, and immutable collections).

## Project Layout

```text
AoC2k26/
├── src/          # Day1.java – Day12.java
├── res/          # Puzzle inputs (Day1.txt – Day12.txt) and sample inputs
└── out/          # Compiled .class output (gitignored)
```

## Running Solutions (JDK 23)

Compile and run any day from the project root:

```bash
# Standard days (Day 1, Days 3–12)
javac -d out/production/AoC2k26 src/Day3.java
java -cp out/production/AoC2k26 Day3

# Day 2 uses Java 23 preview Stream Gatherers (Gatherers.windowSliding)
javac --enable-preview --release 23 -d out/production/AoC2k26 src/Day2.java
java --enable-preview -cp out/production/AoC2k26 Day2
```

---

## Day-by-Day Breakdown: Concepts & Data Structures

| Day | Puzzle | Solution | Primary Algorithmic Theme |
| :-: | :--- | :--- | :--- |
| 1 | Dusty Shed | [Day1.java](src/Day1.java) | Frequency counting & top-K selection |
| 2 | Fulminating Farmland | [Day2.java](src/Day2.java) | Sliding windows & cyclic modular distance |
| 3 | Foggy Forest | [Day3.java](src/Day3.java) | 2D lattice geometry & canonical deduplication |
| 4 | Perilous Pier | [Day4.java](src/Day4.java) | String periodicity with wildcards |
| 5 | Rhythmic Factory | [Day5.java](src/Day5.java) | State-space BFS & fixed-point reachability |
| 6 | Obscured Airfield | [Day6.java](src/Day6.java) | Graph-to-grid reconstruction & dihedral symmetries |
| 7 | Lava Flows | [Day7.java](src/Day7.java) | Sparse exact linear algebra (Gauss-Jordan RREF) |
| 8 | Word Pass | [Day8.java](src/Day8.java) | Inverse index mapping ($O(\log\log N)$ without materialization) |
| 9 | Peaceful Parlor | [Day9.java](src/Day9.java) | Constraint propagation, single-loop Union-Find & backtracking |
| 10 | Icy Expanse | [Day10.java](src/Day10.java) | Multi-agent A\* search & Pattern Database (PDB) heuristics |
| 11 | Sprawling Warehouse | [Day11.java](src/Day11.java) | Virtual machine execution & backward interval preimages |
| 12 | Unfathomable Workshop | [Day12.java](src/Day12.java) | Hierarchical dynamic programming & fractal graph contraction |

---

### Day 1 — Dusty Shed ([Day1.java](src/Day1.java))
- **Problem:** Count occurrences of integer IDs and multiply the 3 most frequent (Part 1) or 3 least frequent (Part 2).
- **Programming Concepts:** Frequency aggregation, comparator ordering (ascending vs. descending), top-$K$ slicing, and fold/reduction.
- **Data Structures & Java Features:** `Map<Integer, Long>` via `Collectors.groupingBy(..., Collectors.counting())`, `Map.Entry.comparingByValue()`, `Stream.sorted()`, `limit()`, and `reduce()`.

### Day 2 — Fulminating Farmland ([Day2.java](src/Day2.java))
- **Problem:** Calculate cyclic step distances along the repeating color sequence `roygbv` (Part 1), and optimize traversal order across symbol frequencies (Part 2).
- **Programming Concepts:** Pairwise adjacent iteration (sliding window of size 2), modular/cyclic wrap-around distance, and analytical frequency shortcuts.
- **Data Structures & Java Features:** Java 23 preview `Gatherers.windowSliding(2)`, `IntStream` character streams, `Map<Character, Long>` frequency tables.

### Day 3 — Foggy Forest ([Day3.java](src/Day3.java))
- **Problem:** Count grid-aligned squares (Part 1) and squares at any rotation (Part 2) formed by trees (`#`) on a 2D map.
- **Programming Concepts:** 2D vector rotation ($\Delta r, \Delta c \mapsto \Delta c, -\Delta r$), canonical vertex ordering to eliminate double-counting without sorting or dividing, and short-circuiting row scans.
- **Data Structures & Java Features:** `record Point(int row, int col)`, row-major immutable `List<Point>`, `Set.copyOf(...)` for $O(1)$ corner lookup, `IntStream.takeWhile()`.

### Day 4 — Perilous Pier ([Day4.java](src/Day4.java))
- **Problem:** Find the shortest repeating color pattern consistent with wildcard (`?`) barcodes individually (Part 1) and after concatenating all lines into one barcode (Part 2).
- **Programming Concepts:** Modular equivalence classes ($i \bmod p$), lazy short-circuit conflict detection, and avoiding quadratic string building.
- **Data Structures & Java Features:** `IntStream.iterate` stride stepping, `.distinct().limit(2).count() <= 1` lazy validation, `Collectors.joining()`.

### Day 5 — Rhythmic Factory ([Day5.java](src/Day5.java))
- **Problem:** Simulate a 4-digit (`0..9999`) calculator with custom buttons (`[A]`, `[*A]`, `[/A]`, `[A->B]`, `[oct]`, `[bksp]`) and sum all distinct reachable values within 3 presses (Part 1) or any number of presses (Part 2).
- **Programming Concepts:** Implicit state-space Breadth-First Search (BFS), bounded vs. fixed-point reachability, base conversion (octal), and higher-order function dispatch.
- **Data Structures & Java Features:** `IntUnaryOperator` command objects, immutable `record BfsState(Set<Integer> visited, Set<Integer> frontier)`, `Stream.iterate` fixed-point traversal.

### Day 6 — Obscured Airfield ([Day6.java](src/Day6.java))
- **Problem:** Untangle an undirected square grid graph of light wires to find the center light (Part 1), then align the grid via rotations/reflections/translation to 3 anchor coordinates to locate light `2026` (Part 2).
- **Programming Concepts:** Graph-to-grid embedding via 2-corner Manhattan triangulation ($d_0 = x + y$, $d_1 = (n - 1 - x) + y$), degree-based corner detection, and rigid 2D transformations (the dihedral group $D_4$).
- **Data Structures & Java Features:** Undirected adjacency map `Map<Integer, Set<Integer>>`, `record Coord(int x, int y)`, `List<UnaryOperator<Coord>>` for all 8 $D_4$ symmetries, functional BFS.

### Day 7 — Lava Flows ([Day7.java](src/Day7.java))
- **Problem:** Resolve 2D coordinates of `SHOVEL` (Part 1) and `X` (Part 2) from absolute, relative-offset, and midpoint (`between`) rules containing cycles and disconnected components.
- **Programming Concepts:** Connected-component pruning, translating geometric constraints into linear equations, exact rational arithmetic (avoiding floating-point drift), and sparse Gauss-Jordan elimination (RREF) with minimum-degree / minimum-fill-in pivot selection.
- **Data Structures & Java Features:** Custom `record Rational(BigInteger num, BigInteger den)` with `BigInteger.gcd`, sparse `Equation` rows backed by `Map<String, Rational>`, regex `Pattern`/`Matcher`, `Stream.iterate`.

### Day 8 — Word Pass ([Day8.java](src/Day8.java))
- **Problem:** Extract a password substring from a string grown by appending reversed slices of length $1, 2, 3, \dots$ at offset ~1,600 (Part 1) and offset $10^{14}$ (Part 2).
- **Programming Concepts:** Inverse index mapping (working backwards instead of simulating), triangular number inversion ($n(n+1)/2 \ge k$), and double-logarithmic depth reduction ($p \mapsto O(\sqrt{p})$, reducing $10^{14}$ to the seed in ~6 steps).
- **Data Structures & Java Features:** Pure arithmetic with `long`, `LongStream.range` and `LongStream.iterate(...).dropWhile(...)`.

### Day 9 — Peaceful Parlor ([Day9.java](src/Day9.java))
- **Problem:** Deduce damaged pipe traces on a circuit grid via local compatibility (Part 1) and enforce a single global closed loop across the entire 140×140 board (Part 2).
- **Programming Concepts:** Constraint Satisfaction Problem (CSP) solving, arc consistency (AC-style domain filtering), bitmask domain representation, Union-Find (Disjoint Set Union) for premature sub-loop detection, and Minimum Remaining Values (MRV) backtracking fallback.
- **Data Structures & Java Features:** Flat `int[]` 6-bit pipe candidate bitmasks, direction bitfields, path-compressing Union-Find (`record Components`), `Integer.bitCount` / `Integer.numberOfTrailingZeros`, `Optional` stream search.

### Day 10 — Icy Expanse ([Day10.java](src/Day10.java))
- **Problem:** Guide groups of robots in walled mazes into shelters independently (Part 1) and under simultaneous broadcast commands (Part 2) across regions of up to 12 robots.
- **Programming Concepts:** Informed heuristic search (A\*), admissible & consistent **Pattern Database (PDB)** heuristics built via 1-robot and pairwise 2-robot reverse BFS, non-invertible transition graph reversal (wall collisions), and bit-packed joint state encoding.
- **Data Structures & Java Features:** 64-bit `long` bit-packed state keys, `PriorityQueue<AStarNode>` + `HashMap<Long, Integer>` g-scores, precomputed forward/reverse transition tables (`int[][] next`, reverse adjacency lists), `ArrayDeque`.

### Day 11 — Sprawling Warehouse ([Day11.java](src/Day11.java))
- **Problem:** Execute a single-register guarded assembly program forward from `2026` (Part 1), then count *all* integer inputs (including negatives) whose execution ends at `2026` (Part 2).
- **Programming Concepts:** Interpreter design, arbitrary-precision integer arithmetic, backward symbolic execution / exact preimage computation over piecewise-affine functions (`x + C` and `C - x`), and interval splitting & coalescing.
- **Data Structures & Java Features:** `BigInteger`, `record Interval(BigInteger lo, BigInteger hi)`, `List.reversed()`, custom $O(K \log K)$ interval-merging `Stream.collect`.

### Day 12 — Unfathomable Workshop ([Day12.java](src/Day12.java))
- **Problem:** Compute the shortest path across a recursively expanded fractal workshop of $19^{10} \times 19^{10}$ tiles after 8 recursive expansions from `Room "T"` (Part 1; Part 2 is the AoC finale star).
- **Programming Concepts:** Hierarchical / bottom-up dynamic programming, fractal graph abstraction (exploiting the Center Door invariant to collapse each super-room into a 4-terminal weighted graph), and shortest-path active-frontier wave relaxation (SPFA-style).
- **Data Structures & Java Features:** `enum Side` with Java 23 `switch` expressions, nested immutable `Map<Character, Map<Side, Map<Side, Long>>>` transition tables, `record DoorNode(Pos pos, Side side)`, `Stream.iterate` level expansion.
