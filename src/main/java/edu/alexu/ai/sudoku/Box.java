package edu.alexu.ai.sudoku;

/**
 * A mutable 3x3 Sudoku box. Empty cells contain zero; digits from 1 to 9 may
 * appear at most once.
 */
public interface Box {
    /** Number of rows and columns in a box. */
    int SIZE = 3;

    /** Total number of cells in a box. */
    int CELL_COUNT = SIZE * SIZE;

    /** Value used to represent an empty cell. */
    int EMPTY = 0;

    /** Largest digit allowed in a cell. */
    int MAX = 9;

    /**
     * Returns the value at a zero-based row and column.
     *
     * @param row the zero-based row
     * @param column the zero-based column
     * @return the cell value, or {@link #EMPTY} if the cell is empty
     * @throws IndexOutOfBoundsException if either coordinate is outside 0 to 2
     */
    int getCell(int row, int column);

    /**
     * Sets a cell to zero or to a digit not already present in another cell.
     *
     * @param row the zero-based row
     * @param column the zero-based column
     * @param value the value to store
     * @throws IndexOutOfBoundsException if either coordinate is outside 0 to 2
     * @throws IllegalArgumentException  if the value is outside 0 to 9 or
     *                                   duplicates another cell
     */
    void setCell(int row, int column, int value);

    /**
     * Checks whether a digit from 1 to 9 is present in the box.
     *
     * @param digit the digit to find
     * @return {@code true} if the digit is present
     * @throws IllegalArgumentException if the value is outside 1 to 9
     */
    boolean containsDigit(int digit);

    /**
     * Returns the digits not currently present in ascending order.
     *
     * @return a new array containing the missing digits in ascending order
     */
    int[] missingDigits();

    /**
     * Returns the number of empty cells in the box.
     *
     * @return a value from 0 to {@link #CELL_COUNT}
     */
    int emptyCellCount();
}
