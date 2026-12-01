package edu.alexu.ai.sudoku;

/** Runs the shared box contract tests against {@link LongNibbleBox}. */
class LongNibbleBoxTest extends AbstractBoxTest {
    /** {@inheritDoc} */
    @Override
    protected Box createBox() {
        return new LongNibbleBox();
    }

    /** {@inheritDoc} */
    @Override
    protected Box createBox(int[] initialCells) {
        return new LongNibbleBox(initialCells);
    }
}
