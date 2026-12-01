package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests explicit box implementation selection in {@link BoxFactory}. */
class BoxFactoryTest {
    /** Verifies every selectable implementation creates its matching box type. */
    @Test
    void createsEachSelectableImplementation() {
        assertCreates(BoxFactory.Implementation.ARRAY, ArrayBox.class);
        assertCreates(BoxFactory.Implementation.LONG_NIBBLE, LongNibbleBox.class);
        assertCreates(BoxFactory.Implementation.PAIR_PACKED_INT, PairPackedIntBox.class);
    }

    /** Verifies implementation selection rejects an absent GUI selection explicitly. */
    @Test
    void rejectsNullImplementation() {
        assertThrows(NullPointerException.class, () -> BoxFactory.forImplementation(null));
    }

    /**
     * Verifies the factory preserves its selected implementation and constructs its box type.
     *
     * @param implementation the selected implementation
     * @param expectedType the concrete box class expected from the factory
     */
    private void assertCreates(BoxFactory.Implementation implementation, Class<? extends Box> expectedType) {
        BoxFactory factory = BoxFactory.forImplementation(implementation);

        assertSame(implementation, factory.implementation());
        assertInstanceOf(expectedType, factory.createBox());
    }
}
