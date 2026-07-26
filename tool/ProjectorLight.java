package net.murat.light;

import net.murat.math.Point3;
import net.murat.math.Vector3;
import net.murat.math.Ray;
import net.murat.lovert.Scene;
import net.murat.util.ColorUtil;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * ProjectorLight - casts an image/texture onto surfaces like a slide projector.
 * 
 * Features:
 * - Texture projection with adjustable scale (uScale, vScale)
 * - Cone angle control for projection size
 * - Falloff (soft edges) for smooth transitions
 * - Attenuation support (constant, linear, quadratic)
 * - GC-friendly with pre-allocated temp objects
 * - Animation support for intensity, position, and color
 * 
 * @author Murat
 * @version 1.0
 */
public class ProjectorLight implements Light {
    
    // ===== PROPERTIES =====
    
    private Point3 position;
    private Vector3 direction;
    private int color;
    private double intensity;
    private double angle;           // Cone angle in radians
    private double falloff;         // Edge softness (0.0 = hard, 1.0 = soft)
    private BufferedImage texture;
    private String name = "projector";
    private String imagePath = "texture/turkeyFlag.png";
    
    // Texture scaling - controls how large the projected image appears
    private double uScale = 0.5;    // Horizontal scale (1.0 = full cone, 0.5 = half)
    private double vScale = 0.5;    // Vertical scale (1.0 = full cone, 0.5 = half)
    
    // Attenuation
    private final double constantAttenuation;
    private final double linearAttenuation;
    private final double quadraticAttenuation;
    
    // Animation delta values
    private double[] incDecIntensity = new double[] {0.0, 0.0};
    private double[] positionDelta = new double[] {0.0, 0.0, 0.0};
    private int[] colorDelta = new int[] {0, 0, 0, 0};
    
    // ===== GC FRIENDLY: PRE-ALLOCATED TEMP OBJECTS =====
    private final Point3 tempPoint1 = new Point3();
    private final Vector3 tempVector1 = new Vector3();
    private final Vector3 tempVector2 = new Vector3();
    private final Vector3 tempDirection = new Vector3();
    private final Vector3 tempToPoint = new Vector3();
    private final Vector3 tempUp = new Vector3();
    private final Vector3 tempRight = new Vector3();
    private final Ray tempRay = new Ray(new Point3(), new Vector3(), 1.0);
    private final double[] tempUV = new double[3];
    
    // ===== CONSTRUCTORS =====
    
    /**
     * Creates a projector light with default attenuation (constant=1.0).
     * 
     * @param position Light position in world space
     * @param direction Projection direction (will be normalized)
     * @param color Light color (ARGB format)
     * @param intensity Light intensity (0.0 - 1.0)
     * @param angleDegrees Cone angle in degrees
     * @param falloff Edge softness (0.0 = hard edge, 1.0 = very soft)
     * @param texture Image to project
     */
    public ProjectorLight(Point3 position, Vector3 direction, int color, double intensity,
                          double angleDegrees, double falloff, BufferedImage texture) {
        this(position, direction, color, intensity, angleDegrees, falloff, texture,
             1.0, 0.0, 0.0);
    }
    
