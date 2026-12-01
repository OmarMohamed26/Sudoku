package edu.alexu.ai.sudoku.ui;

import edu.alexu.ai.sudoku.Box;
import edu.alexu.ai.sudoku.BoxFactory;
import edu.alexu.ai.sudoku.Sudoku;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;

import java.util.function.BiConsumer;

/** A keyboard-editable 9x9 Sudoku grid. */
final class SudokuBoardView extends GridPane {
    /** Text fields indexed by row and column. */
    private final TextField[][] cells = new TextField[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];

    /** Cells fixed as puzzle clues and therefore not editable. */
    private final boolean[][] lockedCells = new boolean[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];

    /** Prevents programmatic view updates from being treated as user edits. */
    private boolean updating;

    /** Whether user input is currently enabled. */
    private boolean inputsEnabled = true;

    /** Handler called when an editable cell changes. */
    private BiConsumer<Integer, Integer> cellChangeHandler;

    /** Creates an empty grid with one text field per Sudoku cell. */
    SudokuBoardView() {
        getStyleClass().add("sudoku-board");
        setAlignment(Pos.CENTER);
        setPadding(new Insets(8));

        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                TextField cell = new TextField();
                cell.setAlignment(Pos.CENTER);
                cell.setPrefSize(48, 48);
                cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                cell.setTextFormatter(new TextFormatter<>(change ->
                        change.getControlNewText().matches("[1-9]?") ? change : null));
                cell.getStyleClass().add("sudoku-cell");
                cell.setStyle(cellBorder(row, column));
                int cellRow = row;
                int cellColumn = column;
                cell.textProperty().addListener((observable, oldValue, newValue) -> {
                    if (!updating && inputsEnabled && cell.isEditable() && cellChangeHandler != null) {
                        cellChangeHandler.accept(cellRow, cellColumn);
                    }
                });
                cells[row][column] = cell;
                add(cell, column, row);
            }
        }
    }

    /**
     * Registers the callback for user edits.
     *
     * @param handler callback receiving the edited row and column
     */
    void setOnCellChanged(BiConsumer<Integer, Integer> handler) {
        cellChangeHandler = handler;
    }

    /**
     * Reads and validates the visible grid.
     *
     * @param boxImplementation the storage implementation for the created board
     * @return a new Sudoku board represented by the visible values
     * @throws IllegalArgumentException if the values contain duplicate constraints
     */
    Sudoku readBoard(BoxFactory.Implementation boxImplementation) {
        int[][] values = new int[Sudoku.BOARD_SIZE][Sudoku.BOARD_SIZE];
        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                String text = cells[row][column].getText();
                values[row][column] = text.isEmpty() ? Box.EMPTY : Integer.parseInt(text);
            }
        }
        return new Sudoku(values, boxImplementation);
    }

    /**
     * Loads a board into the view.
     *
     * @param sudoku the values to display
     * @param lockFilledCells whether filled cells should be treated as puzzle clues
     */
    void load(Sudoku sudoku, boolean lockFilledCells) {
        updating = true;
        try {
            for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
                for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                    int value = sudoku.getCell(row, column);
                    TextField cell = cells[row][column];
                    cell.setText(value == Box.EMPTY ? "" : Integer.toString(value));
                    lockedCells[row][column] = lockFilledCells && value != Box.EMPTY;
                    cell.getStyleClass().removeAll("given-cell", "conflict-cell");
                    if (lockedCells[row][column]) {
                        cell.getStyleClass().add("given-cell");
                    }
                    cell.setEditable(inputsEnabled && !lockedCells[row][column]);
                }
            }
        } finally {
            updating = false;
        }
    }

    /**
     * Enables or disables editing for every non-clue cell.
     *
     * @param enabled whether editable cells should accept input
     */
    void setInputsEnabled(boolean enabled) {
        inputsEnabled = enabled;
        for (int row = 0; row < Sudoku.BOARD_SIZE; row++) {
            for (int column = 0; column < Sudoku.BOARD_SIZE; column++) {
                cells[row][column].setEditable(enabled && !lockedCells[row][column]);
            }
        }
    }

    /**
     * Returns the visible text of one cell.
     *
     * @param row the cell row
     * @param column the cell column
     * @return the cell's visible text
     */
    String textAt(int row, int column) {
        return cells[row][column].getText();
    }

    /**
     * Replaces one cell's text without treating it as a user edit.
     *
     * @param row the cell row
     * @param column the cell column
     * @param text the new cell text
     */
    void setTextAt(int row, int column, String text) {
        updating = true;
        try {
            cells[row][column].setText(text);
        } finally {
            updating = false;
        }
    }

    /**
     * Marks a cell as containing an invalid move or restores its normal style.
     *
     * @param row the cell row
     * @param column the cell column
     * @param conflict whether the cell should be marked invalid
     */
    void setConflict(int row, int column, boolean conflict) {
        cells[row][column].getStyleClass().remove("conflict-cell");
        if (conflict) {
            cells[row][column].getStyleClass().add("conflict-cell");
        }
    }

    /**
     * Builds border widths that visually separate the 3x3 boxes.
     *
     * @param row the cell row
     * @param column the cell column
     * @return the JavaFX inline border style
     */
    private String cellBorder(int row, int column) {
        int top = row % Box.SIZE == 0 ? 2 : 1;
        int left = column % Box.SIZE == 0 ? 2 : 1;
        int right = column == Sudoku.BOARD_SIZE - 1 ? 2 : 1;
        int bottom = row == Sudoku.BOARD_SIZE - 1 ? 2 : 1;
        return "-fx-border-color: #8492a6;"
                + "-fx-border-width: " + top + " " + right + " " + bottom + " " + left + ";";
    }
}
