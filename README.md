# Sudoku CSP Lab

Java 25 and Maven application for the Sudoku CSP assignment, with a JavaFX
interface for solving, playing, and generating puzzles.

`Sudoku` represents the 9x9 grid as nine `Box` instances. It enforces
row/column uniqueness, while each box enforces uniqueness within its 3x3 area.
The GUI's **Box storage** selector chooses array, long-nibble, or pair-packed-int
storage for the boards used by the application. The selected implementation is
applied immediately to the retained puzzle states and to subsequently generated
boards; it lasts for the current application session. Backend-created boards
default to array storage unless an implementation is explicitly supplied.
It can also return the candidate digits for an empty cell using all three constraints.
`Box` defines the box operations, including querying missing digits.
`AbstractBox` provides shared validation and query behavior; `ArrayBox`,
`LongNibbleBox`, and `PairPackedIntBox` provide different storage
representations. Empty cells are represented by `0`.
`BacktrackingSolver` provides in-place backtracking and restores the board
when it cannot find a solution. Its `Heuristic` options can be combined:
`MINIMUM_REMAINING_VALUES` selects the next cell, `LEAST_CONSTRAINING_VALUE`
orders candidate digits, and `FORWARD_CHECKING` detects empty peer domains
early. `ARC_CONSISTENCY` runs AC-3 before each search step and assigns singleton
domains. An empty heuristic set selects naive row-major search with ascending
candidate order and no optional propagation; settings can be read or changed
on an existing solver. When AC-3 is enabled, the solver records every directed
arc it examines, including unchanged domains, for step-by-step inspection.
`BacktrackingSolver.isSolvable` checks a board without modifying it, while
`solve` continues to leave a found solution on the supplied board.
`ArcConsistencyPropagator` applies AC-3 to the pairwise Sudoku constraints,
records every examined directed arc (including unchanged domains), and assigns
singleton domains. Its result reports whether propagation solved the board,
found a contradiction, or stalled with unresolved cells; the backtracking solver
can run it before each search step and exposes the ordered trace by search node.
`SudokuGenerator.generate(emptyCellCount)` uses randomized backtracking to fill
a complete board, then removes exactly that many cells. This guarantees at
least one solution; the empty-cell count does not guarantee a difficulty.
`SudokuGenerator.generate(Difficulty)` rates candidates using the default naive
solver's visited-node count. Its result includes the requested tier, measured
tier, and node count. After 1,000 attempts it returns the closest candidate if
an exact match was not found. These bands measure this solver's search effort,
not human solving techniques.

## Run the application

Launch the JavaFX desktop application with Maven:

```sh
mvn javafx:run
```

The **Solve** tab accepts a puzzle and lets you select search heuristics,
including AC-3 propagation. After solving, its AC-3 panel shows each arc,
the peer domain consulted, the source domain before and after revision, and
whether that arc changed the domain. **Reset** restores the submitted puzzle.
Choose a box storage implementation from the selector in the application header.
The **Play** tab rejects entries that are not currently legal candidates and
**Reset** restores the loaded or saved starting puzzle. Use **Set current entries
as puzzle** to mark manually entered clues as the starting state. The **Generate**
tab creates puzzles by difficulty or by empty-cell count; generated puzzles are
guaranteed solvable but are not required to have a unique solution.

## Test

Run the unit tests with Java 25 and Maven:

```sh
mvn test
```

The compiler also runs with `-Xlint:all`. To run SpotBugs as well as tests:

```sh
mvn verify
```

SpotBugs findings fail the verification build so they can be addressed before
the project is considered clean.

Production code belongs in `src/main/java`; tests belong in `src/test/java`.
`AbstractBoxTest` contains the shared contract tests; each implementation's test
class supplies empty and initial-value factories so the same behavior and
constructor validation are checked for every `Box` implementation.
