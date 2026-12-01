package edu.alexu.ai.sudoku;

/**
 * A {@link Box} implementation backed by a row-major byte array.
 * Each cell stores {@link Box#EMPTY} or a unique digit from 1 to {@link Box#MAX}.
 */
public final class ArrayBox implements Box {
    private final byte[] cells;

    /** Creates an empty box. */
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
        if (initialCells == null || initialCells.length != CELL_COUNT) {
            throw new IllegalArgumentException("A box must contain exactly " + CELL_COUNT + " cells.");
        }

        cells = new byte[CELL_COUNT];
        boolean[] seen = new boolean[MAX + 1];
        int index = 0;
        for (int value : initialCells) {
            validateValue(value);
            if (value != EMPTY) {
                if (seen[value]) {
                    throw new IllegalArgumentException("A digit cannot appear more than once in a box.");
                }
                seen[value] = true;
            }
            cells[index++] = (byte) value;
        }
    }

    @Override
    public int getCell(int row, int column) {
        return cells[indexOf(row, column)];
    }

    @Override
    public void setCell(int row, int column, int value) {
        validateValue(value);
        int index = indexOf(row, column);

        if (value != EMPTY && occursAtOtherCell(value, index)) {
            throw new IllegalArgumentException("A digit cannot appear more than once in a box.");
        }
        cells[index] = (byte) value;
    }

    @Override
    public boolean containsDigit(int digit) {
        if (digit < 1 || digit > MAX) {
            throw new IllegalArgumentException("A digit must be between 1 and " + MAX + ".");
        }
        for (byte value : cells) {
            if (value == digit) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int emptyCellCount() {
        int count = 0;
        for (byte value : cells) {
            if (value == EMPTY) {
                count++;
            }
        }
        return count;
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

    private boolean occursAtOtherCell(int digit, int excludedIndex) {
        for (int i = 0; i < cells.length; i++) {
            if (i != excludedIndex && cells[i] == digit) {
                return true;
            }
        }
        return false;
    }
}
