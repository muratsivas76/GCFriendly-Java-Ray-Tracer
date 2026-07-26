package net.murat.math;

import net.murat.math.Ray;

/**
 * Represents a 4x4 matrix for 3D transformations (translation, rotation, scaling).
 * Fully optimized to run garbage-free in high-performance graphic loops by using a flat 1D array.
 * 
 * PART 1 of 4: Fields, Constructors, Core Identity Factory, and Element Getters/Setters.
 */
public class Matrix4 {
  // Performance Update: Changed from double[][] to a flat 1D array to completely eliminate 4x4 nested object footprints.
  private final double[] m; 
  
  private double tx = 0.0, ty = 0.0, tz = 0.0;  // translation
  private double rx = 0.0, ry = 0.0, rz = 0.0;  // rotation (degrees)
  private double sx = 1.0, sy = 1.0, sz = 1.0;  // scale
  
  // Pre-allocated scratch matrices for garbage-free operations
  private final Matrix3 scratchMatrix3_1 = new Matrix3();
  private final Matrix3 scratchMatrix3_2 = new Matrix3();
  private final Matrix3 scratchMatrix3_3 = new Matrix3();
  //private final Matrix4 scratchMatrix4 = new Matrix4();
    
  /**
   * Constructs an identity Matrix4.
   */
  public Matrix4() {
    m = new double[16];
    m[0] = 1.0;  m[1] = 0.0;  m[2] = 0.0;  m[3] = 0.0;
    m[4] = 0.0;  m[5] = 1.0;  m[6] = 0.0;  m[7] = 0.0;
    m[8] = 0.0;  m[9] = 0.0;  m[10] = 1.0; m[11] = 0.0;
    m[12] = 0.0; m[13] = 0.0; m[14] = 0.0; m[15] = 1.0;
  }
  
  /**
   * Constructs a Matrix4 with the specified elements.
   */
  public Matrix4(double m00, double m01, double m02, double m03,
    double m10, double m11, double m12, double m13,
    double m20, double m21, double m22, double m23,
    double m30, double m31, double m32, double m33) {
    m = new double[16];
    this.m[0] = m00;  this.m[1] = m01;  this.m[2] = m02;  this.m[3] = m03;
    this.m[4] = m10;  this.m[5] = m11;  this.m[6] = m12;  this.m[7] = m13;
    this.m[8] = m20;  this.m[9] = m21;  this.m[10] = m22; this.m[11] = m23;
    this.m[12] = m30; this.m[13] = m31; this.m[14] = m32; this.m[15] = m33;
    updateTransformValues();
  }
  
  /**
   * Constructs a new Matrix4 by copying an existing matrix.
   * @param other The Matrix4 object to copy.
   */
  public Matrix4(Matrix4 other) {
    m = new double[16];
    System.arraycopy(other.m, 0, this.m, 0, 16);
    this.tx = other.tx;
    this.ty = other.ty;
    this.tz = other.tz;
    this.rx = other.rx;
    this.ry = other.ry;
    this.rz = other.rz;
    this.sx = other.sx;
    this.sy = other.sy;
    this.sz = other.sz;
  }
  
  /**
   * Returns an identity (unit) 4x4 matrix.
   * @return A new 4x4 identity matrix.
   */
  public static Matrix4 identity() {
    return new Matrix4();
  }
  
  /**
   * PERFORMANCE METHOD: Updates the components of this matrix instance without new allocations.
   * @return This matrix instance for method chaining.
   */
  public Matrix4 set(double m00, double m01, double m02, double m03,
                     double m10, double m11, double m12, double m13,
                     double m20, double m21, double m22, double m23,
                     double m30, double m31, double m32, double m33) {
    this.m[0] = m00;  this.m[1] = m01;  this.m[2] = m02;  this.m[3] = m03;
    this.m[4] = m10;  this.m[5] = m11;  this.m[6] = m12;  this.m[7] = m13;
    this.m[8] = m20;  this.m[9] = m21;  this.m[10] = m22; this.m[11] = m23;
    this.m[12] = m30; this.m[13] = m31; this.m[14] = m32; this.m[15] = m33;
    updateTransformValues();
    return this;
  }

