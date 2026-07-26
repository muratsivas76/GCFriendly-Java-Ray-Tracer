package net.murat.material;

import net.murat.math.*;
import net.murat.light.*;
import net.murat.util.ColorUtil;

/**
 * MetallicMaterial represents a metallic surface with strong, colored specular highlights
 * and typically low diffuse reflection. It is designed to work with ray tracing
 * that handles reflections recursively.
 * This material now fully implements the extended Material interface.
 */
public class MetallicMaterial implements Material {
    private int metallicColorPacked;
    private int specularColorPacked;
    private double reflectivity;
    private double shininess;
    private double ambientCoefficient;
    private double diffuseCoefficient;
    private double specularCoefficient;
    
    private final double ior = 1.0;
    private final double transparency = 0.0;
    private Matrix4 objectInverseTransform;
    private Matrix4 inverseTransposeTransform;
    
    // ===== GC DOSTU: PRE-ALLOCATED TEMP OBJECTS =====
    private final Point3 tempViewerPoint = new Point3();
    private final Point3 tempLocalPoint = new Point3();
    private final Vector3 tempLocalNormal = new Vector3();
    private final Vector3 tempViewDir = new Vector3();
    private final Vector3 tempReflectDir = new Vector3();
    private final Vector3 tempLightDir = new Vector3();
    private final Vector3 tempResult = new Vector3();
    private final LightProperties tempLightProps = new LightProperties();
    
    public MetallicMaterial(int metallicColor, int specularColor, 
                          double reflectivity, double shininess,
                          double ambientCoefficient, double diffuseCoefficient, 
                          double specularCoefficient, Matrix4 objectInverseTransform) {
        this.metallicColorPacked = metallicColor;
        this.specularColorPacked = specularColor;
        this.reflectivity = Math.max(0.0, Math.min(1.0, reflectivity));
        this.shininess = Math.max(1.0, shininess);
        this.ambientCoefficient = Math.max(0.0, Math.min(1.0, ambientCoefficient));
        this.diffuseCoefficient = Math.max(0.0, Math.min(1.0, diffuseCoefficient));
        this.specularCoefficient = Math.max(0.0, Math.min(1.0, specularCoefficient));
        this.objectInverseTransform = objectInverseTransform != null ? objectInverseTransform : new Matrix4();
        this.inverseTransposeTransform = this.objectInverseTransform.inverseTransposeForNormal();
    }
    
    public MetallicMaterial(int metallicColor, int specularColor, 
                          double reflectivity, double shininess, Matrix4 objectInverseTransform) {
        this(metallicColor, specularColor, reflectivity, shininess, 0.1, 0.3, 0.9, objectInverseTransform);
    }
    
    @Override
    public void setObjectTransform(Matrix4 tm) {
        this.objectInverseTransform = tm != null ? tm : new Matrix4();
        this.inverseTransposeTransform = this.objectInverseTransform.inverseTransposeForNormal();
    }
    
    @Override
    public int getColorAt(Point3 point, Vector3 normal, Light light, Point3 viewerPos) {
        // Ambient light fast exit
        if (light instanceof MuratAmbientLight) {
            double ambientIntensity = ((MuratAmbientLight) light).getIntensity();
            return ColorUtil.multiplyColor(metallicColorPacked, ambientCoefficient * ambientIntensity);
        }
        
        // ===== LIGHTPROPERTIES - ZERO ALLOCATION =====
        LightProperties.getLightProperties(light, point, tempLightProps);
        
        // Light direction from tempLightProps
        tempLightDir.set(tempLightProps.direction);
        double intensity = tempLightProps.intensity;
        int lightColor = tempLightProps.color;
        
        // Diffuse
        double NdotL = Math.max(0.0, normal.dot(tempLightDir));
        int diffuse = ColorUtil.multiplyColors(
            metallicColorPacked, lightColor, 
            diffuseCoefficient * intensity * NdotL
        );
        
        // View direction - ZERO ALLOCATION
        tempViewerPoint.set(viewerPos);
        tempViewDir.set(tempViewerPoint);
        tempViewDir.subtractLocal(point);
        tempViewDir.normalizeLocal();
        
        // Reflection direction - ZERO ALLOCATION
        tempReflectDir.set(tempLightDir);
        tempReflectDir.negateLocal();
        tempReflectDir.reflectLocal(normal, tempReflectDir);
        
        // Specular
        double RdotV = Math.max(0.0, tempReflectDir.dot(tempViewDir));
        double specularIntensity = Math.pow(RdotV, shininess);
        
        int specular = ColorUtil.multiplyColors(
            specularColorPacked, lightColor,
            specularCoefficient * intensity * specularIntensity
        );
        
        return ColorUtil.add(diffuse, specular);
    }
    
    @Override public double getReflectivity() { return reflectivity; }
    @Override public double getIndexOfRefraction() { return ior; }
    @Override public double getTransparency() { return transparency; }
    
    public int getMetallicColorPacked() { return metallicColorPacked; }
    public int getSpecularColorPacked() { return specularColorPacked; }
    public double getShininess() { return shininess; }
    public double getAmbientCoefficient() { return ambientCoefficient; }
    public double getDiffuseCoefficient() { return diffuseCoefficient; }
    public double getSpecularCoefficient() { return specularCoefficient; }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("MetallicMaterial metallicmaterial {\n");
        sb.append("        metallicColor = ").append(ColorUtil.toColorString(metallicColorPacked)).append(";\n");
        sb.append("        specularColor = ").append(ColorUtil.toColorString(specularColorPacked)).append(";\n");
        sb.append("        reflectivity = ").append(reflectivity).append(";\n");
        sb.append("        shininess = ").append(shininess).append(";\n");
        sb.append("        ambient = ").append(ambientCoefficient).append(";\n");
        sb.append("        diffuse = ").append(diffuseCoefficient).append(";\n");
        sb.append("        specular = ").append(specularCoefficient).append(";\n");
        sb.append("    }");
        return sb.toString();
    }
    
}
