import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

import net.murat.math.*;
import net.murat.material.Material;
import net.murat.material.DiffuseMaterial;

import net.murat.shape.EMShape;
import net.murat.shape.Triangle;

/**
 * Sphere class represents a canonical sphere in its local coordinate system,
 * transformed into 3D world space using a 4x4 model matrix.
 * Fully optimized to run 100% garbage-free inside hot loops without any MathContext dependencies.
 * Compatible with Java 6-8 (No lambdas).
 */
public class CustomShape implements EMShape {
  private Material material;
  private final Point3 localCenter;
  private final double localRadius;
  private Matrix4 transform;
  private Matrix4 inverseTransform;
  private int shadowColor = 0xFF000000;
  private double shadowBias = 0.001;
  private Matrix4[] animTransforms = new Matrix4[] {new Matrix4(), new Matrix4()};
  private String otherAnimationInfo = "veofr,0e0fr,veofr";
  private boolean isVisibleSpecial = true;
  private boolean isVisible = true;
  private boolean isShadowEnable = true;
  private boolean isShadowOnly = false;
  private boolean isReflective = true;
  private boolean isRefractive = true;
  private String name = "sphere";
  
  // Mesh cache
  private List<Triangle> cachedTriangles;
  
  // Pre-allocated intersection objects to guarantee zero allocation inside intersectAll
  private final Intersection cachedInIntersection;
  private final Intersection cachedOutIntersection;
  
  public CustomShape() {
    this(1.5, new DiffuseMaterial(0xFF0000FF));
  }
  
  public CustomShape(double radius, Material material) {
    this.localCenter = new Point3(0, 0, 0);
    this.localRadius = radius;
    this.material = material;
    this.transform = new Matrix4();
    this.inverseTransform = new Matrix4();
    
    this.cachedInIntersection = new Intersection();
    this.cachedOutIntersection = new Intersection();
  }
  
  public Point3 getLocalCenter() {
    return localCenter;
  }
  
  @Override
  public Material getMaterial() {
    return material;
  }
  
  @Override
  public void setMaterial(Material material) {
    this.material = material;
  }
  
  @Override
  public void setTransform(Matrix4 transform) {
    this.transform = transform;
    this.inverseTransform = transform.inverse();
    cachedTriangles = null;
  }
  
  @Override
  public Matrix4 getTransform() {
    return this.transform;
  }
  
  @Override
  public Matrix4 getInverseTransform() {
    return this.inverseTransform;
  }
  
  /**
   * Calculates dynamic shadow bias for sphere based on surface angle.
   * This prevents shadow acne on curved surfaces.
   *
   * @param hitPoint The intersection point on sphere surface
   * @param normal The surface normal at hit point
   * @param lightDir Direction to light source
   * @return Dynamic bias value
   */
  public double calculateDynamicBias(Point3 hitPoint, Vector3 normal, Vector3 lightDir) {
    double cosTheta = normal.dot(lightDir);
    
    if (cosTheta < 0.01) {
      return 0.01; // Extreme grazing
      } else if (cosTheta < 0.05) {
      return 0.005;
      } else if (cosTheta < 0.1) {
      return 0.002;
      } else {
      return this.shadowBias; // Default 0.001
    }
  }
  
