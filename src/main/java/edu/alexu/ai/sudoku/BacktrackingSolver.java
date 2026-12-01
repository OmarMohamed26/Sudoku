package edu.alexu.ai.sudoku;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Solves a {@link Sudoku} using backtracking with configurable search heuristics.
 * The solver reuses the supplied board and undoes failed choices.
 */
public final class BacktrackingSolver {
    /** Search heuristics that can be enabled independently or in combination. */
    public enum Heuristic {
        /** Selects the empty cell with the fewest candidates. */
        MINIMUM_REMAINING_VALUES,

        /** Tries candidate digits that constrain fewer peers before more restrictive digits. */
        LEAST_CONSTRAINING_VALUE,

        /** Rejects a choice immediately if it leaves a peer with no candidates. */
        FORWARD_CHECKING,

        /** Runs AC-3 to propagate singleton domains before each search step. */
        ARC_CONSISTENCY
    }

    /**
     * One AC-3 arc examination, associated with its recursive search node.
     *
     * @param searchNode the one-based recursive search node where the arc was examined
     * @param revision the examined directed arc and its domain snapshots
     */
    public record ArcConsistencyStep(long searchNode, ArcConsistencyPropagator.ArcRevision revision) {
        /** Creates a step and verifies its associated values. */
        public ArcConsistencyStep {
            if (searchNode < 1) {
                throw new IllegalArgumentException("Search node must be positive.");
            }
            Objects.requireNonNull(revision, "revision");
        }
    }

    /** The heuristics used by subsequent calls to {@link #solve(Sudoku)}. */
    private EnumSet<Heuristic> heuristics;

    /** AC-3 propagator used when the arc-consistency heuristic is enabled. */
    private final ArcConsistencyPropagator arcConsistencyPropagator = new ArcConsistencyPropagator();

    /** Recursive search nodes visited during the most recent solve operation. */
    private long lastSearchNodeCount;

    /** Ordered AC-3 trace collected during the most recent solve operation. */
    private final List<ArcConsistencyStep> lastArcConsistencyTrace = new ArrayList<>();

    /**
     * Creates a solver with naive row-major search and ascending candidate order.
     * An empty heuristic set is equivalent to the naive strategy.
     */
    public BacktrackingSolver() {
        this(EnumSet.noneOf(Heuristic.class));
    }

    /**
     * Creates a solver with the supplied heuristics.
     *
     * @param heuristics heuristics to enable; an empty set selects naive search
     * @throws NullPointerException if the set or one of its elements is null
     */
    public BacktrackingSolver(Set<Heuristic> heuristics) {
        setHeuristics(heuristics);
    }

    /**
     * Returns the currently configured heuristics.
     *
     * @return an immutable copy of the enabled heuristics
     */
    public Set<Heuristic> getHeuristics() {
        return Collections.unmodifiableSet(copyHeuristics(heuristics));
    }

    /**
     * Returns the number of recursive search nodes visited by the most recent
     * {@link #solve(Sudoku)} or {@link #isSolvable(Sudoku)} call.
     *
     * @return the number of visited search nodes
     */
    public long getLastSearchNodeCount() {
        return lastSearchNodeCount;
    }

    /**
     * Returns every directed arc examined by AC-3 during the most recent solve.
     * The list is empty if arc consistency was not enabled.
     *
     * @return an immutable trace in solver execution order
     */
    public List<ArcConsistencyStep> getLastArcConsistencyTrace() {
        return List.copyOf(lastArcConsistencyTrace);
    }

    /**
     * Replaces the heuristics used by subsequent solve calls.
     *
     * @param heuristics heuristics to enable; an empty set selects naive search
     * @throws NullPointerException if the set or one of its elements is null
     */
    public void setHeuristics(Set<Heuristic> heuristics) {
        this.heuristics = copyHeuristics(heuristics);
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
        lastSearchNodeCount = 0;
        lastArcConsistencyTrace.clear();
        return solveFrom(sudoku, 0);
    }

    /**
     * Checks whether the supplied board has a solution without changing it.
     *
     * @param sudoku the board to check
     * @return {@code true} if a solution exists; {@code false} otherwise
     * @throws NullPointerException if {@code sudoku} is null
     */
    public boolean isSolvable(Sudoku sudoku) {
        Objects.requireNonNull(sudoku, "sudoku");
        return solve(copyOf(sudoku));
    }

