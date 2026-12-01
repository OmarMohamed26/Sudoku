package edu.alexu.ai.sudoku;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Applies AC-3 to Sudoku's pairwise inequality constraints.
 * The propagator updates cells with singleton domains but does not guess values.
 */
public final class ArcConsistencyPropagator {
    /** Number of cells on the board. */
    private static final int TOTAL_CELLS = Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE;

    /** Bits 1 through 9 set, with bit 0 reserved for the empty-cell value. */
    private static final int ALL_DIGITS_MASK = (1 << (Box.MAX + 1)) - 2;

    /** Each Sudoku cell has eight row, eight column, and four additional box peers. */
    private static final int PEER_COUNT = 20;

    /** Directed arcs from each cell to all cells that constrain it. */
    private static final int[][] PEERS = createPeers();

    /** Creates a propagator for standard Sudoku constraints. */
    public ArcConsistencyPropagator() {
    }

    /** Outcome of applying arc consistency to a board. */
    public enum Status {
        /** Every cell has a singleton domain and has been assigned. */
        SOLVED,

        /** Domains reached an arc-consistent fixed point, but some cells remain unresolved. */
        STALLED,

        /** At least one cell's domain became empty. */
        CONTRADICTION
    }

    /**
     * The final domain for one cell, represented as ascending candidate digits.
     *
     * @param row the cell row
     * @param column the cell column
     * @param candidates the values remaining in the cell's domain
     */
    public record DomainState(int row, int column, List<Integer> candidates) {
        /** Creates a domain state with an immutable candidate list. */
        public DomainState {
            candidates = List.copyOf(candidates);
        }
    }

    /**
     * A domain reduction caused by enforcing a constraint with a peer cell.
     *
     * @param row the row of the cell whose domain changed
     * @param column the column of the cell whose domain changed
     * @param peerRow the row of the peer used to revise the domain
     * @param peerColumn the column of the peer used to revise the domain
     * @param removedDigits the values removed from the cell's domain
     * @param remainingDigits the values remaining after the reduction
     */
    public record DomainReduction(
            int row,
            int column,
            int peerRow,
            int peerColumn,
            List<Integer> removedDigits,
            List<Integer> remainingDigits) {
        /** Creates a domain reduction with immutable value lists. */
        public DomainReduction {
            removedDigits = List.copyOf(removedDigits);
            remainingDigits = List.copyOf(remainingDigits);
        }
    }

    /**
     * One examined directed arc, including whether revision changed the source domain.
     *
     * @param row the row of the source variable
     * @param column the column of the source variable
     * @param peerRow the row of the peer variable
     * @param peerColumn the column of the peer variable
     * @param domainBefore the source domain before revision
     * @param peerDomain the peer domain used during revision
     * @param domainAfter the source domain after revision
     */
    public record ArcRevision(
            int row,
            int column,
            int peerRow,
            int peerColumn,
            List<Integer> domainBefore,
            List<Integer> peerDomain,
            List<Integer> domainAfter) {
        /** Creates an arc revision with immutable domain snapshots. */
        public ArcRevision {
            domainBefore = List.copyOf(domainBefore);
            peerDomain = List.copyOf(peerDomain);
            domainAfter = List.copyOf(domainAfter);
        }

        /**
         * Indicates whether revising this arc removed values from its source domain.
         *
         * @return {@code true} if the domain changed
         */
        public boolean changed() {
            return !domainBefore.equals(domainAfter);
        }
    }

    /**
     * The outcome, final domains, and ordered traces from one propagation run.
     *
     * @param status the propagation outcome
     * @param domains the final domain of each cell, in row-major order
     * @param reductions the ordered list of domain reductions
     * @param arcRevisions the ordered record of every examined directed arc
     */
    public record Result(
            Status status,
            List<DomainState> domains,
            List<DomainReduction> reductions,
            List<ArcRevision> arcRevisions) {
        /** Creates a result with immutable domain and trace lists. */
        public Result {
            Objects.requireNonNull(status, "status");
            domains = List.copyOf(domains);
            reductions = List.copyOf(reductions);
            arcRevisions = List.copyOf(arcRevisions);
        }
    }

    /**
     * A directed constraint arc from one cell to one of its peers.
     *
     * @param cellIndex the cell whose domain is being revised
     * @param peerIndex the peer providing the constraint
     */
    private record Arc(int cellIndex, int peerIndex) {
    }