  /**
   * PERFORMANCE METHOD: Copies values from another Matrix4 instance without new allocations.
   * @return This matrix instance for method chaining.
   */
  public Matrix4 set(Matrix4 other) {
    System.arraycopy(other.m, 0, this.m, 0, 16);
    this.tx = other.tx;
    this.ty = other.ty;
    this.tz = other.tz;
    this.rx = other.rx;
    this.ry = other.ry;
    this.rz = other.rz;
    this.sx = other.sx;
    this.sy = other.sy;
    this.sz = other.sz;
    return this;
  }
  
  public double[] getElements() {
	return this.m;  
  }
  
  /**
   * Sets the value at the specified row and column.
   * @param row The row index (0-3)
   * @param col The column index (0-3)
   * @param value The value to set
   * @throws IndexOutOfBoundsException if row or col is not in [0, 3]
   */
  public void set(int row, int col, double value) {
    if (row < 0 || row >= 4 || col < 0 || col >= 4) {
      throw new IndexOutOfBoundsException("Matrix4 indices out of bounds: [" + row + "][" + col + "]");
    }
    this.m[row * 4 + col] = value;
    updateTransformValues();
  }
  
  /**
   * Provides access to a specific element of the matrix.
   * @param row The row index (0-3).
   * @param col The column index (0-3).
   * @return The matrix element at the specified position.
   * @throws IndexOutOfBoundsException If the row or column index is invalid.
   */
  public double get(int row, int col) {
    if (row < 0 || row >= 4 || col < 0 || col >= 4) {
      throw new IndexOutOfBoundsException("Matrix4 indices out of bounds: [" + row + "][" + col + "]");
    }
    return m[row * 4 + col];
  }

  /**
   * Gets the X-axis scale factor from this transformation matrix.
   * This is calculated as the magnitude of the X basis vector.
   * @return The X scale factor
   */
  public double getScaleX() {
    return Math.sqrt(m[0] * m[0] + m[4] * m[4] + m[8] * m[8]);
  }
  
  /**
   * Gets the Y-axis scale factor from this transformation matrix.
   * This is calculated as the magnitude of the Y basis vector.
   * @return The Y scale factor
   */
  public double getScaleY() {
    return Math.sqrt(m[1] * m[1] + m[5] * m[5] + m[9] * m[9]);
  }
  
  /**
   * Gets the Z-axis scale factor from this transformation matrix.
   * This is calculated as the magnitude of the Z basis vector.
   * @return The Z scale factor
   */
  public double getScaleZ() {
    return Math.sqrt(m[2] * m[2] + m[6] * m[6] + m[10] * m[10]);
  }
  
  public void transformPoint(Point3 source, Point3 target) {
		double x = source.x;
		double y = source.y;
		double z = source.z;
		target.x = m[0] * x + m[1] * y + m[2] * z + m[3];
		target.y = m[4] * x + m[5] * y + m[6] * z + m[7];
		target.z = m[8] * x + m[9] * y + m[10] * z + m[11];
  }

  public Ray transformRay(Ray ray) {
    Point3 newOrigin = this.transformPoint(ray.getOrigin());
    Vector3 newDirection = this.transformVector(ray.getDirection()).normalize();
    return new Ray(newOrigin, newDirection);
  }

  /**
   * PERFORMANCE METHOD: Transforms a Ray in-place without producing memory overhead.
   * Updates the target ray directly using pre-allocated structures.
   * @return The target ray instance populated with transformed data.
   */
  public Ray transformRayLocal(Ray source, Ray target) {
    this.transformPointLocal(source.getOrigin(), MathContext.P_TEMP1);
    this.transformVectorLocal(source.getDirection(), MathContext.V_TEMP1);
    MathContext.V_TEMP1.normalizeLocal();
    return target.set(MathContext.P_TEMP1, MathContext.V_TEMP1, source.getEnergy());
  }
  
