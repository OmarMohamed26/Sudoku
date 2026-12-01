package edu.alexu.ai.sudoku;

import java.util.Random;

/**
 * Generates Sudoku puzzles by filling a board with randomized backtracking and removing cells.
 */
public final class SudokuGenerator {
    /** Total number of cells on a Sudoku board. */
    private static final int TOTAL_CELLS = Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE;

    /** Random source used to permute the solution and empty-cell positions. */
    private final Random random;

    /** Creates a generator with a new random source. */
    public SudokuGenerator() {
        random = new Random();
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

        Sudoku sudoku = new Sudoku();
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
