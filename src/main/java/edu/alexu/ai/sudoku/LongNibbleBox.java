package edu.alexu.ai.sudoku;

/**
 * A {@link Box} storing each cell in a 4-bit field inside one {@code long}.
 */
public final class LongNibbleBox implements Box {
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

        int shift = index * BITS_PER_CELL;
        long mask = CELL_MASK << shift;
        packedCells = (packedCells & ~mask) | ((long) value << shift);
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
        int shift = index * BITS_PER_CELL;
        return (int) ((packedCells >>> shift) & CELL_MASK);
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
