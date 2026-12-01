package edu.alexu.ai.sudoku;

/**
 * A mutable 3x3 Sudoku box. Empty cells contain zero; digits from 1 to 9 may
 * appear at most once.
 */
public interface Box {
    int SIZE = 3;
    int CELL_COUNT = SIZE * SIZE;
    int EMPTY = 0;
    int MAX = 9;

    /**
     * Returns the value at a zero-based row and column.
     *
     * @throws IndexOutOfBoundsException if either coordinate is outside 0 to 2
     */
    int getCell(int row, int column);

    /**
     * Sets a cell to zero or to a digit not already present in another cell.
     *
     * @throws IndexOutOfBoundsException if either coordinate is outside 0 to 2
     * @throws IllegalArgumentException  if the value is outside 0 to 9 or
     *                                   duplicates another cell
     */
    void setCell(int row, int column, int value);

    /**
     * Checks whether a digit from 1 to 9 is present in the box.
     *
     * @throws IllegalArgumentException if the value is outside 1 to 9
     */
    boolean containsDigit(int digit);

    /**
     * Returns the digits not currently present in ascending order.
     *
     * @return a new array containing the missing digits
     */
    int[] missingDigits();

    int emptyCellCount();
}
