package sudoku.solver;

import sudoku.model.SudokuBoard;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe shared state for parallel Sudoku search.
 *
 * The first valid published solution wins.
 * The stored solution cannot be modified externally.
 */
public class SearchState {

    private final AtomicReference<SudokuBoard> solution =
            new AtomicReference<>(null);

    /**
     * Returns true when a solution has been published.
     */
    public boolean isFound() {
        return solution.get() != null;
    }

    /**
     * Attempts to publish a solution.
     *
     * Only the first publication succeeds.
     *
     * @param solved completed Sudoku solution
     * @return true if this solution was published
     */
    public boolean publish(SudokuBoard solved) {

        if (solved == null) {
            return false;
        }

        SudokuBoard copy = solved.clone();

        return solution.compareAndSet(null, copy);
    }

    /**
     * Returns a defensive copy of the published solution.
     *
     * @return solution copy, or null if no solution exists
     */
    public SudokuBoard getSolution() {

        SudokuBoard result = solution.get();

        return result == null ? null : result.clone();
    }
}
