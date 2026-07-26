package net.murat.math;

import net.murat.math.Ray;

/**
 * Represents a 3x3 matrix for linear transformations in 3D space.
 * Fully optimized to run garbage-free in high-performance graphic loops by using a flat 1D array.
 * 
 * PART 1 of 2: Constructors, Getters/Setters, Multiplications, and Determinant.
 */
public class Matrix3 {
  // Performance Update: Uses a flat 1D array to completely eliminate nested 2D array allocation overhead.
  private final double[] m;
  
  /**
   * Constructs an identity Matrix3.
   */
  public Matrix3() {
    m = new double[9];
    m[0] = 1.0; m[1] = 0.0; m[2] = 0.0;
    m[3] = 0.0; m[4] = 1.0; m[5] = 0.0;
    m[6] = 0.0; m[7] = 0.0; m[8] = 1.0;
  }
  
  /**
   * Constructs a Matrix3 with the specified elements.
   */
  public Matrix3(double m00, double m01, double m02,
    double m10, double m11, double m12,
    double m20, double m21, double m22) {
    m = new double[9];
    this.m[0] = m00; this.m[1] = m01; this.m[2] = m02;
    this.m[3] = m10; this.m[4] = m11; this.m[5] = m12;
    this.m[6] = m20; this.m[7] = m21; this.m[8] = m22;
  }
  
  /**
   * Constructs a new Matrix3 by copying an existing matrix.
   * @param other The Matrix3 object to copy.
   */
  public Matrix3(Matrix3 other) {
    m = new double[9];
    System.arraycopy(other.m, 0, this.m, 0, 9);
  }
  
  /**
   * PERFORMANCE METHOD: Updates the components of this matrix instance without new allocations.
   * @return This matrix instance for method chaining.
   */
  public Matrix3 set(double m00, double m01, double m02,
                     double m10, double m11, double m12,
                     double m20, double m21, double m22) {
    this.m[0] = m00; this.m[1] = m01; this.m[2] = m02;
    this.m[3] = m10; this.m[4] = m11; this.m[5] = m12;
    this.m[6] = m20; this.m[7] = m21; this.m[8] = m22;
    return this;
  }

  /**
   * PERFORMANCE METHOD: Copies values from another Matrix3 instance without new allocations.
   * @return This matrix instance for method chaining.
   */
  public Matrix3 set(Matrix3 other) {
    System.arraycopy(other.m, 0, this.m, 0, 9);
    return this;
  }

  /**
   * Provides access to a specific element of the matrix.
   * @param row The row index (0-2).
   * @param col The column index (0-2).
   * @return The matrix element at the specified position.
   * @throws IndexOutOfBoundsException If the row or column index is invalid.
   */
  public double get(int row, int col) {
    if (row < 0 || row >= 3 || col < 0 || col >= 3) {
      throw new IndexOutOfBoundsException("Matrix3 indices out of bounds: [" + row + "][" + col + "]");
    }
    return m[row * 3 + col];
  }
  
  /**
   * Multiplies this matrix by another matrix.
   * @deprecated Causes memory allocation. Use multiplyLocal for performance-critical segments.
   * @param other The other Matrix3 to multiply with.
   * @return The resulting Matrix3.
   */
  public Matrix3 multiply(Matrix3 other) {
    Matrix3 result = new Matrix3();
    for (int i = 0; i < 3; i++) {
      for (int j = 0; j < 3; j++) {
        double sum = 0;
        for (int k = 0; k < 3; k++) {
          sum += this.m[i * 3 + k] * other.m[k * 3 + j];
        }
        result.m[i * 3 + j] = sum;
      }
    }
    return result;
  }

  /**
   * PERFORMANCE METHOD: Multiplies this matrix with another and stores the result inside a target matrix.
   * @return The target matrix populated with the product values.
   */
  public Matrix3 multiplyLocal(Matrix3 other, Matrix3 target) {
    for (int i = 0; i < 3; i++) {
      for (int j = 0; j < 3; j++) {
        double sum = 0;
        for (int k = 0; k < 3; k++) {
          sum += this.m[i * 3 + k] * other.m[k * 3 + j];
        }
        target.m[i * 3 + j] = sum;
      }
    }
    return target;
  }
  
  /**
   * Transforms a Vector3 by this matrix.
   * @deprecated Causes vector object allocation. Use transformLocal for garbage-free rendering.
   * @param vector The Vector3 to transform.
   * @return The transformed Vector3.
   */
  public Vector3 transform(Vector3 vector) {
    double x = m[0] * vector.x + m[1] * vector.y + m[2] * vector.z;
    double y = m[3] * vector.x + m[4] * vector.y + m[5] * vector.z;
    double z = m[6] * vector.x + m[7] * vector.y + m[8] * vector.z;
    return new Vector3(x, y, z);
  }