  /**
   * Transforms a direction vector by this matrix.
   * Only the rotational and scaling components are applied.
   * @param v The direction vector to transform
   * @return A new transformed Vector3
   */
  public Vector3 transformDirection(Vector3 v) {
    double x = m[0] * v.x + m[1] * v.y + m[2] * v.z;
    double y = m[4] * v.x + m[5] * v.y + m[6] * v.z;
    double z = m[8] * v.x + m[9] * v.y + m[10] * v.z;
    return new Vector3(x, y, z);
  }

  /**
   * PERFORMANCE METHOD: Transforms a direction vector in-place straight into a target instance.
   * @return The target vector instance populated with transformed data.
   */
  public Vector3 transformDirectionLocal(Vector3 v, Vector3 target) {
    double tx = m[0] * v.x + m[1] * v.y + m[2] * v.z;
    double ty = m[4] * v.x + m[5] * v.y + m[6] * v.z;
    double tz = m[8] * v.x + m[9] * v.y + m[10] * v.z;
    return target.set(tx, ty, tz);
  }
  
  /**
   * Transforms normal vector using matrix inverse transpose for correct geometric orientation.
   * @param normal Transformed normal vector
   * @return New transformed and normalized Vector3 instance
   */
  public Vector3 transformNormal(Vector3 normal) {
    Matrix4 normalMatrix = this.inverseTransposeForNormal();
    if (normalMatrix == null) {
      return new Vector3(0, 0, 0);
    }
    double x = normal.x;
    double y = normal.y;
    double z = normal.z;
    
    double newX = normalMatrix.m[0] * x + normalMatrix.m[1] * y + normalMatrix.m[2] * z;
    double newY = normalMatrix.m[4] * x + normalMatrix.m[5] * y + normalMatrix.m[6] * z;
    double newZ = normalMatrix.m[8] * x + normalMatrix.m[9] * y + normalMatrix.m[10] * z;
    
    return new Vector3(newX, newY, newZ).normalize();
  }

  /**
   * PERFORMANCE METHOD: Transforms a normal vector safely without allocating garbage.
   * Uses pre-allocated inverse-transpose scratch matrices internally.
   */
  /**
  public Vector3 transformNormalLocal(Vector3 normal, Vector3 target) {
    // Note: Assuming Matrix4 context features are handled carefully or using localized static temporary matrix
    // If inverseTransposeForNormal cannot be done local yet, we safely fetch it or let matrix handle it
    Matrix4 normalMatrix = this.inverseTransposeForNormal(); 
    if (normalMatrix == null) {
      return target.set(0, 0, 0);
    }
    double nx = normalMatrix.m[0] * normal.x + normalMatrix.m[1] * normal.y + normalMatrix.m[2] * normal.z;
    double ny = normalMatrix.m[4] * normal.x + normalMatrix.m[5] * normal.y + normalMatrix.m[6] * normal.z;
    double nz = normalMatrix.m[8] * normal.x + normalMatrix.m[9] * normal.y + normalMatrix.m[10] * normal.z;
    return target.set(nx, ny, nz).normalizeLocal();
  }
  */
  
  /**
 * PERFORMANCE METHOD: Transforms a normal vector without allocating garbage.
 * Uses pre-allocated scratch matrices internally.
 * 
 * @param normal The normal vector to transform (in local space)
 * @param target Pre-allocated Vector3 to store the result (in world space)
 * @return The target vector for method chaining
 */
public Vector3 transformNormalLocal(Vector3 normal, Vector3 target) {
    // Extract the upper-left 3x3 matrix from this matrix
    scratchMatrix3_1.set(
        m[0], m[1], m[2],
        m[4], m[5], m[6],
        m[8], m[9], m[10]
    );
    
    // Compute inverse of the 3x3 matrix
    if (!scratchMatrix3_1.inverseLocal(scratchMatrix3_2)) {
        // Matrix is not invertible, return zero vector
        return target.set(0.0, 0.0, 0.0);
    }
    
    // Transpose the inverse to get the normal transformation matrix
    scratchMatrix3_2.transposeLocal(scratchMatrix3_3);
    
    // Apply the normal transformation
    double nx = scratchMatrix3_3.get(0,0) * normal.x + 
                scratchMatrix3_3.get(0,1) * normal.y + 
                scratchMatrix3_3.get(0,2) * normal.z;
    double ny = scratchMatrix3_3.get(1,0) * normal.x + 
                scratchMatrix3_3.get(1,1) * normal.y + 
                scratchMatrix3_3.get(1,2) * normal.z;
    double nz = scratchMatrix3_3.get(2,0) * normal.x + 
                scratchMatrix3_3.get(2,1) * normal.y + 
                scratchMatrix3_3.get(2,2) * normal.z;
    
    target.set(nx, ny, nz);
    
    // Re-normalize to ensure unit length
    double length = target.length();
    if (length > 0.0) {
        target.x /= length;
        target.y /= length;
        target.z /= length;
    }
    
    return target;
}