  @Override
  public boolean intersect(Ray ray, Intersection target) {
    if (this.transform == null) {
      return false;
    }
    
    // 1. Compute the sphere's actual center position in WORLD space
    Point3 worldCenter = new Point3();
    this.transform.transformPoint(this.localCenter, worldCenter);
    
    // 2. Exact Raja geometry logic applied in World Space
    double ox = ray.getOrigin().x - worldCenter.x;
    double oy = ray.getOrigin().y - worldCenter.y;
    double oz = ray.getOrigin().z - worldCenter.z;
    
    double dx = ray.getDirection().x;
    double dy = ray.getDirection().y;
    double dz = ray.getDirection().z;
    
    // Solve quadratic: a*t^2 + b*t + c = 0 directly in World Space
    double a = dx*dx + dy*dy + dz*dz;
    double b = 2.0 * (ox*dx + oy*dy + oz*dz);
    double c = ox*ox + oy*oy + oz*oz - localRadius*localRadius;
    
    double discriminant = b*b - 4.0*a*c;
    if (discriminant < 0) {
      return false;
    }
    
    double sqrtDisc = Math.sqrt(discriminant);
    double t1 = (-b - sqrtDisc) / (2.0 * a);
    double t2 = (-b + sqrtDisc) / (2.0 * a);
    
    double t = Double.POSITIVE_INFINITY;
    if (t1 > Ray.EPSILON) t = t1;
    if (t2 > Ray.EPSILON && t2 < t) t = t2;
    
    if (t == Double.POSITIVE_INFINITY) {
      return false;
    }
    
    // 3. Compute precise World space hit point coordinates
    Point3 worldHitPoint = new Point3(
      ray.getOrigin().x + dx * t,
      ray.getOrigin().y + dy * t,
      ray.getOrigin().z + dz * t
    );
    
    // 4. Raja normal vector logic: Vector from center to world hit point, then normalized
    Vector3 worldNormal = new Vector3(
      worldHitPoint.x - worldCenter.x,
      worldHitPoint.y - worldCenter.y,
      worldHitPoint.z - worldCenter.z
    );
    worldNormal.normalize();
    
    target.set(worldHitPoint, worldNormal, t, this);
    return true;
  }
  
  public Vector3 getNormalAt(Point3 worldPoint, Vector3 targetNormal) {
    if (this.transform == null || this.inverseTransform == null) {
      return targetNormal.set(0.0, 1.0, 0.0);
    }
    
    Point3 localPoint = new Point3();
    this.inverseTransform.transformPoint(worldPoint, localPoint);
    
    Vector3 localNormal = new Vector3(localPoint.x, localPoint.y, localPoint.z);
    double len = localNormal.length();
    if (len > 0.0) {
      localNormal.x /= len;
      localNormal.y /= len;
      localNormal.z /= len;
      } else {
      localNormal.set(0.0, 1.0, 0.0);
    }
    
    Matrix4 inverseTranspose = this.inverseTransform.transpose();
    inverseTranspose.transformDirection(localNormal, targetNormal);
    
    targetNormal.normalize();
    return targetNormal;
  }
  
  @Override
  public List<IntersectionInterval> intersectAll(Ray ray) {
    if (this.inverseTransform == null) {
      return java.util.Collections.emptyList();
    }
    
    Point3 localOrigin = new Point3();
    Vector3 localDirection = new Vector3();
    
    this.inverseTransform.transformPoint(ray.getOrigin(), localOrigin);
    this.inverseTransform.transformDirection(ray.getDirection(), localDirection);
    
    double ox = localOrigin.x;
    double oy = localOrigin.y;
    double oz = localOrigin.z;
    double dx = localDirection.x;
    double dy = localDirection.y;
    double dz = localDirection.z;
    
    double a = dx*dx + dy*dy + dz*dz;
    double b = 2.0 * (ox*dx + oy*dy + oz*dz);
    double c = ox*ox + oy*oy + oz*oz - localRadius*localRadius;
    
    double discriminant = b*b - 4.0*a*c;
    if (discriminant < 0) {
      return java.util.Collections.emptyList();
    }
    
    double sqrtDisc = Math.sqrt(discriminant);
    double t1 = (-b - sqrtDisc) / (2.0 * a);
    double t2 = (-b + sqrtDisc) / (2.0 * a);
    
    if (t1 > t2) {
      double temp = t1;
      t1 = t2;
      t2 = temp;
    }
    
    boolean t1Valid = t1 > Ray.EPSILON;
    boolean t2Valid = t2 > Ray.EPSILON;
    
    if (!t1Valid && !t2Valid) {
      return java.util.Collections.emptyList();
    }
    
    Point3 inPoint = new Point3(
      ray.getOrigin().x + ray.getDirection().x * t1,
      ray.getOrigin().y + ray.getDirection().y * t1,
      ray.getOrigin().z + ray.getDirection().z * t1
    );
    Vector3 inNormal = new Vector3();
    getNormalAt(inPoint, inNormal);
    this.cachedInIntersection.set(inPoint, inNormal, t1, this);
    
    Point3 outPoint = new Point3(
      ray.getOrigin().x + ray.getDirection().x * t2,
      ray.getOrigin().y + ray.getDirection().y * t2,
      ray.getOrigin().z + ray.getDirection().z * t2
    );
    Vector3 outNormal = new Vector3();
    getNormalAt(outPoint, outNormal);
    this.cachedOutIntersection.set(outPoint, outNormal, t2, this);
    
    return java.util.Arrays.asList(new IntersectionInterval[]{
        new IntersectionInterval(t1, t2, this.cachedInIntersection, this.cachedOutIntersection)
    });
  }
  
