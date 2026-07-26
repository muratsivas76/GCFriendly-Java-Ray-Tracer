package net.murat.material;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import net.murat.math.*;
import net.murat.light.Light;
import net.murat.light.LightProperties;
import net.murat.util.ColorUtil;

/**
 * Represents a physically-inspired dielectric (glass-like) material.
 * Fully self-contained shading model with specular color control.
 *
 * Supports optional text and image overlays on the dielectric surface.
 * If no overlay is provided, behaves as a standard dielectric material.
 */
public class DielectricTextMaterial implements Material {
  
  // ============================================================
  // DIELECTRIC PROPERTIES (Birebir DielectricMaterial'dan)
  // ============================================================
  private int baseColor;
  private int specularColor;
  private double transparency;
  private double reflectivity;
  private double ior;
  private double shininess = 300.0;
  private double specularStrength = 3.0;
  
  private int baseR, baseG, baseB, baseA;
  private int specR, specG, specB, specA;
  private double baseAlphaFactor;
  private double specAlphaFactor;
  
  // ============================================================
  // OVERLAY PROPERTIES
  // ============================================================
  private String overlayText;
  private int textColorPacked;
  private int gradientColorPacked;
  private String gradientType;
  private int bgColorPacked;
  private String fontFamily;
  private int fontStyle;
  private int fontSize;
  private int textUOffset;
  private int textVOffset;
  
  private BufferedImage overlayImage;
  private int imageWidth;
  private int imageHeight;
  private int imageUOffset;
  private int imageVOffset;
  private String imagePath = "textures/turkeyFlag.png";
  
  private BufferedImage texture;
  private boolean hasOverlay = false;
  
  // ============================================================
  // TRANSFORM MATRICES
  // ============================================================
  private Matrix4 objectTransform;
  private Matrix4 inverseObjectTransform;
  private Matrix4 inverseTransposeTransform;
  private boolean hasTransform = false;
  
  // ============================================================
  // GC-FRIENDLY TEMP OBJECTS
  // ============================================================
  private final Vector3 tempNormal = new Vector3();
  private final Vector3 tempViewDir = new Vector3();
  private final Vector3 tempLightDir = new Vector3();
  private final Vector3 tempHalfVec = new Vector3();
  private final Point3 tempPoint = new Point3();
  private final LightProperties tempLightProps = new LightProperties();
  private final Vector3 tempTexNormal = new Vector3();
  
  // ============================================================
  // CONSTRUCTORS
  // ============================================================
  
  public DielectricTextMaterial() {
    this(0xFFFFFFFF, 0xFFFFFFFF, 0.5, 0.25, 1.52, 300.0, 3.0);
  }
  
  public DielectricTextMaterial(int baseColor, int specularColor,
    double transparency, double reflectivity, double ior,
    double shininess, double specularStrength) {
    this(baseColor, specularColor, transparency, reflectivity, ior,
      shininess, specularStrength,
      null, 0xFFFFFFFF, 0x00000000, "horizontal", 0x00000000,
      "Arial", Font.PLAIN, 48, 0, 0,
    null, 0, 0, 0, 0);
  }
  
  public DielectricTextMaterial(int baseColor, double transparency,
    double reflectivity, double ior,
    double shininess, double specularStrength) {
    this(baseColor, 0xFFFFFFFF, transparency, reflectivity, ior,
    shininess, specularStrength);
  }
  
  public DielectricTextMaterial(
    int baseColor, int specularColor,
    double transparency, double reflectivity, double ior,
    double shininess, double specularStrength,
    String overlayText, int textColor, int gradientColor,
    String gradientType, int bgColor,
    String fontFamily, int fontStyle, int fontSize,
    int textUOffset, int textVOffset,
    BufferedImage overlayImage, int imageWidth, int imageHeight,
    int imageUOffset, int imageVOffset) {
    
    // Dielectric init (birebir DielectricMaterial'dan)
    this.baseColor = baseColor;
    this.specularColor = specularColor;
    this.transparency = transparency;
    this.reflectivity = reflectivity;
    this.ior = ior;
    this.shininess = shininess;
    this.specularStrength = specularStrength;
    
    setBaseColor(baseColor);
    setSpecularColor(specularColor);
    
    this.objectTransform = new Matrix4();
    this.inverseObjectTransform = new Matrix4();
    this.inverseTransposeTransform = new Matrix4();
    
    // Overlay init
    this.overlayText = overlayText;
    this.textColorPacked = textColor;
    this.gradientColorPacked = gradientColor;
    this.gradientType = gradientType != null ? gradientType : "horizontal";
    this.bgColorPacked = bgColor;
    this.fontFamily = fontFamily != null ? fontFamily.replaceAll("_", " ") : "Arial";
    this.fontStyle = fontStyle;
    this.fontSize = fontSize > 0 ? fontSize : 48;
    this.textUOffset = textUOffset;
    this.textVOffset = textVOffset;
    
    this.overlayImage = overlayImage;
    this.imageWidth = imageWidth;
    this.imageHeight = imageHeight;
    this.imageUOffset = imageUOffset;
    this.imageVOffset = imageVOffset;
    
    this.hasOverlay = (this.overlayText != null && !this.overlayText.isEmpty()) || (this.overlayImage != null);
    
    if (this.hasOverlay) {
      this.texture = createOverlayTexture();
    }
  }
  