  /**
   * Multiplies this matrix by another matrix.
   * @param other The other Matrix4 to multiply with.
   * @return The resulting Matrix4.
   */
  public Matrix4 multiply(Matrix4 other) {
    Matrix4 result = new Matrix4();
    for (int i = 0; i < 4; i++) {
      for (int j = 0; j < 4; j++) {
        double sum = 0;
        for (int k = 0; k < 4; k++) {
          sum += this.m[i * 4 + k] * other.m[k * 4 + j];
        }
        result.m[i * 4 + j] = sum;
      }
    }
    result.updateTransformValues();
    return result;
  }

  /**
   * PERFORMANCE METHOD: Multiplies this matrix with another and stores the output in a target matrix.
   */
  public Matrix4 multiplyLocal(Matrix4 other, Matrix4 target) {
    for (int i = 0; i < 4; i++) {
      for (int j = 0; j < 4; j++) {
        double sum = 0;
        for (int k = 0; k < 4; k++) {
          sum += this.m[i * 4 + k] * other.m[k * 4 + j];
        }
        target.m[i * 4 + j] = sum;
      }
    }
    target.updateTransformValues();
    return target;
  }

  /**
   * Transforms a Point3 by this matrix (includes translation).
   * @param point The Point3 to transform.
   * @return The transformed Point3.
   */
  public Point3 transformPoint(Point3 point) {
    double x = m[0] * point.x + m[1] * point.y + m[2] * point.z + m[3];
    double y = m[4] * point.x + m[5] * point.y + m[6] * point.z + m[7];
    double z = m[8] * point.x + m[9] * point.y + m[10] * point.z + m[11];
    return new Point3(x, y, z);
  }

  /**
   * PERFORMANCE METHOD: Transforms a Point3 in-place straight into a target instance.
   * @return The target point instance populated with transformed coordinates.
   */
  public Point3 transformPointLocal(Point3 point, Point3 target) {
    double tx = m[0] * point.x + m[1] * point.y + m[2] * point.z + m[3];
    double ty = m[4] * point.x + m[5] * point.y + m[6] * point.z + m[7];
    double tz = m[8] * point.x + m[9] * point.y + m[10] * point.z + m[11];
    return target.set(tx, ty, tz);
  }
  
  /**
   * Transforms a Vector3 by this matrix (only rotation and scaling, no translation).
   * @param vector The Vector3 to transform.
   * @return The transformed Vector3.
   */
  public Vector3 transformVector(Vector3 vector) {
    double x = m[0] * vector.x + m[1] * vector.y + m[2] * vector.z;
    double y = m[4] * vector.x + m[5] * vector.y + m[6] * vector.z;
    double z = m[8] * vector.x + m[9] * vector.y + m[10] * vector.z;
    return new Vector3(x, y, z);
  }

  /**
   * PERFORMANCE METHOD: Transforms a Vector3 in-place straight into a target instance.
   * @return The target vector instance populated with transformed coordinates.
   */
  public Vector3 transformVectorLocal(Vector3 vector, Vector3 target) {
    double tx = m[0] * vector.x + m[1] * vector.y + m[2] * vector.z;
    double ty = m[4] * vector.x + m[5] * vector.y + m[6] * vector.z;
    double tz = m[8] * vector.x + m[9] * vector.y + m[10] * vector.z;
    return target.set(tx, ty, tz);
  }
  
