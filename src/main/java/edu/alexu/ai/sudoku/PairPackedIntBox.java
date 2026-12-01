package edu.alexu.ai.sudoku;

/**
 * A {@link Box} storing four pairs of cells in 7-bit fields and the last cell
 * in a 4-bit field inside one {@code int}.
 */
public final class PairPackedIntBox implements Box {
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
        if (initialCells == null || initialCells.length != CELL_COUNT) {
            throw new IllegalArgumentException("A box must contain exactly " + CELL_COUNT + " cells.");
        }

        for (int index = 0; index < CELL_COUNT; index++) {
            setCell(index / SIZE, index % SIZE, initialCells[index]);
        }
    }

    @Override
    public int getCell(int row, int column) {
        return cellAt(indexOf(row, column));
    }

    @Override
    public void setCell(int row, int column, int value) {
        validateValue(value);
        int index = indexOf(row, column);

        if (value != EMPTY && containsDigit(value) && cellAt(index) != value) {
            throw new IllegalArgumentException("A digit cannot appear more than once in a box.");
        }

        storeCell(index, value);
    }

    @Override
    public boolean containsDigit(int digit) {
        if (digit < 1 || digit > MAX) {
            throw new IllegalArgumentException("A digit must be between 1 and " + MAX + ".");
        }
        for (int index = 0; index < CELL_COUNT; index++) {
            if (cellAt(index) == digit) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int emptyCellCount() {
        int count = 0;
        for (int index = 0; index < CELL_COUNT; index++) {
            if (cellAt(index) == EMPTY) {
                count++;
            }
        }
        return count;
    }

    private int cellAt(int index) {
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

    private void storeCell(int index, int value) {
        if (index == CELL_COUNT - 1) {
            int mask = CELL_MASK << LAST_CELL_SHIFT;
            packedCells = (packedCells & ~mask) | (value << LAST_CELL_SHIFT);
            return;
        }

        int pairIndex = index >>> 1;
        int shift = pairIndex * BITS_PER_PAIR;
        int otherDigit = cellAt(index ^ 1);
        int firstDigit = (index & 1) == 0 ? value : otherDigit;
        int secondDigit = (index & 1) == 0 ? otherDigit : value;
        int pairCode = firstDigit * PAIR_RADIX + secondDigit;
        int mask = PAIR_MASK << shift;
        packedCells = (packedCells & ~mask) | (pairCode << shift);
    }

    private static int indexOf(int row, int column) {
        if (row < 0 || row >= SIZE || column < 0 || column >= SIZE) {
            throw new IndexOutOfBoundsException("Row and column must be between 0 and 2.");
        }
        return row * SIZE + column;
    }

    private static void validateValue(int value) {
        if (value < EMPTY || value > MAX) {
            throw new IllegalArgumentException("A cell value must be between " + EMPTY + " and " + MAX + ".");
        }
    }
}
