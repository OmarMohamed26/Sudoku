package edu.alexu.ai.sudoku;

/**
 * A {@link Box} implementation backed by a row-major byte array.
 * Each cell stores {@link Box#EMPTY} or a unique digit from 1 to {@link Box#MAX}.
 */
public final class ArrayBox extends AbstractBox {
    /** Row-major cell values stored as bytes. */
    private final byte[] cells;

    /**
     * Creates an empty box.
     */
    public ArrayBox() {
        cells = new byte[CELL_COUNT];
    }

    /**
     * Creates a box from cell values in row-major order.
     * The input is copied, so later changes to the array do not affect this box.
     *
     * @param initialCells the nine cell values
     * @throws IllegalArgumentException if the input is null, does not contain nine values,
     *                                  has a value outside 0 to 9, or contains duplicate digits
     */
    public ArrayBox(int[] initialCells) {
        this();
        initialize(initialCells);
    }

    /**
     * Reads the byte at the given row-major index as an integer.
     *
     * @param index the cell index
     * @return the cell value
     */
    @Override
    protected int readCellAt(int index) {
        return cells[index];
    }

    /**
     * Stores the validated value at the given row-major index.
     *
     * @param index the cell index
     * @param value the cell value
     */
    @Override
    protected void writeCellAt(int index, int value) {
        cells[index] = (byte) value;
    }
}
