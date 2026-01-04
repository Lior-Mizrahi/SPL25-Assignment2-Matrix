package memory;

public class SharedMatrix {

    private volatile SharedVector[] vectors = {}; // underlying vectors

    public SharedMatrix() {
        // TODO: initialize empty matrix
        this.vectors = new SharedVector[0];
    }

    public SharedMatrix(double[][] matrix) {
        // TODO: construct matrix as row-major SharedVectors
        int rows = matrix.length;
        int cols = matrix[0].length;

        SharedVector[] newVecs = new SharedVector[rows];
        for (int i = 0; i < rows; i++) {
            double [] rowCopy = new double[cols];
            System.arraycopy(matrix[i], 0, rowCopy, 0, cols);
            newVecs[i] = new SharedVector(rowCopy, VectorOrientation.ROW_MAJOR);
        }
        this.vectors = newVecs;
    }

    public void loadRowMajor(double[][] matrix) {
        // TODO: replace internal data with new row-major matrix
        SharedVector[] oldVectors = this.vectors; // keep reference to old vectors for unlocking later

        if (oldVectors.length > 0) {
            acquireAllVectorWriteLocks(oldVectors);
        }
        try {
            int rows = matrix.length;
            int cols = matrix[0].length;

            SharedVector[] newVecs = new SharedVector[rows];
            for (int i = 0; i < rows; i++) {
                double [] rowCopy = new double[cols];
                System.arraycopy(matrix[i], 0, rowCopy, 0, cols);
                newVecs[i] = new SharedVector(rowCopy, VectorOrientation.ROW_MAJOR);
            }
            this.vectors = newVecs;
        } finally {
            if (oldVectors.length > 0) {
                releaseAllVectorWriteLocks(oldVectors);
            }
        }
    }

    public void loadColumnMajor(double[][] matrix) {
        // TODO: replace internal data with new column-major matrix
        SharedVector[] oldVectors = this.vectors; // keep reference to old vectors for unlocking later

        if (oldVectors.length > 0) {
            acquireAllVectorWriteLocks(oldVectors);
        }
        try {
            int rows = matrix.length;
            int cols = matrix[0].length;

            SharedVector[] newVecs = new SharedVector[cols];
            for (int j = 0; j < cols; j++) {
                double [] col = new double[rows];
                for (int i = 0; i < rows; i++) {
                    col[i] = matrix[i][j];
                }
                newVecs[j] = new SharedVector(col, VectorOrientation.COLUMN_MAJOR);
            }
            this.vectors = newVecs;
        } finally {
            if (oldVectors.length > 0) {
                releaseAllVectorWriteLocks(oldVectors);
            }
        }
    }

    public double[][] readRowMajor() {
        if (this.vectors.length == 0) return new double[0][0];

        acquireAllVectorReadLocks(this.vectors);
        try {
            if (this.vectors[0].getOrientation() == VectorOrientation.ROW_MAJOR) {
                int rows = this.vectors.length;
                int cols = this.vectors[0].length();
                double[][] result = new double[rows][cols];

                for (int i = 0; i < rows; i++) {
                    SharedVector vec = this.vectors[i];
                    for (int j = 0; j < cols; j++) {
                        result[i][j] = vec.get(j);
                    }
                }
                return result;
            } else {
                int cols = this.vectors.length;
                int rows = this.vectors[0].length();
                double[][] result = new double[rows][cols];

                for (int j = 0; j < cols; j++) {
                    SharedVector vec = this.vectors[j];
                    for (int i = 0; i < rows; i++) {
                        result[i][j] = vec.get(i);
                    }
                }
                return result;
            }
        } finally {
            releaseAllVectorReadLocks(this.vectors);
        }
    }


    public SharedVector get(int index) {
        // TODO: return vector at index
        return vectors[index];
    }

    public int length() {
        // TODO: return number of stored vectors
        return vectors.length;
    }

    public VectorOrientation getOrientation() {
        // TODO: return orientation
        if (vectors.length == 0) {
            return VectorOrientation.ROW_MAJOR; // default for empty matrix
        }
        return vectors[0].getOrientation();
    }

    private void acquireAllVectorReadLocks(SharedVector[] vecs) {
        // TODO: acquire read lock for each vector
        SharedVector[] ordered = sortedById(vecs);
        for (SharedVector v : ordered) v.readLock();
    }

    private void releaseAllVectorReadLocks(SharedVector[] vecs) {
        // TODO: release read locks
        SharedVector[] ordered = sortedById(vecs);
        for (int i = ordered.length - 1; i >= 0; i--) ordered[i].readUnlock();
    }

    private void acquireAllVectorWriteLocks(SharedVector[] vecs) {
        // TODO: acquire write lock for each vector
        SharedVector[] ordered = sortedById(vecs);
        for (SharedVector v : ordered) v.writeLock();
    }

    private void releaseAllVectorWriteLocks(SharedVector[] vecs) {
        // TODO: release write locks
        SharedVector[] ordered = sortedById(vecs);
        for (int i = ordered.length - 1; i >= 0; i--) ordered[i].writeUnlock();
    }

    // helper to sort vectors by identity hash code to avoid deadlocks
    private SharedVector[] sortedById(SharedVector[] vecs) {
        SharedVector[] copy = vecs.clone();
        java.util.Arrays.sort(copy, java.util.Comparator.comparingInt(System::identityHashCode));
        return copy;
    }
}
