package edu.alexu.ai.sudoku;

import java.util.Objects;
import java.util.Random;

/**
 * Generates Sudoku puzzles by filling a board with randomized backtracking and removing cells.
 */
public final class SudokuGenerator {
    /** Total number of cells on a Sudoku board. */
    private static final int TOTAL_CELLS = Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE;

    /** Maximum number of candidates to evaluate when targeting a difficulty tier. */
    private static final int MAX_DIFFICULTY_ATTEMPTS = 1_000;

    /**
     * A generated puzzle with the requested tier and its measured search effort.
     */
    public static final class GeneratedPuzzle {
        /** Cell values retained as an independent snapshot of the puzzle. */
        private final int[][] cells;

        /** Tier requested by the caller. */
        private final Difficulty requestedDifficulty;

        /** Tier matching the measured search-node count. */
        private final Difficulty actualDifficulty;

        /** Number of search nodes visited while rating the puzzle. */
        private final long searchNodeCount;

        /** Box storage implementation used by generated puzzle copies. */
        private final BoxFactory.Implementation boxImplementation;

        /**
         * Creates a result with an independent snapshot of the generated puzzle.
         *
         * @param puzzle the generated board
         * @param requestedDifficulty the tier requested by the caller
         * @param actualDifficulty the tier matching the measured search-node count
         * @param searchNodeCount the number of nodes visited while rating the puzzle
         * @param boxImplementation storage implementation for copies of the puzzle
         */
        private GeneratedPuzzle(
                Sudoku puzzle,
                Difficulty requestedDifficulty,
                Difficulty actualDifficulty,
                long searchNodeCount,
                BoxFactory.Implementation boxImplementation) {
            Objects.requireNonNull(puzzle, "puzzle");
            this.cells = snapshot(puzzle);
            this.requestedDifficulty = Objects.requireNonNull(requestedDifficulty, "requestedDifficulty");
            this.actualDifficulty = Objects.requireNonNull(actualDifficulty, "actualDifficulty");
            this.boxImplementation = Objects.requireNonNull(boxImplementation, "boxImplementation");
            if (searchNodeCount < 1) {
                throw new IllegalArgumentException("Search node count must be positive.");
            }
            this.searchNodeCount = searchNodeCount;
        }

        /**
         * Returns a new mutable board containing the generated puzzle.
         *
         * @return an independent copy of the puzzle
         */
        public Sudoku puzzle() {
            return new Sudoku(copyCells(cells), boxImplementation);
        }

        /**
         * Returns the difficulty tier originally requested.
         *
         * @return the requested tier
         */
        public Difficulty requestedDifficulty() {
            return requestedDifficulty;
        }

        /**
         * Returns the tier matching the measured search-node count.
         *
         * @return the measured tier, which may differ from the requested tier
         */
        public Difficulty actualDifficulty() {
            return actualDifficulty;
        }

        /**
         * Returns the search nodes visited while rating this puzzle.
         *
         * @return the measured search-node count
         */
        public long searchNodeCount() {
            return searchNodeCount;
        }

