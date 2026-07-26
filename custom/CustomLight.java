import net.murat.math.Point3;
import net.murat.math.Vector3;
import net.murat.math.Ray;
import net.murat.lovert.Scene;
import net.murat.util.ColorUtil;

import net.murat.light.Light;

/**
 * Represents a point light source with attenuation support.
 * Streamlined and fully optimized to run 100% garbage-free in high-performance rendering loops.
 */
public class CustomLight implements Light {
  private Point3 position;
  private int color;
  private double intensity;
  private final double constantAttenuation;
  private final double linearAttenuation;
  private final double quadraticAttenuation;
  private String name = "point";
  
  // Animation delta values
  private double[] incDecIntensity = new double[] {0.0, 0.0};
  private double[] positionDelta = new double[] {0.0, 0.0, 0.0};
  private int[] colorDelta = new int[] {0, 0, 0, 0};
  
  // ===== GC DOSTU: PRE-ALLOCATED TEMP OBJECTS =====
  private final Point3 tempPoint1 = new Point3();
  private final Vector3 tempVector1 = new Vector3();
  private final Vector3 tempVector2 = new Vector3();
  private final Vector3 tempDirection = new Vector3();
  private final Ray tempRay = new Ray(new Point3(), new Vector3(), 1.0);
  
  public CustomLight() {
	this(new Point3(), 0xFFFFFFFF, 1.0, 1.0, 0.1, 0.01);  
  }
  
  public CustomLight(Point3 position, int color, double intensity) {
    this(position, color, intensity, 1.0, 0.1, 0.01);
  }
  
  public CustomLight(Point3 position, int color, double intensity,
    double constantAttenuation, double linearAttenuation, double quadraticAttenuation) {
    this.position = position;
    this.color = color;
    this.intensity = Math.max(0, intensity);
    this.constantAttenuation = Math.max(0, constantAttenuation);
    this.linearAttenuation = Math.max(0, linearAttenuation);
    this.quadraticAttenuation = Math.max(0, quadraticAttenuation);
  }
  
  // ============================================================
  // LIGHT INTERFACE - POSITION
  // ============================================================
  
  @Override
  public Point3 getPosition() {
    return position;
  }
  
  @Override
  public void setPosition(Point3 position) {
    this.position.set(position);
  }
  
  // ============================================================
  // LIGHT INTERFACE - COLOR
  // ============================================================
  
  @Override
  public int getColor() {
    return color;
  }
  
  @Override
  public void setColor(int color) {
    this.color = color;
  }
  
  // ============================================================
  // LIGHT INTERFACE - INTENSITY
  // ============================================================
  
  @Override
  public void setIntensity(double intensity) {
    this.intensity = intensity;
  }
  
  @Override
  public double getIntensity() {
    return intensity;
  }
  
  @Override
  public void setIncDecIntensity(double[] delta) {
    this.incDecIntensity = delta;
  }
  
  @Override
  public double[] getIncDecIntensity() {
    return this.incDecIntensity;
  }
  
  // ============================================================
  // LIGHT INTERFACE - DIRECTION
  // ============================================================
  
  @Override
  public Vector3 getDirectionAt(Point3 point) {
    tempDirection.set(position).subtract(point);
    if (tempDirection.lengthSquared() < Ray.EPSILON * Ray.EPSILON) {
      return tempDirection.set(0, 0, 0);
    }
    return tempDirection.normalize();
  }
  
  @Override
  public Vector3 getDirectionTo(Point3 point) {
    tempDirection.set(point).subtract(position);
    if (tempDirection.lengthSquared() < Ray.EPSILON * Ray.EPSILON) {
      return tempDirection.set(0, 0, 0);
    }
    return tempDirection.normalize();
  }
  
  // ============================================================
  // LIGHT INTERFACE - INTENSITY CALCULATIONS
  // ============================================================
  
  @Override
  public double getAttenuatedIntensity(Point3 point) {
    double distance = position.distance(point);
    double attenuation = constantAttenuation +
    linearAttenuation * distance +
    quadraticAttenuation * distance * distance;
    return intensity / Math.max(attenuation, Ray.EPSILON);
  }
  
  @Override
  public double getIntensityAt(Point3 point) {
    return getAttenuatedIntensity(point);
  }
  
  // ============================================================
  // LIGHT INTERFACE - VISIBILITY
  // ============================================================
  
  @Override
  public boolean isVisibleFrom(Point3 point, Scene scene) {
    getDirectionTo(point, tempVector1);
    double distance = getDistanceTo(point);
    
    tempVector2.set(tempVector1).multiply(Ray.EPSILON * 10.0);
    tempPoint1.set(point).add(tempVector2);
    
    tempRay.set(tempPoint1, tempVector1, 1.0);
    
    return !scene.intersects(tempRay, distance - Ray.EPSILON);
  }
  
  // ============================================================
  // LIGHT INTERFACE - IDENTIFICATION
  // ============================================================
  
  @Override
  public String getName() {
    return this.name;
  }
  
  @Override
  public void setName(String name) {
    this.name = name;
  }
  
  // ============================================================
  // LIGHT INTERFACE - POSITION ANIMATION
  // ============================================================
  
  @Override
  public void setPositionDelta(double[] delta) {
    this.positionDelta = delta;
  }
  
  @Override
  public double[] getPositionDelta() {
    return this.positionDelta;
  }
  
  // ============================================================
  // LIGHT INTERFACE - COLOR ANIMATION
  // ============================================================
  
  @Override
  public void setColorDelta(int[] delta) {
    this.colorDelta = delta;
  }
  
  @Override
  public int[] getColorDelta() {
    return this.colorDelta;
  }
  
  // ============================================================
  // PRIVATE HELPERS
  // ============================================================
  
  public Vector3 getDirectionTo(Point3 point, Vector3 target) {
    target.set(point).subtract(position);
    if (target.lengthSquared() < Ray.EPSILON * Ray.EPSILON) {
      return target.set(0, 0, 0);
    }
    return target.normalize();
  }
  
  public double getDistanceTo(Point3 point) {
    return position.distance(point);
  }
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("CustomLight customlight").append(" {\n");
    sb.append("        className = \"custom/CustomLight.class\"");
    sb.append(";\n");
    sb.append("    }");
    return sb.toString();
  }
  
}
// javac -cp ../bin/guijtracer.jar CustomLight.java