  /**
   * Returns the inverse of this matrix. Returns null if the matrix is non-invertible.
   * Fully updated to use garbage-free Matrix3 local methods to eliminate compiler warnings.
   * @return The inverse Matrix4 or null.
   */
  public Matrix4 inverse() {
    // 1. Upper 3x3 matrisini oluşturuyoruz
    Matrix3 upperLeft = new Matrix3(
      m[0], m[1], m[2],
      m[4], m[5], m[6],
      m[8], m[9], m[10]
    );
    
    // 2. Yeni nesne üretmeden, ters matrisi yazacağımız pre-allocated bir hedef matris oluşturuyoruz
    Matrix3 invUpperLeft = new Matrix3();
    
    // 3. Eskisi gibi .inverse() yerine uyarısız ve çöp üretmeyen .inverseLocal() metodunu çağırıyoruz
    if (!upperLeft.inverseLocal(invUpperLeft)) {
      System.err.println("Warning: Upper 3x3 part of Matrix4 is non-invertible, cannot compute inverse.");
      return null;
    }
    
    Matrix4 inv = new Matrix4(); // Resulting inverse matrix
    
    // Set the upper-left 3x3 of the inverse matrix (R^-1)
    inv.m[0] = invUpperLeft.get(0,0); inv.m[1] = invUpperLeft.get(0,1); inv.m[2] = invUpperLeft.get(0,2);
    inv.m[4] = invUpperLeft.get(1,0); inv.m[5] = invUpperLeft.get(1,1); inv.m[6] = invUpperLeft.get(1,2);
    inv.m[8] = invUpperLeft.get(2,0); inv.m[9] = invUpperLeft.get(2,1); inv.m[10] = invUpperLeft.get(2,2);
    
    // Calculate the inverse translation part: -R^-1 * t
    Vector3 translation = new Vector3(m[3], m[7], m[11]);
    
    // 4. .transform() yerine uyarısız ve performanslı .transformLocal() metodunu çağırıyoruz
    Vector3 invTranslation = new Vector3();
    invUpperLeft.transformLocal(translation, invTranslation);
    invTranslation.negateLocal(); // In-place negation
    
    inv.m[3]  = invTranslation.x;
    inv.m[7]  = invTranslation.y;
    inv.m[11] = invTranslation.z;
    
    // Bottom row remains [0, 0, 0, 1]
    inv.m[12] = 0.0; inv.m[13] = 0.0; inv.m[14] = 0.0; inv.m[15] = 1.0;
    
    inv.updateTransformValues();
    return inv;
  }
  
  /**
   * Computes the inverse transpose of the upper 3x3 part of this matrix.
   * Fully updated to use garbage-free Matrix3 local methods to eliminate compiler warnings.
   * @return A new Matrix4 representing the inverse transpose or null.
   */
  public Matrix4 inverseTransposeForNormal() {
    Matrix3 upperLeft = new Matrix3(
      m[0], m[1], m[2],
      m[4], m[5], m[6],
      m[8], m[9], m[10]
    );
    
    // 1. Ters ve transpoz matrisleri için geçici uyarısız çekmeceleri hazırlıyoruz
    Matrix3 invUpperLeft = new Matrix3();
    Matrix3 normalMatrix3 = new Matrix3();
    
    // 2. .inverseLocal ve .transposeLocal ikizlerini çağırarak çöpleri ve uyarıları yok ediyoruz
    if (!upperLeft.inverseLocal(invUpperLeft)) {
      System.err.println("Warning: Upper 3x3 part of Matrix4 is non-invertible, cannot compute inverse transpose for normal.");
      return null;
    }
    
    invUpperLeft.transposeLocal(normalMatrix3);
    
    // Construct a new Matrix4 from this 3x3, with translation part zeroed out
    Matrix4 result = new Matrix4(
      normalMatrix3.get(0,0), normalMatrix3.get(0,1), normalMatrix3.get(0,2), 0,
      normalMatrix3.get(1,0), normalMatrix3.get(1,1), normalMatrix3.get(1,2), 0,
      normalMatrix3.get(2,0), normalMatrix3.get(2,1), normalMatrix3.get(2,2), 0,
      0, 0, 0, 1
    );
    result.updateTransformValues();
    return result;
  }

