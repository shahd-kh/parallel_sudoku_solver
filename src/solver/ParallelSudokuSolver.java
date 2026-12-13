package sudoku.solver;

import sudoku.model.SudokuBoard;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class ParallelSudokuSolver implements SudokuSolver {

    private final int forkDepth;
    private final int threads;
    private final ForkJoinPool pool;          // created ONCE, reused by every solve()

    public ParallelSudokuSolver() {
        this(2, Runtime.getRuntime().availableProcessors());
    }

    public ParallelSudokuSolver(int forkDepth, int threads) {
        if (forkDepth < 0) throw new IllegalArgumentException("forkDepth must be >= 0");
        if (threads < 1) throw new IllegalArgumentException("threads must be >= 1");
        this.forkDepth = forkDepth;
        this.threads = threads;
        this.pool = new ForkJoinPool(threads);
    }

    @Override
    public Optional<SudokuBoard> solve(SudokuBoard board) {
        if (board == null || !SequentialSudokuSolver.isConsistent(board)) {
            return Optional.empty();
        }
        SearchState state = new SearchState();
        pool.invoke(new SolveTask(board.clone(), 0, state));
        return Optional.ofNullable(state.getSolution());
    }

    @Override
    public String name() {
        return "Parallel(depth=" + forkDepth + ", threads=" + threads + ")";
    }

    @Override
    public void close() {
        pool.shutdown();
    }

    private final class SolveTask extends RecursiveTask<SudokuBoard> {
        private final SudokuBoard board;
        private final int depth;
        private final SearchState state;

        SolveTask(SudokuBoard board, int depth, SearchState state) {
            this.board = board;
            this.depth = depth;
            this.state = state;
        }

        @Override
        protected SudokuBoard compute() {
            if (state.isFound()) return null;

            int[] cell = SequentialSudokuSolver.mostConstrainedCell(board);
            if (cell == null) {                       // board is full
                state.publish(board);
                return board;
            }
            if (cell[2] == 0) return null;            // dead end

            if (depth >= forkDepth) {                 // threshold: go sequential
                if (SequentialSudokuSolver.solveInPlace(board, state::isFound)) {
                    state.publish(board);
                    return board;
                }
                return null;
            }

            List<SolveTask> children = new ArrayList<>();
            for (int v = 1; v <= SudokuBoard.SIZE; v++) {
                if ((cell[2] & (1 << v)) == 0) continue;
                SudokuBoard child = board.clone();    // own copy per task
                child.set(cell[0], cell[1], v);
                children.add(new SolveTask(child, depth + 1, state));
            }
            int last = children.size() - 1;
            for (int i = 0; i < last; i++) children.get(i).fork();
            SudokuBoard result = children.get(last).compute();   // this thread works too
            for (int i = 0; i < last; i++) {
                SudokuBoard r = children.get(i).join();
                if (result == null) result = r;
            }
            return result;
        }
    }
}