    /**
     * Enforces arc consistency on a board's cell domains.
     * Given cells start with singleton domains; empty cells start with all digits.
     * The board is updated with singleton values after propagation reaches a fixed point.
     * If a contradiction is found, the board is left unchanged.
     *
     * @param sudoku the board whose domains should be propagated
     * @return the status, final domains, and ordered domain-reduction trace
     * @throws NullPointerException if {@code sudoku} is null
     */
    public Result propagate(Sudoku sudoku) {
        Objects.requireNonNull(sudoku, "sudoku");
        int[] domains = initializeDomains(sudoku);
        List<DomainReduction> reductions = new ArrayList<>();
        List<ArcRevision> arcRevisions = new ArrayList<>();

        if (!enforceArcConsistency(domains, reductions, arcRevisions)) {
            return new Result(Status.CONTRADICTION, snapshotDomains(domains), reductions, arcRevisions);
        }

        assignSingletonDomains(sudoku, domains);
        Status status = sudoku.emptyCellCount() == 0 ? Status.SOLVED : Status.STALLED;
        return new Result(status, snapshotDomains(domains), reductions, arcRevisions);
    }

    /**
     * Initializes each given cell to its value and each empty cell to all digits.
     *
     * @param sudoku the source board
     * @return a row-major array of domain bitmasks
     */
    private int[] initializeDomains(Sudoku sudoku) {
        int[] domains = new int[TOTAL_CELLS];
        for (int cellIndex = 0; cellIndex < TOTAL_CELLS; cellIndex++) {
            int row = cellIndex / Sudoku.BOARD_SIZE;
            int column = cellIndex % Sudoku.BOARD_SIZE;
            int value = sudoku.getCell(row, column);
            domains[cellIndex] = value == Box.EMPTY ? ALL_DIGITS_MASK : 1 << value;
        }
        return domains;
    }

    /**
     * Revises domains until every directed peer arc is consistent or a domain empties.
     *
     * @param domains the domains to revise
     * @param reductions the trace to append domain changes to
     * @param arcRevisions the trace to append every examined arc to
     * @return {@code true} if propagation reached a fixed point without contradiction
     */
    private boolean enforceArcConsistency(
            int[] domains,
            List<DomainReduction> reductions,
            List<ArcRevision> arcRevisions) {
        Deque<Arc> arcs = new ArrayDeque<>();
        for (int cellIndex = 0; cellIndex < TOTAL_CELLS; cellIndex++) {
            for (int peerIndex : PEERS[cellIndex]) {
                arcs.addLast(new Arc(cellIndex, peerIndex));
            }
        }

        while (!arcs.isEmpty()) {
            Arc arc = arcs.removeFirst();
            int previousDomain = domains[arc.cellIndex()];
            int peerDomain = domains[arc.peerIndex()];
            int revisedDomain = revise(previousDomain, peerDomain);
            arcRevisions.add(createArcRevision(arc, previousDomain, peerDomain, revisedDomain));
            if (revisedDomain == previousDomain) {
                continue;
            }

            domains[arc.cellIndex()] = revisedDomain;
            reductions.add(createReduction(arc, previousDomain, revisedDomain));
            if (revisedDomain == 0) {
                return false;
            }

            // A changed domain may affect every other arc pointing to this cell.
            for (int otherPeer : PEERS[arc.cellIndex()]) {
                if (otherPeer != arc.peerIndex()) {
                    arcs.addLast(new Arc(otherPeer, arc.cellIndex()));
                }
            }
        }
        return true;
    }

    /**
     * Removes values that have no supporting value in the peer's domain.
     *
     * @param domain the domain being revised
     * @param peerDomain the domain of the peer cell
     * @return the revised domain
     */
    private int revise(int domain, int peerDomain) {
        int revisedDomain = domain;
        for (int digit = 1; digit <= Box.MAX; digit++) {
            int digitBit = 1 << digit;
            if ((domain & digitBit) != 0 && (peerDomain & ~digitBit) == 0) {
                // With a not-equal constraint, a value has no support only if the peer
                // can take no value other than that same digit.
                revisedDomain &= ~digitBit;
            }
        }
        return revisedDomain;
    }

    /**
     * Creates a trace event describing a revised arc.
     *
     * @param arc the directed arc that caused the change
     * @param previousDomain the domain before revision
     * @param revisedDomain the domain after revision
     * @return the corresponding row-and-column trace event
     */
    private DomainReduction createReduction(Arc arc, int previousDomain, int revisedDomain) {
        int row = arc.cellIndex() / Sudoku.BOARD_SIZE;
        int column = arc.cellIndex() % Sudoku.BOARD_SIZE;
        int peerRow = arc.peerIndex() / Sudoku.BOARD_SIZE;
        int peerColumn = arc.peerIndex() % Sudoku.BOARD_SIZE;
        return new DomainReduction(
                row,
                column,
                peerRow,
                peerColumn,
                digitsIn(previousDomain & ~revisedDomain),
                digitsIn(revisedDomain));
    }

