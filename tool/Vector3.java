package net.murat.math;

import java.util.Random;

/**
 * Represents a vector in 3D space with x, y, z coordinates.
 * Fully optimized to support both legacy allocations and garbage-free rendering workflows.
 */
public class Vector3 {
  
  public double x, y, z;
  
  public static final Vector3 ZERO = new Vector3(0, 0, 0);
  public static final Vector3 ONE = new Vector3(1, 1, 1);
  
  // =========================================================================
  // CONSTRUCTORS
  // =========================================================================
  
  public Vector3() {
    this.x = 0.0;
    this.y = 0.0;
    this.z = 0.0;
  }
  
  public Vector3(double x, double y, double z) {
    this.x = x;
    this.y = y;
    this.z = z;
  }
  
  public Vector3(Point3 from, Point3 to) {
    this.x = to.x - from.x;
    this.y = to.y - from.y;
    this.z = to.z - from.z;
  }
  
  // =========================================================================
  // SETTERS
  // =========================================================================
  
  public Vector3 set(double x, double y, double z) {
    this.x = x;
    this.y = y;
    this.z = z;
    return this;
  }
  
  public Vector3 set(Vector3 other) {
    this.x = other.x;
    this.y = other.y;
    this.z = other.z;
    return this;
  }
  
  public Vector3 set(Point3 point) {
    this.x = point.x;
    this.y = point.y;
    this.z = point.z;
    return this;
  }
  
  // =========================================================================
  // GETTERS
  // =========================================================================
  
  public double get(int axis) {
    switch(axis) {
      case 0: return x;
      case 1: return y;
      case 2: return z;
      default: throw new IllegalArgumentException("Axis must be 0, 1 or 2");
    }
  }
  
  public double getX() { return this.x; }
  public double getY() { return this.y; }
  public double getZ() { return this.z; }
  
  // =========================================================================
  // CORE MATH - ALLOCATING (Legacy)
  // =========================================================================
  
  public double length() {
    return Math.sqrt(x * x + y * y + z * z);
  }
  
  public double lengthSquared() {
    return x * x + y * y + z * z;
  }
  
  public double dot(Vector3 other) {
    return x * other.x + y * other.y + z * other.z;
  }
  
  public Vector3 add(Vector3 other) {
    return new Vector3(x + other.x, y + other.y, z + other.z);
  }
  
  public Vector3 subtract(Vector3 other) {
    return new Vector3(x - other.x, y - other.y, z - other.z);
  }
  
  public Vector3 subtract(Point3 other) {
    return new Vector3(x - other.x, y - other.y, z - other.z);
  }
  
  public Vector3 scale(double scalar) {
    return new Vector3(x * scalar, y * scalar, z * scalar);
  }
  
  public Vector3 multiply(double t) {
    return new Vector3(x * t, y * t, z * t);
  }
  
  public Vector3 times(double scalar) {
    return new Vector3(x * scalar, y * scalar, z * scalar);
  }
  
  public Vector3 times(Vector3 other) {
    return new Vector3(x * other.x, y * other.y, z * other.z);
  }
  
  public Vector3 negate() {
    return new Vector3(-x, -y, -z);
  }
  
  public Vector3 cross(Vector3 other) {
    return new Vector3(
      y * other.z - z * other.y,
      z * other.x - x * other.z,
      x * other.y - y * other.x
    );
  }
  
  public Vector3 normalize() {
    double len = length();
    return len > 0 ? new Vector3(x/len, y/len, z/len) : new Vector3(0, 0, 0);
  }
  
  public Vector3 normalizeSafe() {
    double len = length();
    return len > 0 ? new Vector3(x/len, y/len, z/len) : new Vector3(0, 1, 0);
  }
  
  public Vector3 reflect(Vector3 normal) {
    return this.subtract(normal.scale(2 * this.dot(normal)));
  }
  
  public Vector3 lerp(Vector3 other, double t) {
    t = Math.max(0.0, Math.min(1.0, t));
    return new Vector3(
      x + (other.x - x) * t,
      y + (other.y - y) * t,
      z + (other.z - z) * t
    );
  }
  
  public double angleBetween(Vector3 other) {
    double dot = this.dot(other);
    double magProduct = this.length() * other.length();
    return Math.acos(dot / magProduct);
  }
  
  public double angleBetweenSafe(Vector3 other) {
    if (other == null) return Math.PI/2;
    double dot = this.dot(other);
    double magProduct = this.length() * other.length();
    return magProduct > 0 ? Math.acos(Math.max(-1, Math.min(1, dot/magProduct))) : Math.PI/2;
  }
  
  public Vector3 rotateAround(Vector3 axis, double angle) {
    Vector3 k = axis.normalize();
    double cosTheta = Math.cos(angle);
    double sinTheta = Math.sin(angle);
    Vector3 cross = k.cross(this).scale(sinTheta);
    Vector3 dotPart = k.scale(k.dot(this) * (1 - cosTheta));
    return this.scale(cosTheta).add(cross).add(dotPart);
  }
  
