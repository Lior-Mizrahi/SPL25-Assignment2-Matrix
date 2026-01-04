package spl.lae;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import parser.ComputationNode;
import parser.ComputationNodeType;

import java.util.List;

public class LinearAlgebraEngineTest {

    @Test
    void loadAndCompute_add_correct() {
        LinearAlgebraEngine e = new LinearAlgebraEngine(2);

        ComputationNode add = new ComputationNode(
                ComputationNodeType.ADD,
                List.of(
                        new ComputationNode(new double[][]{{1,2},{3,4}}),
                        new ComputationNode(new double[][]{{10,20},{30,40}})
                )
        );

        e.loadAndCompute(add);

        assertMatrixEquals(new double[][]{{11,22},{33,44}}, add.getMatrix());
    }

    @Test
    void loadAndCompute_multiply_correct() {
        LinearAlgebraEngine e = new LinearAlgebraEngine(2);

        double[][] A = {{1,2,3},{4,5,6}};          // 2x3
        double[][] B = {{7,8},{9,10},{11,12}};     // 3x2
        // A*B = [[58,64],[139,154]]
        ComputationNode mul = new ComputationNode(
                ComputationNodeType.MULTIPLY,
                List.of(new ComputationNode(A), new ComputationNode(B))
        );

        e.loadAndCompute(mul);

        assertMatrixEquals(new double[][]{{58,64},{139,154}}, mul.getMatrix());
    }

    @Test
    void loadAndCompute_negate_correct() {
        LinearAlgebraEngine e = new LinearAlgebraEngine(2);

        ComputationNode neg = new ComputationNode(
                ComputationNodeType.NEGATE,
                List.of(new ComputationNode(new double[][]{{1,-2},{-124,4}}))
        );

        e.loadAndCompute(neg);

        assertMatrixEquals(new double[][]{{-1,2},{124,-4}}, neg.getMatrix());
    }

    @Test
    void loadAndCompute_transpose_correct() {
        LinearAlgebraEngine e = new LinearAlgebraEngine(2);

        ComputationNode tr = new ComputationNode(
                ComputationNodeType.TRANSPOSE,
                List.of(new ComputationNode(new double[][]{{1,2,3},{4,5,6}}))
        );

        e.loadAndCompute(tr);

        assertMatrixEquals(new double[][]{{1,4},{2,5},{3,6}}, tr.getMatrix());
    }

    @Test
    void loadAndCompute_add_dimensionMismatch_throws() {
        LinearAlgebraEngine e = new LinearAlgebraEngine(1);

        ComputationNode add = new ComputationNode(
                ComputationNodeType.ADD,
                List.of(
                        new ComputationNode(new double[][]{{1,2,3}}),        // 1x3
                        new ComputationNode(new double[][]{{1,2},{3,4}})     // 2x2
                )
        );

        assertThrows(IllegalArgumentException.class, () -> e.loadAndCompute(add));
    }

    @Test
    void loadAndCompute_multiply_dimensionMismatch_throws() {
        LinearAlgebraEngine e = new LinearAlgebraEngine(1);

        ComputationNode mul = new ComputationNode(
                ComputationNodeType.MULTIPLY,
                List.of(
                        new ComputationNode(new double[][]{{1,2,3}}),        // 1x3
                        new ComputationNode(new double[][]{{1,2},{3,4}})     // 2x2 (inner mismatch)
                )
        );

        assertThrows(IllegalArgumentException.class, () -> e.loadAndCompute(mul));
    }

    @Test
    void run_resolvesTree_addOfNegate() {
        LinearAlgebraEngine e = new LinearAlgebraEngine(2);

        // A + (-(B))
        ComputationNode root = new ComputationNode(
                ComputationNodeType.ADD,
                List.of(
                        new ComputationNode(new double[][]{{1,2},{3,4}}),
                        new ComputationNode(
                                ComputationNodeType.NEGATE,
                                List.of(new ComputationNode(new double[][]{{10,20},{30,40}}))
                        )
                )
        );

        ComputationNode result = e.run(root);

        assertEquals(ComputationNodeType.MATRIX, result.getNodeType());
        assertMatrixEquals(new double[][]{{-9,-18},{-27,-36}}, result.getMatrix());
    }

    @Test
    void loadAndCompute_negateWithMoreThanOneChild_throws() {
        LinearAlgebraEngine e = new LinearAlgebraEngine(1);

        ComputationNode badNegate = new ComputationNode(
                ComputationNodeType.NEGATE,
                List.of(
                        new ComputationNode(new double[][]{{1}}),
                        new ComputationNode(new double[][]{{2}})
                )
        );

        assertThrows(IllegalArgumentException.class,
                () -> e.loadAndCompute(badNegate));
    }

    @Test
    void loadAndCompute_transposeWithMoreThanOneChild_throws() {
        LinearAlgebraEngine e = new LinearAlgebraEngine(1);

        ComputationNode badTranspose = new ComputationNode(
                ComputationNodeType.TRANSPOSE,
                List.of(
                        new ComputationNode(new double[][]{{1,2}}),
                        new ComputationNode(new double[][]{{3,4}})
                )
        );

        assertThrows(IllegalArgumentException.class,
                () -> e.loadAndCompute(badTranspose));
    }


    // ---- helper ----
    private static void assertMatrixEquals(double[][] expected, double[][] actual) {
        assertEquals(expected.length, actual.length, "row count mismatch");
        for (int i = 0; i < expected.length; i++) {
            assertArrayEquals(expected[i], actual[i], "row " + i + " mismatch");
        }
    }
}
