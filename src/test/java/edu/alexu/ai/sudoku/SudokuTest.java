package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests grid construction, mutation, constraints, and candidate calculation. */
class SudokuTest {
    /** Verifies a new board is empty and every digit is initially available. */
    @Test
    void newSudokuStartsEmpty() {
        Sudoku sudoku = new Sudoku();

        assertEquals(Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE, sudoku.emptyCellCount());
        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                assertEquals(Box.EMPTY, sudoku.getCell(row, column));
            }
        }
        assertArrayEquals(new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9},
                sudoku.missingDigitsInBox(0, 0));
        assertArrayEquals(new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9},
                sudoku.candidateDigitsAt(0, 0));
    }

    /** Verifies a board retains the explicitly selected box implementation. */
    @Test
    void createsBoardWithSelectedBoxImplementation() {
        for (BoxFactory.Implementation implementation : BoxFactory.Implementation.values()) {
            Sudoku sudoku = Sudoku.emptyWithImplementation(implementation);
            Sudoku copiedGrid = new Sudoku(new int[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE], implementation);

            assertEquals(implementation, sudoku.getBoxImplementation());
            assertEquals(implementation, copiedGrid.getBoxImplementation());
        }
        assertThrows(NullPointerException.class, () -> Sudoku.emptyWithImplementation(null));
    }

    /** Verifies setting and clearing cells updates box queries and the empty count. */
    @Test
    void settingAndClearingCellsUpdatesBoxAndEmptyCount() {
        Sudoku sudoku = new Sudoku();

        sudoku.setCell(4, 7, 6);

        assertEquals(6, sudoku.getCell(4, 7));
        assertEquals(Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE - 1, sudoku.emptyCellCount());
        assertArrayEquals(new int[]{1, 2, 3, 4, 5, 7, 8, 9},
                sudoku.missingDigitsInBox(1, 2));

        sudoku.setCell(4, 7, Box.EMPTY);

        assertEquals(Box.EMPTY, sudoku.getCell(4, 7));
        assertEquals(Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE, sudoku.emptyCellCount());
    }

    /** Verifies duplicate digits are rejected in all three Sudoku units. */
    @Test
    void rejectsDuplicateDigitsInRowsColumnsAndBoxes() {
        Sudoku sudoku = new Sudoku();
        sudoku.setCell(0, 0, 4);

        assertThrows(IllegalArgumentException.class, () -> sudoku.setCell(0, 5, 4));
        assertThrows(IllegalArgumentException.class, () -> sudoku.setCell(5, 0, 4));
        assertThrows(IllegalArgumentException.class, () -> sudoku.setCell(1, 1, 4));

        assertEquals(4, sudoku.getCell(0, 0));
        assertEquals(Box.EMPTY, sudoku.getCell(0, 5));
        assertEquals(Box.EMPTY, sudoku.getCell(5, 0));
        assertEquals(Box.EMPTY, sudoku.getCell(1, 1));
    }

    /** Verifies candidates exclude digits used in the row, column, and box. */
    @Test
    void candidatesExcludeDigitsUsedInTheRowColumnAndBox() {
        Sudoku sudoku = new Sudoku();
        sudoku.setCell(0, 0, 1);
        sudoku.setCell(1, 1, 2);
        sudoku.setCell(0, 4, 4);
        sudoku.setCell(5, 2, 5);

        assertArrayEquals(new int[]{3, 6, 7, 8, 9}, sudoku.candidateDigitsAt(0, 2));
        assertArrayEquals(new int[0], sudoku.candidateDigitsAt(0, 0));
    }

    /** Verifies a cell can have no candidates when all digits are constrained. */
    @Test
    void returnsNoCandidatesWhenRowColumnAndBoxExcludeEveryDigit() {
        Sudoku sudoku = new Sudoku();
        for (int column = 1; column < Sudoku.BOARD_SIZE; column++) {
            sudoku.setCell(0, column, column);
        }
        sudoku.setCell(1, 0, Box.MAX);

        assertArrayEquals(new int[0], sudoku.candidateDigitsAt(0, 0));
    }

    /** Verifies replacing a cell releases its previous digit for later use. */
    @Test
    void replacingCellValueReleasesItsPreviousDigit() {
        Sudoku sudoku = new Sudoku();
        sudoku.setCell(0, 0, 4);
        sudoku.setCell(0, 0, 7);

        sudoku.setCell(0, 5, 4);

        assertEquals(7, sudoku.getCell(0, 0));
        assertEquals(4, sudoku.getCell(0, 5));
    }

    /** Verifies construction copies a valid grid and rejects malformed grids. */
    @Test
    void constructorCopiesAndValidatesInitialCells() {
        int[][] initialCells = new int[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];
        initialCells[0][0] = 1;
        initialCells[4][4] = 5;

        Sudoku sudoku = new Sudoku(initialCells);
        initialCells[0][0] = 8;

        assertEquals(1, sudoku.getCell(0, 0));
        assertEquals(5, sudoku.getCell(4, 4));
        assertEquals(Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE - 2, sudoku.emptyCellCount());

        assertThrows(IllegalArgumentException.class, () -> new Sudoku(null));
        assertThrows(IllegalArgumentException.class,
                () -> new Sudoku(new int[8][Sudoku.BOARD_SIZE]));
        assertThrows(IllegalArgumentException.class,
                () -> new Sudoku(new int[Sudoku.BOARD_SIZE][8]));

        int[][] duplicateRow = new int[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];
        duplicateRow[0][0] = 3;
        duplicateRow[0][5] = 3;
        assertThrows(IllegalArgumentException.class, () -> new Sudoku(duplicateRow));

        int[][] invalidValue = new int[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];
        invalidValue[0][0] = Box.MAX + 1;
        assertThrows(IllegalArgumentException.class, () -> new Sudoku(invalidValue));
    }

    /** Verifies public operations reject out-of-range coordinates and values. */
    @Test
    void rejectsInvalidCoordinatesAndValues() {
        Sudoku sudoku = new Sudoku();

        assertThrows(IndexOutOfBoundsException.class, () -> sudoku.getCell(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> sudoku.getCell(0, Sudoku.BOARD_SIZE));
        assertThrows(IndexOutOfBoundsException.class, () -> sudoku.setCell(Sudoku.BOARD_SIZE, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> sudoku.setCell(0, 0, Box.MAX + 1));
        assertThrows(IndexOutOfBoundsException.class, () -> sudoku.missingDigitsInBox(0, Box.SIZE));
        assertThrows(IndexOutOfBoundsException.class,
                () -> sudoku.candidateDigitsAt(Sudoku.BOARD_SIZE, 0));
    }
}