  public Vector3 refractSimple(Vector3 normal, double eta) {
    double cosI = -this.dot(normal);
    double sinT2 = eta * eta * (1.0 - cosI * cosI);
    if (sinT2 > 1.0) {
      return this.reflect(normal);
    }
    double cosT = Math.sqrt(1.0 - sinT2);
    return this.scale(eta).add(normal.scale(eta * cosI - cosT)).normalize();
  }
  
  public Vector3 transformNormal(Matrix4 matrix) {
    Matrix4 inverseTranspose = matrix.inverseTransposeForNormal();
    if (inverseTranspose == null) {
      return new Vector3(0, 0, 0);
    }
    return new Vector3(
      inverseTranspose.get(0, 0) * x + inverseTranspose.get(0, 1) * y + inverseTranspose.get(0, 2) * z,
      inverseTranspose.get(1, 0) * x + inverseTranspose.get(1, 1) * y + inverseTranspose.get(1, 2) * z,
      inverseTranspose.get(2, 0) * x + inverseTranspose.get(2, 1) * y + inverseTranspose.get(2, 2) * z
    ).normalize();
  }
  
// =========================================================================
// DIELECTRIC/REFRACTION - PETER SHIRLEY EXACT (ALLOCATING)
// =========================================================================

  public Vector3 refract(Vector3 normal, double ni_over_nt) {
    double dx = this.x;
    double dy = this.y;
    double dz = this.z;
    double len = Math.sqrt(dx*dx + dy*dy + dz*dz);
    if (len == 0) return new Vector3(0, 0, 0);
    
    double ux = dx / len;
    double uy = dy / len;
    double uz = dz / len;
    
    double dt = ux * normal.x + uy * normal.y + uz * normal.z;
    double discriminant = 1.0 - ni_over_nt * ni_over_nt * (1.0 - dt * dt);
    
    if (discriminant > 0.0) {
      double sqrtDisc = Math.sqrt(discriminant);
      double rx = ni_over_nt * (ux - normal.x * dt) - normal.x * sqrtDisc;
      double ry = ni_over_nt * (uy - normal.y * dt) - normal.y * sqrtDisc;
      double rz = ni_over_nt * (uz - normal.z * dt) - normal.z * sqrtDisc;
      
      double rlen = Math.sqrt(rx*rx + ry*ry + rz*rz);
      if (rlen > 0) {
        return new Vector3(rx / rlen, ry / rlen, rz / rlen);
      }
    }
    
    return null;
  }
  
  public Vector3 refract(Vector3 normal, double n1, double n2) {
    return this.refract(normal, n1 / n2);
  }
  
  /**
    public static double calculateFresnel(Vector3 viewDir, Vector3 normal, double ior1, double ior2) {
    double cosTheta = Math.abs(viewDir.dot(normal));
    if (cosTheta < 0.0) cosTheta = 0.0;
    if (cosTheta > 1.0) cosTheta = 1.0;
    
    double r0 = (ior1 - ior2) / (ior1 + ior2);
    r0 = r0 * r0;
    
    double fresnel = r0 + (1.0 - r0) * Math.pow(1.0 - cosTheta, 5.0);
    
    if (fresnel < 0.0) return 0.0;
    if (fresnel > 1.0) return 1.0;
    return fresnel;
  }
  */
  
  public static double calculateFresnel(Vector3 viewDir, Vector3 normal, double n1, double n2) {
    double cosTheta = Math.abs(viewDir.dot(normal));
    cosTheta = Math.min(1.0, Math.max(0.0, cosTheta));
    
    double r0 = (n1 - n2) / (n1 + n2);
    r0 = r0 * r0;
    
    return r0 + (1.0 - r0) * Math.pow(1.0 - cosTheta, 5.0);
}
  
  public static double schlick(double cosine, double refIdx) {
    double r0 = (1.0 - refIdx) / (1.0 + refIdx);
    r0 = r0 * r0;
    return r0 + (1.0 - r0) * Math.pow(1.0 - cosine, 5.0);
  }
  
  public static double schlick(double cosine, double n1, double n2) {
    return schlick(cosine, n2 / n1);
} 
  // =========================================================================
  // GC-FRIENDLY IN-PLACE METHODS (Local)
  // =========================================================================
  
  public Vector3 addLocal(Vector3 other) {
    this.x += other.x;
    this.y += other.y;
    this.z += other.z;
    return this;
  }
  
  public Vector3 subtractLocal(Vector3 other) {
    this.x -= other.x;
    this.y -= other.y;
    this.z -= other.z;
    return this;
  }
  
  public Vector3 subtractLocal(Point3 other) {
    this.x -= other.x;
    this.y -= other.y;
    this.z -= other.z;
    return this;
  }
  
  public Vector3 scaleLocal(double scalar) {
    this.x *= scalar;
    this.y *= scalar;
    this.z *= scalar;
    return this;
  }
  
  public Vector3 multiplyLocal(double t) {
    this.x *= t;
    this.y *= t;
    this.z *= t;
    return this;
  }
  
  public Vector3 timesLocal(double scalar) {
    this.x *= scalar;
    this.y *= scalar;
    this.z *= scalar;
    return this;
  }
  