    /**
     * Searches for a solution beginning at a row-major cell index.
     *
     * @param sudoku the board being solved
     * @param firstCellIndex the next cell index for row-major search
     * @return {@code true} if this branch leads to a solution
     */
    private boolean solveFrom(Sudoku sudoku, int firstCellIndex) {
        lastSearchNodeCount++;
        int[][] stateBeforePropagation = heuristics.contains(Heuristic.ARC_CONSISTENCY)
                ? snapshotBoard(sudoku)
                : null;
        if (stateBeforePropagation != null) {
            ArcConsistencyPropagator.Result propagation = arcConsistencyPropagator.propagate(sudoku);
            for (ArcConsistencyPropagator.ArcRevision revision : propagation.arcRevisions()) {
                lastArcConsistencyTrace.add(new ArcConsistencyStep(lastSearchNodeCount, revision));
            }
            if (propagation.status() == ArcConsistencyPropagator.Status.CONTRADICTION) {
                restoreBoard(sudoku, stateBeforePropagation);
                return false;
            }
        }

        boolean useMrv = heuristics.contains(Heuristic.MINIMUM_REMAINING_VALUES);
        int cellIndex = selectNextCell(sudoku, firstCellIndex);
        if (cellIndex == -1) {
            return true;
        }

        int row = cellIndex / Sudoku.BOARD_SIZE;
        int column = cellIndex % Sudoku.BOARD_SIZE;
        int[] candidates = sudoku.candidateDigitsAt(row, column);
        if (heuristics.contains(Heuristic.LEAST_CONSTRAINING_VALUE)) {
            orderCandidatesByImpact(sudoku, row, column, candidates);
        }

        for (int digit : candidates) {
            sudoku.setCell(row, column, digit);
            boolean branchIsConsistent = !heuristics.contains(Heuristic.FORWARD_CHECKING)
                    || forwardCheck(sudoku, row, column);
            int nextCellIndex = useMrv ? 0 : cellIndex + 1;
            if (branchIsConsistent && solveFrom(sudoku, nextCellIndex)) {
                return true;
            }

            // Restore the cell before trying the next candidate.
            sudoku.setCell(row, column, Box.EMPTY);
        }

        if (stateBeforePropagation != null) {
            restoreBoard(sudoku, stateBeforePropagation);
        }
        return false;
    }

    /**
     * Selects the next empty cell, using row-major order or MRV.
     *
     * @param sudoku the board being solved
     * @param firstCellIndex the first index to inspect for row-major search
     * @return the selected row-major index, or -1 if the board is complete
     */
    private int selectNextCell(Sudoku sudoku, int firstCellIndex) {
        boolean useMrv = heuristics.contains(Heuristic.MINIMUM_REMAINING_VALUES);
        int startIndex = useMrv ? 0 : firstCellIndex;
        int selectedIndex = -1;
        int smallestDomain = Box.MAX + 1;

        for (int index = startIndex; index < Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE; index++) {
            int row = index / Sudoku.BOARD_SIZE;
            int column = index % Sudoku.BOARD_SIZE;
            if (sudoku.getCell(row, column) != Box.EMPTY) {
                continue;
            }
            if (!useMrv) {
                return index;
            }

            int candidateCount = sudoku.candidateDigitsAt(row, column).length;
            if (candidateCount == 0) {
                return index;
            }
            // Strict comparison keeps row-major order when candidate counts tie.
            if (candidateCount < smallestDomain) {
                selectedIndex = index;
                smallestDomain = candidateCount;
            }
        }
        return selectedIndex;
    }

