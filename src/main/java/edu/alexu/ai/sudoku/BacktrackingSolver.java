package edu.alexu.ai.sudoku;

import java.util.Objects;

/**
 * Solves a {@link Sudoku} using row-major backtracking.
 * The solver reuses the supplied board and undoes failed choices.
 */
public final class BacktrackingSolver {
    /** Creates a stateless solver that searches cells in row-major order. */
    public BacktrackingSolver() {
    }

    /**
     * Attempts to solve the supplied board in place.
     *
     * @param sudoku the board to solve
     * @return {@code true} if a solution was found; {@code false} otherwise
     * @throws NullPointerException if {@code sudoku} is null
     */
    public boolean solve(Sudoku sudoku) {
        Objects.requireNonNull(sudoku, "sudoku");
        return solveFrom(sudoku, 0);
    }

    /**
     * Searches for a solution beginning at a row-major cell index.
     *
     * @param sudoku    the board being solved
     * @param cellIndex the next cell index to examine
     * @return {@code true} if this branch leads to a solution
     */
    private boolean solveFrom(Sudoku sudoku, int cellIndex) {
        while (cellIndex < Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE
                && sudoku.getCell(cellIndex / Sudoku.BOARD_SIZE, cellIndex % Sudoku.BOARD_SIZE) != Box.EMPTY) {
            cellIndex++;
        }

        if (cellIndex == Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE) {
            return true;
        }

        int row = cellIndex / Sudoku.BOARD_SIZE;
        int column = cellIndex % Sudoku.BOARD_SIZE;
        for (int digit : sudoku.candidateDigitsAt(row, column)) {
            sudoku.setCell(row, column, digit);
            if (solveFrom(sudoku, cellIndex + 1)) {
                return true;
            }

            // Restore the cell before trying the next candidate.
            sudoku.setCell(row, column, Box.EMPTY);
        }
        return false;
    }
}