  public static Matrix4 translate(Vector3 translation) {
    Matrix4 result = new Matrix4(
      1, 0, 0, translation.x,
      0, 1, 0, translation.y,
      0, 0, 1, translation.z,
      0, 0, 0, 1
    );
    result.tx = translation.x;
    result.ty = translation.y;
    result.tz = translation.z;
    return result;
  }
  
  public static Matrix4 translate(double x, double y, double z) {
    Matrix4 result = new Matrix4(
      1, 0, 0, x,
      0, 1, 0, y,
      0, 0, 1, z,
      0, 0, 0, 1
    );
    result.tx = x;
    result.ty = y;
    result.tz = z;
    return result;
  }
  
  public static Matrix4 rotateX(double angleDegrees) {
    double angleRad = Math.toRadians(angleDegrees);
    double cosA = Math.cos(angleRad);
    double sinA = Math.sin(angleRad);
    Matrix4 result = new Matrix4(
      1,    0,     0, 0,
      0,  cosA, -sinA, 0,
      0,  sinA,  cosA, 0,
      0,    0,     0, 1
    );
    result.rx = angleDegrees;
    return result;
  }
  
  public static Matrix4 rotateY(double angleDegrees) {
    double angleRad = Math.toRadians(angleDegrees);
    double cosA = Math.cos(angleRad);
    double sinA = Math.sin(angleRad);
    Matrix4 result = new Matrix4(
      cosA,  0, sinA, 0,
      0,     1,    0, 0,
      -sinA, 0, cosA, 0,
      0,     0,    0, 1
    );
    result.ry = angleDegrees;
    return result;
  }
  
  public static Matrix4 rotateZ(double angleDegrees) {
    double angleRad = Math.toRadians(angleDegrees);
    double cosA = Math.cos(angleRad);
    double sinA = Math.sin(angleRad);
    Matrix4 result = new Matrix4(
      cosA, -sinA, 0, 0,
      sinA,  cosA, 0, 0,
      0,     0,    1, 0,
      0,     0,    0, 1
    );
    result.rz = angleDegrees;
    return result;
  }

  /**
   * Creates a scaling matrix with the specified scale factors.
   * @param sx The X-axis scale factor.
   * @param sy The Y-axis scale factor.
   * @param sz The Z-axis scale factor.
   * @return The scaling Matrix4.
   */
  public static Matrix4 scale(double sx, double sy, double sz) {
    Matrix4 result = new Matrix4(
      sx, 0,  0, 0,
      0, sy,  0, 0,
      0,  0, sz, 0,
      0,  0,  0, 1
    );
    result.sx = sx;
    result.sy = sy;
    result.sz = sz;
    return result;
  }
  
  public Matrix4 transpose() {
    Matrix4 result = new Matrix4(
      m[0], m[4], m[8],  m[12],
      m[1], m[5], m[9],  m[13],
      m[2], m[6], m[10], m[14],
      m[3], m[7], m[11], m[15]
    );
    result.updateTransformValues();
    return result;
  }

  /**
   * PERFORMANCE METHOD: Transposes this matrix data straight into a target matrix instance.
   * @return The target matrix populated with transposed values.
   */
  public Matrix4 transposeLocal(Matrix4 target) {
    target.set(m[0], m[4], m[8],  m[12],
               m[1], m[5], m[9],  m[13],
               m[2], m[6], m[10], m[14],
               m[3], m[7], m[11], m[15]);
    return target;
  }
  
  /**
   * Creates a Matrix4 from a Matrix3.
   * @param m3 The Matrix3 to extend.
   * @return The created Matrix4.
   */
  public static Matrix4 fromMatrix3(Matrix3 m3) {
    Matrix4 result = new Matrix4(
      m3.get(0,0), m3.get(0,1), m3.get(0,2), 0,
      m3.get(1,0), m3.get(1,1), m3.get(1,2), 0,
      m3.get(2,0), m3.get(2,1), m3.get(2,2), 0,
      0, 0, 0, 1
    );
    result.updateTransformValues();
    return result;
  }
  
