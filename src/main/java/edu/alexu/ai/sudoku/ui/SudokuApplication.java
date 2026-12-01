package edu.alexu.ai.sudoku.ui;

import edu.alexu.ai.sudoku.ArcConsistencyPropagator;
import edu.alexu.ai.sudoku.BacktrackingSolver;
import edu.alexu.ai.sudoku.Box;
import edu.alexu.ai.sudoku.BoxFactory;
import edu.alexu.ai.sudoku.Sudoku;
import edu.alexu.ai.sudoku.SudokuGenerator;
import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Desktop interface for solving, playing, and generating Sudoku puzzles. */
public final class SudokuApplication extends Application {
    /** Editable puzzle grid used by the solver mode. */
    private final SudokuBoardView solveBoard = new SudokuBoardView();

    /** Player-entry grid used by interactive mode. */
    private final SudokuBoardView playBoard = new SudokuBoardView();

    /** Read-only preview grid for the most recently generated puzzle. */
    private final SudokuBoardView generatedBoard = new SudokuBoardView();

    /** Feedback shown in the solver mode. */
    private final Label solveStatus = new Label("Enter a puzzle, choose solver options, then select Solve.");

    /** Feedback shown in interactive mode. */
    private final Label playStatus = new Label("Enter a digit in an empty cell. Illegal candidates are rejected.");

    /** Feedback shown in puzzle generation mode. */
    private final Label generationStatus = new Label("Generated puzzles are solvable; uniqueness is not guaranteed.");

    /** Read-only log of every AC-3 arc revision performed by the solver. */
    private final TextArea arcTrace = new TextArea(
            "Enable AC-3 and solve a puzzle to see each arc check and domain change.");

    /** Button that starts puzzle generation. */
    private final Button generateButton = new Button("Generate puzzle");

    /** Button that loads the generated puzzle into interactive mode. */
    private final Button loadForPlayButton = new Button("Use in Play");

    /** Button that loads the generated puzzle into solver mode. */
    private final Button loadForSolveButton = new Button("Open in Solver");

    /** Original puzzle state used by the solver reset action. */
    private Sudoku solveOriginalPuzzle = new Sudoku();

    /** Original puzzle state used by the play reset action. */
    private Sudoku playOriginalPuzzle = new Sudoku();

    /** Main navigation tabs. */
    private TabPane tabs;

    /** Solver tab, retained for navigation from other modes. */
    private Tab solveTab;

    /** Play tab, retained for navigation from other modes. */
    private Tab playTab;

    /** Current mutable board for interactive play. */
    private Sudoku playModel = new Sudoku();

    /** Most recently generated puzzle, if any. */
    private Sudoku generatedPuzzle;

    /** GUI setting that controls storage for application-created boards. */
    private final ComboBox<BoxFactory.Implementation> boxImplementationSelector = new ComboBox<>();

    /** Creates the JavaFX application. */
    public SudokuApplication() {
    }

