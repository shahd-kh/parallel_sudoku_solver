package sudoku.experiment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import sudoku.io.SudokuIO;
import sudoku.model.SudokuBoard;
import sudoku.solver.ParallelSudokuSolver;
import sudoku.solver.SequentialSudokuSolver;
import sudoku.solver.SolverVerifier;
import sudoku.solver.SudokuSolver;

public class SudokuExperiment{
    private static final int WARMUP_RUNS=1;
    public static void main(String[] args) throws Exception{
        int runs=5;
        int forkDepth=2;
        if(args.length>=1){
            runs=Integer.parseInt(args[0]);
        }
        if(args.length>=2){
            forkDepth=Integer.parseInt(args[1]);
        }
        if(runs <1 || forkDepth<0){
            throw new IllegalArgumentException(
                "Runs must be >= 1 and forkDepth must be >= 0"
            );
        }
        Path puzzlePath=Path.of("puzzles/puzzles.txt");
        List<SudokuIO.Puzzle> puzzles=SudokuIO.readPuzzles(puzzlePath);
        Set<Integer> threadCounts= new LinkedHashSet<>();
        threadCounts.add(1);
        threadCounts.add(2);
        threadCounts.add(4);
        threadCounts.add(Runtime.getRuntime().availableProcessors());
        List<String> csvResults = new ArrayList<>();
        csvResults.add(
            "Puzzle,Category,Solver,Threads,ForkDepth,AverageTimeMs,Speedup,EfficiencyPercent,Valid"
        );
        System.out.println("==== Sudoku Benchmark ====");
        System.out.println("Runs: " + runs);
        System.out.println("Fork Depth: " + forkDepth);
        for(SudokuIO.Puzzle puzzle:puzzles){
            String label=puzzle.label();
            if(label.startsWith("unsolvable_")||(label.startsWith("multi_"))){
                continue;
            }
            SudokuBoard original=puzzle.board();
            String category=SudokuIO.category(label);
            System.out.println("\nPuzzle: " + label);
            double sequentialTime;
            try (SudokuSolver solver=new SequentialSudokuSolver()){
                for(int i=0;i<WARMUP_RUNS;i++){
                    Optional<SudokuBoard> result=solver.solve(original);
                     if(result.isEmpty() || !SolverVerifier.isValidSolution(original, result.get())){
                        throw new IllegalStateException(
                            "Invalid sequential warm-up solution " + label
                        );
                    }
                }
                long totalTime=0;
                for(int i=0;i<runs;i++){
                    long start=System.nanoTime();
                    Optional<SudokuBoard> result=solver.solve(original);
                    long end=System.nanoTime();
                    if(result.isEmpty() || !SolverVerifier.isValidSolution(original, result.get())){
                        throw new IllegalStateException(
                            "Invalid sequential solution " +label
                        );
                    }
                    totalTime +=(end - start);
                }
                sequentialTime=totalTime/(double) runs/1_000_000.0;
                System.out.printf("Sequential: %.4f ms%n",sequentialTime);
                csvResults.add(
                    label+","+category+",Sequential,1,"+forkDepth+","+sequentialTime+",1.0,100.0,true"
                );
            }
            for(int threads:threadCounts){
                try(SudokuSolver solver=new ParallelSudokuSolver(forkDepth,threads)){
                    for(int i=0;i<WARMUP_RUNS;i++){
                        Optional<SudokuBoard> result=solver.solve(original);
                        if(result.isEmpty() || !SolverVerifier.isValidSolution(original, result.get())){
                            throw new IllegalStateException(
                                "Invalid parallel warm-up solution " + label
                            );
                        }
                    }
                    long totalTime=0;
                    for(int i=0;i<runs;i++){
                        long start=System.nanoTime();
                        Optional<SudokuBoard> result=solver.solve(original);
                        long end=System.nanoTime();
                        if(result.isEmpty() || !SolverVerifier.isValidSolution(original, result.get())){
                            throw new IllegalStateException(
                                "Invalid parallel solution"+label
                            );
                        }
                        totalTime +=(end - start);
                    }
                    double parallelTime=totalTime/(double) runs/1_000_000.0;
                    double speedup=sequentialTime/parallelTime;
                    double efficiency=speedup/threads;
                    System.out.printf(
                        "Parallel (%d threads): %.4f ms | Speedup: %.2f | Efficiency: %.2f%%%n",
                        threads,
                        parallelTime,
                        speedup,
                        efficiency * 100
                    );
                    csvResults.add(
                        label+","+category+",Parallel,"
                        +threads+","+forkDepth+","
                        +parallelTime+","+speedup+","
                        +(efficiency * 100)+",true"
                    );
                }
            }
        }
        Files.write(
            Path.of("results.csv"),
            csvResults
        );
        System.out.print("\nResults saved to results.csv");
    }
}