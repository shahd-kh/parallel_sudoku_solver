package sudoku.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class RunAllChecks {

   
    private static final String[] SUITES = {
            "sudoku.test.BoardAndIOTests",          // Part 5
            "sudoku.test.SequentialSolverTests",    // Part 2
            "sudoku.test.ParallelCorrectnessTests", // Part 4
            "sudoku.test.GeneratorTests"            // Bonus
    };

    private RunAllChecks() {
        // entry point only
    }

    public static void main(String[] args) {
        System.out.println("=== Parallel Sudoku - running all checks ===");
        System.out.println("java " + System.getProperty("java.version")
                + " | cores " + Runtime.getRuntime().availableProcessors()
                + " | working dir " + System.getProperty("user.dir"));
        System.out.println("Puzzles file: puzzles/puzzles.txt (relative to the project root)");

        int ran = 0;
        for (String suite : SUITES) {
            Class<?> testClass;
            try {
                testClass = Class.forName(suite);
            } catch (ClassNotFoundException e) {
                System.out.println();
                System.out.println("[skip] " + suite + " - not in this branch yet");
                continue;
            }

            Method runAll;
            try {
                runAll = testClass.getMethod("runAll");
            } catch (NoSuchMethodException e) {
                System.out.println();
                System.out.println("[skip] " + suite + " - no public static void runAll()");
                continue;
            }

            ran++;
            try {
                runAll.invoke(null);
            } catch (InvocationTargetException e) {
                System.out.println("FAIL [" + MiniTest.PART + "] " + suite + " crashed:");
                e.getTargetException().printStackTrace(System.out);
            } catch (IllegalAccessException e) {
                System.out.println("FAIL [" + MiniTest.PART + "] " + suite + " is not accessible: " + e);
            }
        }

        int passed = MiniTest.passedCount();
        int failed = MiniTest.failedCount();

        System.out.println();
        System.out.println("=== result: " + passed + " passed, " + failed + " failed, "
                + ran + " test class(es) run ===");
        if (ran == 0) {
            System.out.println("Nothing was run - check the class names in RunAllChecks.SUITES.");
        }
        System.out.println(MiniTest.allPassed() && ran > 0 ? "ALL CHECKS PASSED" : "SOME CHECKS FAILED");
        System.exit(MiniTest.allPassed() && ran > 0 ? 0 : 1);
    }
}
