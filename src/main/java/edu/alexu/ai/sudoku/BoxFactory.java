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
    /** System property used to override the configuration-file path. */
    private static final String CONFIG_PATH_PROPERTY = "sudoku.config";

    /** Default configuration-file path relative to the process working directory. */
    private static final String DEFAULT_CONFIG_PATH = "sudoku.properties";

    /** Properties key containing the requested Box implementation name. */
    private static final String IMPLEMENTATION_PROPERTY = "box.implementation";

    /** Implementation selected when the file or property is absent. */
    private static final String DEFAULT_IMPLEMENTATION = "array";

    /** Creates a fresh Box of the configured implementation. */
    private final Supplier<Box> boxSupplier;

    /**
     * Creates a factory backed by the selected implementation supplier.
     *
     * @param boxSupplier creates a fresh box of the selected type
     */
    private BoxFactory(Supplier<Box> boxSupplier) {
        this.boxSupplier = boxSupplier;
    }

    /**
     * Loads the configuration from the path in {@code sudoku.config}, or from
     * {@code sudoku.properties} in the working directory if no path is specified.
     * If the file does not exist, {@code array} is selected.
     *
     * @return a factory configured for the selected box implementation
     * @throws IllegalArgumentException if the configuration names an unknown implementation
     * @throws UncheckedIOException if the configuration file cannot be read
     */
    public static BoxFactory fromConfiguration() {
        return fromConfiguration(Path.of(System.getProperty(CONFIG_PATH_PROPERTY, DEFAULT_CONFIG_PATH)));
    }

    /**
     * Loads a factory from the specified properties file.
     *
     * @param configurationPath path to the properties file
     * @return a factory configured for the selected box implementation
     * @throws IllegalArgumentException if the configuration names an unknown implementation
     * @throws UncheckedIOException if the file exists but cannot be read
     */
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

    /**
     * Creates a new box using the implementation selected by this factory.
     *
     * @return a fresh empty box
     */
    public Box createBox() {
        return boxSupplier.get();
    }

    /**
     * Resolves a supported implementation name to its constructor.
     *
     * @param implementation the configured implementation name
     * @return a factory for the named implementation
     * @throws IllegalArgumentException if the name is not supported
     */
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
