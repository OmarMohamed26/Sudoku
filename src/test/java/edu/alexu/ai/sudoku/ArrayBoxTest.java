package edu.alexu.ai.sudoku;

class ArrayBoxTest extends AbstractBoxTest {
    @Override
    protected Box createBox() {
        return new ArrayBox();
    }
}
