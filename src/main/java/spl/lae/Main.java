package spl.lae;
import java.io.IOException;

import parser.*;

public class Main {
    public static void main(String[] args) throws IOException {

        if (args.length != 3) {
            System.err.println("Usage: <num_threads> <input_file> <output_file> ");
            return;
        }
        if (Integer.parseInt(args[0]) <= 0) {
            System.err.println("Error: Number of threads must be a positive integer.");
            return;
        }

        int numThreads = Integer.parseInt(args[0]);
        String inputFilePath = args[1];
        String outputFilePath = args[2];
        LinearAlgebraEngine lae = null;
        try {
            InputParser parser = new InputParser();
            ComputationNode computationRoot = parser.parse(inputFilePath);

            lae = new LinearAlgebraEngine(numThreads);
            ComputationNode resultNode = lae.run(computationRoot);

            double[][] resultMatrix = resultNode.getMatrix();
            OutputWriter.write(resultMatrix, outputFilePath);

        } catch (Exception e) {
            OutputWriter.write(e.getMessage(), outputFilePath);
        } finally {
            if (lae != null){
                System.out.println(lae.getWorkerReport());
            }
        }
    }
}