    /**
     * Creates a projector light with full attenuation control.
     * 
     * @param position Light position in world space
     * @param direction Projection direction (will be normalized)
     * @param color Light color (ARGB format)
     * @param intensity Light intensity (0.0 - 1.0)
     * @param angleDegrees Cone angle in degrees
     * @param falloff Edge softness (0.0 = hard edge, 1.0 = very soft)
     * @param texture Image to project
     * @param constantAttenuation Constant attenuation factor
     * @param linearAttenuation Linear attenuation factor
     * @param quadraticAttenuation Quadratic attenuation factor
     */
    public ProjectorLight(Point3 position, Vector3 direction, int color, double intensity,
                          double angleDegrees, double falloff, BufferedImage texture,
                          double constantAttenuation, double linearAttenuation, 
                          double quadraticAttenuation) {
        this.position = position;
        this.direction = new Vector3();
        this.direction.set(direction);
        this.direction.normalizeLocal();
        this.color = color;
        this.intensity = Math.max(0, intensity);
        this.angle = Math.toRadians(angleDegrees);
        this.falloff = Math.max(0, Math.min(1, falloff));
        this.texture = texture;
        this.constantAttenuation = Math.max(0, constantAttenuation);
        this.linearAttenuation = Math.max(0, linearAttenuation);
        this.quadraticAttenuation = Math.max(0, quadraticAttenuation);
        
        // Default scale values - image fills 50% of the cone by default
        this.uScale = 0.5;
        this.vScale = 0.5;
        
        logDebugInfo();
    }
    
    /**
     * Creates a projector from an image file path.
     * 
     * @param position Light position in world space
     * @param direction Projection direction (will be normalized)
     * @param color Light color (ARGB format)
     * @param intensity Light intensity (0.0 - 1.0)
     * @param angleDegrees Cone angle in degrees
     * @param falloff Edge softness (0.0 = hard edge, 1.0 = very soft)
     * @param imagePath Path to the image file
     * @return New ProjectorLight instance
     * @throws IOException If the image cannot be loaded
     */
    public static ProjectorLight fromImage(Point3 position, Vector3 direction, int color,
                                           double intensity, double angleDegrees, 
                                           double falloff, String imagePath) throws IOException {
        BufferedImage img = ImageIO.read(new File(imagePath));
        return new ProjectorLight(position, direction, color, intensity, 
                                  angleDegrees, falloff, img);
    }
    
    // ===== PRIVATE HELPERS =====
    
    /**
     * Logs debug information about the projector configuration.
     */
    private void logDebugInfo() {
        System.out.println("Texture loaded: " + (texture != null));     
        if (texture != null) {
            System.out.println("=== PROJECTOR DEBUG ===");
            System.out.println("Texture: " + texture.getWidth() + "x" + texture.getHeight());
            System.out.println("Aspect ratio: " + (double)texture.getWidth() / texture.getHeight());
            System.out.println("Angle: " + Math.toDegrees(angle) + " degrees");
            System.out.println("Direction: " + direction);
            System.out.println("Position: " + position);
            System.out.println("uScale: " + uScale + ", vScale: " + vScale);
            System.out.println("========================");
        }
    }
    
    /**
     * Updates the orthonormal basis vectors for texture projection.
     */
    /**
    private void updateBasis() {
        tempUp.set(0, 1, 0);
        if (Math.abs(direction.dot(tempUp)) > 0.99) {
            tempUp.set(1, 0, 0);
        }
        tempRight.crossLocal(direction, tempUp).normalizeLocal();
        tempUp.crossLocal(tempRight, direction).normalizeLocal();
    }
    */
    
    /**
 * Updates the orthonormal basis vectors for texture projection.
 */
private void updateBasis() {
    tempUp.set(0, 1, 0);
    if (Math.abs(direction.dot(tempUp)) > 0.99) {
        tempUp.set(1, 0, 0);
    }
    tempRight.crossLocal(direction, tempUp).normalizeLocal();
    tempUp.crossLocal(tempRight, direction).normalizeLocal();
}

    /**
     * Computes the distance from the light to a point.
     */
    private double getDistanceTo(Point3 point) {
        return position.distance(point);
    }
    
    /**
     * Gets the normalized direction from light to point.
     */
    private Vector3 getDirectionToLocal(Point3 point, Vector3 target) {
        target.set(point).subtractLocal(position);
        if (target.lengthSquared() < Ray.EPSILON * Ray.EPSILON) {
            return target.set(0, 0, 0);
        }
        return target.normalizeLocal();
    }
    
    // ============================================================
    // LIGHT INTERFACE IMPLEMENTATION
    // ============================================================
    
