package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ArrayBoxConstructorTest {
    @Test
    void constructorCopiesInitialCells() {
        int[] initialCells = {1, 0, 0, 0, 5, 0, 0, 0, 9};
        Box box = new ArrayBox(initialCells);
        initialCells[0] = 8;

        assertEquals(1, box.getCell(0, 0));
        assertEquals(5, box.getCell(1, 1));
        assertEquals(9, box.getCell(2, 2));
        assertEquals(6, box.emptyCellCount());
    }

    @Test
    void constructorRejectsInvalidInitialCells() {
        assertThrows(IllegalArgumentException.class, () -> new ArrayBox(null));
        assertThrows(IllegalArgumentException.class,
                () -> new ArrayBox(new int[]{1, 2, 3}));
        assertThrows(IllegalArgumentException.class,
                () -> new ArrayBox(new int[]{1, 1, 0, 0, 0, 0, 0, 0, 0}));
        assertThrows(IllegalArgumentException.class,
                () -> new ArrayBox(new int[]{Box.MAX + 1, 0, 0, 0, 0, 0, 0, 0, 0}));
    }
}