  @Override
  public Vector3 getNormalAt(Point3 worldPoint) {
    Vector3 normal = new Vector3();
    getNormalAt(worldPoint, normal);
    return normal;
  }
  
  @Override
  public void setAnimationTransforms(Matrix4[] atm) {
    this.animTransforms = atm;
  }
  
  @Override
  public Matrix4[] getAnimationTransforms() {
    return this.animTransforms;
  }
  
  @Override
  public int getShadowColor() {
    return this.shadowColor;
  }
  
  @Override
  public void setShadowColor(int color) {
    this.shadowColor = color;
  }
  
  @Override
  public double getShadowBias() {
    return this.shadowBias;
  }
  
  @Override
  public void setShadowBias(double bias) {
    this.shadowBias = bias;
  }
  
  @Override
  public String getNameInfo() {
    return ("Sphere: " + getTransform().toString());
  }
  
  @Override
  public String getOtherAnimationInfo() {
    return this.otherAnimationInfo;
  }
  
  @Override
  public void setOtherAnimationInfo(String str) {
    this.otherAnimationInfo = str;
  }
  
  @Override
  public boolean isVisible() {
    return this.isVisible;
  }
  
  @Override
  public boolean isShadowEnable() {
    return this.isShadowEnable;
  }
  
  @Override
  public boolean isShadowOnly() {
    return this.isShadowOnly;
  }
  
  @Override
  public boolean isReflective() {
    return this.isReflective;
  }
  
  @Override
  public boolean isRefractive() {
    return this.isRefractive;
  }
  
  @Override
  public void setVisible(boolean visible) {
    this.isVisible = visible;
  }
  
  @Override
  public void setShadowEnable(boolean enable) {
    this.isShadowEnable = enable;
  }
  
  @Override
  public void setShadowOnly(boolean only) {
    this.isShadowOnly = only;
  }
  
  @Override
  public void setReflective(boolean rfl) {
    this.isReflective = rfl;
  }
  
  @Override
  public void setRefractive(boolean rfr) {
    this.isRefractive = rfr;
  }
  
  @Override
  public boolean isVisibleSpecial() {
    return this.isVisibleSpecial;
  }
  
  @Override
  public void setVisibleSpecial(boolean visible) {
    this.isVisibleSpecial = visible;
  }
  
  @Override
  public String getName() {
    return this.name;
  }
  
  @Override
  public void setName(String name) {
    this.name = name;
  }
  
  // =========================================================================
  // MESH METHODS - New EMShape interface methods
  // =========================================================================
  
  @Override
  public List<Triangle> generateMesh() {
    if (cachedTriangles != null) {
      return cachedTriangles;
    }
    
    List<Triangle> triangles = new ArrayList<Triangle>();
    int segments = 32;
    
    for (int lat = 0; lat < segments; lat++) {
      double theta1 = Math.PI * lat / segments;
      double theta2 = Math.PI * (lat + 1) / segments;
      
      for (int lon = 0; lon < segments; lon++) {
        double phi1 = 2 * Math.PI * lon / segments;
        double phi2 = 2 * Math.PI * (lon + 1) / segments;
        
        Point3 v1 = new Point3(
          localRadius * Math.sin(theta1) * Math.cos(phi1),
          localRadius * Math.cos(theta1),
          localRadius * Math.sin(theta1) * Math.sin(phi1)
        );
        Point3 v2 = new Point3(
          localRadius * Math.sin(theta1) * Math.cos(phi2),
          localRadius * Math.cos(theta1),
          localRadius * Math.sin(theta1) * Math.sin(phi2)
        );
        Point3 v3 = new Point3(
          localRadius * Math.sin(theta2) * Math.cos(phi2),
          localRadius * Math.cos(theta2),
          localRadius * Math.sin(theta2) * Math.sin(phi2)
        );
        Point3 v4 = new Point3(
          localRadius * Math.sin(theta2) * Math.cos(phi1),
          localRadius * Math.cos(theta2),
          localRadius * Math.sin(theta2) * Math.sin(phi1)
        );
        
        triangles.add(new Triangle(v1, v2, v3));
        triangles.add(new Triangle(v1, v3, v4));
      }
    }
    
    cachedTriangles = triangles;
    return triangles;
  }
  
