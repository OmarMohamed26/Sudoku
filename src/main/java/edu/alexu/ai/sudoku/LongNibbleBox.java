package edu.alexu.ai.sudoku;

/**
 * A {@link Box} storing each cell in a 4-bit field inside one {@code long}.
 */
public final class LongNibbleBox extends AbstractBox {
    private static final int BITS_PER_CELL = 4;
    private static final long CELL_MASK = 0xFL;

    private long packedCells;

    /** Creates an empty box. */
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

    @Override
    protected int readCellAt(int index) {
        int shift = index * BITS_PER_CELL;
        return (int) ((packedCells >>> shift) & CELL_MASK);
    }

    @Override
    protected void writeCellAt(int index, int value) {
        int shift = index * BITS_PER_CELL;
        long mask = CELL_MASK << shift;
        packedCells = (packedCells & ~mask) | ((long) value << shift);
    }
}
