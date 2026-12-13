
package sudoku.solver;

import sudoku.model.SudokuBoard;

/**
 * Validates Sudoku solutions and counts the number of solutions.
 */
public class SolverVerifier {

    /**
     * Checks whether a solution:
     * 1. Is complete.
     * 2. Preserves all original clues.
     * 3. Contains valid rows, columns and 3x3 boxes.
     */
    public static boolean isValidSolution(
            SudokuBoard original,
            SudokuBoard solution) {

        if (original == null || solution == null) {
            return false;
        }

        if (!SequentialSudokuSolver.isConsistent(original)) {
            return false;
        }

        if (!solution.isComplete()) {
            return false;
        }

        // Check that original clues are preserved.
        for (int r = 0; r < SudokuBoard.SIZE; r++) {
            for (int c = 0; c < SudokuBoard.SIZE; c++) {

                int originalValue = original.get(r, c);
                int solutionValue = solution.get(r, c);

                if (solutionValue < 1 ||
                    solutionValue > SudokuBoard.SIZE) {
                    return false;
                }

                if (originalValue != 0 &&
                    originalValue != solutionValue) {
                    return false;
                }
            }
        }

        // Check rows and columns.
        for (int i = 0; i < SudokuBoard.SIZE; i++) {

            boolean[] rowSeen = new boolean[10];
            boolean[] colSeen = new boolean[10];

            for (int j = 0; j < SudokuBoard.SIZE; j++) {

                int rowValue = solution.get(i, j);
                int colValue = solution.get(j, i);

                if (rowSeen[rowValue] || colSeen[colValue]) {
                    return false;
                }

                rowSeen[rowValue] = true;
                colSeen[colValue] = true;
            }
        }

        // Check 3x3 boxes.
        for (int boxRow = 0; boxRow < SudokuBoard.SIZE; boxRow += 3) {

            for (int boxCol = 0; boxCol < SudokuBoard.SIZE; boxCol += 3) {

                boolean[] seen = new boolean[10];

                for (int r = boxRow; r < boxRow + 3; r++) {

                    for (int c = boxCol; c < boxCol + 3; c++) {

                        int value = solution.get(r, c);

                        if (seen[value]) {
                            return false;
                        }

                        seen[value] = true;
                    }
                }
            }
        }

        return true;
    }

    /**
     * Counts the number of solutions, stopping at the given limit.
     *
     * For example, limit = 2 distinguishes:
     * 0 solutions, 1 solution, and 2 or more solutions.
     */
    public static int countSolutions(
            SudokuBoard puzzle, int limit) {

        if (puzzle == null || limit <= 0) {
            return 0;
        }

        if (!SequentialSudokuSolver.isConsistent(puzzle)) {
            return 0;
        }

        return countSolutionsRecursive(puzzle.clone(), limit);
    }

    private static int countSolutionsRecursive(
            SudokuBoard board, int limit) {

        if (limit <= 0) {
            return 0;
        }

        int bestRow = -1;
        int bestCol = -1;
        int bestMask = 0;
        int minCandidates = 10;

        // Minimum Remaining Values (MRV).
        // Choose the empty cell with the fewest candidates.
        for (int r = 0; r < SudokuBoard.SIZE; r++) {

            for (int c = 0; c < SudokuBoard.SIZE; c++) {

                if (board.isEmpty(r, c)) {

                    int mask = board.candidatesMask(r, c);
                    int count = Integer.bitCount(mask);

                    if (count == 0) {
                        return 0;
                    }

                    if (count < minCandidates) {

                        minCandidates = count;
                        bestRow = r;
                        bestCol = c;
                        bestMask = mask;
                    }
                }
            }
        }

        // No empty cells means one complete solution.
        if (bestRow == -1) {
            return 1;
        }

        int total = 0;

        for (int digit = 1;
             digit <= SudokuBoard.SIZE;
             digit++) {

            if ((bestMask & (1 << digit)) != 0) {

                board.set(bestRow, bestCol, digit);

                total += countSolutionsRecursive(
                        board, limit - total);

                // Restore board after exploring the branch.
                board.set(bestRow, bestCol, 0);

                if (total >= limit) {
                    return limit;
                }
            }
        }

        return total;
    }
}
