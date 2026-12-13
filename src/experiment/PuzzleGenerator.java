package sudoku.experiment;

import sudoku.model.SudokuBoard;
import sudoku.solver.SequentialSudokuSolver;
import sudoku.solver.SolverVerifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Bonus (+2): puzzle generator.
 * 1) Build a complete random solved board.
 * 2) Remove digits one by one, keeping the puzzle at exactly one solution.
 */
public final class PuzzleGenerator {

    private PuzzleGenerator() { }

    /** A complete, valid, random board. */
    public static SudokuBoard generateSolved(Random rnd) {
        SudokuBoard b = new SudokuBoard();
        if (!fill(b, rnd)) {
            throw new IllegalStateException("could not build a solved board");
        }
        return b;
    }

    private static boolean fill(SudokuBoard b, Random rnd) {
        int[] cell = SequentialSudokuSolver.mostConstrainedCell(b);
        if (cell == null) return true;
        if (cell[2] == 0) return false;
        List<Integer> digits = new ArrayList<>();
        for (int v = 1; v <= 9; v++) {
            if ((cell[2] & (1 << v)) != 0) digits.add(v);
        }
        Collections.shuffle(digits, rnd);
        for (int v : digits) {
            b.set(cell[0], cell[1], v);
            if (fill(b, rnd)) return true;
        }
        b.set(cell[0], cell[1], 0);
        return false;
    }

    /**
     * A puzzle with exactly one solution and about {@code clues} given digits
     * (it may keep a few more if removing them would make the solution non-unique).
     * Recommended: 25 (hard) to 40 (easy).
     */
    public static SudokuBoard generate(int clues, Random rnd) {
        if (clues < 22 || clues > 81) {
            throw new IllegalArgumentException("clues must be between 22 and 81");
        }
        SudokuBoard puzzle = generateSolved(rnd);
        List<Integer> positions = new ArrayList<>();
        for (int i = 0; i < 81; i++) positions.add(i);
        Collections.shuffle(positions, rnd);

        int filled = 81;
        for (int pos : positions) {
            if (filled <= clues) break;
            int r = pos / 9, c = pos % 9;
            int old = puzzle.get(r, c);
            puzzle.set(r, c, 0);
            if (SolverVerifier.countSolutions(puzzle, 2) != 1) {
                puzzle.set(r, c, old);          // removing it breaks uniqueness: put it back
            } else {
                filled--;
            }
        }
        return puzzle;
    }
}
