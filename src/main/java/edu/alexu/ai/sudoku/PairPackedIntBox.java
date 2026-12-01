package edu.alexu.ai.sudoku;

/**
 * A {@link Box} storing four pairs of cells in 7-bit fields and the last cell
 * in a 4-bit field inside one {@code int}.
 */
public final class PairPackedIntBox extends AbstractBox {
    /** Number of bits used for each encoded pair of cells. */
    private static final int BITS_PER_PAIR = 7;

    /** Mask selecting one seven-bit pair code. */
    private static final int PAIR_MASK = (1 << BITS_PER_PAIR) - 1;

    /** Mask selecting the final four-bit cell. */
    private static final int CELL_MASK = (1 << 4) - 1;

    /** Number of two-cell fields packed into the integer. */
    private static final int PAIR_COUNT = CELL_COUNT / 2;

    /** Bit offset of the final cell field. */
    private static final int LAST_CELL_SHIFT = PAIR_COUNT * BITS_PER_PAIR;

    /** Radix used to encode two decimal cell values as one pair code. */
    private static final int PAIR_RADIX = MAX + 1;

    /** Reciprocal multiplier used to divide pair codes by ten. */
    private static final int TENS_MULTIPLIER = 205;

    /** Shift applied after multiplying a pair code by {@link #TENS_MULTIPLIER}. */
    private static final int TENS_SHIFT = 11;

    /** Four encoded pairs and one final cell packed into the integer. */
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

    /**
     * Decodes the selected cell from its pair field, or reads the final nibble.
     *
     * @param index the row-major cell index
     * @return the decoded cell value
     */
    @Override
    protected int readCellAt(int index) {
        if (index == CELL_COUNT - 1) {
            return (packedCells >>> LAST_CELL_SHIFT) & CELL_MASK;
        }

        int pairIndex = index >>> 1;
        int pairCode = pairCodeAt(pairIndex);
        int firstDigit = firstDigit(pairCode);
        int secondDigit = secondDigit(pairCode, firstDigit);
        return (index & 1) == 0 ? firstDigit : secondDigit;
    }

    /**
     * Stores a validated value while preserving its paired cell.
     *
     * @param index the row-major cell index
     * @param value the value to store
     */
    @Override
    protected void writeCellAt(int index, int value) {
        storeCell(index, value);
    }

    /**
     * Searches each encoded pair and the final cell for the requested digit.
     *
     * @param digit the digit to find
     * @return {@code true} if the digit is present
     */
    @Override
    protected boolean containsDigitUnchecked(int digit) {
        for (int pairIndex = 0; pairIndex < PAIR_COUNT; pairIndex++) {
            int pairCode = pairCodeAt(pairIndex);
            int firstDigit = firstDigit(pairCode);
            if (firstDigit == digit || secondDigit(pairCode, firstDigit) == digit) {
                return true;
            }
        }
        return readCellAt(CELL_COUNT - 1) == digit;
    }

    /**
     * Builds a digit-presence mask while decoding each packed pair once.
     *
     * @return a mask with bit {@code n} set when digit {@code n} is present
     */
    @Override
    protected int presentDigitsMaskUnchecked() {
        int presentDigits = 0;
        for (int pairIndex = 0; pairIndex < PAIR_COUNT; pairIndex++) {
            int pairCode = pairCodeAt(pairIndex);
            int firstDigit = firstDigit(pairCode);
            int secondDigit = secondDigit(pairCode, firstDigit);
            presentDigits |= (1 << firstDigit) | (1 << secondDigit);
        }
        presentDigits |= 1 << readCellAt(CELL_COUNT - 1);
        return presentDigits & ~1;
    }

    /**
     * Searches all cells except the one currently being updated.
     *
     * @param digit the digit to find
     * @param excludedIndex the cell index to ignore
     * @return {@code true} if another cell contains the digit
     */
    @Override
    protected boolean containsDigitAtOtherCellUnchecked(int digit, int excludedIndex) {
        for (int pairIndex = 0; pairIndex < PAIR_COUNT; pairIndex++) {
            int firstIndex = pairIndex << 1;
            int pairCode = pairCodeAt(pairIndex);
            int firstDigit = firstDigit(pairCode);
            if (firstIndex != excludedIndex && firstDigit == digit) {
                return true;
            }
            int secondDigit = secondDigit(pairCode, firstDigit);
            if (firstIndex + 1 != excludedIndex && secondDigit == digit) {
                return true;
            }
        }
        return excludedIndex != CELL_COUNT - 1 && readCellAt(CELL_COUNT - 1) == digit;
    }

    /**
     * Counts empty cells by inspecting each pair and the final cell.
     *
     * @return the number of empty cells
     */
    @Override
    protected int countEmptyCellsUnchecked() {
        int count = 0;
        for (int pairIndex = 0; pairIndex < PAIR_COUNT; pairIndex++) {
            int pairCode = pairCodeAt(pairIndex);
            int firstDigit = firstDigit(pairCode);
            if (firstDigit == EMPTY) {
                count++;
            }
            if (secondDigit(pairCode, firstDigit) == EMPTY) {
                count++;
            }
        }
        if (readCellAt(CELL_COUNT - 1) == EMPTY) {
            count++;
        }
        return count;
    }

    /**
     * Extracts one encoded pair from the packed integer.
     *
     * @param pairIndex the zero-based pair index
     * @return the pair's seven-bit code
     */
    private int pairCodeAt(int pairIndex) {
        return (packedCells >>> (pairIndex * BITS_PER_PAIR)) & PAIR_MASK;
    }

    /**
     * Decodes the first digit of a base-10 cell-pair code.
     *
     * @param pairCode the encoded pair, in the range 0 to 99
     * @return the first digit
     */
    private static int firstDigit(int pairCode) {
        // Reciprocal multiplication gives floor(pairCode / 10) for codes 0 through 99.
        return (pairCode * TENS_MULTIPLIER) >>> TENS_SHIFT;
    }

    /**
     * Decodes the second digit using the already-decoded first digit.
     *
     * @param pairCode the encoded pair
     * @param firstDigit the decoded first digit
     * @return the second digit
     */
    private static int secondDigit(int pairCode, int firstDigit) {
        return pairCode - firstDigit * PAIR_RADIX;
    }

    /**
     * Re-encodes a cell pair after replacing one of its values.
     *
     * @param index the row-major index of the cell being changed
     * @param value the value to store
     */
    private void storeCell(int index, int value) {
        if (index == CELL_COUNT - 1) {
            int mask = CELL_MASK << LAST_CELL_SHIFT;
            packedCells = (packedCells & ~mask) | (value << LAST_CELL_SHIFT);
            return;
        }

        int pairIndex = index >>> 1;
        int shift = pairIndex * BITS_PER_PAIR;
        // Toggling the low index bit selects the other cell stored in this pair.
        int otherDigit = readCellAt(index ^ 1);
        int firstDigit = (index & 1) == 0 ? value : otherDigit;
        int secondDigit = (index & 1) == 0 ? otherDigit : value;
        int pairCode = firstDigit * PAIR_RADIX + secondDigit;
        int mask = PAIR_MASK << shift;
        packedCells = (packedCells & ~mask) | (pairCode << shift);
    }
}
