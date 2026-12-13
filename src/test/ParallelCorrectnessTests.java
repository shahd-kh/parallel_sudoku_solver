package sudoku.test;

import sudoku.model.SudokuBoard;
import sudoku.io.SudokuIO;
import sudoku.solver.SearchState;
import sudoku.solver.SolverVerifier;
import sudoku.solver.SequentialSudokuSolver;
import sudoku.solver.ParallelSudokuSolver;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class ParallelCorrectnessTests {

    private static int passed = 0;
    private static int failed = 0;

    private static void test(String name, Runnable check) {

        try {

            check.run();

            System.out.println("PASS: " + name);
            passed++;

        } catch (Throwable e) {

            System.out.println("FAIL: " + name);
            System.out.println("Reason: " + e);

            failed++;
        }
    }

    private static void check(
            boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void runAll() {
        main(new String[0]);
    }

    public static void main(String[] args) {

        String easy =
            "530070000600195000098000060800060003400803001700020006060000280000419005000080079";

        String multi =
            "123456789000000000000000000000000000000000000000000000000000000000000000000000000";

        String solved =
            "534678912672195348198342567859761423426853791713924856961537284287419635345286179";

        SudokuBoard easyBoard = SudokuIO.parse(easy);
        SudokuBoard multiBoard = SudokuIO.parse(multi);
        SudokuBoard solvedBoard = SudokuIO.parse(solved);

        // TEST 1: First publish wins.
        test("SearchState - first publish wins", () -> {

            SearchState state = new SearchState();

            check(state.publish(solvedBoard),
                    "First publish should succeed");

            check(!state.publish(easyBoard),
                    "Second publish should fail");

            check(state.isFound(),
                    "Found flag should be true");

            check(state.getSolution().equals(solvedBoard),
                    "Stored solution is incorrect");
        });

        // TEST 2: Null publication is rejected.
        test("SearchState - rejects null solution", () -> {

            SearchState state = new SearchState();

            check(!state.publish(null),
                    "Null solution should not be published");

            check(!state.isFound(),
                    "State should remain empty");
        });

        // TEST 3: Defensive copy.
        test("SearchState - protects stored solution", () -> {

            SearchState state = new SearchState();

            state.publish(solvedBoard);

            SudokuBoard returned = state.getSolution();

            returned.set(0, 0, 1);

            check(state.getSolution().get(0, 0) == 5,
                    "Stored solution was modified externally");
        });

        // TEST 4: Concurrent publishing.
        test("SearchState - concurrent first publish", () -> {

            final int threadCount = 8;

            SearchState state = new SearchState();

            CountDownLatch ready =
                    new CountDownLatch(threadCount);

            CountDownLatch start =
                    new CountDownLatch(1);

            AtomicInteger successfulPublishes =
                    new AtomicInteger(0);

            AtomicReference<Throwable> threadError =
                    new AtomicReference<>(null);

            Thread[] threads = new Thread[threadCount];

            for (int i = 0; i < threadCount; i++) {

                threads[i] = new Thread(() -> {

                    ready.countDown();

                    try {

                        start.await();

                        if (state.publish(solvedBoard)) {
                            successfulPublishes.incrementAndGet();
                        }

                    } catch (Throwable e) {

                        threadError.compareAndSet(null, e);
                    }
                });

                threads[i].start();
            }

            try {

                ready.await();
                start.countDown();

                for (Thread thread : threads) {
                    thread.join();
                }

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();

                throw new AssertionError(
                        "Test interrupted", e);
            }

            check(threadError.get() == null,
                    "Thread execution failed");

            check(successfulPublishes.get() == 1,
                    "Exactly one thread must publish");

            check(state.isFound(),
                    "Solution should be available");
        });

        // TEST 5: Solution validation.
        test("Verifier - accepts valid solution", () -> {

            check(SolverVerifier.isValidSolution(
                    easyBoard, solvedBoard),
                    "Valid solution was rejected");
        });

        // TEST 6: Unique solution counting.
        test("Verifier - unique puzzle", () -> {

            check(SolverVerifier.countSolutions(
                    easyBoard, 2) == 1,
                    "Expected exactly one solution");
        });

        // TEST 7: Multiple solution counting.
        test("Verifier - multiple solutions", () -> {

            check(SolverVerifier.countSolutions(
                    multiBoard, 2) == 2,
                    "Expected at least two solutions");
        });

        // TEST 8: Invalid puzzle.
        test("Verifier - rejects inconsistent puzzle", () -> {

            SudokuBoard invalid = easyBoard.clone();

            invalid.set(0, 1, 5);

            check(!SolverVerifier.isValidSolution(
                    invalid, solvedBoard),
                    "Invalid original puzzle was accepted");

            check(SolverVerifier.countSolutions(
                    invalid, 2) == 0,
                    "Inconsistent puzzle should have zero solutions");
        });

        // TEST 9: Sequential solver correctness.
        test("Sequential solver returns valid solution", () -> {

            try (SequentialSudokuSolver sequential =
                    new SequentialSudokuSolver()) {

                SudokuBoard result =
                        sequential.solve(easyBoard).orElseThrow();

                check(SolverVerifier.isValidSolution(
                        easyBoard, result),
                        "Sequential result is invalid");
            }
        });

        // TEST 10: Parallel solver correctness.
        test("Parallel solver returns valid solution", () -> {

            try (ParallelSudokuSolver parallel =
                    new ParallelSudokuSolver(4, 2)) {

                SudokuBoard result =
                        parallel.solve(easyBoard).orElseThrow();

                check(SolverVerifier.isValidSolution(
                        easyBoard, result),
                        "Parallel result is invalid");
            }
        });

        // TEST 11: Sequential vs Parallel.
        test("Sequential and Parallel return same unique solution", () -> {

            try (
                SequentialSudokuSolver sequential =
                        new SequentialSudokuSolver();

                ParallelSudokuSolver parallel =
                        new ParallelSudokuSolver(4, 2)
            ) {

                SudokuBoard sequentialResult =
                        sequential.solve(easyBoard).orElseThrow();

                SudokuBoard parallelResult =
                        parallel.solve(easyBoard).orElseThrow();

                check(sequentialResult.equals(parallelResult),
                        "The unique solutions are different");
            }
        });

        // TEST 12: Parallel solver handles multiple solutions.
        test("Parallel solver handles multiple solutions", () -> {

            try (ParallelSudokuSolver parallel =
                    new ParallelSudokuSolver(4, 2)) {

                SudokuBoard result =
                        parallel.solve(multiBoard).orElseThrow();

                check(SolverVerifier.isValidSolution(
                        multiBoard, result),
                        "Returned solution is invalid");
            }
        });

        // TEST 13: Already solved board.
        test("Parallel solver handles completed board", () -> {

            try (ParallelSudokuSolver parallel =
                    new ParallelSudokuSolver(4, 2)) {

                SudokuBoard result =
                        parallel.solve(solvedBoard).orElseThrow();

                check(SolverVerifier.isValidSolution(
                        solvedBoard, result),
                        "Completed board result is invalid");
            }
        });

        // TEST 14: Original board preservation.
        test("Parallel solver preserves original board", () -> {

            SudokuBoard original = easyBoard.clone();

            try (ParallelSudokuSolver parallel =
                    new ParallelSudokuSolver(4, 2)) {

                parallel.solve(easyBoard).orElseThrow();

                check(easyBoard.equals(original),
                        "Original board was modified");
            }
        });

        // TEST 15: Stress test.
        test("Parallel solver - 300 repeated runs", () -> {

            try (ParallelSudokuSolver parallel =
                    new ParallelSudokuSolver(4, 2)) {

                for (int i = 0; i < 300; i++) {

                    SudokuBoard result =
                            parallel.solve(easyBoard).orElseThrow();

                    check(SolverVerifier.isValidSolution(
                            easyBoard, result),
                            "Invalid result at run " + i);
                }
            }
        });

        // TEST SUMMARY.
        System.out.println("\n========== TEST SUMMARY ==========");
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("Total: " + (passed + failed));
        System.out.println("==================================");

        if (failed > 0) {

            throw new AssertionError(
                    failed + " test(s) failed");
        }
    }
}

