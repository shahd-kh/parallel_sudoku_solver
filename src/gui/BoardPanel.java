package sudoku.gui;

import sudoku.model.SudokuBoard;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Draws a 9x9 Sudoku grid. Given digits are black, solved digits are blue. */
public class BoardPanel extends JPanel {

    private SudokuBoard board = new SudokuBoard();
    private SudokuBoard givens = new SudokuBoard();

    public BoardPanel() {
        setPreferredSize(new Dimension(450, 450));
        setBackground(Color.WHITE);
    }

    /** Shows {@code board}; digits that are also filled in {@code givens} are drawn as givens. */
    public void setBoard(SudokuBoard board, SudokuBoard givens) {
        this.board = board.clone();
        this.givens = givens.clone();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int size = Math.min(getWidth(), getHeight()) - 4;
        int cell = size / 9;
        int x0 = (getWidth() - cell * 9) / 2;
        int y0 = (getHeight() - cell * 9) / 2;

        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, (int) (cell * 0.6))));
        FontMetrics fm = g2.getFontMetrics();
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                int v = board.get(r, c);
                if (v == 0) continue;
                g2.setColor(givens.get(r, c) != 0 ? Color.BLACK : new Color(0, 90, 200));
                String s = String.valueOf(v);
                int tx = x0 + c * cell + (cell - fm.stringWidth(s)) / 2;
                int ty = y0 + r * cell + (cell + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(s, tx, ty);
            }
        }

        g2.setColor(Color.DARK_GRAY);
        for (int i = 0; i <= 9; i++) {
            g2.setStroke(new BasicStroke(i % 3 == 0 ? 3f : 1f));
            g2.drawLine(x0, y0 + i * cell, x0 + 9 * cell, y0 + i * cell);
            g2.drawLine(x0 + i * cell, y0, x0 + i * cell, y0 + 9 * cell);
        }
        g2.dispose();
    }
}
