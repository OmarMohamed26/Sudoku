package edu.alexu.ai.sudoku;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import java.util.function.Supplier;

/**
 * Creates boxes using the implementation selected in an external properties file.
 */
public final class BoxFactory {
    private static final String CONFIG_PATH_PROPERTY = "sudoku.config";
    private static final String DEFAULT_CONFIG_PATH = "sudoku.properties";
    private static final String IMPLEMENTATION_PROPERTY = "box.implementation";
    private static final String DEFAULT_IMPLEMENTATION = "array";

    private final Supplier<Box> boxSupplier;

    private BoxFactory(Supplier<Box> boxSupplier) {
        this.boxSupplier = boxSupplier;
    }

    /**
     * Loads the configuration from the path in {@code sudoku.config}, or from
     * {@code sudoku.properties} in the working directory if no path is specified.
     * If the file does not exist, {@code array} is selected.
     */
    public static BoxFactory fromConfiguration() {
        return fromConfiguration(Path.of(System.getProperty(CONFIG_PATH_PROPERTY, DEFAULT_CONFIG_PATH)));
    }

    static BoxFactory fromConfiguration(Path configurationPath) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(configurationPath)) {
            properties.load(reader);
        } catch (NoSuchFileException exception) {
            return forImplementation(DEFAULT_IMPLEMENTATION);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read Box configuration: " + configurationPath, exception);
        }

        String implementation = properties.getProperty(IMPLEMENTATION_PROPERTY, DEFAULT_IMPLEMENTATION).trim();
        return forImplementation(implementation);
    }

    /** Creates a new box using the implementation selected by this factory. */
    public Box createBox() {
        return boxSupplier.get();
    }

    private static BoxFactory forImplementation(String implementation) {
        return switch (implementation.toLowerCase(Locale.ROOT)) {
            case "array" -> new BoxFactory(ArrayBox::new);
            case "long-nibble" -> new BoxFactory(LongNibbleBox::new);
            case "pair-packed-int" -> new BoxFactory(PairPackedIntBox::new);
            default -> throw new IllegalArgumentException(
                    "Unknown Box implementation '" + implementation
                            + "'. Choose array, long-nibble, or pair-packed-int.");
        };
    }
}
