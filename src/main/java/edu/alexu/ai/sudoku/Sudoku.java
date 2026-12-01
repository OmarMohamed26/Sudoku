package edu.alexu.ai.sudoku;

import java.util.Objects;

/**
 * A mutable 9x9 Sudoku grid backed by nine {@link Box} instances.
 * Each box enforces its own digit uniqueness; this class also enforces
 * uniqueness across rows and columns.
 */
public final class Sudoku {
    /** Number of boxes across one board row. */
    private static final int BOXES_PER_ROW = Box.SIZE;

    /** Number of rows and columns in the board. */
    public static final int BOARD_SIZE = BOXES_PER_ROW * Box.SIZE;

    /** Total number of boxes in the board. */
    private static final int BOX_COUNT = BOXES_PER_ROW * BOXES_PER_ROW;

    /** Bits 1 through 9 set, with bit 0 reserved for the empty-cell value. */
    private static final int ALL_DIGITS_MASK = (1 << (Box.MAX + 1)) - 2;

    /** The nine 3x3 boxes, stored from left to right and top to bottom. */
    private final Box[] boxes;

    /** Storage implementation used for each box in this board. */
    private final BoxFactory.Implementation boxImplementation;

    /**
     * Creates an empty Sudoku grid using array-backed boxes.
     */
    public Sudoku() {
        this(BoxFactory.Implementation.ARRAY);
    }

    /**
     * Creates an empty Sudoku grid using a chosen box storage implementation.
     *
     * @param boxImplementation the storage implementation for the board
     * @return a new empty board using the selected implementation
     * @throws NullPointerException if {@code boxImplementation} is null
     */
    public static Sudoku emptyWithImplementation(BoxFactory.Implementation boxImplementation) {
        return new Sudoku(boxImplementation);
    }

    /**
     * Creates an empty Sudoku grid using the selected box implementation.
     *
     * @param boxImplementation the storage implementation for the board
     * @throws NullPointerException if {@code boxImplementation} is null
     */
    private Sudoku(BoxFactory.Implementation boxImplementation) {
        this.boxImplementation = Objects.requireNonNull(boxImplementation, "boxImplementation");
        BoxFactory boxFactory = BoxFactory.forImplementation(boxImplementation);
        boxes = new Box[BOX_COUNT];
        for (int index = 0; index < BOX_COUNT; index++) {
            boxes[index] = boxFactory.createBox();
        }
    }

    /**
     * Creates a Sudoku grid from a 9x9 array.
     * The input is copied, and duplicate digits in any row, column, or box are rejected.
     *
     * @param initialCells the cell values, where zero represents an empty cell
     * @throws IllegalArgumentException if the array has invalid dimensions, values, or duplicates
     */
    public Sudoku(int[][] initialCells) {
        this(initialCells, BoxFactory.Implementation.ARRAY);
    }

