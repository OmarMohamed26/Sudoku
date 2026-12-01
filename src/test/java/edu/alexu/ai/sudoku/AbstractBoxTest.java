package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

abstract class AbstractBoxTest {
    protected abstract Box createBox();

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

    @Test
    void duplicateDigitsAreRejectedWithoutChangingTheBox() {
        Box box = createBox();
        box.setCell(0, 0, 4);

        assertThrows(IllegalArgumentException.class, () -> box.setCell(2, 2, 4));

        assertEquals(4, box.getCell(0, 0));
        assertEquals(Box.EMPTY, box.getCell(2, 2));
    }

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