  /**
   * Multiplies this matrix by a scalar value.
   * @param scalar The scalar value to multiply with.
   * @return A new Matrix4 with each element multiplied by the scalar.
   */
  public Matrix4 multiply(double scalar) {
    Matrix4 result = new Matrix4();
    for (int i = 0; i < 16; i++) {
      result.m[i] = this.m[i] * scalar;
    }
    result.updateTransformValues();
    return result;
  }
  
  /**
   * Updates transform values from matrix elements.
   */
  private void updateTransformValues() {
    this.tx = m[3];
    this.ty = m[7];
    this.tz = m[11];
    
    this.sx = getScaleX();
    this.sy = getScaleY();
    this.sz = getScaleZ();
    
    if (sx > 0 && sy > 0 && sz > 0) {
      this.ry = Math.toDegrees(Math.asin(-m[8] / sx));
      this.rx = Math.toDegrees(Math.atan2(m[9] / sy, m[10] / sz));
      this.rz = Math.toDegrees(Math.atan2(m[4] / sx, m[0] / sx));
    }
  }
  
  /**
   * Creates a Matrix4 from a transformation string.
   */
  public static Matrix4 createMatrixFromString(String transformString) {
    if (transformString == null || transformString.trim().isEmpty()) {
      throw new IllegalArgumentException("Transformation string cannot be null or empty");
    }
    
    String cleanString = transformString.trim();
    if (cleanString.startsWith("transform = ")) {
      cleanString = cleanString.substring("transform = ".length());
    } else if (cleanString.startsWith("animTransform = ")) {
      cleanString = cleanString.substring("animTransform = ".length());
    } else if (cleanString.startsWith("firstAnim_transform = ")) {
      cleanString = cleanString.substring("firstAnim_transform = ".length());
    } else if (cleanString.startsWith("secondAnim_transform = ")) {
      cleanString = cleanString.substring("secondAnim_transform = ".length());
    }
    
    if (cleanString.endsWith(";")) {
      cleanString = cleanString.substring(0, cleanString.length() - 1);
    }
    
    String[] transformations = cleanString.split("\\s*\\*\\s*");
    if (transformations.length != 3) {
      throw new IllegalArgumentException("Expected exactly 3 transformations (translate, rotate, scale)");
    }
    
    Matrix4 translationMatrix = parseTranslation(transformations[0]);
    Matrix4 rotationMatrix = parseRotation(transformations[1]);
    Matrix4 scaleMatrix = parseScale(transformations[2]);
    
    return translationMatrix.multiply(rotationMatrix).multiply(scaleMatrix);
  }
  
  private static Matrix4 parseTranslation(String translationStr) {
    if (!translationStr.startsWith("translate(") || !translationStr.endsWith(")")) {
      throw new IllegalArgumentException("Invalid translation format: " + translationStr);
    }
    
    String content = translationStr.substring("translate(".length(), translationStr.length() - 1);
    String[] components = content.split("\\s*,\\s*");
    if (components.length != 3) {
      throw new IllegalArgumentException("Translation requires exactly 3 components: " + translationStr);
    }
    
    try {
      double x = Double.parseDouble(components[0]);
      double y = Double.parseDouble(components[1]);
      double z = Double.parseDouble(components[2]);
      return Matrix4.translate(x, y, z);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Invalid number in translation: " + translationStr, e);
    }
  }
  
  private static Matrix4 parseRotation(String rotationStr) {
    if (!rotationStr.startsWith("rotate(") || !rotationStr.endsWith(")")) {
      throw new IllegalArgumentException("Invalid rotation format: " + rotationStr);
    }
    
    String content = rotationStr.substring("rotate(".length(), rotationStr.length() - 1);
    String[] components = content.split("\\s*,\\s*");
    if (components.length != 3) {
      throw new IllegalArgumentException("Rotation requires exactly 3 components: " + rotationStr);
    }
    
    try {
      double rx = Double.parseDouble(components[0]);
      double ry = Double.parseDouble(components[1]);
      double rz = Double.parseDouble(components[2]);
      
      Matrix4 rotX = Matrix4.rotateX(rx);
      Matrix4 rotY = Matrix4.rotateY(ry);
      Matrix4 rotZ = Matrix4.rotateZ(rz);
      
      return rotZ.multiply(rotY).multiply(rotX);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Invalid number in rotation: " + rotationStr, e);
    }
  }

