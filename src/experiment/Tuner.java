package sudoku.experiment;

import sudoku.io.SudokuIO;
import sudoku.model.SudokuBoard;
import sudoku.solver.ParallelSudokuSolver;
import sudoku.solver.SolverVerifier;
import sudoku.solver.SudokuSolver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Part 7: tries forkDepth 0..6 x threads {1,2,4,cores} on one puzzle.
 * Usage: java -cp out sudoku.experiment.Tuner [puzzleLabel] [runs]
 * Writes tuning.csv.
 */
public class Tuner {
    private static final int WARMUP = 2;
    private static final int MAX_DEPTH = 6;

    public static void main(String[] args) throws Exception {
        String label = args.length > 0 ? args[0] : "hard_1";
        int runs = args.length > 1 ? Integer.parseInt(args[1]) : 10;
        if (runs < 1) throw new IllegalArgumentException("runs must be >= 1");

        SudokuBoard puzzle = null;
        for (SudokuIO.Puzzle p : SudokuIO.readPuzzles(Path.of("puzzles/puzzles.txt"))) {
            if (p.label().equals(label)) {
                puzzle = p.board();
                break;
            }
        }
        if (puzzle == null) {
            throw new IllegalArgumentException("No puzzle named " + label);
        }

        List<Integer> threadList = new ArrayList<>();
        threadList.add(1);
        threadList.add(2);
        threadList.add(4);
        int cores = Runtime.getRuntime().availableProcessors();
        if (!threadList.contains(cores)) {
            threadList.add(cores);
        }

        double[][] ms = new double[MAX_DEPTH + 1][threadList.size()];
        for (int d = 0; d <= MAX_DEPTH; d++) {
            for (int t = 0; t < threadList.size(); t++) {
                ms[d][t] = time(puzzle, d, threadList.get(t), runs);
            }
        }

        System.out.println("Puzzle: " + label + "   runs: " + runs + "   cores: " + Runtime.getRuntime().availableProcessors());
        System.out.printf("%-10s", "depth\\thr");
        for (int th : threadList) System.out.printf("%12d", th);
        System.out.println("   (average ms)");

        double best = Double.MAX_VALUE; int bd = 0, bt = 0;
        for (int d = 0; d <= MAX_DEPTH; d++) {
            System.out.printf("%-10d", d);
            for (int t = 0; t < threadList.size(); t++) {
                System.out.printf("%12.3f", ms[d][t]);
                if (ms[d][t] < best) { best = ms[d][t]; bd = d; bt = threadList.get(t); }
            }
            System.out.println();
        }
        System.out.printf("%nBEST: forkDepth=%d, threads=%d -> %.3f ms%n", bd, bt, best);

        System.out.println("\nBar chart (threads = " + threadList.get(threadList.size() - 1) + "):");
        int last = threadList.size() - 1;
        double max = 0;
        for (int d = 0; d <= MAX_DEPTH; d++) max = Math.max(max, ms[d][last]);
        for (int d = 0; d <= MAX_DEPTH; d++) {
            int len = (int) Math.round(40 * ms[d][last] / max);
            System.out.printf("depth %d | %s %.2f ms%n", d, "#".repeat(Math.max(1, len)), ms[d][last]);
        }

        List<String> csv = new ArrayList<>();
        csv.add("Puzzle,ForkDepth,Threads,AverageTimeMs");
        for (int d = 0; d <= MAX_DEPTH; d++)
            for (int t = 0; t < threadList.size(); t++)
                csv.add(label + "," + d + "," + threadList.get(t) + "," + ms[d][t]);
        Files.write(Path.of("tuning.csv"), csv);
        System.out.println("\nSaved tuning.csv");
    }

    private static double time(SudokuBoard puzzle, int depth, int threads, int runs) {
        try (SudokuSolver s = new ParallelSudokuSolver(depth, threads)) {
            for (int i = 0; i < WARMUP; i++) check(puzzle, s);
            long total = 0;
            for (int i = 0; i < runs; i++) {
                long a = System.nanoTime();
                Optional<SudokuBoard> r = s.solve(puzzle);
                total += System.nanoTime() - a;
                if (r.isEmpty() || !SolverVerifier.isValidSolution(puzzle, r.get()))
                    throw new IllegalStateException("Invalid solution at depth " + depth + ", threads " + threads);
            }
            return total / (double) runs / 1e6;
        }
    }

    private static void check(SudokuBoard puzzle, SudokuSolver s) {
        Optional<SudokuBoard> r = s.solve(puzzle);
        if (r.isEmpty() || !SolverVerifier.isValidSolution(puzzle, r.get()))
            throw new IllegalStateException("Invalid warm-up solution");
    }
}