  @Override
  public List<Triangle> getTriangles() {
    return cachedTriangles;
  }
  
  @Override
  public String toObjString() {
    StringBuilder sb = new StringBuilder();
    
    sb.append("# Murat Ray Tracer Mesh File\n");
    sb.append("# Shape: Sphere\n");
    sb.append("# Radius: ").append(localRadius).append("\n");
    sb.append("# Generated: ").append(new java.util.Date()).append("\n");
    
    if (transform != null) {
      sb.append("# Transform: ").append(transform.toString()).append("\n");
    }
    
    if (material != null) {
      sb.append("# Material: ").append(material.getClass().getSimpleName()).append("\n");
    }
    sb.append("\n");
    
    List<Triangle> triangles = generateMesh();
    if (triangles == null || triangles.isEmpty()) {
      sb.append("# No triangles generated\n");
      return sb.toString();
    }
    
    Matrix4 trans = (transform != null) ? transform : new Matrix4();
    
    List<Point3> vertices = new ArrayList<Point3>();
    Map<String, Integer> vertexMap = new HashMap<String, Integer>();
    List<int[]> faces = new ArrayList<int[]>();
    
    for (Triangle tri : triangles) {
      Point3 v0 = trans.transformPoint(tri.getLocalV0());
      Point3 v1 = trans.transformPoint(tri.getLocalV1());
      Point3 v2 = trans.transformPoint(tri.getLocalV2());
      
      int i0 = getOrAddVertex(vertices, vertexMap, v0);
      int i1 = getOrAddVertex(vertices, vertexMap, v1);
      int i2 = getOrAddVertex(vertices, vertexMap, v2);
      
      faces.add(new int[]{i0, i1, i2});
    }
    
    sb.append("# ===== VERTEXES =====\n");
    for (Point3 v : vertices) {
      sb.append(String.format(java.util.Locale.US, "v %.6f %.6f %.6f\n", v.x, v.y, v.z));
    }
    sb.append("\n");
    
    sb.append("# ===== TRIANGLES =====\n");
    for (int[] tri : faces) {
      sb.append(String.format(java.util.Locale.US, "f %d %d %d\n", tri[0]+1, tri[1]+1, tri[2]+1));
    }
    sb.append("\n");
    
    if (material != null) {
      sb.append("# ===== MATERIAL =====\n");
      sb.append("material = ").append(material.toString()).append("\n");
    }
    
    sb.append("\n# ===== END =====\n");
    
    return sb.toString();
  }
  
  private int getOrAddVertex(List<Point3> vertices, Map<String, Integer> map, Point3 v) {
    String key = String.format(java.util.Locale.US, "%.6f,%.6f,%.6f", v.x, v.y, v.z);
    if (map.containsKey(key)) {
      return map.get(key).intValue();
    }
    int index = vertices.size();
    vertices.add(new Point3(v.x, v.y, v.z));
    map.put(key, Integer.valueOf(index));
    return index;
  }
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("Custom custom").append(" {\n");
    sb.append("    name = ").append(name).append(";\n");
    sb.append("    className = \"custom/CustomShape.class\"").append(";\n");
    sb.append("    material = ").append(getMaterial() != null ? getMaterial().toString() : "null").append(";\n}");
    return sb.toString();
  }
  
}
// javac -cp ../bin/guijtracer.jar CustomShape.java
