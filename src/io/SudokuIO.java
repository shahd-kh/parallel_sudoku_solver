package sudoku.io;

import sudoku.model.SudokuBoard;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.nio.file.Files;
import java.util.ArrayList;

public final class SudokuIO {
    public record Puzzle(String label, SudokuBoard board) {}
    public static SudokuBoard parse(String text) {
        String s = text.replaceAll("\\s+" , "");
        if(s.length() != 81)
            throw new IllegalArgumentException("Puzzle must have exactly 81 characters, got "+ s.length());
        SudokuBoard board = new SudokuBoard();
        for(int i = 0; i < 81; i++){
            char ch = s.charAt(i);
            int v ;
            if(ch == '.')
                v = 0;
            else if(ch >= '0' && ch <= '9')
                v = ch - '0';
            else
                throw new IllegalArgumentException("Bad character '" + ch + "' at position " + i);
            board.set(i/9, i%9, v);
        }
        return board;
    }
    public static List<Puzzle> readPuzzles(Path file) throws IOException {
        List<Puzzle> result = new ArrayList<>();
        for(String line : Files.readAllLines(file)){
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#")) {
                continue;
            }
            int comma = t.indexOf(',');
            if (comma < 0) {
                throw new IllegalArgumentException("Bad line, expected label,81 chars: " + t);
            }
            String label = t.substring(0, comma).trim();
            SudokuBoard board = parse(t.substring(comma + 1));
            result.add(new Puzzle(label, board));
        }
        return result;
    }
    public static String category(String label) {
        int i = label.indexOf('_');
        if(i < 0){
            return label;
        }
        return label.substring(0, i);
    }
    public static String pretty(SudokuBoard board) {
        StringBuilder sb = new StringBuilder();
        for(int r = 0; r < 9; r++ ){
            if(r > 0 && r % 3 == 0){
                sb.append("------+-------+------\n");
            }
            for(int c = 0; c < 9; c++){
                if(c > 0 && c % 3 == 0){
                    sb.append("| ");
                }
                int v = board.get(r, c);
                if(v == 0){
                    sb.append(". ");
                }
                else {
                    sb.append(v).append(" ");
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }
    public static void writeBoard(Path file, SudokuBoard board) throws IOException {
        Files.writeString(file, pretty(board));
    }
}