    // ----- POSITION -----
    
    @Override
    public Point3 getPosition() {
        return position;
    }
    
    @Override
    public void setPosition(Point3 position) {
        this.position.set(position);
    }
    
    // ----- COLOR -----
    
    @Override
    public int getColor() {
        return color;
    }
    
    @Override
    public void setColor(int color) {
        this.color = color;
    }
    
    // ----- INTENSITY -----
    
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
    
    // ----- DIRECTION -----
    
    @Override
    public Vector3 getDirectionAt(Point3 point) {
        tempDirection.set(position).subtractLocal(point);
        if (tempDirection.lengthSquared() < Ray.EPSILON * Ray.EPSILON) {
            return tempDirection.set(0, 0, 0);
        }
        return tempDirection.normalizeLocal();
    }
    
    @Override
    public Vector3 getDirectionTo(Point3 point) {
        tempDirection.set(point).subtractLocal(position);
        if (tempDirection.lengthSquared() < Ray.EPSILON * Ray.EPSILON) {
            return tempDirection.set(0, 0, 0);
        }
        return tempDirection.normalizeLocal();
    }
    
    // ----- INTENSITY CALCULATIONS -----
    
    /**
     * Calculates the attenuated intensity at a given point.
     * Includes cone angle check, falloff, and distance attenuation.
     * 
     * @param point The point to calculate intensity at
     * @return Intensity value (0.0 if outside cone)
     */
    @Override
    public double getAttenuatedIntensity(Point3 point) {
        double baseIntensity = intensity;
        
        // Direction from light to point
        tempToPoint.set(point).subtractLocal(position);
        if (tempToPoint.lengthSquared() < Ray.EPSILON * Ray.EPSILON) {
            return baseIntensity; 
        }
        tempToPoint.normalizeLocal();
        
        // Cone check - if point is outside the cone, no light reaches it
        double cosAngle = tempToPoint.dot(direction);
        double cosHalfAngle = Math.cos(angle);
        
        if (cosAngle < cosHalfAngle) {
            return 0.0;
        }
        
        // Falloff calculation for soft edges
        double edgeFactor = 1.0;
        if (falloff > 0 && cosHalfAngle < 1.0) {
            double normalizedAngle = (cosAngle - cosHalfAngle) / (1.0 - cosHalfAngle);
            edgeFactor = Math.pow(normalizedAngle, 1.0 / (1.0 + falloff * 2.0));
        }
        
        // Distance attenuation
        double distance = position.distance(point);
        double attenuation = constantAttenuation 
                           + linearAttenuation * distance 
                           + quadraticAttenuation * distance * distance;
        if (attenuation > 0) {
            edgeFactor /= attenuation;
        }
        
        return baseIntensity * edgeFactor;
    }
    
    @Override
    public double getIntensityAt(Point3 point) {
        return getAttenuatedIntensity(point);
    }
    
    // ----- VISIBILITY -----
    
    @Override
    public boolean isVisibleFrom(Point3 point, Scene scene) {
        getDirectionToLocal(point, tempVector1);
        double distance = getDistanceTo(point);
        
        tempVector2.set(tempVector1).multiplyLocal(Ray.EPSILON * 10.0);
        tempPoint1.set(point).addLocal(tempVector2);
        
        tempRay.set(tempPoint1, tempVector1, 1.0);
        
        return !scene.intersects(tempRay, distance - Ray.EPSILON);
    }
    
    // ----- IDENTIFICATION -----
    
    @Override
    public String getName() {
        return this.name;
    }
    
    @Override
    public void setName(String name) {
        this.name = name;
    }
    
    // ----- ANIMATION -----
    
    @Override
    public void setPositionDelta(double[] delta) {
        this.positionDelta = delta;
    }
    
    @Override
    public double[] getPositionDelta() {
        return this.positionDelta;
    }
    
