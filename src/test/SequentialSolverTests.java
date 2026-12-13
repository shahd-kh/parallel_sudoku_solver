
package sudoku.test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import sudoku.io.SudokuIO;
import sudoku.model.SudokuBoard;
import sudoku.solver.SequentialSudokuSolver;
import sudoku.solver.SolverVerifier;

/** Part 2 tests: the sequential solver. Run with RunAllChecks or main(). */
public class SequentialSolverTests {

    public static void main(String[] args) {
        runAll();
        System.exit(MiniTest.allPassed() ? 0 : 1);
    }

    public static void runAll() {
        MiniTest.suite("P2 - Sequential solver");
        List<SudokuIO.Puzzle> puzzles;
        try {
            puzzles = SudokuIO.readPuzzles(Path.of("puzzles/puzzles.txt"));
        } catch (IOException | IllegalArgumentException e) {
            MiniTest.check("puzzles file can be read", false, e.toString());
            return;
        }
        try (SequentialSudokuSolver solver = new SequentialSudokuSolver()) {

            for (SudokuIO.Puzzle p : puzzles) {
                String cat = SudokuIO.category(p.label());
                SudokuBoard before = p.board().clone();
                Optional<SudokuBoard> r = solver.solve(p.board());

                MiniTest.check(p.label() + ": input board is not modified", before.equals(p.board()));

                if (cat.equals("unsolvable")) {
                    MiniTest.check(p.label() + ": returns Optional.empty()", r.isEmpty());
                } else {
                    MiniTest.check(p.label() + ": solved with a valid answer",
                            r.isPresent() && SolverVerifier.isValidSolution(p.board(), r.get()));
                }
            }

            // givens that clash -> empty
            SudokuBoard clash = new SudokuBoard();
            clash.set(0, 0, 5);
            clash.set(0, 1, 5);
            MiniTest.check("clashing givens return Optional.empty()", solver.solve(clash).isEmpty());

            // null -> empty
            MiniTest.check("null input returns Optional.empty()", solver.solve(null).isEmpty());

            // already solved board comes back unchanged
            SudokuBoard solved = SudokuIO.parse(
                    "534678912672195348198342567859761423426853791713924856961537284287419635345286179");
            Optional<SudokuBoard> same = solver.solve(solved);
            MiniTest.check("solved board comes back unchanged", same.isPresent() && same.get().equals(solved));

            // mostConstrainedCell
            MiniTest.check("mostConstrainedCell of a full board is null",
                    SequentialSudokuSolver.mostConstrainedCell(solved) == null);
            SudokuBoard oneGap = solved.clone();
            oneGap.set(4, 4, 0);
            int[] cell = SequentialSudokuSolver.mostConstrainedCell(oneGap);
            MiniTest.check("mostConstrainedCell finds the only empty cell",
                    cell != null && cell[0] == 4 && cell[1] == 4 && Integer.bitCount(cell[2]) == 1);

            // cancellation is immediate
            SudokuBoard hard = null;
            for (SudokuIO.Puzzle p : puzzles) {
                if (p.label().startsWith("hard_")) {
                    hard = p.board().clone();
                    break;
                }
            }
            long t = System.nanoTime();
            boolean res = SequentialSudokuSolver.solveInPlace(hard, () -> true);
            long ms = (System.nanoTime() - t) / 1_000_000;
            MiniTest.check("cancelled search returns false almost instantly", !res && ms < 100, ms + " ms");

        }
        MiniTest.summary();
    }
}