  private static Matrix4 parseScale(String scaleStr) {
    if (!scaleStr.startsWith("scale(") || !scaleStr.endsWith(")")) {
      throw new IllegalArgumentException("Invalid scale format: " + scaleStr);
    }
    
    String content = scaleStr.substring("scale(".length(), scaleStr.length() - 1);
    String[] components = content.split("\\s*,\\s*");
    if (components.length != 3) {
      throw new IllegalArgumentException("Scale requires exactly 3 components: " + scaleStr);
    }
    
    try {
      double sx = Double.parseDouble(components[0]);
      double sy = Double.parseDouble(components[1]);
      double sz = Double.parseDouble(components[2]);
      return Matrix4.scale(sx, sy, sz);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Invalid number in scale: " + scaleStr, e);
    }
  }
  
  public static Matrix4 add(Matrix4 trsA, Matrix4 trsB) {
    if (trsA == null || trsB == null) {
      throw new IllegalArgumentException("Both matrices must be non-null");
    }
    
    double sumTx = trsA.getTx() + trsB.getTx();
    double sumTy = trsA.getTy() + trsB.getTy();
    double sumTz = trsA.getTz() + trsB.getTz();
    
    double sumRx = trsA.getRx() + trsB.getRx();
    double sumRy = trsA.getRy() + trsB.getRy();
    double sumRz = trsA.getRz() + trsB.getRz();
    
    double sumSx = (trsA.getSx() + trsB.getSx()) - 1;
    double sumSy = (trsA.getSy() + trsB.getSy()) - 1;
    double sumSz = (trsA.getSz() + trsB.getSz()) - 1;
    
    Matrix4 translation = Matrix4.translate(sumTx, sumTy, sumTz);
    Matrix4 rotationZ = Matrix4.rotateZ(sumRz);
    Matrix4 rotationY = Matrix4.rotateY(sumRy);
    Matrix4 rotationX = Matrix4.rotateX(sumRx);
    Matrix4 rotation = rotationZ.multiply(rotationY).multiply(rotationX);
    Matrix4 scale = Matrix4.scale(sumSx, sumSy, sumSz);
    
    return translation.multiply(rotation).multiply(scale);
  }
  
  public String toValuesString() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < 4; i++) {
      sb.append("| ");
      for (int j = 0; j < 4; j++) {
        sb.append(String.format(java.util.Locale.US, "%8.4f", m[i * 4 + j])).append(" ");
      }
      sb.append("|\n");
    }
    return sb.toString();
  }
  
  public String toBracketString() {
    return String.format(java.util.Locale.US, 
        "[%.2f %.2f %.2f]*[%.2f %.2f %.2f]*[%.2f %.2f %.2f]",
        tx, ty, tz, rx, ry, rz, sx, sy, sz);
  }

  @Override
  public String toString() {
    return String.format(java.util.Locale.US, "transform = translate(%.3f, %.3f, %.3f) * rotate(%.3f, %.3f, %.3f) * scale(%.3f, %.3f, %.3f);",
    tx, ty, tz, rx, ry, rz, sx, sy, sz);
  }
  
  // Setters
  public void setTx(double t) { this.tx = t; }
  public void setTy(double t) { this.ty = t; }
  public void setTz(double t) { this.tz = t; }
  public void setRx(double t) { this.rx = t; }
  public void setRy(double t) { this.ry = t; }
  public void setRz(double t) { this.rz = t; }
  public void setSx(double t) { this.sx = t; }
  public void setSy(double t) { this.sy = t; }
  public void setSz(double t) { this.sz = t; }
  
  // Getters
  public double getTx() { return tx; }
  public double getTy() { return ty; }
  public double getTz() { return tz; }
  public double getRx() { return rx; }
  public double getRy() { return ry; }
  public double getRz() { return rz; }
  public double getSx() { return sx; }
  public double getSy() { return sy; }
  public double getSz() { return sz; }
  
}
