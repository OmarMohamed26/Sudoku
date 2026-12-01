package edu.alexu.ai.sudoku;

/**
 * Provides shared validation and query behavior for {@link Box}
 * implementations.
 * Subclasses provide storage-specific indexed reads and writes.
 */
public abstract class AbstractBox implements Box {
    /** Creates a box with the storage state supplied by its subclass. */
    protected AbstractBox() {
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final int getCell(int row, int column) {
        return readCellAt(indexOf(row, column));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setCell(int row, int column, int value) {
        setCellAtIndex(indexOf(row, column), value);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final boolean containsDigit(int digit) {
        if (digit < 1 || digit > MAX) {
            throw new IllegalArgumentException("A digit must be between 1 and " + MAX + ".");
        }
        return containsDigitUnchecked(digit);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final int[] missingDigits() {
        int presentDigits = presentDigitsMaskUnchecked();
        int[] missingDigits = new int[MAX - Integer.bitCount(presentDigits)];
        int missingIndex = 0;
        for (int digit = 1; digit <= MAX; digit++) {
            if ((presentDigits & (1 << digit)) == 0) {
                missingDigits[missingIndex++] = digit;
            }
        }
        return missingDigits;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final int emptyCellCount() {
        return countEmptyCellsUnchecked();
    }

    /**
     * Reads a cell using its zero-based row-major index.
     *
     * @param index the cell index from 0 to {@link Box#CELL_COUNT} - 1
     * @return the cell value
     */
    protected abstract int readCellAt(int index);

    /**
     * Writes a value already validated by this class using its row-major index.
     *
     * @param index the cell index from 0 to {@link Box#CELL_COUNT} - 1
     * @param value the value to store
     */
    protected abstract void writeCellAt(int index, int value);

    /**
     * Checks for a validated digit without repeating public argument validation.
     * Subclasses may override this with a representation-specific lookup.
     *
     * @param digit the digit to find
     * @return {@code true} if the digit is present
     */
    protected boolean containsDigitUnchecked(int digit) {
        for (int index = 0; index < CELL_COUNT; index++) {
            if (readCellAt(index) == digit) {
                return true;
            }
        }
        return false;
    }

    /**
     * Collects present digits in a bit mask, with bit {@code n} representing digit {@code n}.
     * Subclasses may override this to scan packed storage more efficiently.
     *
     * @return a mask of the digits present in the box
     */
    protected int presentDigitsMaskUnchecked() {
        int presentDigits = 0;
        for (int index = 0; index < CELL_COUNT; index++) {
            int digit = readCellAt(index);
            if (digit != EMPTY) {
                presentDigits |= 1 << digit;
            }
        }
        return presentDigits;
    }

    /**
     * Checks for a digit outside the cell being updated.
     * Subclasses may override this with a representation-specific lookup.
     *
     * @param digit the digit to find
     * @param excludedIndex the cell index to ignore
     * @return {@code true} if another cell contains the digit
     */
    protected boolean containsDigitAtOtherCellUnchecked(int digit, int excludedIndex) {
        for (int index = 0; index < CELL_COUNT; index++) {
            if (index != excludedIndex && readCellAt(index) == digit) {
                return true;
            }
        }
        return false;
    }

    /**
     * Counts empty cells. Subclasses may override this with a
     * representation-specific count.
     *
     * @return the number of empty cells
     */
    protected int countEmptyCellsUnchecked() {
        int count = 0;
        for (int index = 0; index < CELL_COUNT; index++) {
            if (readCellAt(index) == EMPTY) {
                count++;
            }
        }
        return count;
    }

    /**
     * Loads and validates row-major cell values into this box.
     *
     * @param initialCells the cell values to copy
     * @throws IllegalArgumentException if the array has the wrong length, invalid values, or duplicates
     */
    protected final void initialize(int[] initialCells) {
        if (initialCells == null || initialCells.length != CELL_COUNT) {
            throw new IllegalArgumentException("A box must contain exactly " + CELL_COUNT + " cells.");
        }

        int seenDigits = 0;
        for (int value : initialCells) {
            if (value < EMPTY || value > MAX) {
                throw new IllegalArgumentException("A cell value must be between " + EMPTY + " and " + MAX + ".");
            }
            if (value != EMPTY) {
                int digitBit = 1 << value;
                // Bits 1 through 9 track digits; bit 0 is reserved for empty cells.
                if ((seenDigits & digitBit) != 0) {
                    throw new IllegalArgumentException("A digit cannot appear more than once in a box.");
                }
                seenDigits |= digitBit;
            }
        }

        for (int index = 0; index < CELL_COUNT; index++) {
            writeCellAt(index, initialCells[index]);
        }
    }

    /**
     * Validates and stores a value at a row-major index.
     *
     * @param index the cell index to update
     * @param value the proposed cell value
     * @throws IllegalArgumentException if the value is invalid or duplicates another cell
     */
    private void setCellAtIndex(int index, int value) {
        if (value < EMPTY || value > MAX) {
            throw new IllegalArgumentException("A cell value must be between " + EMPTY + " and " + MAX + ".");
        }
        if (value != EMPTY && containsDigitAtOtherCellUnchecked(value, index)) {
            throw new IllegalArgumentException("A digit cannot appear more than once in a box.");
        }
        writeCellAt(index, value);
    }

    /**
     * Validates coordinates and converts them to a row-major cell index.
     *
     * @param row the zero-based row
     * @param column the zero-based column
     * @return the row-major cell index
     * @throws IndexOutOfBoundsException if either coordinate is outside the box
     */
    private static int indexOf(int row, int column) {
        if (row < 0 || row >= SIZE || column < 0 || column >= SIZE) {
            throw new IndexOutOfBoundsException("Row and column must be between 0 and " + (SIZE - 1) + ".");
        }
        return row * SIZE + column;
    }
}