    @Override
    public void setColorDelta(int[] delta) {
        this.colorDelta = delta;
    }
    
    @Override
    public int[] getColorDelta() {
        return this.colorDelta;
    }
    
    // ============================================================
    // PROJECTOR SPECIFIC METHODS
    // ============================================================
    
    /**
     * Gets the projected texture color at a given point.
     * This method handles the texture mapping with scaling support.
     * 
     * @param point The point to sample the projected texture at
     * @return The texture color, or black if outside the cone
     */
    /**
    public int getColorAt(Point3 point) {
        tempToPoint.set(point).subtractLocal(position);
        double distance = tempToPoint.length();
        if (distance < Ray.EPSILON) {
            return color; 
        }
        tempToPoint.normalizeLocal();
        
        // Cone check - outside cone returns black
        double cosAngle = tempToPoint.dot(direction);
        double cosHalfAngle = Math.cos(angle);
        if (cosAngle < cosHalfAngle) {
            return 0x00000000;
        }
        
        if (texture != null) {
            // Calculate base UV coordinates using world space projection
            double u = (tempToPoint.x + 1.0) * 0.5;
            double v = (tempToPoint.y + 1.0) * 0.5;
            
            // Apply scale to control the projected image size
            // Center the image and scale it
            u = 0.5 + (u - 0.5) * uScale;
            v = 0.5 + (v - 0.5) * vScale;
            
            // Clamp to valid range
            u = Math.max(0, Math.min(1, u));
            v = Math.max(0, Math.min(1, v));
            
            // Map to texture coordinates
            int x = (int)(u * texture.getWidth()) % texture.getWidth();
            int y = (int)(v * texture.getHeight()) % texture.getHeight();
            x = Math.max(0, Math.min(texture.getWidth() - 1, x));
            y = Math.max(0, Math.min(texture.getHeight() - 1, y));
            
            return texture.getRGB(x, y);
        }
        
        return color;
    }
    */
    
public int getColorAt(Point3 point) {
    tempToPoint.set(point).subtractLocal(position);
    double distance = tempToPoint.length();
    if (distance < Ray.EPSILON) {
        return color; 
    }
    tempToPoint.normalizeLocal();
    
    // Cone check - outside cone returns black
    double cosAngle = tempToPoint.dot(direction);
    double cosHalfAngle = Math.cos(angle);
    if (cosAngle < cosHalfAngle) {
        return 0x00000000;
    }
    
    if (texture != null) {
        // Calculate base UV coordinates using world space projection
        double u = (tempToPoint.x + 1.0) * 0.5;
        double v = (tempToPoint.y + 1.0) * 0.5;
        
        // ===== SADECE BURASI DEĞİŞTİ (TEK SATIR) =====
        u = 0.5 + (u - 0.5) / uScale;  // BÖLME!
        v = 0.5 + (v - 0.5) / vScale;  // BÖLME!
        // =============================================
        
        // Clamp to valid range
        u = Math.max(0, Math.min(1, u));
        v = Math.max(0, Math.min(1, v));
        
        // Map to texture coordinates
        int x = (int)(u * texture.getWidth()) % texture.getWidth();
        int y = (int)(v * texture.getHeight()) % texture.getHeight();
        x = Math.max(0, Math.min(texture.getWidth() - 1, x));
        y = Math.max(0, Math.min(texture.getHeight() - 1, y));
        
        return texture.getRGB(x, y);
    }
    
    return color;
}

    // ============================================================
    // SCALE SETTERS AND GETTERS
    // ============================================================
    
    /**
     * Sets the horizontal texture scale.
     * Value 1.0 means the texture fills the entire cone width.
     * Value 0.5 means the texture fills half the cone width.
     * 
     * @param uScale Horizontal scale (0.01 to 1.0)
     */
    public void setUScale(double uScale) {
        this.uScale = Math.max(0.01, Math.min(1.0, uScale));
    }
    
