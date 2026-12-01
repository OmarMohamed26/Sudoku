package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests AC-3 domain reduction, singleton assignment, and contradiction reporting. */
class ArcConsistencyPropagatorTest {
    /** Verifies a given removes its value from all 20 peers and records the reductions. */
    @Test
    void removesGivenFromPeerDomainsAndRecordsTrace() {
        Sudoku sudoku = new Sudoku();
        sudoku.setCell(0, 0, 1);

        ArcConsistencyPropagator.Result result =
                new ArcConsistencyPropagator().propagate(sudoku);

        assertEquals(ArcConsistencyPropagator.Status.STALLED, result.status());
        assertEquals(Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE, result.domains().size());
        assertEquals(20, result.reductions().size());
        assertEquals(
                List.of(2, 3, 4, 5, 6, 7, 8, 9),
                result.domains().get(1).candidates());
        assertTrue(result.reductions().contains(new ArcConsistencyPropagator.DomainReduction(
                0, 1, 0, 0, List.of(1), List.of(2, 3, 4, 5, 6, 7, 8, 9))));
        assertTrue(result.arcRevisions().stream().anyMatch(revision ->
                revision.row() == 0
                        && revision.column() == 1
                        && revision.peerRow() == 0
                        && revision.peerColumn() == 0
                        && revision.changed()
                        && revision.domainBefore().contains(1)
                        && !revision.domainAfter().contains(1)));
        assertTrue(result.arcRevisions().stream().anyMatch(revision -> !revision.changed()));
        assertThrows(UnsupportedOperationException.class, () -> result.arcRevisions().clear());
        assertEquals(
                List.of(1, 2, 3, 4, 5, 6, 7, 8, 9),
                result.domains().get(4 * Sudoku.BOARD_SIZE + 4).candidates());
        assertEquals(1, sudoku.getCell(0, 0));
        assertEquals(Box.EMPTY, sudoku.getCell(0, 1));
    }

    /** Verifies propagation assigns a cell when its domain becomes a singleton. */
    @Test
    void assignsSingletonDomainToBoard() {
        int[][] grid = new int[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];
        for (int column = 0; column < Sudoku.BOARD_SIZE - 1; column++) {
            grid[0][column] = column + 1;
        }
        Sudoku sudoku = new Sudoku(grid);

        ArcConsistencyPropagator.Result result =
                new ArcConsistencyPropagator().propagate(sudoku);

        assertEquals(9, sudoku.getCell(0, 8));
        assertEquals(
                List.of(9),
                result.domains().get(8).candidates());
        assertEquals(ArcConsistencyPropagator.Status.STALLED, result.status());
    }

    /** Verifies an empty domain is reported as a contradiction without changing the board. */
    @Test
    void reportsContradictionAndLeavesBoardUnchanged() {
        int[][] impossibleGrid = {
                {0, 1, 2, 3, 4, 5, 6, 7, 8},
                {3, 0, 0, 0, 0, 0, 0, 0, 0},
                {4, 0, 0, 0, 0, 0, 0, 0, 0},
                {5, 0, 0, 0, 0, 0, 0, 0, 0},
                {6, 0, 0, 0, 0, 0, 0, 0, 0},
                {7, 0, 0, 0, 0, 0, 0, 0, 0},
                {8, 0, 0, 0, 0, 0, 0, 0, 0},
                {9, 0, 0, 0, 0, 0, 0, 0, 0},
                {1, 0, 0, 0, 0, 0, 0, 0, 0}
        };
        Sudoku sudoku = new Sudoku(impossibleGrid);

        ArcConsistencyPropagator.Result result =
                new ArcConsistencyPropagator().propagate(sudoku);

        assertEquals(ArcConsistencyPropagator.Status.CONTRADICTION, result.status());
        assertEquals(List.of(), result.domains().get(0).candidates());
        assertFalse(result.reductions().isEmpty());
        assertBoardEquals(impossibleGrid, sudoku);
    }

    /** Verifies an already complete valid board is reported as solved. */
    @Test
    void acceptsACompletedBoard() {
        Sudoku sudoku = new SudokuGenerator().generate(0);

        ArcConsistencyPropagator.Result result =
                new ArcConsistencyPropagator().propagate(sudoku);

        assertEquals(ArcConsistencyPropagator.Status.SOLVED, result.status());
        assertTrue(result.reductions().isEmpty());
    }

    /** Verifies the trace includes unchanged arc checks, not only domain reductions. */
    @Test
    void recordsEveryExaminedArcWhenNoDomainCanChange() {
        ArcConsistencyPropagator.Result result =
                new ArcConsistencyPropagator().propagate(new Sudoku());

        assertEquals(Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE * 20, result.arcRevisions().size());
        assertTrue(result.arcRevisions().stream().noneMatch(ArcConsistencyPropagator.ArcRevision::changed));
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
}