  // ============================================================
  // OVERLAY TEXTURE CREATION (Aynı)
  // ============================================================
  
  private BufferedImage createOverlayTexture() {
    final int size = 1024;
    BufferedImage tex = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g2d = tex.createGraphics();
    
    g2d.setComposite(AlphaComposite.Clear);
    g2d.fillRect(0, 0, size, size);
    
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    g2d.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
    g2d.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
    
    g2d.setComposite(AlphaComposite.Src);
    
    // Background
    int bgR = (bgColorPacked >> 16) & 0xFF;
    int bgG = (bgColorPacked >> 8) & 0xFF;
    int bgB = bgColorPacked & 0xFF;
    int bgA = (bgColorPacked >> 24) & 0xFF;
    g2d.setColor(new Color(bgR, bgG, bgB, bgA));
    g2d.fillRect(0, 0, size, size);
    
    g2d.setComposite(AlphaComposite.SrcOver);
    
    if (overlayImage != null) {
      int imgX = ((size - imageWidth) / 2) + imageUOffset;
      int imgY = ((size - imageHeight) / 2) + imageVOffset;
      g2d.drawImage(overlayImage, imgX, imgY, imageWidth, imageHeight, null);
    }
    
    if (overlayText != null && !overlayText.isEmpty()) {
      Font font;
      try {
        font = new Font(fontFamily, fontStyle, fontSize);
        } catch (Exception e) {
        font = new Font("Arial", fontStyle, fontSize);
      }
      g2d.setFont(font);
      
      FontMetrics fm = g2d.getFontMetrics();
      int textWidth = fm.stringWidth(overlayText);
      int textHeight = fm.getHeight();
      int ascent = fm.getAscent();
      
      int x = ((size - textWidth) / 2) + textUOffset;
      int y = ((size - textHeight) / 2) + (ascent * 2) + (textHeight / 3) + textVOffset;
      
      if (gradientColorPacked != 0x00000000) {
        int tR = (textColorPacked >> 16) & 0xFF;
        int tG = (textColorPacked >> 8) & 0xFF;
        int tB = textColorPacked & 0xFF;
        int tA = (textColorPacked >> 24) & 0xFF;
        int gR = (gradientColorPacked >> 16) & 0xFF;
        int gG = (gradientColorPacked >> 8) & 0xFF;
        int gB = gradientColorPacked & 0xFF;
        int gA = (gradientColorPacked >> 24) & 0xFF;
        GradientPaint gradient = createGradient(x, y - ascent, textWidth, textHeight,
        new Color(tR, tG, tB, tA), new Color(gR, gG, gB, gA));
        g2d.setPaint(gradient);
        } else {
        int tR = (textColorPacked >> 16) & 0xFF;
        int tG = (textColorPacked >> 8) & 0xFF;
        int tB = textColorPacked & 0xFF;
        int tA = (textColorPacked >> 24) & 0xFF;
        g2d.setColor(new Color(tR, tG, tB, tA));
      }
      
      g2d.drawString(overlayText, x, y);
    }
    
    g2d.dispose();
    return tex;
  }
  
  private GradientPaint createGradient(float x, float y, float width, float height, Color start, Color end) {
    String gt = gradientType != null ? gradientType.toLowerCase() : "horizontal";
    if ("vertical".equals(gt)) {
      return new GradientPaint(x, y, start, x, y + height / 2, end, true);
      } else if ("diagonal".equals(gt)) {
      return new GradientPaint(x, y, start, x + width / 3, y + height / 5, end, true);
      } else {
      return new GradientPaint(x, y, start, x + width / 3, y, end, true);
    }
  }
  
  // ============================================================
  // TEXTURE MAPPING (DÜZELTİLDİ)
  // ============================================================
  
