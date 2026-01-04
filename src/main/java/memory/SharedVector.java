package memory;

import java.util.concurrent.locks.ReadWriteLock;

public class SharedVector {

    private double[] vector;
    private VectorOrientation orientation;
    private ReadWriteLock lock = new java.util.concurrent.locks.ReentrantReadWriteLock();

    public SharedVector(double[] vector, VectorOrientation orientation) {
        // TODO: store vector data and its orientation
        if (vector == null || orientation == null) {
            throw new IllegalArgumentException("Vector data and orientation cannot be null");
        }
        this.vector = vector;
        this.orientation = orientation;
    }

    public double get(int index) {
        // TODO: return element at index (read-locked)
        readLock();
        try {
            return vector[index];
        } finally {
            readUnlock();
        }
    }

    public int length() {
        // TODO: return vector length
        readLock();
        try {
            return vector.length;
        } finally {
            readUnlock();
        }
    }

    public VectorOrientation getOrientation() {
        // TODO: return vector orientation
        readLock();
        try {
            return orientation;
        } finally {
            readUnlock();
        }
    }

    public void writeLock() {
        // TODO: acquire write lock
        lock.writeLock().lock();
    }

    public void writeUnlock() {
        // TODO: release write lock
        lock.writeLock().unlock();
    }

    public void readLock() {
        // TODO: acquire read lock
        lock.readLock().lock();
    }

    public void readUnlock() {
        // TODO: release read lock
        lock.readLock().unlock();
    }

    public void transpose() {
        // TODO: transpose vector
        writeLock();
        try {
            if (this.orientation == VectorOrientation.ROW_MAJOR) {
                this.orientation = VectorOrientation.COLUMN_MAJOR;
            } else {
                this.orientation = VectorOrientation.ROW_MAJOR;
            }
        } finally {
            writeUnlock();
        }
    }

    public void add(SharedVector other) {
        // TODO: add two vectors
        if (other == null) {
            throw new IllegalArgumentException("Illegal operation: other vector is null");
        }
        if (this.orientation != other.orientation) {
            throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
        }
        if (this == other) {
            writeLock();
            try {
                for (int i = 0; i < this.vector.length; i++) {
                    this.vector[i] += this.vector[i];
                }
            } finally {
                writeUnlock();
            }
            return;
        }
        if (System.identityHashCode(this) < System.identityHashCode(other)) {
            this.writeLock();
            other.readLock();
            try {
                if (this.vector.length != other.vector.length) {
                    throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
                }
                for (int i = 0; i < this.vector.length; i++) {
                    this.vector[i] += other.vector[i];
                }
            } finally {
                other.readUnlock();
                this.writeUnlock();
            }
        } else {
            other.readLock();
            this.writeLock();
            try {
                if (this.vector.length != other.vector.length) {
                    throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
                }
                for (int i = 0; i < this.vector.length; i++) {
                    this.vector[i] += other.vector[i];
                }
            } finally {
                this.writeUnlock();
                other.readUnlock();
            }
        }
    }

    public void negate() {
        // TODO: negate vector
        writeLock();
        try {
            for (int i = 0; i < this.vector.length; i++) {
                this.vector[i] = -this.vector[i];
            }
        } finally {
            writeUnlock();
        }
    }

    public double dot(SharedVector other) {
        // TODO: compute dot product (row · column)
        if (other == null) {
            throw new IllegalArgumentException("Illegal operation: other vector is null");
        }
        if (this == other) { // special case for self-dot
            throw new IllegalArgumentException("Illegal operation: invalid orientations for dot product");
        }
        SharedVector first = this;
        SharedVector second = other;
        if (System.identityHashCode(this) > System.identityHashCode(other)) {
            first = other;
            second = this;
        }
        first.readLock();
        second.readLock();
        try {
            if (this.orientation != VectorOrientation.ROW_MAJOR ||
                    other.orientation != VectorOrientation.COLUMN_MAJOR) {
                throw new IllegalArgumentException("Illegal operation: invalid orientations for dot product");
            }
            if (this.vector.length != other.vector.length) {
                throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
            }
            double result = 0.0;
            for (int i = 0; i < this.vector.length; i++) {
                result += this.vector[i] * other.vector[i];
            }
            return result;
        } finally {
            second.readUnlock();
            first.readUnlock();
        }
    }

    //assumes the matrix is in column-major format
    public void vecMatMul(SharedMatrix matrix) {
        // TODO: compute row-vector × matrix
        if (this.orientation != VectorOrientation.ROW_MAJOR) {
            throw new IllegalArgumentException("Illegal operation: vector must be row-major for vec-mat multiplication");
        }
        if (matrix == null) {
            throw new IllegalArgumentException("Illegal operation: matrix is null");
        }
        if (matrix.getOrientation() != VectorOrientation.COLUMN_MAJOR) {
            throw new IllegalArgumentException("Illegal operation: matrix must be column-major for vec-mat multiplication");
        }
        int m = matrix.length();
        double[] result = new double[m];

        for (int j = 0; j < m; j++) {
            SharedVector colVec = matrix.get(j);
            result[j] = this.dot(colVec);
        }
        writeLock();
        try {
            this.vector = result;
        } finally {
            writeUnlock();
        }
    }
}
