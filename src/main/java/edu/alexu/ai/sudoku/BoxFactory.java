package edu.alexu.ai.sudoku;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Creates boxes using an explicitly selected storage implementation.
 */
public final class BoxFactory {
    /** Supported storage implementations for a Sudoku box. */
    public enum Implementation {
        /** Straightforward array-backed storage. */
        ARRAY("Array"),

        /** Packed storage using a long value with four bits per cell. */
        LONG_NIBBLE("Long nibble"),

        /** Packed integer storage using two bits per cell. */
        PAIR_PACKED_INT("Pair-packed int");

        /** Readable name presented in the application selector. */
        private final String displayName;

        /**
         * Creates an implementation value with its GUI label.
         *
         * @param displayName the readable storage implementation name
         */
        Implementation(String displayName) {
            this.displayName = displayName;
        }

        /**
         * Returns the user-facing name shown in the GUI.
         *
         * @return the readable implementation name
         */
        public String displayName() {
            return displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    /** Creates a fresh Box of the configured implementation. */
    private final Supplier<Box> boxSupplier;

    /** The implementation created by this factory. */
    private final Implementation implementation;

    /**
     * Creates a factory backed by the selected implementation supplier.
     *
     * @param implementation the selected storage implementation
     * @param boxSupplier creates a fresh box of the selected type
     */
    private BoxFactory(Implementation implementation, Supplier<Box> boxSupplier) {
        this.implementation = implementation;
        this.boxSupplier = boxSupplier;
    }

    /**
     * Creates a factory for the selected implementation.
     *
     * @param implementation the box storage implementation
     * @return a factory configured for the selected box implementation
     * @throws NullPointerException if {@code implementation} is null
     */
    public static BoxFactory forImplementation(Implementation implementation) {
        Objects.requireNonNull(implementation, "implementation");
        return switch (implementation) {
            case ARRAY -> new BoxFactory(implementation, ArrayBox::new);
            case LONG_NIBBLE -> new BoxFactory(implementation, LongNibbleBox::new);
            case PAIR_PACKED_INT -> new BoxFactory(implementation, PairPackedIntBox::new);
        };
    }

    /**
     * Creates a new box using the implementation selected by this factory.
     *
     * @return a fresh empty box
     */
    public Box createBox() {
        return boxSupplier.get();
    }

    /**
     * Returns the implementation used by this factory.
     *
     * @return the selected storage implementation
     */
    public Implementation implementation() {
        return implementation;
    }
}
