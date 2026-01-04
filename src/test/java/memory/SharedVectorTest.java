package memory;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.concurrent.CountDownLatch;

public class SharedVectorTest {

    @Test
    void ctor_storesVectorAndOrientation() {
        double[] data = {1.0, 2.0, 3.0};
        SharedVector v = new SharedVector(data, VectorOrientation.ROW_MAJOR);

        assertEquals(3, v.length());
        assertEquals(VectorOrientation.ROW_MAJOR, v.getOrientation());
        assertEquals(2.0, v.get(1));
    }



    @Test
    void get_returnsCorrectValues() {
        SharedVector v = new SharedVector(new double[]{5.0, -1.0, 7.0}, VectorOrientation.ROW_MAJOR);

        assertEquals(5.0, v.get(0));
        assertEquals(-1.0, v.get(1));
        assertEquals(7.0, v.get(2));
    }

    @Test
    void get_outOfBounds_throws() {
        SharedVector v = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.ROW_MAJOR);

        assertThrows(ArrayIndexOutOfBoundsException.class, () -> v.get(-1));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> v.get(3));
    }



    @Test
    void transpose_flipsOrientation() {
        SharedVector v = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);

        v.transpose();
        assertEquals(VectorOrientation.COLUMN_MAJOR, v.getOrientation());

        v.transpose();
        assertEquals(VectorOrientation.ROW_MAJOR, v.getOrientation());
    }



    @Test
    void negate_invertsAllValues() {
        SharedVector v = new SharedVector(new double[]{1.0, -2.0, 3.0}, VectorOrientation.ROW_MAJOR);

        v.negate();

        assertEquals(-1.0, v.get(0));
        assertEquals(2.0, v.get(1));
        assertEquals(-3.0, v.get(2));
    }



    @Test
    void add_vectorToVector_correct() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.ROW_MAJOR);
        SharedVector b = new SharedVector(new double[]{10.0, 20.0, 30.0}, VectorOrientation.ROW_MAJOR);

        a.add(b);

        assertEquals(11.0, a.get(0));
        assertEquals(22.0, a.get(1));
        assertEquals(33.0, a.get(2));
    }

    @Test
    void add_self_addsToItself() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.ROW_MAJOR);

        a.add(a);

        assertEquals(2.0, a.get(0));
        assertEquals(4.0, a.get(1));
        assertEquals(6.0, a.get(2));
    }

    @Test
    void add_otherNull_throws() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);

        assertThrows(IllegalArgumentException.class, () -> a.add(null));
    }

    @Test
    void add_orientationMismatch_throws() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        SharedVector b = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.COLUMN_MAJOR);

        assertThrows(IllegalArgumentException.class, () -> a.add(b));
    }

    @Test
    void add_dimensionMismatch_throws() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        SharedVector b = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.ROW_MAJOR);

        assertThrows(IllegalArgumentException.class, () -> a.add(b));
    }



    @Test
    void dot_rowByColumn_correct() {
        SharedVector row = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.ROW_MAJOR);
        SharedVector col = new SharedVector(new double[]{4.0, 5.0, 6.0}, VectorOrientation.COLUMN_MAJOR);

        // 1*4 + 2*5 + 3*6 = 32
        assertEquals(32.0, row.dot(col));
    }

    @Test
    void dot_otherNull_throws() {
        SharedVector row = new SharedVector(new double[]{1.0}, VectorOrientation.ROW_MAJOR);
        assertThrows(IllegalArgumentException.class, () -> row.dot(null));
    }

    @Test
    void dot_self_throws() {
        SharedVector v = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        assertThrows(IllegalArgumentException.class, () -> v.dot(v));
    }

    @Test
    void dot_invalidOrientations_throws() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        SharedVector b = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);

        assertThrows(IllegalArgumentException.class, () -> a.dot(b));
    }

    @Test
    void dot_dimensionMismatch_throws() {
        SharedVector row = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        SharedVector col = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.COLUMN_MAJOR);

        assertThrows(IllegalArgumentException.class, () -> row.dot(col));
    }


    @Test
    void vecMatMul_correctResult() {
        // v = [1 2]
        SharedVector v = new SharedVector(
                new double[]{1.0, 2.0},
                VectorOrientation.ROW_MAJOR
        );

        // Matrix:
        // [ 3  4 ]
        // [ 5  6 ]
        SharedMatrix m = new SharedMatrix();
        m.loadColumnMajor(new double[][]{
                {3.0, 4.0},
                {5.0, 6.0}
        });

        // v * m = [1*3 + 2*5, 1*4 + 2*6] = [13, 16]
        v.vecMatMul(m);

        assertEquals(2, v.length());
        assertEquals(13.0, v.get(0));
        assertEquals(16.0, v.get(1));
    }

    @Test
    void vecMatMul_requiresRowMajorVector() {
        SharedVector v = new SharedVector(
                new double[]{1.0, 2.0},
                VectorOrientation.COLUMN_MAJOR
        );

        SharedMatrix m = new SharedMatrix(new double[][]{
                {1.0, 3.0},
                {2.0, 4.0}
        });

        assertThrows(IllegalArgumentException.class, () -> v.vecMatMul(m));
    }

    @Test
    void vecMatMul_nullMatrix_throws() {
        SharedVector v = new SharedVector(
                new double[]{1.0, 2.0},
                VectorOrientation.ROW_MAJOR
        );

        assertThrows(IllegalArgumentException.class, () -> v.vecMatMul(null));
    }

    @Test
    void vecMatMul_requiresColumnMajorMatrix() {
        SharedVector v = new SharedVector(
                new double[]{1.0, 2.0},
                VectorOrientation.ROW_MAJOR
        );

        SharedMatrix m = new SharedMatrix(new double[][]{
                {1.0, 2.0},
                {3.0, 4.0}
        });

        assertThrows(IllegalArgumentException.class, () -> v.vecMatMul(m));
    }

    @Test
    void vecMatMul_dimensionMismatch_throws() {
        // vector length = 2
        SharedVector v = new SharedVector(
                new double[]{1.0, 2.0},
                VectorOrientation.ROW_MAJOR
        );

        // columns of length 3 → mismatch
        SharedMatrix m = new SharedMatrix(new double[][]{
                {1.0, 2.0, 3.0},
                {4.0, 5.0, 6.0}
        });

        assertThrows(IllegalArgumentException.class, () -> v.vecMatMul(m));
    }





    @Test
    void concurrentReads_doNotDeadlock() throws InterruptedException {
        SharedVector v = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.ROW_MAJOR);

        int threads = 8;
        CountDownLatch done = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            new Thread(() -> {
                for (int j = 0; j < v.length(); j++) {
                    v.get(j);
                }
                done.countDown();
            }).start();
        }

        done.await(); // passes if no deadlock / crash
    }

    void concurrentWrites_doNotDeadlock() throws InterruptedException {
        SharedVector v = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.ROW_MAJOR);

        int threads = 8;
        CountDownLatch done = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            new Thread(() -> {
                v.negate();
                done.countDown();
            }).start();
        }

        done.await(); // passes if no deadlock / crash
    }
}