  private int getTextureColor(Vector3 worldNormal) {
    if (texture == null || !hasOverlay) return 0x00000000;
    
    // World normal'i kullan - transform yok
    double nx = worldNormal.x;
    double ny = worldNormal.y;
    double nz = worldNormal.z;
    
    // Spherical mapping
    double phi = Math.atan2(nz, nx);
    double theta = Math.asin(Math.max(-1.0, Math.min(1.0, ny)));
    
    double u = 1.0 - (phi + Math.PI) / (2 * Math.PI);
    double v = 1.0 - (theta + Math.PI / 2) / Math.PI;
    
    u = (u + 0.25) % 1.0;
    
    int texX = (int) (u * texture.getWidth()) % texture.getWidth();
    if (texX < 0) texX += texture.getWidth();
    
    int texY = (int) (v * texture.getHeight());
    if (texY < 0 || texY >= texture.getHeight()) {
      return 0x00000000;
    }
    
    return texture.getRGB(texX, texY);
  }
  
  // ============================================================
  // MAIN SHADING - getColorAt() (DielectricMaterial'dan BİREBİR)
  // ============================================================
  
  @Override
  public int getColorAt(Point3 point, Vector3 normal, Light light, Point3 viewerPoint) {
    // ===== TRANSFORM =====
    Point3 worldPoint = tempPoint;
    Vector3 worldNormal = tempNormal;
    
    if (hasTransform) {
      worldPoint.set(point);
      objectTransform.transformPoint(point, worldPoint);
      
      worldNormal.set(normal);
      objectTransform.transformNormal(normal, worldNormal);
      worldNormal.normalize();
      } else {
      worldPoint.set(point);
      worldNormal.set(normal).normalize();
    }
    
    // Light properties
    LightProperties.getLightProperties(light, worldPoint, tempLightProps);
    tempLightDir.set(tempLightProps.direction).normalize();
    
    int lightColor = tempLightProps.color;
    int lightR = (lightColor >> 16) & 0xFF;
    int lightG = (lightColor >> 8) & 0xFF;
    int lightB = lightColor & 0xFF;
    
    // View direction
    tempViewDir.set(viewerPoint).subtract(worldPoint).normalize();
    
    // ===== SPECULAR =====
    tempHalfVec.set(tempLightDir).add(tempViewDir).normalize();
    double specAngle = Math.max(0.0, worldNormal.dot(tempHalfVec));
    double specular = Math.pow(specAngle, shininess) * specularStrength * tempLightProps.intensity;
    
    double specScale = 180.0;
    double specR_f = specScale * specular * lightR / 255.0 * specR / 255.0 * specAlphaFactor;
    double specG_f = specScale * specular * lightG / 255.0 * specG / 255.0 * specAlphaFactor;
    double specB_f = specScale * specular * lightB / 255.0 * specB / 255.0 * specAlphaFactor;
    
    // ===== FRESNEL / RIM =====
    double nv = Math.max(0.0, worldNormal.dot(tempViewDir));
    double fresnel = Vector3.calculateFresnel(tempViewDir, worldNormal, ior);
    double rt = 1.0 - nv;
    double rim = rt * rt * (3.0 - 2.0 * rt);
    double internalGlow = Math.pow(nv, 2.0);
    
    // ===== BASE COLOR =====
    double ambient = 0.05;
    double totalLight = ambient
    + (transparency * internalGlow * 0.05)
    + (rim * reflectivity * 0.2)
    + (fresnel * 0.1);
    
    int r = (int) (baseR * totalLight * lightR / 255.0 * baseAlphaFactor + specR_f);
    int g = (int) (baseG * totalLight * lightG / 255.0 * baseAlphaFactor + specG_f);
    int b = (int) (baseB * totalLight * lightB / 255.0 * baseAlphaFactor + specB_f);
    
    r = Math.min(255, Math.max(0, r));
    g = Math.min(255, Math.max(0, g));
    b = Math.min(255, Math.max(0, b));
    
    // ===== OVERLAY BLENDING (SADECE BURASI EKLENDİ) =====
    if (hasOverlay && texture != null) {
      int texColor = getTextureColor(worldNormal);
      int texA = (texColor >> 24) & 0xFF;
      
      if (texA > 0) {
        int texR = (texColor >> 16) & 0xFF;
        int texG = (texColor >> 8) & 0xFF;
        int texB = texColor & 0xFF;
        
        double alphaFactor = texA / 255.0;
        double invAlpha = 1.0 - alphaFactor;
        
        r = (int) (r * invAlpha + texR * alphaFactor);
        g = (int) (g * invAlpha + texG * alphaFactor);
        b = (int) (b * invAlpha + texB * alphaFactor);
        
        r = Math.min(255, Math.max(0, r));
        g = Math.min(255, Math.max(0, g));
        b = Math.min(255, Math.max(0, b));
      }
    }
    
    return (0xFF000000 | (r << 16) | (g << 8) | b);
  }
  
