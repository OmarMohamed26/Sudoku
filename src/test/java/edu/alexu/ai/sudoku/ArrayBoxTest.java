package edu.alexu.ai.sudoku;

/** Runs the shared box contract tests against {@link ArrayBox}. */
class ArrayBoxTest extends AbstractBoxTest {
    /** {@inheritDoc} */
    @Override
    protected Box createBox() {
        return new ArrayBox();
    }

    /** {@inheritDoc} */
    @Override
    protected Box createBox(int[] initialCells) {
        return new ArrayBox(initialCells);
    }
}
