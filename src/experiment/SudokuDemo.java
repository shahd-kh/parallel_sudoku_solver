package sudoku.experiment;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import sudoku.io.SudokuIO;
import sudoku.model.SudokuBoard;
import sudoku.solver.ParallelSudokuSolver;
import sudoku.solver.SequentialSudokuSolver;
import sudoku.solver.SolverVerifier;
import sudoku.solver.SudokuSolver;


public class SudokuDemo {
    public static void main(String[] args) throws Exception {
        String wanted = args.length > 0 ? args[0] : "hard_1";
        int forkDepth = args.length > 1 ? Integer.parseInt(args[1]) : 2;
        int threads = args.length > 2 ? Integer.parseInt(args[2]) : Runtime.getRuntime().availableProcessors();

        List<SudokuIO.Puzzle> puzzles = SudokuIO.readPuzzles(Path.of("puzzles/puzzles.txt"));
        SudokuIO.Puzzle puzzle = null;
        for (SudokuIO.Puzzle p : puzzles) {
            if (p.label().equals(wanted)) {
                puzzle = p;
                break;
            }
        }
        if (puzzle == null) {
            throw new IllegalArgumentException("No puzzle named " + wanted);
        }
        SudokuBoard board = puzzle.board();

        System.out.println("Puzzle: " + puzzle.label());
        System.out.println(SudokuIO.pretty(board));

        try (SudokuSolver seq = new SequentialSudokuSolver();
             SudokuSolver par = new ParallelSudokuSolver(forkDepth, threads)) {
            SudokuBoard solved = run(seq, board);
            run(par, board);
            if (solved != null) {
                System.out.println("Solved board:");
                System.out.println(SudokuIO.pretty(solved));
                SudokuIO.writeBoard(Path.of("solved_" + puzzle.label() + ".txt"), solved);
                System.out.println("Saved to solved_" + puzzle.label() + ".txt");
            }
        }
    }

    private static SudokuBoard run(SudokuSolver solver, SudokuBoard board) {
        solver.solve(board);                                  // warm-up
        long t = System.nanoTime();
        Optional<SudokuBoard> r = solver.solve(board);
        double ms = (System.nanoTime() - t) / 1e6;
        boolean ok = r.isPresent() && SolverVerifier.isValidSolution(board, r.get());
        System.out.printf("%-32s %9.3f ms   valid=%b%n", solver.name(), ms, ok);
        return ok ? r.get() : null;
    }
}
