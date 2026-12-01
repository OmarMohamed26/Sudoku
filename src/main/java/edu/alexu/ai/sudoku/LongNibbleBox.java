package edu.alexu.ai.sudoku;

/**
 * A {@link Box} storing each cell in a 4-bit field inside one {@code long}.
 */
public final class LongNibbleBox extends AbstractBox {
    /** Number of bits used by each cell. */
    private static final int BITS_PER_CELL = 4;

    /** Mask selecting the low bit of each packed cell nibble. */
    private static final long CELL_MASK = 0xFL;

    /** Low-bit positions for the nine nibbles stored in {@link #packedCells}. */
    private static final long CELL_LOW_BITS = 0x111111111L;

    /** Nine cell values packed into the low 36 bits. */
    private long packedCells;

    /** Creates an empty box whose nine nibbles are all zero. */
    public LongNibbleBox() {
        packedCells = 0L;
    }

    /**
     * Creates a box from cell values in row-major order.
     *
     * @param initialCells the nine cell values
     * @throws IllegalArgumentException if the input is null or invalid
     */
    public LongNibbleBox(int[] initialCells) {
        this();
        initialize(initialCells);
    }

    /**
     * Extracts one four-bit cell value from the packed long.
     *
     * @param index the row-major cell index
     * @return the value stored in the selected nibble
     */
    @Override
    protected int readCellAt(int index) {
        int shift = index * BITS_PER_CELL;
        return (int) ((packedCells >>> shift) & CELL_MASK);
    }

    /**
     * Replaces the four-bit field for one cell while preserving the other cells.
     *
     * @param index the row-major cell index
     * @param value the validated value to store
     */
    @Override
    protected void writeCellAt(int index, int value) {
        int shift = index * BITS_PER_CELL;
        long mask = CELL_MASK << shift;
        packedCells = (packedCells & ~mask) | ((long) value << shift);
    }

    /**
     * Uses parallel nibble comparison to determine whether the digit occurs in any cell.
     *
     * @param digit the digit to find
     * @return {@code true} if at least one nibble matches
     */
    @Override
    protected boolean containsDigitUnchecked(int digit) {
        // Replicate the digit into every nibble; zero nibbles in the XOR are matches.
        long differingCells = packedCells ^ (CELL_LOW_BITS * digit);
        return nonZeroCellLowBits(differingCells) != CELL_LOW_BITS;
    }

    /**
     * Checks for a matching digit while excluding the cell being updated.
     *
     * @param digit the digit to find
     * @param excludedIndex the cell index to ignore
     * @return {@code true} if another cell contains the digit
     */
    @Override
    protected boolean containsDigitAtOtherCellUnchecked(int digit, int excludedIndex) {
        return containsDigitUnchecked(digit) && readCellAt(excludedIndex) != digit;
    }

    /**
     * Counts zero-valued nibbles using the packed representation.
     *
     * @return the number of empty cells
     */
    @Override
    protected int countEmptyCellsUnchecked() {
        long nonEmptyCells = nonZeroCellLowBits(packedCells);
        return Long.bitCount((~nonEmptyCells) & CELL_LOW_BITS);
    }

    /**
     * Collapses each four-bit lane to its low bit, set when that lane is nonzero.
     *
     * @param cells packed four-bit cell values
     * @return one set bit for each nonzero cell
     */
    private static long nonZeroCellLowBits(long cells) {
        // Shift each bit in a nibble down to its low bit, then retain only those low bits.
        return (cells | (cells >>> 1) | (cells >>> 2) | (cells >>> 3)) & CELL_LOW_BITS;
    }
}
