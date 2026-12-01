package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Shared contract tests run against every {@link Box} implementation. */
abstract class AbstractBoxTest {
    /** Creates an empty box of the implementation under test. */
    protected abstract Box createBox();

    /**
     * Creates a box from the supplied row-major values.
     *
     * @param initialCells the nine cell values
     * @return a box initialized with those values
     */
    protected abstract Box createBox(int[] initialCells);

    /** Verifies that a new box contains nine empty cells. */
    @Test
    void newBoxStartsWithNineEmptyCells() {
        Box box = createBox();

        assertEquals(Box.CELL_COUNT, box.emptyCellCount());
        for (int row = 0; row < Box.SIZE; row++) {
            for (int column = 0; column < Box.SIZE; column++) {
                assertEquals(Box.EMPTY, box.getCell(row, column));
            }
        }
    }

    /** Verifies that setting and clearing a cell updates all box queries. */
    @Test
    void settingAndClearingCellsUpdatesBox() {
        Box box = createBox();

        box.setCell(1, 2, 7);

        assertEquals(7, box.getCell(1, 2));
        assertTrue(box.containsDigit(7));
        assertEquals(Box.CELL_COUNT - 1, box.emptyCellCount());

        box.setCell(1, 2, Box.EMPTY);

        assertFalse(box.containsDigit(7));
        assertEquals(Box.CELL_COUNT, box.emptyCellCount());
    }

    /** Verifies missing digits are ordered and reflect later mutations. */
    @Test
    void reportsMissingDigitsInAscendingOrderAndUpdatesAfterMutations() {
        Box box = createBox();
        assertArrayEquals(new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9}, box.missingDigits());

        box = createBox(new int[]{1, 0, 0, 0, 5, 0, 0, 0, 9});
        assertArrayEquals(new int[]{2, 3, 4, 6, 7, 8}, box.missingDigits());

        box.setCell(0, 0, Box.EMPTY);
        assertArrayEquals(new int[]{1, 2, 3, 4, 6, 7, 8}, box.missingDigits());

        box.setCell(0, 0, 2);
        assertArrayEquals(new int[]{1, 3, 4, 6, 7, 8}, box.missingDigits());
    }

    /** Verifies duplicate digits are rejected without changing either cell. */
    @Test
    void duplicateDigitsAreRejectedWithoutChangingTheBox() {
        Box box = createBox();
        box.setCell(0, 0, 4);

        assertThrows(IllegalArgumentException.class, () -> box.setCell(2, 2, 4));

        assertEquals(4, box.getCell(0, 0));
        assertEquals(Box.EMPTY, box.getCell(2, 2));
    }

    /** Verifies values survive storage at every cell-field boundary. */
    @Test
    void storesDigitsAcrossAllCellFields() {
        Box box = createBox();

        for (int index = 0; index < Box.CELL_COUNT; index++) {
            box.setCell(index / Box.SIZE, index % Box.SIZE, Box.MAX - index);
        }

        assertEquals(0, box.emptyCellCount());
        for (int digit = 1; digit <= Box.MAX; digit++) {
            assertTrue(box.containsDigit(digit));
        }
        for (int index = 0; index < Box.CELL_COUNT; index++) {
            assertEquals(Box.MAX - index, box.getCell(index / Box.SIZE, index % Box.SIZE));
        }

        box.setCell(0, 0, Box.EMPTY);
        assertFalse(box.containsDigit(Box.MAX));
        box.setCell(Box.SIZE - 1, Box.SIZE - 1, Box.MAX);

        assertTrue(box.containsDigit(Box.MAX));
        assertEquals(Box.MAX, box.getCell(Box.SIZE - 1, Box.SIZE - 1));
        assertEquals(1, box.emptyCellCount());
    }

    /** Verifies constructors copy their input and reject invalid initial values. */
    @Test
    void constructorCopiesAndValidatesInitialCells() {
        int[] initialCells = {1, 0, 0, 0, 5, 0, 0, 0, Box.MAX};
        Box box = createBox(initialCells);
        initialCells[0] = 8;

        assertEquals(1, box.getCell(0, 0));
        assertEquals(5, box.getCell(1, 1));
        assertEquals(Box.MAX, box.getCell(2, 2));
        assertEquals(6, box.emptyCellCount());

        assertThrows(IllegalArgumentException.class, () -> createBox(null));
        assertThrows(IllegalArgumentException.class, () -> createBox(new int[]{1, 2, 3}));
        assertThrows(IllegalArgumentException.class,
                () -> createBox(new int[]{1, 1, 0, 0, 0, 0, 0, 0, 0}));
        assertThrows(IllegalArgumentException.class,
                () -> createBox(new int[]{Box.MAX + 1, 0, 0, 0, 0, 0, 0, 0, 0}));
    }

    /** Verifies invalid coordinates and cell values are rejected. */
    @Test
    void rejectsInvalidCellValuesAndCoordinates() {
        Box box = createBox();

        assertThrows(IllegalArgumentException.class,
                () -> box.setCell(0, 0, Box.MAX + 1));
        assertThrows(IndexOutOfBoundsException.class, () -> box.getCell(Box.SIZE, 0));
        assertThrows(IndexOutOfBoundsException.class,
                () -> box.setCell(0, -1, 1));
    }
}
