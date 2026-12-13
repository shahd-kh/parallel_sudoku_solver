package sudoku.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import sudoku.experiment.PuzzleGenerator;
import sudoku.io.SudokuIO;
import sudoku.model.SudokuBoard;
import sudoku.solver.ParallelSudokuSolver;
import sudoku.solver.SequentialSudokuSolver;
import sudoku.solver.SudokuSolver;


public class SudokuFrame extends JFrame {

    private static class Result {
        final SudokuBoard board;
        final double ms;
        final String solverName;

        Result(SudokuBoard board, double ms, String solverName) {
            this.board = board;
            this.ms = ms;
            this.solverName = solverName;
        }
    }

    private final BoardPanel boardPanel = new BoardPanel();
    private final JComboBox<String> puzzleBox = new JComboBox<>();
    private final JComboBox<String> solverBox = new JComboBox<>(new String[]{"Sequential", "Parallel"});
    private final JButton solveBtn = new JButton("Solve");
    private final JButton newBtn = new JButton("New random puzzle");
    private final JLabel status = new JLabel("Pick a puzzle, choose a solver, press Solve.");
    private final Map<String, SudokuBoard> puzzles = new LinkedHashMap<>();
    private SudokuBoard current = new SudokuBoard();
    private final Random rnd = new Random();

    public SudokuFrame() {
        super("Parallel Sudoku Solver");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        top.add(new JLabel("Puzzle:"));
        top.add(puzzleBox);
        top.add(newBtn);
        top.add(new JLabel("Solver:"));
        top.add(solverBox);
        top.add(solveBtn);

        status.setBorder(BorderFactory.createEmptyBorder(6, 10, 8, 10));
        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        puzzleBox.addActionListener(e -> {
            String label = (String) puzzleBox.getSelectedItem();
            if (label != null && puzzles.containsKey(label)) {
                show(puzzles.get(label));
            }
        });
        newBtn.addActionListener(e -> generate());
        solveBtn.addActionListener(e -> solve());

        loadFile(Path.of("puzzles/puzzles.txt"));
        pack();
        setLocationRelativeTo(null);
    }

    private void show(SudokuBoard board) {
        current = board.clone();
        boardPanel.setBoard(current, current);
        status.setText("Loaded. Press Solve.");
    }

    private void loadFile(Path file) {
        try {
            puzzles.clear();
            puzzleBox.removeAllItems();
            for (SudokuIO.Puzzle p : SudokuIO.readPuzzles(file)) {
                puzzles.put(p.label(), p.board());
                puzzleBox.addItem(p.label());
            }
        } catch (IOException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Could not read " + file + "\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void generate() {
        newBtn.setEnabled(false);
        status.setText("Generating a puzzle...");
        new SwingWorker<SudokuBoard, Void>() {
            @Override
            protected SudokuBoard doInBackground() {
                return PuzzleGenerator.generate(30, rnd);
            }

            @Override
            protected void done() {
                try {
                    show(get());
                    status.setText("New random puzzle (unique solution). Press Solve.");
                } catch (InterruptedException | ExecutionException ex) {
                    status.setText("Could not generate: " + ex.getMessage());
                } finally {
                    newBtn.setEnabled(true);
                }
            }
        }.execute();
    }

    private void solve() {
        final SudokuBoard puzzle = current.clone();
        final boolean parallel = solverBox.getSelectedIndex() == 1;
        solveBtn.setEnabled(false);
        status.setText("Solving...");
        new SwingWorker<Result, Void>() {
            @Override
            protected Result doInBackground() {
                try (SudokuSolver solver = parallel ? new ParallelSudokuSolver() : new SequentialSudokuSolver()) {
                    long t = System.nanoTime();
                    Optional<SudokuBoard> r = solver.solve(puzzle);
                    double ms = (System.nanoTime() - t) / 1e6;
                    return new Result(r.orElse(null), ms, solver.name());
                }
            }

            @Override
            protected void done() {
                try {
                    Result r = get();
                    if (r.board == null) {
                        status.setText(String.format("No solution. (%s, %.2f ms)", r.solverName, r.ms));
                    } else {
                        boardPanel.setBoard(r.board, puzzle);
                        status.setText(String.format("Solved with %s in %.2f ms", r.solverName, r.ms));
                    }
                } catch (InterruptedException | ExecutionException ex) {
                    status.setText("Error: " + ex.getMessage());
                } finally {
                    solveBtn.setEnabled(true);
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SudokuFrame().setVisible(true));
    }
}