  // ============================================================
  // GETTERS / SETTERS (Aynı)
  // ============================================================
  
  @Override
  public double getTransparency() { return transparency; }
  
  @Override
  public double getReflectivity() { return reflectivity; }
  
  @Override
  public double getIndexOfRefraction() { return ior; }
  
  @Override
  public void setObjectTransform(Matrix4 tm) {
    if (tm == null) {
      this.objectTransform = new Matrix4();
      this.hasTransform = false;
      } else {
      this.objectTransform = tm;
      this.hasTransform = true;
    }
    this.inverseObjectTransform = this.objectTransform.inverse();
    this.inverseTransposeTransform = this.inverseObjectTransform.inverseTransposeForNormal();
  }
  
  public int getBaseColor() { return baseColor; }
  
  public void setBaseColor(int baseColor) {
    this.baseColor = baseColor;
    this.baseA = (baseColor >>> 24) & 0xFF;
    this.baseR = (baseColor >> 16) & 0xFF;
    this.baseG = (baseColor >> 8) & 0xFF;
    this.baseB = baseColor & 0xFF;
    this.baseAlphaFactor = baseA / 255.0;
  }
  
  public int getSpecularColor() { return specularColor; }
  
  public void setSpecularColor(int specularColor) {
    this.specularColor = specularColor;
    this.specA = (specularColor >>> 24) & 0xFF;
    this.specR = (specularColor >> 16) & 0xFF;
    this.specG = (specularColor >> 8) & 0xFF;
    this.specB = specularColor & 0xFF;
    this.specAlphaFactor = specA / 255.0;
  }
  
  public int getBaseColorAlpha() { return baseA; }
  public int getSpecularColorAlpha() { return specA; }
  
  public void setTransparency(double transparency) { this.transparency = transparency; }
  public void setReflectivity(double reflectivity) { this.reflectivity = reflectivity; }
  public void setIndexOfRefraction(double ior) { this.ior = ior; }
  
  public void setShininess(double shininess) { this.shininess = shininess; }
  public double getShininess() { return shininess; }
  
  public void setSpecularStrength(double specularStrength) { this.specularStrength = specularStrength; }
  public double getSpecularStrength() { return specularStrength; }
  
  public String getOverlayText() { return overlayText; }
  public BufferedImage getOverlayImage() { return overlayImage; }
  public String getImagePath() { return imagePath; }
  public void setImagePath(String imagePath) { this.imagePath = imagePath; }
  public boolean hasOverlay() { return hasOverlay; }
  
  // ============================================================
  // toString()
  // ============================================================
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("DielectricTextMaterial dielectrictextmaterial {\n");
    sb.append("        baseColor = ").append(ColorUtil.toColorString(baseColor)).append(";\n");
    sb.append("        specularColor = ").append(ColorUtil.toColorString(specularColor)).append(";\n");
    sb.append("        transparency = ").append(transparency).append(";\n");
    sb.append("        reflectivity = ").append(reflectivity).append(";\n");
    sb.append("        ior = ").append(ior).append(";\n");
    sb.append("        shininess = ").append(shininess).append(";\n");
    sb.append("        specularStrength = ").append(specularStrength).append(";\n");
    
    if (hasOverlay) {
      sb.append("\n");
      sb.append("        // ===== OVERLAY PROPERTIES =====\n");
      sb.append("        imagePath = ").append(imagePath).append(";\n");
      sb.append("        overlayText = ").append(overlayText != null ? overlayText : "null").append(";\n");
      sb.append("        textColor = ").append(ColorUtil.toColorString(textColorPacked)).append(";\n");
      sb.append("        gradientColor = ").append(ColorUtil.toColorString(gradientColorPacked)).append(";\n");
      sb.append("        gradientType = ").append(gradientType).append(";\n");
      sb.append("        bgColor = ").append(ColorUtil.toColorString(bgColorPacked)).append(";\n");
      sb.append("        fontFamily = ").append(fontFamily).append(";\n");
      sb.append("        fontStyle = ").append(fontStyle).append(";\n");
      sb.append("        fontSize = ").append(fontSize).append(";\n");
      sb.append("        textUOffset = ").append(textUOffset).append(";\n");
      sb.append("        textVOffset = ").append(textVOffset).append(";\n");
      sb.append("        imageWidth = ").append(imageWidth).append(";\n");
      sb.append("        imageHeight = ").append(imageHeight).append(";\n");
      sb.append("        imageUOffset = ").append(imageUOffset).append(";\n");
      sb.append("        imageVOffset = ").append(imageVOffset).append(";\n");
    }
    
    sb.append("    }");
    return sb.toString();
  }
  
}