    /**
     * Creates a trace event for an examined arc, including unchanged domains.
     *
     * @param arc the directed arc that was examined
     * @param previousDomain the source domain before revision
     * @param peerDomain the peer domain used during revision
     * @param revisedDomain the source domain after revision
     * @return the complete arc revision event
     */
    private ArcRevision createArcRevision(
            Arc arc,
            int previousDomain,
            int peerDomain,
            int revisedDomain) {
        int row = arc.cellIndex() / Sudoku.BOARD_SIZE;
        int column = arc.cellIndex() % Sudoku.BOARD_SIZE;
        int peerRow = arc.peerIndex() / Sudoku.BOARD_SIZE;
        int peerColumn = arc.peerIndex() % Sudoku.BOARD_SIZE;
        return new ArcRevision(
                row,
                column,
                peerRow,
                peerColumn,
                digitsIn(previousDomain),
                digitsIn(peerDomain),
                digitsIn(revisedDomain));
    }

    /**
     * Assigns singleton domains to currently empty board cells.
     *
     * @param sudoku the board to update
     * @param domains the fixed-point domains
     */
    private void assignSingletonDomains(Sudoku sudoku, int[] domains) {
        for (int cellIndex = 0; cellIndex < TOTAL_CELLS; cellIndex++) {
            int domain = domains[cellIndex];
            if (Integer.bitCount(domain) != 1) {
                continue;
            }

            int row = cellIndex / Sudoku.BOARD_SIZE;
            int column = cellIndex % Sudoku.BOARD_SIZE;
            if (sudoku.getCell(row, column) == Box.EMPTY) {
                sudoku.setCell(row, column, Integer.numberOfTrailingZeros(domain));
            }
        }
    }

    /**
     * Captures all domains in row-major order.
     *
     * @param domains the cell-domain masks
     * @return an immutable-ready list of cell domain states
     */
    private List<DomainState> snapshotDomains(int[] domains) {
        List<DomainState> states = new ArrayList<>(TOTAL_CELLS);
        for (int cellIndex = 0; cellIndex < TOTAL_CELLS; cellIndex++) {
            states.add(new DomainState(
                    cellIndex / Sudoku.BOARD_SIZE,
                    cellIndex % Sudoku.BOARD_SIZE,
                    digitsIn(domains[cellIndex])));
        }
        return states;
    }

    /**
     * Converts a digit bitmask to an ascending immutable list of digits.
     *
     * @param domain the domain bitmask
     * @return its contained digits in ascending order
     */
    private List<Integer> digitsIn(int domain) {
        List<Integer> digits = new ArrayList<>(Integer.bitCount(domain));
        for (int digit = 1; digit <= Box.MAX; digit++) {
            if ((domain & (1 << digit)) != 0) {
                digits.add(digit);
            }
        }
        return List.copyOf(digits);
    }

    /**
     * Builds each cell's row, column, and box peers.
     *
     * @return peer indices for all board cells
     */
    private static int[][] createPeers() {
        int[][] peers = new int[TOTAL_CELLS][PEER_COUNT];
        for (int cellIndex = 0; cellIndex < TOTAL_CELLS; cellIndex++) {
            int row = cellIndex / Sudoku.BOARD_SIZE;
            int column = cellIndex % Sudoku.BOARD_SIZE;
            int peerCount = 0;
            for (int otherIndex = 0; otherIndex < TOTAL_CELLS; otherIndex++) {
                int otherRow = otherIndex / Sudoku.BOARD_SIZE;
                int otherColumn = otherIndex % Sudoku.BOARD_SIZE;
                if (cellIndex != otherIndex && sharesConstraint(row, column, otherRow, otherColumn)) {
                    if (peerCount == PEER_COUNT) {
                        throw new ExceptionInInitializerError("A Sudoku cell has too many peers.");
                    }
                    peers[cellIndex][peerCount++] = otherIndex;
                }
            }
            if (peerCount != PEER_COUNT) {
                throw new ExceptionInInitializerError("A Sudoku cell must have exactly 20 peers.");
            }
        }
        return peers;
    }

    /**
     * Checks whether two distinct cells share a row, column, or box.
     *
     * @param row the first cell's row
     * @param column the first cell's column
     * @param otherRow the second cell's row
     * @param otherColumn the second cell's column
     * @return {@code true} if the cells share a Sudoku constraint
     */
    private static boolean sharesConstraint(int row, int column, int otherRow, int otherColumn) {
        return row == otherRow
                || column == otherColumn
                || (row / Box.SIZE == otherRow / Box.SIZE
                && column / Box.SIZE == otherColumn / Box.SIZE);
    }
}
