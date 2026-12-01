package edu.alexu.ai.sudoku;

/**
 * A {@link Box} storing four pairs of cells in 7-bit fields and the last cell
 * in a 4-bit field inside one {@code int}.
 */
public final class PairPackedIntBox extends AbstractBox {
    private static final int BITS_PER_PAIR = 7;
    private static final int PAIR_MASK = (1 << BITS_PER_PAIR) - 1; // 0b1111111
    private static final int CELL_MASK = (1 << 4) - 1;
    private static final int PAIR_COUNT = CELL_COUNT / 2;
    private static final int LAST_CELL_SHIFT = PAIR_COUNT * BITS_PER_PAIR;
    private static final int PAIR_RADIX = MAX + 1;
    private static final int TENS_MULTIPLIER = 205;
    private static final int TENS_SHIFT = 11;

    private int packedCells;

    /** Creates an empty box. */
    public PairPackedIntBox() {
        packedCells = 0;
    }

    /**
     * Creates a box from cell values in row-major order.
     *
     * @param initialCells the nine cell values
     * @throws IllegalArgumentException if the input is null or invalid
     */
    public PairPackedIntBox(int[] initialCells) {
        this();
        initialize(initialCells);
    }

    @Override
    protected int readCellAt(int index) {
        if (index == CELL_COUNT - 1) {
            return (packedCells >>> LAST_CELL_SHIFT) & CELL_MASK;
        }

        int pairIndex = index >>> 1;
        int shift = pairIndex * BITS_PER_PAIR;
        int pairCode = (packedCells >>> shift) & PAIR_MASK;
        // Reciprocal multiplication gives floor(pairCode / 10) for codes 0 through 99.
        int firstDigit = (pairCode * TENS_MULTIPLIER) >>> TENS_SHIFT;
        int secondDigit = pairCode - firstDigit * PAIR_RADIX;
        return (index & 1) == 0 ? firstDigit : secondDigit;
    }

    @Override
    protected void writeCellAt(int index, int value) {
        storeCell(index, value);
    }

    private void storeCell(int index, int value) {
        if (index == CELL_COUNT - 1) {
            int mask = CELL_MASK << LAST_CELL_SHIFT;
            packedCells = (packedCells & ~mask) | (value << LAST_CELL_SHIFT);
            return;
        }

        int pairIndex = index >>> 1;
        int shift = pairIndex * BITS_PER_PAIR;
        int otherDigit = readCellAt(index ^ 1);
        int firstDigit = (index & 1) == 0 ? value : otherDigit;
        int secondDigit = (index & 1) == 0 ? otherDigit : value;
        int pairCode = firstDigit * PAIR_RADIX + secondDigit;
        int mask = PAIR_MASK << shift;
        packedCells = (packedCells & ~mask) | (pairCode << shift);
    }
}
