package edu.alexu.ai.sudoku;

class LongNibbleBoxTest extends AbstractBoxTest {
    @Override
    protected Box createBox() {
        return new LongNibbleBox();
    }

    @Override
    protected Box createBox(int[] initialCells) {
        return new LongNibbleBox(initialCells);
    }
}