  public Vector3 timesLocal(Vector3 other) {
    this.x *= other.x;
    this.y *= other.y;
    this.z *= other.z;
    return this;
  }
  
  public Vector3 negateLocal() {
    this.x = -this.x;
    this.y = -this.y;
    this.z = -this.z;
    return this;
  }
  
  public Vector3 normalizeLocal() {
    double len = length();
    if (len == 0) {
      this.x = 0.0; this.y = 0.0; this.z = 0.0;
      return this;
    }
    this.x /= len;
    this.y /= len;
    this.z /= len;
    return this;
  }
  
  public Vector3 normalizeSafeLocal() {
    double len = length();
    if (len > 0) {
      this.x /= len; this.y /= len; this.z /= len;
    } else {
      this.x = 0.0; this.y = 1.0; this.z = 0.0;
    }
    return this;
  }
  
  public Vector3 crossLocal(Vector3 other, Vector3 target) {
    double tx = this.y * other.z - this.z * other.y;
    double ty = this.z * other.x - this.x * other.z;
    double tz = this.x * other.y - this.y * other.x;
    return target.set(tx, ty, tz);
  }
  
  public Vector3 reflectLocal(Vector3 normal, Vector3 target) {
    double factor = 2.0 * this.dot(normal);
    target.set(normal).multiplyLocal(factor);
    this.subtractLocal(target);
    return this;
  }
  
  // =========================================================================
  // GC-FRIENDLY DIELECTRIC METHODS - PETER SHIRLEY EXACT
  // =========================================================================
  
  /**
   * High-performance refraction in-place using Peter Shirley's exact formula.
   * 
   * @param normal The surface normal (should be normalized, pointing outward)
   * @param ni_over_nt The ratio of indices of refraction (n1/n2)
   * @param target The vector instance that will store the refraction result
   * @return true if refraction succeeded, false if total internal reflection occurred
   */ 
public boolean refractLocal(Vector3 normal, double eta, Vector3 target) {
    double cosI = this.dot(normal);
    double sinT2 = eta * eta * (1.0 - cosI * cosI);
    
    if (sinT2 > 1.0) {
        return false;
    }
    
    double cosT = Math.sqrt(1.0 - sinT2);
    target.set(this);
    target.scaleLocal(eta);
    target.addLocal(normal.scale(-(eta * cosI + cosT)));  // EKSİ işareti!
    target.normalizeLocal();
    
    return true;
}

  /**
   * Convenience method for GC-friendly refraction with two indices.
   */
  public boolean refractLocal(Vector3 normal, double n1, double n2, Vector3 target) {
    return this.refractLocal(normal, n1 / n2, target);
  }
  
  /**
   * High-performance Schlick Fresnel (GC-friendly).
   */
  public static double schlickLocal(double cosine, double refIdx) {
    double r0 = (1.0 - refIdx) / (1.0 + refIdx);
    r0 = r0 * r0;
    return r0 + (1.0 - r0) * Math.pow(1.0 - cosine, 5.0);
  }
  
  public static double schlickLocal(double cosine, double n1, double n2) {
    return schlickLocal(cosine, n2 / n1);
  }
  
  // =========================================================================
  // STATIC HELPERS
  // =========================================================================
  
  public static Vector3 randomInUnitSphere(Random rand) {
    Vector3 p;
    do {
      p = new Vector3(
        rand.nextDouble() * 2 - 1,
        rand.nextDouble() * 2 - 1,
        rand.nextDouble() * 2 - 1
      );
    } while (p.lengthSquared() >= 1.0);
    return p;
  }
  
  public static Vector3 randomInUnitSphereLocal(Random rand, Vector3 target) {
    do {
      target.set(
        rand.nextDouble() * 2.0 - 1.0,
        rand.nextDouble() * 2.0 - 1.0,
        rand.nextDouble() * 2.0 - 1.0
      );
    } while (target.lengthSquared() >= 1.0);
    return target;
  }
  
  public static Vector3 reflect(Vector3 incident, Vector3 normal) {
    return incident.subtract(normal.scale(2 * incident.dot(normal)));
  }
  
  public Vector3 transformNormalLocal(Matrix4 matrix, Vector3 target) {
    Matrix4 inverseTranspose = matrix.inverseTransposeForNormal();
    if (inverseTranspose == null) {
      return target.set(0, 0, 0);
    }
    double tx = inverseTranspose.get(0, 0) * x + inverseTranspose.get(0, 1) * y + inverseTranspose.get(0, 2) * z;
    double ty = inverseTranspose.get(1, 0) * x + inverseTranspose.get(1, 1) * y + inverseTranspose.get(1, 2) * z;
    double tz = inverseTranspose.get(2, 0) * x + inverseTranspose.get(2, 1) * y + inverseTranspose.get(2, 2) * z;
    return target.set(tx, ty, tz).normalizeLocal();
  }
  
  // =========================================================================
  // TO STRING
  // =========================================================================
  
  @Override
  public String toString() {
    return String.format(java.util.Locale.US, "V(%.2f, %.2f, %.2f)", x, y, z);
  }
  
}
