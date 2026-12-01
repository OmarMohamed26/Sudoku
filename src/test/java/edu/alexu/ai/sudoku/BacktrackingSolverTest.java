package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests solving, failure, and state restoration in {@link BacktrackingSolver}. */
class BacktrackingSolverTest {
    /** Verifies that backtracking solves a puzzle and leaves the solution on the board. */
    @Test
    void solvesPuzzleInPlace() {
        int[][] puzzle = {
                {5, 3, 0, 0, 7, 0, 0, 0, 0},
                {6, 0, 0, 1, 9, 5, 0, 0, 0},
                {0, 9, 8, 0, 0, 0, 0, 6, 0},
                {8, 0, 0, 0, 6, 0, 0, 0, 3},
                {4, 0, 0, 8, 0, 3, 0, 0, 1},
                {7, 0, 0, 0, 2, 0, 0, 0, 6},
                {0, 6, 0, 0, 0, 0, 2, 8, 0},
                {0, 0, 0, 4, 1, 9, 0, 0, 5},
                {0, 0, 0, 0, 8, 0, 0, 7, 9}
        };
        int[][] solution = {
                {5, 3, 4, 6, 7, 8, 9, 1, 2},
                {6, 7, 2, 1, 9, 5, 3, 4, 8},
                {1, 9, 8, 3, 4, 2, 5, 6, 7},
                {8, 5, 9, 7, 6, 1, 4, 2, 3},
                {4, 2, 6, 8, 5, 3, 7, 9, 1},
                {7, 1, 3, 9, 2, 4, 8, 5, 6},
                {9, 6, 1, 5, 3, 7, 2, 8, 4},
                {2, 8, 7, 4, 1, 9, 6, 3, 5},
                {3, 4, 5, 2, 8, 6, 1, 7, 9}
        };
        Sudoku sudoku = new Sudoku(puzzle);

        assertTrue(new BacktrackingSolver().solve(sudoku));

        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                assertEquals(solution[row][column], sudoku.getCell(row, column));
            }
        }
    }

    /** Verifies solvability checks preserve the supplied board when a solution exists. */
    @Test
    void checksSolvabilityWithoutChangingBoard() {
        int[][] puzzle = createPuzzle();
        Sudoku sudoku = new Sudoku(puzzle);

        assertTrue(new BacktrackingSolver().isSolvable(sudoku));

        assertBoardEquals(puzzle, sudoku);
    }

    /** Verifies that an unsolvable board is restored after a failed candidate branch. */
    @Test
    void restoresBoardWhenNoSolutionExists() {
        int[][] impossiblePuzzle = {
                {0, 0, 1, 2, 3, 4, 5, 6, 7},
                {8, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 9, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0}
        };
        Sudoku sudoku = new Sudoku(impossiblePuzzle);

        assertTrue(sudoku.candidateDigitsAt(0, 0).length > 0);
        assertFalse(new BacktrackingSolver().isSolvable(sudoku));
        assertBoardEquals(impossiblePuzzle, sudoku);
        assertFalse(new BacktrackingSolver().solve(sudoku));

        assertBoardEquals(impossiblePuzzle, sudoku);

        BacktrackingSolver arcConsistencySolver = new BacktrackingSolver(
                EnumSet.of(BacktrackingSolver.Heuristic.ARC_CONSISTENCY));
        assertFalse(arcConsistencySolver.solve(sudoku));
        assertBoardEquals(impossiblePuzzle, sudoku);
    }

    /** Verifies failed search restores assignments made by AC-3 at earlier search nodes. */
    @Test
    void restoresPropagatedSingletonsWhenSearchFails() {
        int[][] impossiblePuzzle = {
                {0, 2, 1, 5, 0, 0, 0, 0, 0},
                {0, 0, 9, 6, 8, 0, 0, 5, 2},
                {5, 8, 6, 0, 3, 0, 0, 0, 0},
                {0, 1, 3, 0, 0, 8, 2, 0, 0},
                {0, 0, 7, 0, 2, 6, 0, 0, 0},
                {2, 5, 0, 7, 0, 3, 0, 9, 0},
                {0, 0, 0, 8, 0, 5, 7, 0, 0},
                {8, 0, 0, 1, 9, 0, 5, 0, 0},
                {0, 0, 5, 0, 7, 0, 0, 8, 0}
        };
        Sudoku propagatedBoard = new Sudoku(impossiblePuzzle);
        ArcConsistencyPropagator.Result propagation =
                new ArcConsistencyPropagator().propagate(propagatedBoard);
        Sudoku sudoku = new Sudoku(impossiblePuzzle);
        BacktrackingSolver solver = new BacktrackingSolver(
                EnumSet.of(BacktrackingSolver.Heuristic.ARC_CONSISTENCY));

        assertEquals(ArcConsistencyPropagator.Status.STALLED, propagation.status());
        assertTrue(propagatedBoard.emptyCellCount() < sudoku.emptyCellCount());
        assertFalse(solver.solve(sudoku));
        assertTrue(solver.getLastSearchNodeCount() > 1);
        assertBoardEquals(impossiblePuzzle, sudoku);
    }

    /**
     * Verifies each cell in a board matches the corresponding expected value.
     *
     * @param expected the expected row-major cell values
     * @param actual the board to inspect
     */
    private void assertBoardEquals(int[][] expected, Sudoku actual) {
        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                assertEquals(expected[row][column], actual.getCell(row, column));
            }
        }
    }

    /** Verifies that a complete valid board is already considered solved. */
    @Test
    void acceptsAlreadySolvedBoard() {
        int[][] solvedGrid = {
                {5, 3, 4, 6, 7, 8, 9, 1, 2},
                {6, 7, 2, 1, 9, 5, 3, 4, 8},
                {1, 9, 8, 3, 4, 2, 5, 6, 7},
                {8, 5, 9, 7, 6, 1, 4, 2, 3},
                {4, 2, 6, 8, 5, 3, 7, 9, 1},
                {7, 1, 3, 9, 2, 4, 8, 5, 6},
                {9, 6, 1, 5, 3, 7, 2, 8, 4},
                {2, 8, 7, 4, 1, 9, 6, 3, 5},
                {3, 4, 5, 2, 8, 6, 1, 7, 9}
        };

        BacktrackingSolver solver = new BacktrackingSolver();
        assertTrue(solver.solve(new Sudoku(solvedGrid)));
        assertEquals(1, solver.getLastSearchNodeCount());
    }

    /** Verifies every combination of the configurable solver heuristics can solve a puzzle. */
    @Test
    void solvesPuzzleWithEveryHeuristicCombination() {
        BacktrackingSolver.Heuristic[] availableHeuristics = BacktrackingSolver.Heuristic.values();
        int combinationCount = 1 << availableHeuristics.length;

        for (int combination = 0; combination < combinationCount; combination++) {
            EnumSet<BacktrackingSolver.Heuristic> heuristics =
                    EnumSet.noneOf(BacktrackingSolver.Heuristic.class);
            for (int bit = 0; bit < availableHeuristics.length; bit++) {
                if ((combination & (1 << bit)) != 0) {
                    heuristics.add(availableHeuristics[bit]);
                }
            }

            Sudoku sudoku = new Sudoku(createPuzzle());
            BacktrackingSolver solver = new BacktrackingSolver(heuristics);

            assertTrue(solver.solve(sudoku), heuristics.toString());
            assertEquals(0, sudoku.emptyCellCount(), heuristics.toString());
            if (heuristics.contains(BacktrackingSolver.Heuristic.ARC_CONSISTENCY)) {
                assertFalse(solver.getLastArcConsistencyTrace().isEmpty(), heuristics.toString());
                assertTrue(solver.getLastArcConsistencyTrace().stream()
                        .allMatch(step -> step.searchNode() > 0), heuristics.toString());
                assertThrows(UnsupportedOperationException.class,
                        () -> solver.getLastArcConsistencyTrace().clear());
            } else {
                assertTrue(solver.getLastArcConsistencyTrace().isEmpty(), heuristics.toString());
            }
        }
    }

    /** Verifies solver heuristic settings can be read and changed safely. */
    @Test
    void heuristicSettingsAreCopiedAndCanBeUpdated() {
        BacktrackingSolver solver = new BacktrackingSolver();
        EnumSet<BacktrackingSolver.Heuristic> requested =
                EnumSet.of(BacktrackingSolver.Heuristic.MINIMUM_REMAINING_VALUES);
        solver.setHeuristics(requested);
        requested.clear();

        assertEquals(Set.of(BacktrackingSolver.Heuristic.MINIMUM_REMAINING_VALUES), solver.getHeuristics());
        assertThrows(UnsupportedOperationException.class,
                () -> solver.getHeuristics().add(BacktrackingSolver.Heuristic.FORWARD_CHECKING));

        solver.setHeuristics(Set.of(BacktrackingSolver.Heuristic.LEAST_CONSTRAINING_VALUE));
        assertEquals(Set.of(BacktrackingSolver.Heuristic.LEAST_CONSTRAINING_VALUE), solver.getHeuristics());

        solver.setHeuristics(Set.of());
        assertTrue(solver.getHeuristics().isEmpty());
        assertThrows(NullPointerException.class, () -> new BacktrackingSolver(null));
        assertThrows(NullPointerException.class, () -> solver.setHeuristics(null));
    }

    /**
     * Creates the easy puzzle used to exercise heuristic combinations.
     *
     * @return a fresh row-major puzzle grid
     */
    private int[][] createPuzzle() {
        return new int[][]{
                {5, 3, 0, 0, 7, 0, 0, 0, 0},
                {6, 0, 0, 1, 9, 5, 0, 0, 0},
                {0, 9, 8, 0, 0, 0, 0, 6, 0},
                {8, 0, 0, 0, 6, 0, 0, 0, 3},
                {4, 0, 0, 8, 0, 3, 0, 0, 1},
                {7, 0, 0, 0, 2, 0, 0, 0, 6},
                {0, 6, 0, 0, 0, 0, 2, 8, 0},
                {0, 0, 0, 4, 1, 9, 0, 0, 5},
                {0, 0, 0, 0, 8, 0, 0, 7, 9}
        };
    }
}