        /**
         * Copies all board values from a Sudoku into a new grid.
         *
         * @param sudoku the board to snapshot
         * @return a row-major copy of its cells
         */
        private static int[][] snapshot(Sudoku sudoku) {
            int[][] cells = new int[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];
            for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
                for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                    cells[row][column] = sudoku.getCell(row, column);
                }
            }
            return cells;
        }

        /**
         * Copies a grid so callers cannot mutate the retained snapshot.
         *
         * @param source the grid to copy
         * @return a deep copy of the grid
         */
        private static int[][] copyCells(int[][] source) {
            int[][] copy = new int[source.length][];
            for (int row = 0; row < source.length; row++) {
                copy[row] = source[row].clone();
            }
            return copy;
        }
    }

    /**
     * Difficulty tiers based on the number of search nodes visited by naive
     * row-major backtracking.
     */
    public enum Difficulty {
        /** Puzzles requiring at most 100 search nodes; samples 30 to 35 empty cells. */
        EASY(30, 35, 1, 100),

        /** Puzzles requiring 101 to 1,000 search nodes; samples 36 to 49 empty cells. */
        MEDIUM(36, 49, 101, 1_000),

        /** Puzzles requiring more than 1,000 search nodes; samples 50 to 60 empty cells. */
        HARD(50, 60, 1_001, Long.MAX_VALUE);

        /** Lower bound for the candidate puzzles' empty-cell count. */
        private final int minimumEmptyCells;

        /** Upper bound for the candidate puzzles' empty-cell count. */
        private final int maximumEmptyCells;

        /** Lower bound for the accepted solver node count. */
        private final long minimumSearchNodes;

        /** Upper bound for the accepted solver node count. */
        private final long maximumSearchNodes;

        /**
         * Creates a tier with clue-removal and search-node ranges.
         *
         * @param minimumEmptyCells the minimum cells to remove when sampling candidates
         * @param maximumEmptyCells the maximum cells to remove when sampling candidates
         * @param minimumSearchNodes the minimum accepted search-node count
         * @param maximumSearchNodes the maximum accepted search-node count
         */
        Difficulty(
                int minimumEmptyCells,
                int maximumEmptyCells,
                long minimumSearchNodes,
                long maximumSearchNodes) {
            this.minimumEmptyCells = minimumEmptyCells;
            this.maximumEmptyCells = maximumEmptyCells;
            this.minimumSearchNodes = minimumSearchNodes;
            this.maximumSearchNodes = maximumSearchNodes;
        }

        /**
         * Checks whether a measured search-node count belongs to this tier.
         *
         * @param searchNodeCount the number of visited search nodes
         * @return {@code true} if the count is within this tier's range
         */
        boolean matchesSearchNodeCount(long searchNodeCount) {
            return searchNodeCount >= minimumSearchNodes && searchNodeCount <= maximumSearchNodes;
        }

        /**
         * Classifies a search-node count using this generator's tier boundaries.
         *
         * @param searchNodeCount the number of visited search nodes
         * @return the corresponding difficulty tier
         * @throws IllegalArgumentException if the count is less than one
         */
        public static Difficulty fromSearchNodeCount(long searchNodeCount) {
            if (searchNodeCount < 1) {
                throw new IllegalArgumentException("Search node count must be positive.");
            }
            for (Difficulty difficulty : values()) {
                if (difficulty.matchesSearchNodeCount(searchNodeCount)) {
                    return difficulty;
                }
            }
            throw new IllegalStateException("Search node count does not belong to a difficulty tier.");
        }

        /**
         * Measures how far a node count falls outside this tier's accepted range.
         *
         * @param searchNodeCount the number of visited search nodes
         * @return zero if it matches this tier, otherwise its distance to the nearest boundary
         */
        private long distanceFrom(long searchNodeCount) {
            if (searchNodeCount < minimumSearchNodes) {
                return minimumSearchNodes - searchNodeCount;
            }
            if (searchNodeCount > maximumSearchNodes) {
                return searchNodeCount - maximumSearchNodes;
            }
            return 0;
        }
    }

    /** Random source used to fill the board and remove clue positions. */
    private final Random random;

    /** Box storage implementation used for boards created by this generator. */
    private final BoxFactory.Implementation boxImplementation;

    /** Creates a generator with a new random source. */
    public SudokuGenerator() {
        this(BoxFactory.Implementation.ARRAY, new Random());
    }

    /**
     * Creates a generator that uses the selected box storage implementation.
     *
     * @param boxImplementation implementation used by generated boards
     * @throws NullPointerException if {@code boxImplementation} is null
     */
    public SudokuGenerator(BoxFactory.Implementation boxImplementation) {
        this(boxImplementation, new Random());
    }

    /**
     * Creates a generator using the supplied random source.
     *
     * @param random the random source for generation
     * @throws NullPointerException if {@code random} is null
     */
    SudokuGenerator(Random random) {
        this(BoxFactory.Implementation.ARRAY, random);
    }

    /**
     * Creates a generator with explicit storage implementation and random source.
     *
     * @param boxImplementation implementation used by generated boards
     * @param random random source for generation
     */
    SudokuGenerator(BoxFactory.Implementation boxImplementation, Random random) {
        this.boxImplementation = Objects.requireNonNull(boxImplementation, "boxImplementation");
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Generates a puzzle with the requested number of empty cells.
     * Randomized backtracking first fills an empty board with a valid solution.
     * Removing cells from that completed solution guarantees the puzzle remains
     * solvable. The number of empty cells does not determine the puzzle's difficulty.
     *
     * @param emptyCellCount the number of cells to remove, from 0 to 81
     * @return a new solvable puzzle
     * @throws IllegalArgumentException if the count is outside 0 to 81
     */
    public Sudoku generate(int emptyCellCount) {
        if (emptyCellCount < 0 || emptyCellCount > TOTAL_CELLS) {
            throw new IllegalArgumentException(
                    "The number of empty cells must be between 0 and " + TOTAL_CELLS + ".");
        }

        Sudoku sudoku = Sudoku.emptyWithImplementation(boxImplementation);
        if (!fillRandomly(sudoku)) {
            throw new IllegalStateException("Backtracking could not fill an empty Sudoku board.");
        }

        // Remove distinct cells from a known complete solution, so it stays solvable.
        int[] cellOrder = new int[TOTAL_CELLS];
        for (int index = 0; index < cellOrder.length; index++) {
            cellOrder[index] = index;
        }
        shuffle(cellOrder);
        for (int index = 0; index < emptyCellCount; index++) {
            int cellIndex = cellOrder[index];
            sudoku.setCell(cellIndex / Sudoku.BOARD_SIZE, cellIndex % Sudoku.BOARD_SIZE, Box.EMPTY);
        }

        return sudoku;
    }

    /**
     * Generates a puzzle targeting the requested deterministic solver-effort tier.
     * The method returns an exact match when found; otherwise it returns the
     * candidate closest to the requested search-node range after the retry limit.
     *
     * @param difficulty the requested solver-effort tier
     * @return the generated puzzle, requested tier, measured tier, and search-node count
     * @throws NullPointerException if {@code difficulty} is null
     * @throws IllegalStateException if a generated candidate unexpectedly has no solution
     */
    public GeneratedPuzzle generate(Difficulty difficulty) {
        Objects.requireNonNull(difficulty, "difficulty");
        BacktrackingSolver ratingSolver = new BacktrackingSolver();
        Sudoku bestCandidate = null;
        long bestSearchNodeCount = 0;
        long smallestDistance = Long.MAX_VALUE;

        for (int attempt = 0; attempt < MAX_DIFFICULTY_ATTEMPTS; attempt++) {
            int emptyCellRange = difficulty.maximumEmptyCells - difficulty.minimumEmptyCells + 1;
            int emptyCellCount = difficulty.minimumEmptyCells + random.nextInt(emptyCellRange);
            Sudoku candidate = generate(emptyCellCount);

            if (!ratingSolver.isSolvable(candidate)) {
                throw new IllegalStateException("A generated puzzle unexpectedly has no solution.");
            }
            long searchNodeCount = ratingSolver.getLastSearchNodeCount();
            long distance = difficulty.distanceFrom(searchNodeCount);
            if (distance == 0) {
                return new GeneratedPuzzle(
                        candidate,
                        difficulty,
                        Difficulty.fromSearchNodeCount(searchNodeCount),
                        searchNodeCount,
                        boxImplementation);
            }
            if (distance < smallestDistance) {
                smallestDistance = distance;
                bestCandidate = candidate;
                bestSearchNodeCount = searchNodeCount;
            }
        }

        if (bestCandidate == null) {
            throw new IllegalStateException("No puzzle candidate was generated.");
        }
        return new GeneratedPuzzle(
                bestCandidate,
                difficulty,
                Difficulty.fromSearchNodeCount(bestSearchNodeCount),
                bestSearchNodeCount,
                boxImplementation);
    }

    /**
     * Fills the next most constrained cell using randomized backtracking.
     *
     * @param sudoku the board being filled
     * @return {@code true} if the current branch can complete the board
     */
    private boolean fillRandomly(Sudoku sudoku) {
        int cellIndex = selectNextCell(sudoku);
        if (cellIndex == -1) {
            return true;
        }

        int row = cellIndex / Sudoku.BOARD_SIZE;
        int column = cellIndex % Sudoku.BOARD_SIZE;
        int[] candidates = sudoku.candidateDigitsAt(row, column);
        shuffle(candidates);

        for (int digit : candidates) {
            sudoku.setCell(row, column, digit);
            if (fillRandomly(sudoku)) {
                return true;
            }
            // This random choice led to a dead end; undo it and try another.
            sudoku.setCell(row, column, Box.EMPTY);
        }
        return false;
    }

    /**
     * Selects a cell with the fewest candidates, breaking ties randomly.
     *
     * @param sudoku the board being filled
     * @return the selected row-major index, or -1 if the board is complete
     */
    private int selectNextCell(Sudoku sudoku) {
        int[] bestCellIndices = new int[TOTAL_CELLS];
        int bestCellCount = 0;
        int smallestCandidateCount = Box.MAX + 1;

        for (int cellIndex = 0; cellIndex < TOTAL_CELLS; cellIndex++) {
            int row = cellIndex / Sudoku.BOARD_SIZE;
            int column = cellIndex % Sudoku.BOARD_SIZE;
            if (sudoku.getCell(row, column) != Box.EMPTY) {
                continue;
            }

            int candidateCount = sudoku.candidateDigitsAt(row, column).length;
            if (candidateCount == 0) {
                return cellIndex;
            }
            if (candidateCount < smallestCandidateCount) {
                smallestCandidateCount = candidateCount;
                bestCellCount = 0;
            }
            if (candidateCount == smallestCandidateCount) {
                bestCellIndices[bestCellCount++] = cellIndex;
            }
        }

        if (bestCellCount == 0) {
            return -1;
        }
        return bestCellIndices[random.nextInt(bestCellCount)];
    }

    /**
     * Shuffles an integer array using the Fisher-Yates algorithm.
     *
     * @param values the values to shuffle
     */
    private void shuffle(int[] values) {
        for (int index = values.length - 1; index > 0; index--) {
            // Swap with a random position in the part of the array not shuffled yet.
            int otherIndex = random.nextInt(index + 1);
            int value = values[index];
            values[index] = values[otherIndex];
            values[otherIndex] = value;
        }
    }
}
