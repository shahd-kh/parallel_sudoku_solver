package sudoku.solver;

import sudoku.model.SudokuBoard;

import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * Classic depth-first backtracking on a single thread.
 *
 * <p>The search walks empty cells in row-major order. At each cell it tries
 * digits 1–9 that pass {@link SudokuBoard#isValidMove}. A successful recursive
 * call means the rest of the board was filled, so the method returns immediately.
 * A failed call clears the cell ({@code set(row, col, EMPTY)}) and tries the next digit.
 * If every digit fails, the branch is a dead end and the caller backtracks.
 */
public class SequentialSudokuSolver implements SudokuSolver {

    /** Value that marks an empty cell on the board. */
    static final int EMPTY = 0;

    @Override
    public Optional<SudokuBoard> solve(SudokuBoard board) {
        if (board == null || !isConsistent(board)) {
            return Optional.empty();
        }
        SudokuBoard working = board.clone();
        if (solveInPlace(working, () -> false)) {
            return Optional.of(working);
        }
        return Optional.empty();
    }

    @Override
    public String name() {
        return "Sequential";
    }

    /**
     * Returns {row, col} of the first empty cell in row-major order,
     * or {@code null} if the board has no empty cell (i.e. it is full).
     */
    static int[] findNextEmptyCell(SudokuBoard board) {
        for (int r = 0; r < SudokuBoard.SIZE; r++) {
            for (int c = 0; c < SudokuBoard.SIZE; c++) {
                if (board.get(r, c) == EMPTY) {
                    return new int[]{r, c};
                }
            }
        }
        return null;
    }

    /** True when no filled cell conflicts with another in its row, column or box. */
    static boolean isConsistent(SudokuBoard board) {
        for (int r = 0; r < SudokuBoard.SIZE; r++) {
            for (int c = 0; c < SudokuBoard.SIZE; c++) {
                int v = board.get(r, c);
                if (v != EMPTY && !board.isValidMove(r, c, v)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Fills {@code board} in place. Returns {@code true} when a complete valid
     * grid has been written; otherwise restores the board to the state it had
     * on entry (every guess this frame made is cleared).
     */
    boolean solveRecursively(SudokuBoard board) {
        int[] empty = findNextEmptyCell(board);
        if (empty == null) {
            return true; // every placed digit passed isValidMove, so the grid is valid
        }
        int row = empty[0];
        int col = empty[1];
        for (int digit = 1; digit <= SudokuBoard.SIZE; digit++) {
            if (!board.isValidMove(row, col, digit)) {
                continue;
            }
            board.set(row, col, digit);
            if (solveRecursively(board)) {
                return true;
            }
            board.set(row, col, EMPTY);
        }
        return false;
    }

    public static int[] mostConstrainedCell(SudokuBoard board) {
        int[] best = null;
        int bestCount = 10;
        for (int r = 0; r < SudokuBoard.SIZE; r++) {
            for (int c = 0; c < SudokuBoard.SIZE; c++) {
                if (board.get(r, c) != EMPTY) continue;
                int mask = board.candidatesMask(r, c);
                int count = Integer.bitCount(mask);
                if (count == 0) return new int[]{r, c, 0};      // dead end
                if (count < bestCount) {
                    bestCount = count;
                    best = new int[]{r, c, mask};
                    if (count == 1) return best;                 // can't do better
                }
            }
        }
        return best;                                             // null = board full
    }

    public static boolean solveInPlace(SudokuBoard board, BooleanSupplier cancelled) {
        if (cancelled.getAsBoolean()) return false;
        int[] cell = mostConstrainedCell(board);
        if (cell == null) return true;
        if (cell[2] == 0) return false;
        for (int v = 1; v <= SudokuBoard.SIZE; v++) {
            if ((cell[2] & (1 << v)) == 0) continue;
            board.set(cell[0], cell[1], v);
            if (solveInPlace(board, cancelled)) return true;
        }
        board.set(cell[0], cell[1], EMPTY);
        return false;
    }
}
