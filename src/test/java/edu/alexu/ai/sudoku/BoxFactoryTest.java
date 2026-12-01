package edu.alexu.ai.sudoku;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BoxFactoryTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void createsConfiguredBuiltInImplementations() throws IOException {
        assertInstanceOf(ArrayBox.class, createConfiguredBox("array"));
        assertInstanceOf(LongNibbleBox.class, createConfiguredBox("long-nibble"));
        assertInstanceOf(PairPackedIntBox.class, createConfiguredBox("pair-packed-int"));
    }

    @Test
    void defaultsToArrayWhenConfigurationFileIsMissing() {
        BoxFactory factory = BoxFactory.fromConfiguration(temporaryDirectory.resolve("missing.properties"));

        assertInstanceOf(ArrayBox.class, factory.createBox());
    }

    @Test
    void rejectsUnknownConfiguredImplementations() throws IOException {
        Path configuration = temporaryDirectory.resolve("sudoku.properties");
        Files.writeString(configuration, "box.implementation=unknown\n");

        assertThrows(IllegalArgumentException.class, () -> BoxFactory.fromConfiguration(configuration));
    }

    private Box createConfiguredBox(String implementation) throws IOException {
        Path configuration = temporaryDirectory.resolve("sudoku.properties");
        Files.writeString(configuration, "box.implementation=" + implementation + "\n");
        return BoxFactory.fromConfiguration(configuration).createBox();
    }
}
