package sudoku.test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import sudoku.io.SudokuIO;
import sudoku.model.SudokuBoard;

public final class BoardAndIOTests {

    // ------------------------------------------------------------------
    // Puzzle data used by the tests. Same strings as puzzles/puzzles.txt.
    // ------------------------------------------------------------------

    private static final String EASY_1 =
            "530070000600195000098000060800060003400803001700020006060000280000419005000080079";

    /** The (unique) solution of EASY_1 - used to test isComplete() and candidatesMask(). */
    private static final String EASY_1_SOLVED =
            "534678912672195348198342567859761423426853791713924856961537284287419635345286179";

    /** Givens do not clash, but cell (0,8) needs a 9 while a 9 already sits below it in column 8. */
    private static final String UNSOLVABLE_1 =
            "123456780000000009000000000000000000000000000000000000000000000000000000000000000";

    private static final String EMPTY_CELLS = "0".repeat(81);

    private static final String[] CATEGORIES = {"easy", "medium", "hard", "unsolvable", "multi"};

    private BoardAndIOTests() {
        // test holder, not instantiated
    }

    /** Entry point so this file can be run on its own. */
    public static void main(String[] args) {
        runAll();
        System.exit(MiniTest.allPassed() ? 0 : 1);
    }

    /** Runs every check in this class. Called by {@link RunAllChecks}. */
    public static void runAll() {
        MiniTest.suite("P5 - Board: empty board and set/get");
        testEmptyBoard();
        testSetGetRoundTrip();
        testRejectsOutOfRangeValues();
        MiniTest.summary();

        MiniTest.suite("P5 - Board: isValidMove");
        testIsValidMove();
        MiniTest.summary();

        MiniTest.suite("P5 - Board: clone is a deep copy");
        testCloneIsDeepCopy();
        MiniTest.summary();

        MiniTest.suite("P5 - Board: candidatesMask");
        testCandidatesMask();
        MiniTest.summary();

        MiniTest.suite("P5 - Board: isConsistent and isComplete");
        testConsistency();
        MiniTest.summary();

        MiniTest.suite("P5 - IO: parse");
        testParse();
        MiniTest.summary();

        MiniTest.suite("P5 - IO: pretty");
        testPretty();
        MiniTest.summary();

        MiniTest.suite("P5 - IO: writeBoard");
        testWriteBoard();
        MiniTest.summary();

        MiniTest.suite("P5 - Puzzle file puzzles/puzzles.txt");
        testPuzzleFile();
        MiniTest.summary();
    }

    // ==================================================================
    // Board
    // ==================================================================

    private static void testEmptyBoard() {
        SudokuBoard board = new SudokuBoard();

        MiniTest.checkEquals("a new board has 81 empty cells", 81, board.countEmpty());

        boolean allEmpty = true;
        for (int r = 0; r < SudokuBoard.SIZE; r++) {
            for (int c = 0; c < SudokuBoard.SIZE; c++) {
                if (board.get(r, c) != 0 || !board.isEmpty(r, c)) {
                    allEmpty = false;
                }
            }
        }
        MiniTest.check("a new board: every cell is 0 and isEmpty() is true", allEmpty);
        MiniTest.check("a new board is consistent", board.isConsistent());
        MiniTest.check("a new board is not complete", !board.isComplete());
        MiniTest.checkEquals("a new board prints as 81 zeros", "0".repeat(81), board.toString());
    }

