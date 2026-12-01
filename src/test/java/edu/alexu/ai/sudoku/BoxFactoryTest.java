package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests implementation selection and fallback behavior in {@link BoxFactory}. */
class BoxFactoryTest {
    /** Temporary directory used to isolate test configuration files. */
    @TempDir
    Path temporaryDirectory;

    /** Verifies every supported configuration name selects its matching box type. */
    @Test
    void createsConfiguredBuiltInImplementations() throws IOException {
        assertInstanceOf(ArrayBox.class, createConfiguredBox("array"));
        assertInstanceOf(LongNibbleBox.class, createConfiguredBox("long-nibble"));
        assertInstanceOf(PairPackedIntBox.class, createConfiguredBox("pair-packed-int"));
    }

    /** Verifies a missing configuration file selects the documented default. */
    @Test
    void defaultsToArrayWhenConfigurationFileIsMissing() {
        BoxFactory factory = BoxFactory.fromConfiguration(temporaryDirectory.resolve("missing.properties"));

        assertInstanceOf(ArrayBox.class, factory.createBox());
    }

    /** Verifies unsupported implementation names fail explicitly. */
    @Test
    void rejectsUnknownConfiguredImplementations() throws IOException {
        Path configuration = temporaryDirectory.resolve("sudoku.properties");
        Files.writeString(configuration, "box.implementation=unknown\n");

        assertThrows(IllegalArgumentException.class, () -> BoxFactory.fromConfiguration(configuration));
    }

    /**
     * Writes a temporary implementation setting and creates the selected box.
     *
     * @param implementation the configured implementation name
     * @return a fresh box of the selected type
     * @throws IOException if the temporary configuration cannot be written
     */
    private Box createConfiguredBox(String implementation) throws IOException {
        Path configuration = temporaryDirectory.resolve("sudoku.properties");
        Files.writeString(configuration, "box.implementation=" + implementation + "\n");
        return BoxFactory.fromConfiguration(configuration).createBox();
    }
}
