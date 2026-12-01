package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests generated Sudoku puzzle validity and requested empty-cell counts. */
class SudokuGeneratorTest {
    /** Verifies removing no cells yields a valid completed board. */
    @Test
    void generatesACompletedBoardWhenNoCellsAreRemoved() {
        Sudoku sudoku = new SudokuGenerator().generate(0);

        assertEquals(0, sudoku.emptyCellCount());
        assertTrue(new BacktrackingSolver().isSolvable(sudoku));
    }

    /** Verifies a generated puzzle has the requested empty cells and remains solvable. */
    @Test
    void generatesSolvablePuzzleWithRequestedEmptyCellCount() {
        int emptyCellCount = 40;
        Sudoku sudoku = new SudokuGenerator().generate(emptyCellCount);

        assertEquals(emptyCellCount, sudoku.emptyCellCount());
        assertTrue(new BacktrackingSolver().isSolvable(sudoku));
    }

    /** Verifies invalid empty-cell counts are rejected. */
    @Test
    void rejectsEmptyCellCountsOutsideBoardSize() {
        SudokuGenerator generator = new SudokuGenerator();

        assertThrows(IllegalArgumentException.class, () -> generator.generate(-1));
        assertThrows(IllegalArgumentException.class,
                () -> generator.generate(Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE + 1));
    }
}
