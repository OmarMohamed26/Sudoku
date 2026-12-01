package edu.alexu.ai.sudoku;

/** Runs the shared box contract tests against {@link PairPackedIntBox}. */
class PairPackedIntBoxTest extends AbstractBoxTest {
    /** {@inheritDoc} */
    @Override
    protected Box createBox() {
        return new PairPackedIntBox();
    }

    /** {@inheritDoc} */
    @Override
    protected Box createBox(int[] initialCells) {
        return new PairPackedIntBox(initialCells);
    }
}