    /**
     * Creates a Sudoku grid from a 9x9 array using the selected box implementation.
     * The input is copied, and duplicate digits in any row, column, or box are rejected.
     *
     * @param initialCells the cell values, where zero represents an empty cell
     * @param boxImplementation the storage implementation for the board
     * @throws IllegalArgumentException if the array has invalid dimensions, values, or duplicates
     * @throws NullPointerException if {@code boxImplementation} is null
     */
    public Sudoku(int[][] initialCells, BoxFactory.Implementation boxImplementation) {
        this(boxImplementation);
        validateInitialCells(initialCells);
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int column = 0; column < BOARD_SIZE; column++) {
                setCell(row, column, initialCells[row][column]);
            }
        }
    }

    /**
     * Returns the storage implementation used by this board.
     *
     * @return this board's box implementation
     */
    public BoxFactory.Implementation getBoxImplementation() {
        return boxImplementation;
    }

    /**
     * Returns the value at a zero-based row and column.
     *
     * @param row the board row
     * @param column the board column
     * @return the cell value, or {@link Box#EMPTY} if the cell is empty
     * @throws IndexOutOfBoundsException if either coordinate is outside 0 to 8
     */
    public int getCell(int row, int column) {
        checkCoordinates(row, column);
        return boxFor(row, column).getCell(localCoordinate(row), localCoordinate(column));
    }

    /**
     * Sets a cell to zero or to a digit not already present in its row, column, or box.
     *
     * @param row the board row
     * @param column the board column
     * @param value the value to store
     * @throws IndexOutOfBoundsException if either coordinate is outside 0 to 8
     * @throws IllegalArgumentException  if the value is outside 0 to 9 or violates Sudoku rules
     */
    public void setCell(int row, int column, int value) {
        checkCoordinates(row, column);
        if (value < Box.EMPTY || value > Box.MAX) {
            throw new IllegalArgumentException(
                    "A cell value must be between " + Box.EMPTY + " and " + Box.MAX + ".");
        }

        if (value != Box.EMPTY
                && (digitAppearsInRow(row, column, value)
                || digitAppearsInColumn(row, column, value))) {
            throw new IllegalArgumentException("A digit cannot appear more than once in a row or column.");
        }

        boxFor(row, column).setCell(localCoordinate(row), localCoordinate(column), value);
    }

    /**
     * Returns the number of empty cells in the grid.
     *
     * @return a value from 0 to {@code BOARD_SIZE * BOARD_SIZE}
     */
    public int emptyCellCount() {
        int count = 0;
        for (Box box : boxes) {
            count += box.emptyCellCount();
        }
        return count;
    }

    /**
     * Returns the digits missing from the box at the given zero-based box coordinates.
     *
     * @param boxRow the box row from 0 to 2
     * @param boxColumn the box column from 0 to 2
     * @return a new array of missing digits in ascending order
     * @throws IndexOutOfBoundsException if either box coordinate is outside 0 to 2
     */
    public int[] missingDigitsInBox(int boxRow, int boxColumn) {
        checkBoxCoordinates(boxRow, boxColumn);
        // The box's top-left cell lets boxFor keep accepting board coordinates.
        return boxFor(boxRow * Box.SIZE, boxColumn * Box.SIZE).missingDigits();
    }

    /**
     * Returns the digits that may be placed in an empty cell, in ascending order.
     * An already-filled cell has no candidates.
     *
     * @param row the board row
     * @param column the board column
     * @return a new array of candidate digits, or an empty array if the cell is filled
     * @throws IndexOutOfBoundsException if either coordinate is outside 0 to 8
     */
    public int[] candidateDigitsAt(int row, int column) {
        checkCoordinates(row, column);
        if (getCell(row, column) != Box.EMPTY) {
            return new int[0];
        }

        int usedDigits = 0;
        for (int index = 0; index < BOARD_SIZE; index++) {
            int rowDigit = getCell(row, index);
            int columnDigit = getCell(index, column);
            if (rowDigit != Box.EMPTY) {
                usedDigits |= 1 << rowDigit;
            }
            if (columnDigit != Box.EMPTY) {
                usedDigits |= 1 << columnDigit;
            }
        }

        int boxMissingDigits = 0;
        for (int digit : boxFor(row, column).missingDigits()) {
            boxMissingDigits |= 1 << digit;
        }

        // Intersect box-allowed digits with digits not used in the row or column.
        int candidatesMask = ALL_DIGITS_MASK & ~usedDigits & boxMissingDigits;
        int[] candidates = new int[Integer.bitCount(candidatesMask)];
        int candidateIndex = 0;
        for (int digit = 1; digit <= Box.MAX; digit++) {
            if ((candidatesMask & (1 << digit)) != 0) {
                candidates[candidateIndex++] = digit;
            }
        }
        return candidates;
    }

    /**
     * Checks whether a digit occurs in a row outside the cell being updated.
     *
     * @param row the board row
     * @param excludedColumn the column of the cell to ignore
     * @param digit the digit to find
     * @return {@code true} if another cell in the row contains the digit
     */
    private boolean digitAppearsInRow(int row, int excludedColumn, int digit) {
        for (int column = 0; column < BOARD_SIZE; column++) {
            if (column != excludedColumn && getCell(row, column) == digit) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether a digit occurs in a column outside the cell being updated.
     *
     * @param excludedRow the row of the cell to ignore
     * @param column the board column
     * @param digit the digit to find
     * @return {@code true} if another cell in the column contains the digit
     */
    private boolean digitAppearsInColumn(int excludedRow, int column, int digit) {
        for (int row = 0; row < BOARD_SIZE; row++) {
            if (row != excludedRow && getCell(row, column) == digit) {
                return true;
            }
        }
        return false;
    }

    /**
     * Finds the box containing a board cell.
     *
     * @param row the board row
     * @param column the board column
     * @return the box containing the cell
     */
    private Box boxFor(int row, int column) {
        int boxRow = row / Box.SIZE;
        int boxColumn = column / Box.SIZE;
        return boxes[boxRow * BOXES_PER_ROW + boxColumn];
    }

    /**
     * Converts a board coordinate to its coordinate within a box.
     *
     * @param coordinate a board row or column
     * @return the corresponding local coordinate from 0 to 2
     */
    private static int localCoordinate(int coordinate) {
        return coordinate % Box.SIZE;
    }

    /**
     * Validates the dimensions of an initial grid before copying its values.
     *
     * @param initialCells the supplied board
     * @throws IllegalArgumentException if the grid is null or not 9x9
     */
    private static void validateInitialCells(int[][] initialCells) {
        if (initialCells == null || initialCells.length != BOARD_SIZE) {
            throw new IllegalArgumentException("A Sudoku grid must have exactly " + BOARD_SIZE + " rows.");
        }
        for (int[] row : initialCells) {
            if (row == null || row.length != BOARD_SIZE) {
                throw new IllegalArgumentException(
                        "Each Sudoku row must contain exactly " + BOARD_SIZE + " cells.");
            }
        }
    }

    /**
     * Validates a pair of board coordinates.
     *
     * @param row the board row
     * @param column the board column
     * @throws IndexOutOfBoundsException if either coordinate is outside the board
     */
    private static void checkCoordinates(int row, int column) {
        if (row < 0 || row >= BOARD_SIZE || column < 0 || column >= BOARD_SIZE) {
            throw new IndexOutOfBoundsException(
                    "Row and column must be between 0 and " + (BOARD_SIZE - 1) + ".");
        }
    }

    /**
     * Validates a pair of box-grid coordinates.
     *
     * @param boxRow the box row
     * @param boxColumn the box column
     * @throws IndexOutOfBoundsException if either coordinate is outside the 3x3 box grid
     */
    private static void checkBoxCoordinates(int boxRow, int boxColumn) {
        if (boxRow < 0 || boxRow >= BOXES_PER_ROW || boxColumn < 0 || boxColumn >= BOXES_PER_ROW) {
            throw new IndexOutOfBoundsException(
                    "Box row and column must be between 0 and " + (BOXES_PER_ROW - 1) + ".");
        }
    }
}
