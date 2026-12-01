package edu.alexu.ai.sudoku;

class PairPackedIntBoxTest extends AbstractBoxTest {
    @Override
    protected Box createBox() {
        return new PairPackedIntBox();
    }

    @Override
    protected Box createBox(int[] initialCells) {
        return new PairPackedIntBox(initialCells);
    }
}