    /**
     * Builds and displays the primary application window.
     *
     * @param stage the JavaFX primary stage
     */
    @Override
    public void start(Stage stage) {
        boxImplementationSelector.getItems().setAll(BoxFactory.Implementation.values());
        boxImplementationSelector.setValue(BoxFactory.Implementation.ARRAY);
        boxImplementationSelector.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null && newValue != oldValue) {
                applyBoxImplementation(newValue);
            }
        });

        solveTab = new Tab("Solve", createSolveTab());
        playTab = new Tab("Play", createPlayTab());
        Tab generateTab = new Tab("Generate", createGenerateTab());
        solveTab.setClosable(false);
        playTab.setClosable(false);
        generateTab.setClosable(false);
        tabs = new TabPane(solveTab, playTab, generateTab);
        playBoard.setOnCellChanged(this::handlePlayEntry);

        Label appTitle = new Label("Sudoku CSP Lab");
        Label appSubtitle = new Label("Solve puzzles, explore the CSP solver, or play with live rule feedback.");
        Label implementationLabel = new Label("Box storage:");
        implementationLabel.getStyleClass().add("implementation-label");
        HBox implementationSetting = new HBox(8, implementationLabel, boxImplementationSelector);
        implementationSetting.setAlignment(Pos.CENTER_LEFT);
        VBox heading = new VBox(7, appTitle, appSubtitle, implementationSetting);
        heading.getStyleClass().add("app-heading");
        heading.getChildren().get(0).getStyleClass().add("app-title");
        heading.getChildren().get(1).getStyleClass().add("app-subtitle");

        BorderPane root = new BorderPane(tabs);
        root.setTop(heading);
        root.getStyleClass().add("app-root");
        Scene scene = new Scene(root, 1000, 800);
        scene.getStylesheets().add(getClass().getResource("sudoku.css").toExternalForm());
        stage.setTitle("Sudoku CSP Lab");
        stage.setMinWidth(820);
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Creates controls for puzzle entry, solver configuration, and solving.
     *
     * @return the solver tab content
     */
    private VBox createSolveTab() {
        Label title = sectionTitle("Solve a puzzle");
        Label description = new Label(
                "Enter the clues below. The solver returns a completed board and reports search effort.");
        description.getStyleClass().add("description");

        CheckBox mrv = new CheckBox("Minimum remaining values");
        CheckBox lcv = new CheckBox("Least constraining value");
        CheckBox forwardChecking = new CheckBox("Forward checking");
        CheckBox arcConsistency = new CheckBox("AC-3 arc consistency");
        mrv.setSelected(true);
        forwardChecking.setSelected(true);
        arcConsistency.setSelected(true);

        Button solveButton = new Button("Solve");
        solveButton.getStyleClass().add("primary-button");
        Button resetButton = new Button("Reset");
        Button clearButton = new Button("Clear");
        solveButton.setOnAction(event ->
                solveCurrentPuzzle(solveButton, resetButton, clearButton, mrv.isSelected(), lcv.isSelected(),
                        forwardChecking.isSelected(), arcConsistency.isSelected()));
        resetButton.setOnAction(event -> {
            solveBoard.load(solveOriginalPuzzle, false);
            showStatus(solveStatus, "Board restored to the puzzle submitted for solving.", false);
        });
        clearButton.setOnAction(event -> {
            solveBoard.load(Sudoku.emptyWithImplementation(selectedBoxImplementation()), false);
            solveOriginalPuzzle = Sudoku.emptyWithImplementation(selectedBoxImplementation());
            showStatus(solveStatus, "Board cleared.", false);
        });

        HBox heuristicOptions = new HBox(14, mrv, lcv, forwardChecking, arcConsistency);
        heuristicOptions.getStyleClass().add("control-row");
        Label traceTitle = new Label("AC-3 propagation steps");
        traceTitle.getStyleClass().add("trace-title");
        arcTrace.setEditable(false);
        arcTrace.setWrapText(false);
        arcTrace.setPrefColumnCount(44);
        arcTrace.setPrefRowCount(20);
        VBox tracePanel = new VBox(8, traceTitle, arcTrace);
        tracePanel.setPrefWidth(470);
        HBox.setHgrow(arcTrace, Priority.ALWAYS);
        VBox.setVgrow(arcTrace, Priority.ALWAYS);
        HBox boardAndTrace = new HBox(18, solveBoard, tracePanel);
        HBox.setHgrow(solveBoard, Priority.ALWAYS);
        HBox.setHgrow(tracePanel, Priority.ALWAYS);
        HBox actions = new HBox(10, solveButton, resetButton, clearButton);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(14, title, description, heuristicOptions, boardAndTrace, actions, solveStatus);
        content.setAlignment(Pos.TOP_CENTER);
        content.setPadding(new Insets(20));
        VBox.setVgrow(solveBoard, Priority.ALWAYS);
        return content;
    }

    /**
     * Creates the interactive board and player feedback controls.
     *
     * @return the play tab content
     */
    private VBox createPlayTab() {
        Label title = sectionTitle("Play Sudoku");
        Label description = new Label(
                "Load a generated puzzle or enter your own. Values that violate the current row, column, or box are rejected.");
        description.getStyleClass().add("description");

        Button clearButton = new Button("Clear board");
        clearButton.setOnAction(event -> {
            playModel = Sudoku.emptyWithImplementation(selectedBoxImplementation());
            playOriginalPuzzle = Sudoku.emptyWithImplementation(selectedBoxImplementation());
            playBoard.load(playModel, false);
            showStatus(playStatus, "Board cleared. Enter clues, then set the puzzle or load one from Generate.", false);
        });
        Button setPuzzleButton = new Button("Set current entries as puzzle");
        setPuzzleButton.setOnAction(event -> {
            playOriginalPuzzle = new Sudoku(copyCells(playModel), selectedBoxImplementation());
            playBoard.load(playOriginalPuzzle, true);
            showStatus(playStatus,
                    "Puzzle set with " + playOriginalPuzzle.emptyCellCount() + " empty cells. Reset returns here.",
                    false);
        });
        Button resetButton = new Button("Reset");
        resetButton.setOnAction(event -> resetPlayBoard());
        Button generatedTabButton = new Button("Generate a puzzle");
        generatedTabButton.setOnAction(event -> tabs.getSelectionModel().select(2));

        HBox actions = new HBox(10, setPuzzleButton, resetButton, clearButton, generatedTabButton);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(14, title, description, playBoard, actions, playStatus);
        content.setAlignment(Pos.TOP_CENTER);
        content.setPadding(new Insets(20));
        VBox.setVgrow(playBoard, Priority.ALWAYS);
        return content;
    }

    /**
     * Creates generation controls and a preview of the generated puzzle.
     *
     * @return the generation tab content
     */
    private VBox createGenerateTab() {
        Label title = sectionTitle("Generate a puzzle");
        Label description = new Label(
                "Create a solvable puzzle by difficulty tier or by choosing the number of empty cells.");
        description.getStyleClass().add("description");

        ComboBox<String> generationMode = new ComboBox<>();
        generationMode.getItems().addAll("By difficulty", "By empty-cell count");
        generationMode.setValue("By difficulty");
        ComboBox<String> difficulty = new ComboBox<>();
        difficulty.getItems().addAll("EASY", "MEDIUM", "HARD");
        difficulty.setValue("EASY");
        Spinner<Integer> emptyCells = new Spinner<>(0, Sudoku.BOARD_SIZE * Sudoku.BOARD_SIZE, 40);
        difficulty.visibleProperty().bind(generationMode.valueProperty().isEqualTo("By difficulty"));
        difficulty.managedProperty().bind(difficulty.visibleProperty());
        emptyCells.visibleProperty().bind(generationMode.valueProperty().isEqualTo("By empty-cell count"));
        emptyCells.managedProperty().bind(emptyCells.visibleProperty());

        generationMode.valueProperty().addListener((observable, oldValue, newValue) ->
                generationStatus.setText(newValue.equals("By difficulty")
                        ? "Difficulty is estimated with the default row-major solver."
                        : "The puzzle will have exactly the selected number of empty cells."));

        generateButton.getStyleClass().add("primary-button");
        generateButton.setOnAction(event -> generatePuzzle(generationMode, difficulty, emptyCells));
        loadForPlayButton.setDisable(true);
        loadForPlayButton.setOnAction(event -> {
            if (generatedPuzzle != null) {
                loadPuzzleForPlay(generatedPuzzle);
                tabs.getSelectionModel().select(playTab);
            }
        });
        loadForSolveButton.setDisable(true);
        loadForSolveButton.setOnAction(event -> {
            if (generatedPuzzle != null) {
                solveBoard.load(generatedPuzzle, false);
                solveOriginalPuzzle = new Sudoku(copyCells(generatedPuzzle), selectedBoxImplementation());
                showStatus(solveStatus, "Generated puzzle loaded. Choose solver options, then select Solve.", false);
                tabs.getSelectionModel().select(solveTab);
            }
        });

        HBox controls = new HBox(10, generationMode, difficulty, emptyCells, generateButton);
        controls.setAlignment(Pos.CENTER_LEFT);
        HBox transferActions = new HBox(10, loadForPlayButton, loadForSolveButton);
        transferActions.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(14, title, description, controls, generatedBoard,
                transferActions, generationStatus);
        content.setAlignment(Pos.TOP_CENTER);
        content.setPadding(new Insets(20));
        VBox.setVgrow(generatedBoard, Priority.ALWAYS);
        return content;
    }

    /**
     * Validates the entered puzzle and solves it on a worker thread.
     *
     * @param solveButton the button to disable while solving
     * @param resetButton the reset button to disable while solving
     * @param clearButton the clear button to disable while solving
     * @param useMrv whether minimum-remaining-values selection is enabled
     * @param useLcv whether least-constraining-value ordering is enabled
     * @param useForwardChecking whether forward checking is enabled
     * @param useArcConsistency whether AC-3 propagation is enabled
     */
    private void solveCurrentPuzzle(
            Button solveButton,
            Button resetButton,
            Button clearButton,
            boolean useMrv,
            boolean useLcv,
            boolean useForwardChecking,
            boolean useArcConsistency) {
        Sudoku sudoku;
        try {
            sudoku = solveBoard.readBoard(selectedBoxImplementation());
        } catch (IllegalArgumentException exception) {
            showStatus(solveStatus, "Invalid puzzle: " + exception.getMessage(), true);
            return;
        }

        solveOriginalPuzzle = new Sudoku(copyCells(sudoku), selectedBoxImplementation());
        Set<BacktrackingSolver.Heuristic> selectedHeuristics =
                selectedHeuristics(useMrv, useLcv, useForwardChecking, useArcConsistency);
        solveButton.setDisable(true);
        resetButton.setDisable(true);
        clearButton.setDisable(true);
        solveBoard.setInputsEnabled(false);
        showStatus(solveStatus, "Solving…", false);
        arcTrace.setText("Running AC-3 and recording each directed arc...");

        Task<SolveResult> task = new Task<>() {
            @Override
            protected SolveResult call() {
                BacktrackingSolver solver = new BacktrackingSolver(selectedHeuristics);
                long startTime = System.nanoTime();
                boolean solved = solver.solve(sudoku);
                long elapsedMillis = (System.nanoTime() - startTime) / 1_000_000;
                String trace = formatArcConsistencyTrace(
                        solver.getLastArcConsistencyTrace(),
                        useArcConsistency);
                return new SolveResult(
                        sudoku,
                        solved,
                        solver.getLastSearchNodeCount(),
                        elapsedMillis,
                        trace);
            }
        };
        task.setOnSucceeded(event -> {
            SolveResult result = task.getValue();
            solveBoard.load(result.board(), false);
            arcTrace.setText(result.arcTrace());
            solveBoard.setInputsEnabled(true);
            solveButton.setDisable(false);
            resetButton.setDisable(false);
            clearButton.setDisable(false);
            String outcome = result.solved() ? "Solved" : "No solution exists for this puzzle";
            showStatus(solveStatus,
                    outcome + " • " + result.searchNodes() + " search nodes • " + result.elapsedMillis() + " ms",
                    !result.solved());
        });
        task.setOnFailed(event -> {
            solveBoard.setInputsEnabled(true);
            solveButton.setDisable(false);
            resetButton.setDisable(false);
            clearButton.setDisable(false);
            showStatus(solveStatus, "Solver error: " + describe(task.getException()), true);
        });
        startTask(task, "sudoku-solver");
    }

    /**
     * Generates and rates a puzzle on a worker thread.
     *
     * @param generationMode the selected generation strategy
     * @param difficulty the selected difficulty tier
     * @param emptyCells the selected number of empty cells
     */
    private void generatePuzzle(
            ComboBox<String> generationMode,
            ComboBox<String> difficulty,
            Spinner<Integer> emptyCells) {
        boolean byDifficulty = generationMode.getValue().equals("By difficulty");
        SudokuGenerator.Difficulty requestedDifficulty = byDifficulty
                ? SudokuGenerator.Difficulty.valueOf(difficulty.getValue())
                : null;
        int emptyCellCount = emptyCells.getValue();
        BoxFactory.Implementation implementation = selectedBoxImplementation();
        generateButton.setDisable(true);
        loadForPlayButton.setDisable(true);
        loadForSolveButton.setDisable(true);
        showStatus(generationStatus, "Generating puzzle…", false);

        Task<GeneratedResult> task = new Task<>() {
            @Override
            protected GeneratedResult call() {
                SudokuGenerator generator = new SudokuGenerator(implementation);
                if (requestedDifficulty != null) {
                    SudokuGenerator.GeneratedPuzzle generated = generator.generate(requestedDifficulty);
                    String details = "Requested " + generated.requestedDifficulty()
                            + "; measured " + generated.actualDifficulty()
                            + " • " + generated.puzzle().emptyCellCount() + " empty cells"
                            + " • " + generated.searchNodeCount() + " rating nodes";
                    return new GeneratedResult(generated.puzzle(), details);
                }

                Sudoku puzzle = generator.generate(emptyCellCount);
                BacktrackingSolver ratingSolver = new BacktrackingSolver();
                if (!ratingSolver.isSolvable(puzzle)) {
                    throw new IllegalStateException("The generated puzzle unexpectedly has no solution.");
                }
                SudokuGenerator.Difficulty measured =
                        SudokuGenerator.Difficulty.fromSearchNodeCount(ratingSolver.getLastSearchNodeCount());
                String details = puzzle.emptyCellCount() + " empty cells"
                        + " • measured " + measured
                        + " • " + ratingSolver.getLastSearchNodeCount() + " rating nodes";
                return new GeneratedResult(puzzle, details);
            }
        };
        task.setOnSucceeded(event -> {
            GeneratedResult result = task.getValue();
            generatedPuzzle = result.puzzle();
            generatedBoard.load(generatedPuzzle, true);
            generatedBoard.setInputsEnabled(false);
            loadForPlayButton.setDisable(false);
            loadForSolveButton.setDisable(false);
            generateButton.setDisable(false);
            showStatus(generationStatus,
                    result.details() + " • solvable; uniqueness is not required",
                    false);
        });
        task.setOnFailed(event -> {
            generateButton.setDisable(false);
            loadForPlayButton.setDisable(generatedPuzzle == null);
            loadForSolveButton.setDisable(generatedPuzzle == null);
            showStatus(generationStatus, "Generation error: " + describe(task.getException()), true);
        });
        startTask(task, "sudoku-generator");
    }

    /**
     * Validates a player edit against the current candidate domain.
     *
     * @param row the edited cell's row
     * @param column the edited cell's column
     */
    private void handlePlayEntry(int row, int column) {
        String text = playBoard.textAt(row, column);
        int previousValue = playModel.getCell(row, column);
        if (previousValue != Box.EMPTY) {
            playModel.setCell(row, column, Box.EMPTY);
        }

        if (text.isEmpty()) {
            playBoard.setConflict(row, column, false);
            showStatus(playStatus, "Cell cleared.", false);
            return;
        }

        int digit = Integer.parseInt(text);
        int[] candidates = playModel.candidateDigitsAt(row, column);
        if (!contains(candidates, digit)) {
            playBoard.setTextAt(row, column, "");
            playBoard.setConflict(row, column, true);
            showStatus(playStatus,
                    digit + " is not a legal candidate. Allowed values: " + formatCandidates(candidates),
                    true);
            return;
        }

        playModel.setCell(row, column, digit);
        playBoard.setConflict(row, column, false);
        if (playModel.emptyCellCount() == 0) {
            showStatus(playStatus, "Puzzle complete! All entries satisfy the Sudoku constraints.", false);
        } else {
            showStatus(playStatus, digit + " is valid in row " + (row + 1) + ", column " + (column + 1) + ".", false);
        }
    }

    /**
     * Loads a puzzle into play mode and locks its original clues.
     *
     * @param puzzle the puzzle to load
     */
    private void loadPuzzleForPlay(Sudoku puzzle) {
        playOriginalPuzzle = new Sudoku(copyCells(puzzle), selectedBoxImplementation());
        playModel = new Sudoku(copyCells(playOriginalPuzzle), selectedBoxImplementation());
        playBoard.load(playModel, true);
        showStatus(playStatus,
                "Puzzle loaded with " + playModel.emptyCellCount()
                        + " empty cells. Invalid candidates are rejected.",
                false);
    }

    /**
     * Restores the interactive board to the last puzzle set or loaded.
     */
    private void resetPlayBoard() {
        playModel = new Sudoku(copyCells(playOriginalPuzzle), selectedBoxImplementation());
        playBoard.load(playModel, true);
        showStatus(playStatus,
                "Board reset. " + playModel.emptyCellCount()
                        + " empty cells remain; invalid candidates are rejected.",
                false);
    }

    /**
     * Builds the solver heuristic set selected in the interface.
     *
     * @param useMrv whether minimum-remaining-values selection is enabled
     * @param useLcv whether least-constraining-value ordering is enabled
     * @param useForwardChecking whether forward checking is enabled
     * @param useArcConsistency whether AC-3 propagation is enabled
     * @return the selected heuristic set
     */
    private Set<BacktrackingSolver.Heuristic> selectedHeuristics(
            boolean useMrv,
            boolean useLcv,
            boolean useForwardChecking,
            boolean useArcConsistency) {
        EnumSet<BacktrackingSolver.Heuristic> heuristics =
                EnumSet.noneOf(BacktrackingSolver.Heuristic.class);
        if (useMrv) {
            heuristics.add(BacktrackingSolver.Heuristic.MINIMUM_REMAINING_VALUES);
        }
        if (useLcv) {
            heuristics.add(BacktrackingSolver.Heuristic.LEAST_CONSTRAINING_VALUE);
        }
        if (useForwardChecking) {
            heuristics.add(BacktrackingSolver.Heuristic.FORWARD_CHECKING);
        }
        if (useArcConsistency) {
            heuristics.add(BacktrackingSolver.Heuristic.ARC_CONSISTENCY);
        }
        return heuristics;
    }

    /**
     * Rebuilds the application's retained boards using the selected storage type.
     *
     * @param implementation the new box implementation
     */
    private void applyBoxImplementation(BoxFactory.Implementation implementation) {
        solveOriginalPuzzle = new Sudoku(copyCells(solveOriginalPuzzle), implementation);
        playOriginalPuzzle = new Sudoku(copyCells(playOriginalPuzzle), implementation);
        playModel = new Sudoku(copyCells(playModel), implementation);
        if (generatedPuzzle != null) {
            generatedPuzzle = new Sudoku(copyCells(generatedPuzzle), implementation);
        }
        showStatus(solveStatus, "Box storage changed to " + implementation.displayName() + ".", false);
        showStatus(playStatus, "Box storage changed to " + implementation.displayName() + ".", false);
    }

    /**
     * Returns the currently selected box storage implementation.
     *
     * @return the selected implementation, or array storage before the GUI initializes
     */
    private BoxFactory.Implementation selectedBoxImplementation() {
        BoxFactory.Implementation selected = boxImplementationSelector.getValue();
        return selected == null ? BoxFactory.Implementation.ARRAY : selected;
    }

    /**
     * Creates a consistently styled section heading.
     *
     * @param text the heading text
     * @return a styled label
     */
    private Label sectionTitle(String text) {
        Label title = new Label(text);
        title.getStyleClass().add("section-title");
        return title;
    }

    /**
     * Displays a success or error message in a status label.
     *
     * @param label the label to update
     * @param message the message to display
     * @param error whether the message represents an error
     */
    private void showStatus(Label label, String message, boolean error) {
        label.setText(message);
        label.getStyleClass().removeAll("status-error", "status-success");
        label.getStyleClass().add(error ? "status-error" : "status-success");
        label.setWrapText(true);
    }

    /**
     * Runs a JavaFX task on a daemon worker thread.
     *
     * @param task the background task
     * @param threadName the worker thread name
     */
    private void startTask(Task<?> task, String threadName) {
        Thread worker = new Thread(task, threadName);
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Produces a concise message for a failed background task.
     *
     * @param error the task failure
     * @return the failure message or class name
     */
    private String describe(Throwable error) {
        if (error == null) {
            return "Unknown failure";
        }
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }

    /**
     * Checks whether a candidate array contains a digit.
     *
     * @param values the candidate digits
     * @param target the digit to find
     * @return whether the target occurs in the array
     */
    private boolean contains(int[] values, int target) {
        for (int value : values) {
            if (value == target) {
                return true;
            }
        }
        return false;
    }

    /**
     * Formats candidate digits for player feedback.
     *
     * @param candidates the available candidates
     * @return a comma-separated list or {@code none}
     */
    private String formatCandidates(int[] candidates) {
        if (candidates.length == 0) {
            return "none";
        }
        StringBuilder values = new StringBuilder();
        for (int candidate : candidates) {
            if (!values.isEmpty()) {
                values.append(", ");
            }
            values.append(candidate);
        }
        return values.toString();
    }

    /**
     * Formats every recorded AC-3 arc examination with its source and peer domains.
     *
     * @param steps the solver's ordered arc trace
     * @param arcConsistencyEnabled whether AC-3 was selected for this solve
     * @return a readable step-by-step trace
     */
    private String formatArcConsistencyTrace(
            List<BacktrackingSolver.ArcConsistencyStep> steps,
            boolean arcConsistencyEnabled) {
        if (!arcConsistencyEnabled) {
            return "AC-3 was not enabled for this solve.";
        }

        StringBuilder trace = new StringBuilder();
        int changedCount = 0;
        for (BacktrackingSolver.ArcConsistencyStep step : steps) {
            if (step.revision().changed()) {
                changedCount++;
            }
        }
        trace.append("AC-3 examined ")
                .append(steps.size())
                .append(" directed arcs across ")
                .append(steps.stream()
                        .map(BacktrackingSolver.ArcConsistencyStep::searchNode)
                        .distinct()
                        .count())
                .append(" search nodes; ")
                .append(changedCount)
                .append(" changed a domain, ")
                .append(steps.size() - changedCount)
                .append(" left it unchanged.")
                .append(System.lineSeparator());
        trace.append("Each step revises the first variable using the peer's current domain.")
                .append(System.lineSeparator())
                .append(System.lineSeparator());

        int stepNumber = 1;
        for (BacktrackingSolver.ArcConsistencyStep step : steps) {
            ArcConsistencyPropagator.ArcRevision revision = step.revision();
            trace.append(stepNumber++)
                    .append(". Node ")
                    .append(step.searchNode())
                    .append(" | X(")
                    .append(revision.row() + 1)
                    .append(',')
                    .append(revision.column() + 1)
                    .append(") <- X(")
                    .append(revision.peerRow() + 1)
                    .append(',')
                    .append(revision.peerColumn() + 1)
                    .append(") | peer domain ")
                    .append(revision.peerDomain())
                    .append(" | source domain ")
                    .append(revision.domainBefore())
                    .append(" -> ")
                    .append(revision.domainAfter())
                    .append(revision.changed() ? " | CHANGED" : " | no change")
                    .append(System.lineSeparator());
        }
        return trace.toString();
    }

    /**
     * Copies a Sudoku board into a new row-major cell array.
     *
     * @param sudoku the board to copy
     * @return an independent copy of the cell values
     */
    private int[][] copyCells(Sudoku sudoku) {
        int[][] cells = new int[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];
        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                cells[row][column] = sudoku.getCell(row, column);
            }
        }
        return cells;
    }

    /**
     * Result of an asynchronous solver run.
     *
     * @param board the solved board or unchanged unsolvable input
     * @param solved whether a solution was found
     * @param searchNodes recursive search nodes visited
     * @param elapsedMillis elapsed solver time
     * @param arcTrace formatted AC-3 arc trace or disabled message
     */
    private record SolveResult(
            Sudoku board,
            boolean solved,
            long searchNodes,
            long elapsedMillis,
            String arcTrace) {
    }

    /**
     * Result of asynchronous puzzle generation.
     *
     * @param puzzle the generated puzzle
     * @param details user-facing generation and rating details
     */
    private record GeneratedResult(Sudoku puzzle, String details) {
    }

    /**
     * Starts the desktop application.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        launch(args);
    }
}