    private static void testSetGetRoundTrip() {
        SudokuBoard board = new SudokuBoard();

        board.set(0, 0, 5);
        MiniTest.checkEquals("set(0,0,5) then get(0,0) returns 5", 5, board.get(0, 0));
        MiniTest.check("a cell that was set is no longer empty", !board.isEmpty(0, 0));
        MiniTest.checkEquals("one filled cell leaves 80 empty", 80, board.countEmpty());

        board.set(8, 8, 9);
        board.set(4, 2, 7);
        MiniTest.checkEquals("set works in the last cell (8,8)", 9, board.get(8, 8));
        MiniTest.checkEquals("set works in a middle cell (4,2)", 7, board.get(4, 2));
        MiniTest.checkEquals("three filled cells leave 78 empty", 78, board.countEmpty());

        board.set(0, 0, 0);
        MiniTest.check("setting 0 clears the cell again", board.isEmpty(0, 0));
        MiniTest.checkEquals("clearing a cell brings countEmpty back to 79", 79, board.countEmpty());

        // set() must write to the cell it was given and nowhere else.
        SudokuBoard fresh = new SudokuBoard();
        fresh.set(3, 6, 4);
        MiniTest.checkEquals("set() changes only the target cell", 80, fresh.countEmpty());
        MiniTest.checkEquals("set() writes the right row", 4, fresh.get(3, 6));
        MiniTest.checkEquals("set() does not touch the cell to the left", 0, fresh.get(3, 5));
    }

    private static void testRejectsOutOfRangeValues() {
        SudokuBoard board = new SudokuBoard();

        MiniTest.checkThrows("set() rejects -1", IllegalArgumentException.class, () -> board.set(0, 0, -1));
        MiniTest.checkThrows("set() rejects 10", IllegalArgumentException.class, () -> board.set(0, 0, 10));
        MiniTest.checkThrows("set() rejects row 9", IllegalArgumentException.class, () -> board.set(9, 0, 1));
        MiniTest.checkThrows("set() rejects row -1", IllegalArgumentException.class, () -> board.set(-1, 0, 1));
        MiniTest.checkThrows("set() rejects column 9", IllegalArgumentException.class, () -> board.set(0, 9, 1));
        MiniTest.checkThrows("set() rejects column -1", IllegalArgumentException.class, () -> board.set(0, -1, 1));

        MiniTest.checkEquals("a rejected set() leaves the board empty", 81, board.countEmpty());
    }

