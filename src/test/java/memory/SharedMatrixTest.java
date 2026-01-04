package memory;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class SharedMatrixTest {

    @Test
    void emptyCtor_isEmpty_andDefaultOrientationRowMajor() {
        SharedMatrix m = new SharedMatrix();

        assertEquals(0, m.length());
        assertEquals(VectorOrientation.ROW_MAJOR, m.getOrientation());
        assertArrayEquals(new double[0][0], m.readRowMajor());
    }

    @Test
    void ctorFromMatrix_buildsRowMajorVectors_andReadRowMajorMatches() {
        double[][] a = {
                {1.0, 2.0, 3.0},
                {4.0, 5.0, 6.0}
        };

        SharedMatrix m = new SharedMatrix(a);

        assertEquals(2, m.length());
        assertEquals(VectorOrientation.ROW_MAJOR, m.getOrientation());

        // spot-check underlying vectors are rows
        assertEquals(VectorOrientation.ROW_MAJOR, m.get(0).getOrientation());
        assertEquals(3, m.get(0).length());
        assertEquals(1.0, m.get(0).get(0));
        assertEquals(6.0, m.get(1).get(2));

        assertMatrixEquals(a, m.readRowMajor());
    }

    @Test
    void loadRowMajor_replacesContent() {
        SharedMatrix m = new SharedMatrix(new double[][]{
                {1.0, 2.0, 3.0},
                {4.0, 5.0, 6.0}
        });

        double[][] b = {
                {7.0, 8.0},
                {9.0, 10.0}
        };

        m.loadRowMajor(b);

        assertEquals(2, m.length());
        assertEquals(VectorOrientation.ROW_MAJOR, m.getOrientation());
        assertMatrixEquals(b, m.readRowMajor());
    }

    @Test
    void loadColumnMajor_storesColumns_andReadRowMajorStillReturnsNormalMatrix() {
        // original matrix a:
        // [ 1 2 3 ]
        // [ 4 5 6 ]
        double[][] a = {
                {1.0, 2.0, 3.0},
                {4.0, 5.0, 6.0}
        };

        SharedMatrix m = new SharedMatrix();
        m.loadColumnMajor(a);

        // now internal vectors represent columns
        assertEquals(3, m.length());
        assertEquals(VectorOrientation.COLUMN_MAJOR, m.getOrientation());

        // spot-check first column is [1,4]
        SharedVector col0 = m.get(0);
        assertEquals(VectorOrientation.COLUMN_MAJOR, col0.getOrientation());
        assertEquals(2, col0.length());
        assertEquals(1.0, col0.get(0));
        assertEquals(4.0, col0.get(1));

        // readRowMajor must reconstruct original
        assertMatrixEquals(a, m.readRowMajor());
    }

    @Test
    void get_outOfBounds_throws() {
        SharedMatrix m = new SharedMatrix(new double[][]{{1.0, 2.0}});

        assertThrows(ArrayIndexOutOfBoundsException.class, () -> m.get(-1));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> m.get(1));
    }

    // -------- helper --------
    private static void assertMatrixEquals(double[][] expected, double[][] actual) {
        assertEquals(expected.length, actual.length, "row count mismatch");
        for (int i = 0; i < expected.length; i++) {
            assertArrayEquals(expected[i], actual[i], "row " + i + " mismatch");
        }
    }

}
