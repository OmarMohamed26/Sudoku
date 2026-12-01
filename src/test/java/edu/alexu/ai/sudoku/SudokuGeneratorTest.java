package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;

import java.util.Random;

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

    /** Verifies the generator preserves its selected implementation in generated boards. */
    @Test
    void generatedPuzzleUsesSelectedBoxImplementation() {
        for (BoxFactory.Implementation implementation : BoxFactory.Implementation.values()) {
            Sudoku puzzle = new SudokuGenerator(implementation).generate(40);

            assertEquals(implementation, puzzle.getBoxImplementation());
        }
    }

    /** Verifies invalid empty-cell counts are rejected. */
    @Test
    void rejectsEmptyCellCountsOutsideBoardSize() {
        SudokuGenerator generator = new SudokuGenerator();

        assertThrows(IllegalArgumentException.class, () -> generator.generate(-1));
        assertThrows(IllegalArgumentException.class,
                () -> generator.generate(Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE + 1));
    }

    /** Verifies each requested difficulty is classified by deterministic solver effort. */
    @Test
    void generatesPuzzleWithinEachDifficultyBand() {
        SudokuGenerator.Difficulty[] difficulties = SudokuGenerator.Difficulty.values();
        BoxFactory.Implementation[] implementations = BoxFactory.Implementation.values();
        for (int index = 0; index < difficulties.length; index++) {
            BoxFactory.Implementation implementation = implementations[index];
            SudokuGenerator generator = new SudokuGenerator(implementation, new Random(index + 1L));
            SudokuGenerator.Difficulty difficulty = difficulties[index];
            SudokuGenerator.GeneratedPuzzle generated = generator.generate(difficulty);
            BacktrackingSolver solver = new BacktrackingSolver();

            assertTrue(solver.isSolvable(generated.puzzle()));
            assertEquals(implementation, generated.puzzle().getBoxImplementation());
            assertEquals(difficulty, generated.requestedDifficulty());
            assertEquals(solver.getLastSearchNodeCount(), generated.searchNodeCount());
            assertEquals(
                    SudokuGenerator.Difficulty.fromSearchNodeCount(generated.searchNodeCount()),
                    generated.actualDifficulty());
        }
    }

    /** Verifies search-node boundaries map to the documented tiers. */
    @Test
    void classifiesSearchEffortAtTierBoundaries() {
        assertEquals(SudokuGenerator.Difficulty.EASY,
                SudokuGenerator.Difficulty.fromSearchNodeCount(100));
        assertEquals(SudokuGenerator.Difficulty.MEDIUM,
                SudokuGenerator.Difficulty.fromSearchNodeCount(101));
        assertEquals(SudokuGenerator.Difficulty.MEDIUM,
                SudokuGenerator.Difficulty.fromSearchNodeCount(1_000));
        assertEquals(SudokuGenerator.Difficulty.HARD,
                SudokuGenerator.Difficulty.fromSearchNodeCount(1_001));
        assertThrows(IllegalArgumentException.class,
                () -> SudokuGenerator.Difficulty.fromSearchNodeCount(0));
    }

    /** Verifies changing a returned board does not alter the stored generation result. */
    @Test
    void generatedPuzzleReturnsAnIndependentBoard() {
        SudokuGenerator.GeneratedPuzzle generated =
                new SudokuGenerator(new Random(5)).generate(SudokuGenerator.Difficulty.EASY);
        Sudoku firstCopy = generated.puzzle();

        int selectedCell = -1;
        for (int index = 0; index < Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE; index++) {
            int row = index / Sudoku.BOARD_SIZE;
            int column = index % Sudoku.BOARD_SIZE;
            if (firstCopy.getCell(row, column) != Box.EMPTY) {
                selectedCell = index;
                break;
            }
        }
        assertTrue(selectedCell >= 0);

        int row = selectedCell / Sudoku.BOARD_SIZE;
        int column = selectedCell % Sudoku.BOARD_SIZE;
        int originalValue = firstCopy.getCell(row, column);
        firstCopy.setCell(row, column, Box.EMPTY);

        assertEquals(originalValue, generated.puzzle().getCell(row, column));
    }
}