    private static void testIsValidMove() {
        SudokuBoard board = new SudokuBoard();
        board.set(0, 0, 5);

        MiniTest.check("isValidMove rejects a digit already in the same row",
                !board.isValidMove(0, 8, 5));
        MiniTest.check("isValidMove rejects a digit already in the same column",
                !board.isValidMove(8, 0, 5));
        MiniTest.check("isValidMove rejects a digit already in the same 3x3 box",
                !board.isValidMove(2, 2, 5));
        MiniTest.check("isValidMove accepts a digit that clashes nowhere",
                board.isValidMove(4, 4, 5));
        MiniTest.check("isValidMove ignores the cell itself (a filled cell does not clash with its own value)",
                board.isValidMove(0, 0, 5));
        MiniTest.check("isValidMove rejects 0", !board.isValidMove(4, 4, 0));
        MiniTest.check("isValidMove rejects 10", !board.isValidMove(4, 4, 10));
        MiniTest.check("isValidMove rejects -3", !board.isValidMove(4, 4, -3));

        // On a real puzzle every given must be a legal move at its own cell.
        SudokuBoard puzzle = SudokuIO.parse(EASY_1);
        boolean everyGivenLegal = true;
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                int v = puzzle.get(r, c);
                if (v != 0 && !puzzle.isValidMove(r, c, v)) {
                    everyGivenLegal = false;
                }
            }
        }
        MiniTest.check("every given of easy_1 is a legal move at its own cell", everyGivenLegal);

        // (0,0) is a 5 in easy_1, so a 5 anywhere else in row 0 or column 0 must be refused.
        MiniTest.check("easy_1: 5 is refused in row 0", !puzzle.isValidMove(0, 3, 5));
        MiniTest.check("easy_1: 5 is refused in column 0", !puzzle.isValidMove(6, 0, 5));
        MiniTest.check("easy_1: 5 is allowed at its own cell", puzzle.isValidMove(0, 0, 5));

        // The box rule must look at the whole 3x3 box, not only the neighbouring cells.
        SudokuBoard box = SudokuIO.parse(gridOf(new int[][]{{0, 0, 4}}));
        MiniTest.check("the box check reaches the far corner of the box",
                !box.isValidMove(2, 2, 4));
        MiniTest.check("the box check does not leak into the next box",
                box.isValidMove(2, 3, 4));
    }

    private static void testCloneIsDeepCopy() {
        SudokuBoard original = SudokuIO.parse(EASY_1);
        SudokuBoard copy = original.clone();

        MiniTest.check("clone() returns a different object", original != copy);
        MiniTest.checkEquals("the clone is equal to the original", original, copy);
        MiniTest.checkEquals("the clone has the same hashCode", original.hashCode(), copy.hashCode());
        MiniTest.checkEquals("the clone has the same number of empty cells",
                original.countEmpty(), copy.countEmpty());

        // (0,2) and (0,3) are both empty in easy_1.
        copy.set(0, 2, 4);
        MiniTest.checkEquals("changing the clone does not change the original", 0, original.get(0, 2));

        original.set(0, 3, 1);
        MiniTest.checkEquals("changing the original does not change the clone", 0, copy.get(0, 3));

        MiniTest.check("after different edits the two boards are no longer equal",
                !original.equals(copy));

        SudokuBoard empty = new SudokuBoard();
        SudokuBoard emptyClone = empty.clone();
        emptyClone.set(7, 7, 3);
        MiniTest.checkEquals("writing to a clone of an empty board leaves the original empty",
                81, empty.countEmpty());
        MiniTest.checkEquals("the original cell is still 0 after the clone was edited",
                0, empty.get(7, 7));

        // Two clones of the same board must not share storage with each other either.
        SudokuBoard first = original.clone();
        SudokuBoard second = original.clone();
        first.set(1, 1, 9);
        MiniTest.checkEquals("two clones do not share storage", 0, second.get(1, 1));
    }

    private static void testCandidatesMask() {
        SudokuBoard empty = new SudokuBoard();
        MiniTest.checkEquals("on an empty board every cell allows 1..9 (mask 0x3FE)",
                0x3FE, empty.candidatesMask(4, 4));

        // easy_1, cell (0,2): row 0 already has 5,3,7 | column 2 already has 8 |
        // the 3x3 box already has 5,3,6,9,8 -> only 1, 2 and 4 are left, i.e. bits 1, 2 and 4.
        SudokuBoard puzzle = SudokuIO.parse(EASY_1);
        int mask = puzzle.candidatesMask(0, 2);
        MiniTest.checkEquals("candidatesMask of a crowded cell (easy_1 0,2) is exactly {1,2,4}",
                (1 << 1) | (1 << 2) | (1 << 4), mask);
        MiniTest.checkEquals("that crowded cell has 3 candidates", 3, Integer.bitCount(mask));

        // A cell that no digit fits into: unsolvable_1 needs a 9 at (0,8) but column 8 has one.
        SudokuBoard deadEnd = SudokuIO.parse(UNSOLVABLE_1);
        MiniTest.checkEquals("candidatesMask is 0 at a dead-end cell (unsolvable_1 0,8)",
                0, deadEnd.candidatesMask(0, 8));

        // A solved board with one cell cleared leaves exactly one candidate there.
        SudokuBoard solved = SudokuIO.parse(EASY_1_SOLVED);
        int digit = solved.get(4, 4);
        solved.set(4, 4, 0);
        MiniTest.checkEquals("one cleared cell on a solved board has exactly one candidate",
                1 << digit, solved.candidatesMask(4, 4));

        // Every candidate the mask offers must really be a legal move, and vice versa.
        boolean agreesWithIsValidMove = true;
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (!puzzle.isEmpty(r, c)) {
                    continue;
                }
                int m = puzzle.candidatesMask(r, c);
                for (int v = 1; v <= 9; v++) {
                    boolean inMask = (m & (1 << v)) != 0;
                    if (inMask != puzzle.isValidMove(r, c, v)) {
                        agreesWithIsValidMove = false;
                    }
                }
            }
        }
        MiniTest.check("candidatesMask agrees with isValidMove on every empty cell of easy_1",
                agreesWithIsValidMove);
    }

    private static void testConsistency() {
        MiniTest.check("isConsistent detects two equal digits in a row",
                !SudokuIO.parse(gridOf(new int[][]{{0, 0, 5}, {0, 8, 5}})).isConsistent());
        MiniTest.check("isConsistent detects two equal digits in a column",
                !SudokuIO.parse(gridOf(new int[][]{{0, 0, 5}, {8, 0, 5}})).isConsistent());
        MiniTest.check("isConsistent detects two equal digits in a 3x3 box",
                !SudokuIO.parse(gridOf(new int[][]{{0, 0, 5}, {2, 2, 5}})).isConsistent());
        MiniTest.check("isConsistent accepts a board with no clash",
                SudokuIO.parse(gridOf(new int[][]{{0, 0, 5}, {1, 1, 6}})).isConsistent());
        MiniTest.check("isConsistent accepts a real puzzle", SudokuIO.parse(EASY_1).isConsistent());
        MiniTest.check("isConsistent accepts unsolvable_1 (its givens do not clash, it just has no solution)",
                SudokuIO.parse(UNSOLVABLE_1).isConsistent());

        SudokuBoard solved = SudokuIO.parse(EASY_1_SOLVED);
        MiniTest.check("a solved board is consistent", solved.isConsistent());
        MiniTest.check("a solved board is complete", solved.isComplete());
        MiniTest.checkEquals("a solved board has no empty cell", 0, solved.countEmpty());

        MiniTest.check("a puzzle with empty cells is not complete",
                !SudokuIO.parse(EASY_1).isComplete());

        SudokuBoard oneCellMissing = SudokuIO.parse(EASY_1_SOLVED);
        oneCellMissing.set(4, 4, 0);
        MiniTest.check("a solved board with one cell cleared is consistent but not complete",
                oneCellMissing.isConsistent() && !oneCellMissing.isComplete());

        // Full but wrong: nine copies of 1..9. Every row is fine, the columns are not.
        String fullButWrong = "123456789".repeat(9);
        SudokuBoard wrong = SudokuIO.parse(fullButWrong);
        MiniTest.checkEquals("the full-but-wrong board has no empty cell", 0, wrong.countEmpty());
        MiniTest.check("isConsistent rejects a full board with clashing columns",
                !wrong.isConsistent());
        MiniTest.check("isComplete rejects a full but inconsistent board", !wrong.isComplete());
    }

    // ==================================================================
    // IO
    // ==================================================================

    private static void testParse() {
        SudokuBoard fromZeros = SudokuIO.parse(EMPTY_CELLS);
        SudokuBoard fromDots = SudokuIO.parse(".".repeat(81));

        MiniTest.checkEquals("parse accepts 81 zeros", 81, fromZeros.countEmpty());
        MiniTest.checkEquals("parse accepts 81 dots", 81, fromDots.countEmpty());
        MiniTest.checkEquals("'.' and '0' produce the same board", fromZeros, fromDots);
        MiniTest.checkEquals("an all-empty board equals a new board", new SudokuBoard(), fromDots);
        MiniTest.checkEquals("an all-empty board prints as 81 zeros", "0".repeat(81), fromDots.toString());

        SudokuBoard puzzle = SudokuIO.parse(EASY_1);
        MiniTest.checkEquals("parse keeps every given", EASY_1, puzzle.toString());
        MiniTest.checkEquals("parse reads the first cell", 5, puzzle.get(0, 0));
        MiniTest.checkEquals("parse reads the last cell", 9, puzzle.get(8, 8));
        MiniTest.checkEquals("parse leaves the blanks empty", 0, puzzle.get(0, 2));
        MiniTest.checkEquals("parse counts the empty cells of easy_1", 81 - 30, puzzle.countEmpty());

        // A puzzle split over several lines, with spaces, must read the same.
        String spaced = "5 3 0 0 7 0 0 0 0\n"
                + "6 0 0 1 9 5 0 0 0\n"
                + "0 9 8 0 0 0 0 6 0\n"
                + "8 0 0 0 6 0 0 0 3\n"
                + "4 0 0 8 0 3 0 0 1\n"
                + "7 0 0 0 2 0 0 0 6\n"
                + "0 6 0 0 0 0 2 8 0\n"
                + "0 0 0 4 1 9 0 0 5\n"
                + "0 0 0 0 8 0 0 7 9\n";
        MiniTest.checkEquals("parse ignores spaces and line breaks", puzzle, SudokuIO.parse(spaced));

        // Dots and digits mixed in one puzzle.
        String mixed = EASY_1.replace('0', '.');
        MiniTest.checkEquals("parse accepts a puzzle written with dots", puzzle, SudokuIO.parse(mixed));

        // parse -> toString -> parse must be stable (Part 1's definition of done).
        MiniTest.checkEquals("parse -> toString -> parse round-trips unchanged",
                EASY_1, SudokuIO.parse(SudokuIO.parse(EASY_1).toString()).toString());

        // Wrong input must be rejected, never silently accepted.
        MiniTest.checkThrows("parse rejects 80 cells", IllegalArgumentException.class,
                () -> SudokuIO.parse("0".repeat(80)));
        MiniTest.checkThrows("parse rejects 82 cells", IllegalArgumentException.class,
                () -> SudokuIO.parse("0".repeat(82)));
        MiniTest.checkThrows("parse rejects a bad character", IllegalArgumentException.class,
                () -> SudokuIO.parse("x".repeat(81)));
        MiniTest.checkThrows("parse rejects a letter mixed into an otherwise good puzzle",
                IllegalArgumentException.class,
                () -> SudokuIO.parse(EASY_1.substring(0, 80) + "a"));
        MiniTest.checkThrows("parse rejects the empty string", IllegalArgumentException.class,
                () -> SudokuIO.parse(""));
        MiniTest.checkThrows("parse rejects whitespace only", IllegalArgumentException.class,
                () -> SudokuIO.parse("   \n  "));
        MiniTest.checkThrowsAny("parse rejects null", () -> SudokuIO.parse(null));
    }

    private static void testPretty() {
        SudokuBoard puzzle = SudokuIO.parse(EASY_1);
        String pretty = SudokuIO.pretty(puzzle);

        List<String> rows = new ArrayList<>();
        int separators = 0;
        for (String line : pretty.split("\\R")) {
            if (line.trim().isEmpty()) {
                continue;
            }
            if (isBoardRow(line)) {
                rows.add(line);
            } else {
                separators++;
            }
        }

        MiniTest.checkEquals("pretty prints 9 board rows", 9, rows.size());
        // 2 separators = one between each pair of box rows; a style that also draws a top
        // and/or bottom border has 3 or 4. Anything else means the box rows are not separated.
        MiniTest.check("pretty separates the 3x3 box rows with separator lines",
                separators >= 2 && separators <= 4, "found " + separators + " separator lines");

        boolean shapeOk = true;
        boolean separatorsInsideRows = true;
        boolean columnsLineUp = true;
        String firstRowShape = null;
        StringBuilder digits = new StringBuilder();
        for (String row : rows) {
            String cells = cellsOf(row);
            if (cells.length() != 9) {
                shapeOk = false;
            }
            if (countChar(row, '|') < 2) {
                separatorsInsideRows = false;
            }
            String shape = pipePositions(row);
            if (firstRowShape == null) {
                firstRowShape = shape;
            } else if (!firstRowShape.equals(shape)) {
                columnsLineUp = false;
            }
            digits.append(cells);
        }
        MiniTest.check("every printed row shows 9 cells", shapeOk);
        MiniTest.check("every printed row has '|' between the 3x3 boxes", separatorsInsideRows);
        MiniTest.check("the box columns line up on every row", columnsLineUp);
        MiniTest.checkEquals("the printed cells are the board, row by row", EASY_1, digits.toString());

        // A solved board must print as nine rows of 1..9.
        String solvedPretty = SudokuIO.pretty(SudokuIO.parse(EASY_1_SOLVED));
        long solvedRows = solvedPretty.lines().filter(BoardAndIOTests::isBoardRow).count();
        MiniTest.checkEquals("pretty prints 9 rows for a solved board too", 9L, solvedRows);

        String emptyPretty = SudokuIO.pretty(new SudokuBoard());
        MiniTest.checkEquals("pretty prints 9 rows for an empty board",
                9L, emptyPretty.lines().filter(BoardAndIOTests::isBoardRow).count());
    }

    private static void testWriteBoard() {
        Path file = null;
        try {
            file = Files.createTempFile("sudoku-board-", ".txt");
            SudokuBoard puzzle = SudokuIO.parse(EASY_1);
            SudokuIO.writeBoard(file, puzzle);

            String written = Files.readString(file, StandardCharsets.UTF_8);
            MiniTest.check("writeBoard creates a file that is not empty", !written.isBlank());
            MiniTest.checkEquals("writeBoard writes the pretty form of the board",
                    normalize(SudokuIO.pretty(puzzle)), normalize(written));
            MiniTest.checkEquals("the written board still shows 9 rows",
                    9L, written.lines().filter(BoardAndIOTests::isBoardRow).count());

            // And the file must be readable back as a board.
            String cells = cellsOf(written);
            MiniTest.checkEquals("the written board holds the 81 cells of the puzzle",
                    EASY_1, cells);
        } catch (Exception e) {
            MiniTest.check("writeBoard writes a file", false, e.toString());
        } finally {
            try {
                if (file != null) {
                    Files.deleteIfExists(file);
                }
            } catch (Exception ignored) {
                // a leftover temp file is not a test failure
            }
        }
    }

    private static void testPuzzleFile() {
        Path file = findPuzzleFile();
        MiniTest.check("puzzles/puzzles.txt exists", file != null,
                "looked in puzzles/puzzles.txt, ../puzzles/puzzles.txt, ../../puzzles/puzzles.txt");
        if (file == null) {
            return;
        }

        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (Exception e) {
            MiniTest.check("puzzles/puzzles.txt can be read", false, e.toString());
            return;
        }

        int puzzleCount = 0;
        int easyMediumHard = 0;
        boolean everyLineParses = true;
        boolean everyGivenSetIsConsistent = true;
        boolean everyLabelUnique = true;
        boolean everyPuzzleHasBlanks = true;
        boolean everyEasyMediumHardHasEnoughGivens = true;
        Set<String> categories = new LinkedHashSet<>();
        Set<String> labels = new HashSet<>();
        Set<String> puzzleStrings = new HashSet<>();
        boolean noDuplicatePuzzles = true;
        String parseProblem = "";
        int lineNumber = 0;

        for (String raw : lines) {
            lineNumber++;
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            puzzleCount++;

            int comma = line.indexOf(',');
            if (comma <= 0) {
                everyLineParses = false;
                parseProblem = "line " + lineNumber + " has no label,cell separator";
                continue;
            }
            String label = line.substring(0, comma).trim();
            String cells = line.substring(comma + 1).trim();

            if (!labels.add(label)) {
                everyLabelUnique = false;
            }
            if (!puzzleStrings.add(cells)) {
                noDuplicatePuzzles = false;
            }

            int underscore = label.indexOf('_');
            String category = underscore > 0 ? label.substring(0, underscore) : "";
            categories.add(category);

            SudokuBoard board;
            try {
                board = SudokuIO.parse(cells);
            } catch (RuntimeException e) {
                everyLineParses = false;
                parseProblem = "line " + lineNumber + " (" + label + ") does not parse: " + e.getMessage();
                continue;
            }

            if (!board.isConsistent()) {
                everyGivenSetIsConsistent = false;
            }
            if (board.countEmpty() == 0) {
                everyPuzzleHasBlanks = false;
            }
            if (isEasyMediumHard(category)) {
                easyMediumHard++;
                if (81 - board.countEmpty() < 17) {
                    everyEasyMediumHardHasEnoughGivens = false;
                }
            }
        }

        MiniTest.check("the puzzle file contains at least one puzzle", puzzleCount > 0,
                "found " + puzzleCount);
        MiniTest.check("every puzzle line parses", everyLineParses, parseProblem);
        MiniTest.check("every puzzle label is unique", everyLabelUnique);
        MiniTest.check("no puzzle is listed twice", noDuplicatePuzzles);
        MiniTest.check("every puzzle's givens are consistent (no clash)", everyGivenSetIsConsistent);
        MiniTest.check("every puzzle still has empty cells to solve", everyPuzzleHasBlanks);

        for (String category : CATEGORIES) {
            MiniTest.check("the puzzle file has a '" + category + "' puzzle",
                    categories.contains(category), "categories found: " + categories);
        }
        boolean onlyKnownCategories = true;
        for (String category : categories) {
            if (!Arrays.asList(CATEGORIES).contains(category)) {
                onlyKnownCategories = false;
            }
        }
        MiniTest.check("every label starts with a known category", onlyKnownCategories,
                "categories found: " + categories);

        MiniTest.check("the puzzle file has at least 5 easy/medium/hard puzzles",
                easyMediumHard >= 5, "found " + easyMediumHard);
        MiniTest.check("every easy/medium/hard puzzle has at least 17 givens "
                        + "(17 is the minimum for a unique solution)",
                everyEasyMediumHardHasEnoughGivens);
    }

    // ==================================================================
    // small helpers
    // ==================================================================

    /** Builds an 81-character puzzle string from {row, col, value} triples. */
    private static String gridOf(int[][] givens) {
        char[] cells = new char[81];
        Arrays.fill(cells, '0');
        for (int[] given : givens) {
            cells[given[0] * 9 + given[1]] = (char) ('0' + given[2]);
        }
        return new String(cells);
    }

    /** True when the line is one of the nine board rows (it shows cells), not a separator. */
    private static boolean isBoardRow(String line) {
        for (char ch : line.toCharArray()) {
            if ((ch >= '0' && ch <= '9') || ch == '.') {
                return true;
            }
        }
        return false;
    }

    /** All cell characters of a printed row, with '.' read as 0. */
    private static String cellsOf(String text) {
        StringBuilder sb = new StringBuilder();
        for (char ch : text.toCharArray()) {
            if (ch >= '0' && ch <= '9') {
                sb.append(ch);
            } else if (ch == '.') {
                sb.append('0');
            }
        }
        return sb.toString();
    }

    /** Positions of the '|' characters in a printed row, so rows can be compared for alignment. */
    private static String pipePositions(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '|') {
                sb.append(i).append(',');
            }
        }
        return sb.toString();
    }

    private static int countChar(String text, char wanted) {
        int count = 0;
        for (char ch : text.toCharArray()) {
            if (ch == wanted) {
                count++;
            }
        }
        return count;
    }

    /** Makes two printouts comparable: no CR, no trailing spaces, no trailing blank lines. */
    private static String normalize(String text) {
        String[] lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            String stripped = line.stripTrailing();
            if (stripped.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(stripped);
        }
        return sb.toString();
    }

    private static boolean isEasyMediumHard(String category) {
        return "easy".equals(category) || "medium".equals(category) || "hard".equals(category);
    }

    /** Finds puzzles/puzzles.txt whether the tests are run from the project root or an IDE. */
    private static Path findPuzzleFile() {
        String override = System.getProperty("puzzles");
        if (override != null && !override.isBlank()) {
            Path path = Paths.get(override);
            return Files.isRegularFile(path) ? path : null;
        }
        String[] candidates = {
                "puzzles/puzzles.txt",
                "../puzzles/puzzles.txt",
                "../../puzzles/puzzles.txt",
                "sudoku-part5/puzzles/puzzles.txt"
        };
        for (String candidate : candidates) {
            Path path = Paths.get(candidate);
            if (Files.isRegularFile(path)) {
                return path;
            }
        }
        return null;
    }
}