    /**
     * Orders a cell's candidates by how many peer domains contain each digit.
     *
     * @param sudoku the current board
     * @param row the selected cell's row
     * @param column the selected cell's column
     * @param candidates the selected cell's candidates, reordered least constraining first
     */
    private void orderCandidatesByImpact(Sudoku sudoku, int row, int column, int[] candidates) {
        int[] impactCounts = new int[Box.MAX + 1];
        for (int otherRow = 0; otherRow < Sudoku.BOARD_SIZE; otherRow++) {
            for (int otherColumn = 0; otherColumn < Sudoku.BOARD_SIZE; otherColumn++) {
                if ((otherRow == row && otherColumn == column)
                        || !sharesUnit(row, column, otherRow, otherColumn)
                        || sudoku.getCell(otherRow, otherColumn) != Box.EMPTY) {
                    continue;
                }
                for (int peerCandidate : sudoku.candidateDigitsAt(otherRow, otherColumn)) {
                    impactCounts[peerCandidate]++;
                }
            }
        }

        for (int index = 1; index < candidates.length; index++) {
            int candidate = candidates[index];
            int candidateImpact = impactCounts[candidate];
            int previousIndex = index - 1;
            // Keeping ties in place preserves the original ascending digit order.
            while (previousIndex >= 0 && impactCounts[candidates[previousIndex]] > candidateImpact) {
                candidates[previousIndex + 1] = candidates[previousIndex];
                previousIndex--;
            }
            candidates[previousIndex + 1] = candidate;
        }
    }

    /**
     * Checks that an assignment leaves every empty peer with at least one candidate.
     *
     * @param sudoku the board after the candidate was placed
     * @param row the assigned cell's row
     * @param column the assigned cell's column
     * @return {@code true} if all empty peers still have nonempty domains
     */
    private boolean forwardCheck(Sudoku sudoku, int row, int column) {
        for (int otherRow = 0; otherRow < Sudoku.BOARD_SIZE; otherRow++) {
            for (int otherColumn = 0; otherColumn < Sudoku.BOARD_SIZE; otherColumn++) {
                if ((otherRow == row && otherColumn == column)
                        || !sharesUnit(row, column, otherRow, otherColumn)
                        || sudoku.getCell(otherRow, otherColumn) != Box.EMPTY) {
                    continue;
                }
                if (sudoku.candidateDigitsAt(otherRow, otherColumn).length == 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Checks whether two cells share a row, column, or 3x3 box.
     *
     * @param row the first cell's row
     * @param column the first cell's column
     * @param otherRow the second cell's row
     * @param otherColumn the second cell's column
     * @return {@code true} if the cells constrain one another
     */
    private boolean sharesUnit(int row, int column, int otherRow, int otherColumn) {
        return row == otherRow
                || column == otherColumn
                || (row / Box.SIZE == otherRow / Box.SIZE
                && column / Box.SIZE == otherColumn / Box.SIZE);
    }

    /**
     * Creates an independent board with the same cell values.
     *
     * @param sudoku the board to copy
     * @return a new board containing the same values
     */
    private static Sudoku copyOf(Sudoku sudoku) {
        return new Sudoku(snapshotBoard(sudoku), sudoku.getBoxImplementation());
    }

    /**
     * Captures all cell values in row-major order.
     *
     * @param sudoku the board to snapshot
     * @return an independent row-major copy of the cell values
     */
    private static int[][] snapshotBoard(Sudoku sudoku) {
        int[][] cells = new int[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];
        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                cells[row][column] = sudoku.getCell(row, column);
            }
        }
        return cells;
    }

    /**
     * Restores a board to a previously captured valid state.
     *
     * @param sudoku the board to restore
     * @param cells the target row-major cell values
     */
    private static void restoreBoard(Sudoku sudoku, int[][] cells) {
        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                int currentValue = sudoku.getCell(row, column);
                if (currentValue != cells[row][column] && currentValue != Box.EMPTY) {
                    sudoku.setCell(row, column, Box.EMPTY);
                }
            }
        }
        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                int targetValue = cells[row][column];
                if (sudoku.getCell(row, column) != targetValue) {
                    sudoku.setCell(row, column, targetValue);
                }
            }
        }
    }

    /**
     * Makes an independent enum set from caller-provided heuristic settings.
     *
     * @param heuristics the settings to copy
     * @return a mutable copy of the settings
     * @throws NullPointerException if the set or one of its elements is null
     */
    private static EnumSet<Heuristic> copyHeuristics(Set<Heuristic> heuristics) {
        Objects.requireNonNull(heuristics, "heuristics");
        EnumSet<Heuristic> copy = EnumSet.noneOf(Heuristic.class);
        copy.addAll(heuristics);
        return copy;
    }
}
