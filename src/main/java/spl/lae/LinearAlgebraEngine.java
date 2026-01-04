package spl.lae;

import parser.*;
import memory.*;
import scheduling.*;

import java.util.List;

public class LinearAlgebraEngine {

    private SharedMatrix leftMatrix = new SharedMatrix();
    private SharedMatrix rightMatrix = new SharedMatrix();
    private TiredExecutor executor;

    public LinearAlgebraEngine(int numThreads) {
        // TODO: create executor with given thread count
        this.executor = new TiredExecutor(numThreads);
    }

    public ComputationNode run(ComputationNode computationRoot) {
        // TODO: resolve computation tree step by step until final matrix is produced
        computationRoot.associativeNesting();

        try {
            while (true) {
                ComputationNode resolvableNode = computationRoot.findResolvable();
                if (resolvableNode == null) {
                    return computationRoot;
                }
                loadAndCompute(resolvableNode);
            }
        } finally {
            try {
                executor.shutdown();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Executor shutdown interrupted", e);
            }
        }
    }

    public void loadAndCompute(ComputationNode node) {
        // TODO: load operand matrices
        // TODO: create compute tasks & submit tasks to executor
        List<ComputationNode> children = node.getChildren();
        double[][] leftChildMatrix = children.get(0).getMatrix();
        double[][] rightChildMatrix;
        leftMatrix.loadRowMajor(leftChildMatrix);
        switch (node.getNodeType()) {
            case ADD:
                if (children.size() != 2) {
                    throw new IllegalArgumentException("Illegal operation: binary operator expects at least two operands");
                }
                rightChildMatrix = children.get(1).getMatrix();
                if (leftChildMatrix.length != rightChildMatrix.length ||
                    leftChildMatrix[0].length != rightChildMatrix[0].length) {  // dimension check
                    throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
                }
                rightMatrix.loadRowMajor(rightChildMatrix);
                executor.submitAll(createAddTasks());
                break;
            case MULTIPLY:
                if (children.size() != 2) {
                    throw new IllegalArgumentException("Illegal operation: binary operator expects at least two operands");
                }
                rightChildMatrix = children.get(1).getMatrix();
                if (leftChildMatrix[0].length != rightChildMatrix.length) {  // dimension check
                    throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
                }
                rightMatrix.loadColumnMajor(rightChildMatrix);
                executor.submitAll(createMultiplyTasks());
                break;
            case NEGATE:
                if (children.size() != 1) {
                    throw new IllegalArgumentException("Illegal operation: unary operator expects exactly one operand");
                }
                executor.submitAll(createNegateTasks());
                break;
            case TRANSPOSE:
                if (children.size() != 1) {
                    throw new IllegalArgumentException("Illegal operation: unary operator expects exactly one operand");
                }
                executor.submitAll(createTransposeTasks());
                break;
            default:
                throw new IllegalArgumentException("Unsupported operation: " + node.getNodeType());
        }
        node.resolve(leftMatrix.readRowMajor());
    }

    public List<Runnable> createAddTasks() {
        // TODO: return tasks that perform row-wise addition
        List<Runnable> tasks = new java.util.ArrayList<>();
        int numRows = leftMatrix.length();
        for (int i = 0; i < numRows; i++) {
            final int rowIndex = i;
            tasks.add(() -> {
                SharedVector leftRow = leftMatrix.get(rowIndex);
                SharedVector rightRow = rightMatrix.get(rowIndex);
                leftRow.add(rightRow);
            });
        }
        return tasks;
    }

    public List<Runnable> createMultiplyTasks() {
        // TODO: return tasks that perform row × matrix multiplication
        List<Runnable> tasks = new java.util.ArrayList<>();
        int numRows = leftMatrix.length();
        for (int i = 0; i < numRows; i++) {
            final int rowIndex = i;
            tasks.add(() -> {
                SharedVector leftRow = leftMatrix.get(rowIndex);
                leftRow.vecMatMul(rightMatrix);
            });
        }
        return tasks;
    }

    public List<Runnable> createNegateTasks() {
        // TODO: return tasks that negate rows
        List<Runnable> tasks = new java.util.ArrayList<>();
        int numRows = leftMatrix.length();
        for (int i = 0; i < numRows; i++) {
            final int rowIndex = i;
            tasks.add(() -> {
                SharedVector row = leftMatrix.get(rowIndex);
                row.negate();
            });
        }
        return tasks;
    }

    public List<Runnable> createTransposeTasks() {
        // TODO: return tasks that transpose rows
        List<Runnable> tasks = new java.util.ArrayList<>();
        int numRows = leftMatrix.length();
        for (int i = 0; i < numRows; i++) {
            final int rowIndex = i;
            tasks.add(() -> {
                SharedVector row = leftMatrix.get(rowIndex);
                row.transpose();
            });
        }
        return tasks;
    }

    public String getWorkerReport() {
        // TODO: return summary of worker activity
        return executor.getWorkerReport();
    }
}