  /**
   * PERFORMANCE METHOD: Transforms a Vector3 in-place and stores coordinates directly in the target vector.
   * Eliminates the object allocation footprint entirely.
   * @return The target vector populated with the transformed coordinates.
   */
  public Vector3 transformLocal(Vector3 vector, Vector3 target) {
    double x = m[0] * vector.x + m[1] * vector.y + m[2] * vector.z;
    double y = m[3] * vector.x + m[4] * vector.y + m[5] * vector.z;
    double z = m[6] * vector.x + m[7] * vector.y + m[8] * vector.z;
    return target.set(x, y, z);
  }
  
  /**
   * Computes the determinant of this matrix.
   * @return The determinant value.
   */
  public double determinant() {
    return m[0] * (m[4] * m[8] - m[5] * m[7]) -
           m[1] * (m[3] * m[8] - m[5] * m[6]) +
           m[2] * (m[3] * m[7] - m[4] * m[6]);
  }

  /**
   * Computes the inverse of this matrix.
   * @deprecated Causes object allocation. Use inverseLocal for garbage-free pipelines.
   * @return The inverse Matrix3, or null if the matrix is singular.
   */
  public Matrix3 inverse() {
    double det = determinant();
    if (Math.abs(det) < Ray.EPSILON) {
      return null;
    }
    
    double invDet = 1.0 / det;
    Matrix3 inv = new Matrix3();
    
    inv.m[0] = (m[4] * m[8] - m[5] * m[7]) * invDet;
    inv.m[1] = (m[2] * m[7] - m[1] * m[8]) * invDet;
    inv.m[2] = (m[1] * m[5] - m[2] * m[4]) * invDet;
    
    inv.m[3] = (m[5] * m[6] - m[3] * m[8]) * invDet;
    inv.m[4] = (m[0] * m[8] - m[2] * m[6]) * invDet;
    inv.m[5] = (m[2] * m[3] - m[0] * m[5]) * invDet;
    
    inv.m[6] = (m[3] * m[7] - m[4] * m[6]) * invDet;
    inv.m[7] = (m[1] * m[6] - m[0] * m[7]) * invDet;
    inv.m[8] = (m[0] * m[4] - m[1] * m[3]) * invDet;
    
    return inv;
  }

  /**
   * PERFORMANCE METHOD: Computes the inverse matrix into a pre-allocated target matrix instance.
   * Returns false if singular, true if calculation succeeds.
   * @param target The pre-allocated Matrix3 instance where the inverse values will be written.
   * @return true if the inverse matrix was successfully computed, false if matrix is singular.
   */
  public boolean inverseLocal(Matrix3 target) {
    double det = determinant();
    if (Math.abs(det) < Ray.EPSILON) {
      return false;
    }
    
    double invDet = 1.0 / det;
    
    double m0 = (m[4] * m[8] - m[5] * m[7]) * invDet;
    double m1 = (m[2] * m[7] - m[1] * m[8]) * invDet;
    double m2 = (m[1] * m[5] - m[2] * m[4]) * invDet;
    
    double m3 = (m[5] * m[6] - m[3] * m[8]) * invDet;
    double m4 = (m[0] * m[8] - m[2] * m[6]) * invDet;
    double m5 = (m[2] * m[3] - m[0] * m[5]) * invDet;
    
    double m6 = (m[3] * m[7] - m[4] * m[6]) * invDet;
    double m7 = (m[1] * m[6] - m[0] * m[7]) * invDet;
    double m8 = (m[0] * m[4] - m[1] * m[3]) * invDet;
    
    target.set(m0, m1, m2, m3, m4, m5, m6, m7, m8);
    return true;
  }
  
  /**
   * Computes the transpose of this matrix.
   * @deprecated Causes matrix object allocation. Use transposeLocal for high-performance loops.
   * @return The transposed Matrix3 instance.
   */
  public Matrix3 transpose() {
    Matrix3 result = new Matrix3();
    result.m[0] = this.m[0]; result.m[1] = this.m[3]; result.m[2] = this.m[6];
    result.m[3] = this.m[1]; result.m[4] = this.m[4]; result.m[5] = this.m[7];
    result.m[6] = this.m[2]; result.m[7] = this.m[5]; result.m[8] = this.m[8];
    return result;
  }

  /**
   * PERFORMANCE METHOD: Transposes this matrix data straight into a target matrix instance.
   * @param target The pre-allocated Matrix3 instance that will hold the transposed result.
   * @return The target matrix instance populated with transposed values.
   */
  public Matrix3 transposeLocal(Matrix3 target) {
    target.set(this.m[0], this.m[3], this.m[6],
               this.m[1], this.m[4], this.m[7],
               this.m[2], this.m[5], this.m[8]);
    return target;
  }
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < 3; i++) {
      sb.append("| ");
      for (int j = 0; j < 3; j++) {
        sb.append(String.format(java.util.Locale.ENGLISH, "%8.4f", m[i * 3 + j])).append(" ");
      }
      sb.append("|\n");
    }
    return sb.toString();
  }
  
}