    /**
     * Gets the horizontal texture scale.
     * 
     * @return Horizontal scale value
     */
    public double getUScale() {
        return uScale;
    }
    
    /**
     * Sets the vertical texture scale.
     * Value 1.0 means the texture fills the entire cone height.
     * Value 0.5 means the texture fills half the cone height.
     * 
     * @param vScale Vertical scale (0.01 to 1.0)
     */
    public void setVScale(double vScale) {
        this.vScale = Math.max(0.01, Math.min(1.0, vScale));
    }
    
    /**
     * Gets the vertical texture scale.
     * 
     * @return Vertical scale value
     */
    public double getVScale() {
        return vScale;
    }
    
    /**
     * Sets both horizontal and vertical texture scales simultaneously.
     * 
     * @param uScale Horizontal scale (0.01 to 1.0)
     * @param vScale Vertical scale (0.01 to 1.0)
     */
    public void setScale(double uScale, double vScale) {
        setUScale(uScale);
        setVScale(vScale);
    }
    
    /**
     * Sets uniform texture scale for both dimensions.
     * 
     * @param scale Uniform scale (0.01 to 1.0)
     */
    public void setScale(double scale) {
        setUScale(scale);
        setVScale(scale);
    }
    
    // ============================================================
    // OTHER SETTERS AND GETTERS
    // ============================================================
    
    public void setDirection(Vector3 direction) {
        this.direction.set(direction);
        this.direction.normalizeLocal();
        updateBasis();
    }
    
    public Vector3 getDirection() {
        return direction;
    }
    
    public void setAngle(double angleDegrees) {
        this.angle = Math.toRadians(angleDegrees);
    }
    
    public double getAngle() {
        return Math.toDegrees(angle);
    }
    
    public void setFalloff(double falloff) {
        this.falloff = Math.max(0, Math.min(1, falloff));
    }
    
    public double getFalloff() {
        return falloff;
    }
    
    public void setTexture(BufferedImage texture) {
        this.texture = texture;
    }
    
    public BufferedImage getTexture() {
        return texture;
    }
    
    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }
    
    public String getImagePath() {
        return imagePath;
    }
    
    // ============================================================
    // TO STRING
    // ============================================================
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("ProjectorLight ").append(name).append(" {\n");
        sb.append("        name = ").append(name).append(";\n");
        sb.append("        position = ").append(position).append(";\n");
        sb.append("        direction = ").append(direction).append(";\n");
        sb.append("        color = ").append(ColorUtil.toColorString(color)).append(";\n");
        sb.append("        intensity = ").append(intensity).append(";\n");
        sb.append("        angle = ").append(Math.toDegrees(angle)).append(";\n");
        sb.append("        falloff = ").append(falloff).append(";\n");
        sb.append("        uScale = ").append(uScale).append(";\n");
        sb.append("        vScale = ").append(vScale).append(";\n");
        sb.append("        texture = ").append(imagePath).append(";\n");
        sb.append("        constantAttenuation = ").append(constantAttenuation).append(";\n");
        sb.append("        linearAttenuation = ").append(linearAttenuation).append(";\n");
        sb.append("        quadraticAttenuation = ").append(quadraticAttenuation).append(";\n");
        sb.append("        firstAnimationIntensity = ").append(incDecIntensity[0]).append(";\n");
        sb.append("        secondAnimationIntensity = ").append(incDecIntensity[1]).append(";\n");
        sb.append("        positionDelta = [");
        sb.append(positionDelta[0]).append(", ").append(positionDelta[1]).append(", ").append(positionDelta[2]);
        sb.append("];\n");
        sb.append("        colorDelta = [");
        sb.append(colorDelta[0]).append(", ").append(colorDelta[1]);
        sb.append(", ").append(colorDelta[2]).append(", ").append(colorDelta[3]);
        sb.append("];\n");
        sb.append("    }");
        return sb.toString();
    }
    
}
