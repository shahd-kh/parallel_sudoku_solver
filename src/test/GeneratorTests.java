
package sudoku.test;

import java.awt.image.BufferedImage;
import java.util.Random;
import sudoku.experiment.PuzzleGenerator;
import sudoku.gui.BoardPanel;
import sudoku.model.SudokuBoard;
import sudoku.solver.SequentialSudokuSolver;
import sudoku.solver.SolverVerifier;

/** Tests for the bonus parts: puzzle generator and board panel. */
public class GeneratorTests {

    public static void main(String[] args) {
        runAll();
        System.exit(MiniTest.allPassed() ? 0 : 1);
    }

    public static void runAll() {
        MiniTest.suite("Bonus - generator and GUI panel");

        SudokuBoard solved = PuzzleGenerator.generateSolved(new Random(1));
        MiniTest.check("generateSolved returns a complete valid board", solved.isComplete());

        boolean allUnique = true, cluesOk = true, solvable = true;
        try (SequentialSudokuSolver solver = new SequentialSudokuSolver()) {
            for (int i = 0; i < 5; i++) {
                SudokuBoard p = PuzzleGenerator.generate(30, new Random(100 + i));
                allUnique &= SolverVerifier.countSolutions(p, 2) == 1;
                cluesOk &= (81 - p.countEmpty()) >= 30 && (81 - p.countEmpty()) <= 40;
                solvable &= solver.solve(p).isPresent();
            }
        }
        MiniTest.check("every generated puzzle has exactly one solution", allUnique);
        MiniTest.check("generated puzzles have about the requested number of clues", cluesOk);
        MiniTest.check("generated puzzles are solvable", solvable);

        MiniTest.check("same seed gives the same puzzle",
                PuzzleGenerator.generate(32, new Random(7)).equals(PuzzleGenerator.generate(32, new Random(7))));
        MiniTest.checkThrows("generate rejects too few clues", IllegalArgumentException.class,
                () -> PuzzleGenerator.generate(5, new Random(1)));

        MiniTest.checkNoThrow("BoardPanel draws without errors", () -> {
            BoardPanel panel = new BoardPanel();
            panel.setSize(450, 450);
            panel.setBoard(solved, solved);
            BufferedImage img = new BufferedImage(450, 450, BufferedImage.TYPE_INT_RGB);
            panel.paint(img.getGraphics());
        });

        MiniTest.summary();
    }
}