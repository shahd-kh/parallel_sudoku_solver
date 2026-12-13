package sudoku.solver;

import sudoku.model.SudokuBoard;
import java.util.Optional;

public interface SudokuSolver extends AutoCloseable {
    Optional<SudokuBoard> solve(SudokuBoard board);
    default String name() { return getClass().getSimpleName(); }
    default void close() {}
}