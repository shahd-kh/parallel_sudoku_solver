package sudoku.model;

import java.util.Arrays;

public class SudokuBoard {
    public static final int SIZE = 9;
    private final int[][] cells = new int[SIZE][SIZE];
    public int get(int row, int col){return cells[row][col];}
    public void set(int row, int col, int value) {
        if (row < 0 || row >= SIZE || col < 0 || col >= SIZE || value < 0 || value > 9) throw new IllegalArgumentException("bad input");
        cells[row][col] = value;
    }
    public boolean isEmpty(int row, int col){return get(row, col) == 0;}
    public boolean isValidMove(int row, int col, int value){
        if (value < 1 || value > 9)
            return false;
        for(int c =0; c < SIZE; c++){
            if(c!= col && cells[row][c] == value)
                return false;
        }
        for(int r =0; r < SIZE; r++){
            if(r != row && cells[r][col] == value)
                return false;
        }
        int br = row / 3 * 3;
        int bc = col / 3 * 3;
        for(int i = 0; i < 3; i++){
            for(int j = 0; j < 3; j++){
                int r = br + i;
                int c = bc + j;
                if((r != row || c != col) && cells[r][c] == value)
                    return false;
            }
        }
        return true;
    }
    public int candidatesMask(int row, int col){
        int mask = 0;
        for(int v = 0; v <= 9; v++){
            if(isValidMove(row, col, v)) mask |= (1 << v);
        }
        return mask;
    }
    public int countEmpty(){
        int count = 0;
        for(int r = 0 ; r < SIZE ; r++ ){
            for(int c = 0 ; c < SIZE ; c++){
                if (isEmpty(r,c)) count++;
            }
        }
        return count;
    }
    public boolean isConsistent(){
        for(int r = 0; r < SIZE ; r++){
            for(int c = 0; c < SIZE; c++){
                if(!isEmpty(r,c) && !isValidMove(r,c,cells[r][c]))
                    return false;
            }
        }
        return true;
    }
    public boolean isComplete() {
        return countEmpty() == 0 && isConsistent();
    }
    public SudokuBoard clone(){
        SudokuBoard b = new SudokuBoard();
        for(int r = 0; r < SIZE; r++){
            for(int c = 0; c < SIZE; c++){
                b.cells[r][c] = cells[r][c];
            }
        }
        return b;
    }
    @Override
    public boolean equals(Object o){
        if(!(o instanceof SudokuBoard))
            return false;
        return Arrays.deepEquals(cells, ((SudokuBoard) o).cells);
    }
    @Override
    public int hashCode(){
        return Arrays.deepHashCode(cells);
    }
    @Override
    public String toString(){
        StringBuilder sb = new StringBuilder();
        for(int r = 0; r < SIZE; r++){
            for(int c = 0; c < SIZE; c++){
                sb.append(cells[r][c]);
            }
        }
        return sb.toString();
    }
}
