package net.murat.material;

import java.awt.*;
import java.awt.image.BufferedImage;

import net.murat.math.*;
import net.murat.light.*;
import net.murat.util.ColorUtil;

/**
 * PhongTextMaterial - Combines text/image rendering with Phong lighting.
 * Zero-allocation using packed ARGB integers.
 */
public class PhongTextMaterial implements Material {
  
  // --- TEXTURE PROPERTIES ---
  private final String word;
  private final int textColorPacked;
  private final int gradientColorPacked;
  private final String gradientType;
  private final int bgColorPacked;
  private final String fontFamily;
  private final int fontStyle;
  private final int fontSize;
  private final int uOffset;
  private final int vOffset;
  private final BufferedImage imageObject;
  private final int imageWidth;
  private final int imageHeight;
  private final int imageUOffset;
  private final int imageVOffset;
  private BufferedImage texture;
  
  // --- PHONG PROPERTIES ---
  private int diffuseColorPacked;
  private final int specularColorPacked;
  private final double shininess;
  private final double ambientCoefficient;
  private final double diffuseCoefficient;
  private final double specularCoefficient;
  private final double reflectivity;
  private final double ior;
  private final double transparency;
  private Matrix4 objectTransform;
  private Matrix4 inverseTransform;
  private Matrix4 inverseTransposeTransform;
  
  private final int specR, specG, specB;
  
  // ===== GC DOSTU: PRE-ALLOCATED TEMP OBJECTS =====
  private final Point3 tempLocalPoint = new Point3();
  private final Vector3 tempLocalNormal = new Vector3();
  private final Vector3 tempTransformedNormal = new Vector3();
  private final Vector3 tempViewDir = new Vector3();
  private final Vector3 tempLightDir = new Vector3();
  private final Vector3 tempReflectDir = new Vector3();
  private final Point3 tempViewerPoint = new Point3();
  private final LightProperties tempLightProps = new LightProperties();
  
  private String imagePath = "textures/turkeyFlag.png";
  
  public PhongTextMaterial(String word, int textColor, int gradientColor,
    String gradientType, int bgColor,
    String fontFamily, int fontStyle, int fontSize,
    int uOffset, int vOffset,
    BufferedImage imageObject, int imageWidth, int imageHeight,
    int imageUOffset, int imageVOffset,
    int diffuseColor, int specularColor, double shininess,
    double ambientCoefficient, double diffuseCoefficient, double specularCoefficient,
    double reflectivity, double ior, double transparency) {
    
    this.word = convertToNorwegianText(word).replaceAll("_", " ");
    this.textColorPacked = textColor;
    this.gradientColorPacked = gradientColor;
    this.gradientType = gradientType != null ? gradientType : "horizontal";
    this.bgColorPacked = bgColor;
    this.fontFamily = fontFamily != null ? fontFamily.replaceAll("_", " ") : "Arial";
    this.fontStyle = fontStyle;
    this.fontSize = fontSize;
    this.uOffset = uOffset;
    this.vOffset = vOffset;
    this.imageObject = imageObject;
    this.imageWidth = imageWidth;
    this.imageHeight = imageHeight;
    this.imageUOffset = imageUOffset;
    this.imageVOffset = imageVOffset;
    
    this.diffuseColorPacked = diffuseColor;
    this.specularColorPacked = specularColor;
    this.shininess = shininess;
    this.ambientCoefficient = clamp01(ambientCoefficient);
    this.diffuseCoefficient = clamp01(diffuseCoefficient);
    this.specularCoefficient = clamp01(specularCoefficient);
    this.reflectivity = clamp01(reflectivity);
    this.ior = Math.max(1.0, ior);
    this.transparency = clamp01(transparency);
    
    this.specR = (specularColor >> 16) & 0xFF;
    this.specG = (specularColor >> 8) & 0xFF;
    this.specB = specularColor & 0xFF;
    
    this.objectTransform = Matrix4.identity();
    this.inverseTransform = Matrix4.identity();
    this.inverseTransposeTransform = Matrix4.identity();
    
    this.texture = createTexture();
  }
  
  public PhongTextMaterial(String word, int textColor, String fontFamily, int fontStyle, int fontSize) {
    this(word, textColor, 0x00000000, "horizontal", 0x00000000,
      fontFamily, fontStyle, fontSize, 0, 0,
      null, 0, 0, 0, 0,
      0xFFE5E5E5, 0xFFFFFFFF, 32.0,
      0.1, 0.7, 0.7,
    0.0, 1.0, 0.0);
  }
  
  private BufferedImage createTexture() {
    final int size = 1024;
    BufferedImage texture = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g2d = texture.createGraphics();
    
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    
    g2d.setComposite(AlphaComposite.Clear);
    g2d.fillRect(0, 0, size, size);
    g2d.setComposite(AlphaComposite.SrcOver);
    
    int bgR = (bgColorPacked >> 16) & 0xFF;
    int bgG = (bgColorPacked >> 8) & 0xFF;
    int bgB = bgColorPacked & 0xFF;
    int bgA = (bgColorPacked >> 24) & 0xFF;
    if (bgA > 0) {
      g2d.setColor(new Color(bgR, bgG, bgB, bgA));
      g2d.fillRect(0, 0, size, size);
    }
    
    if (imageObject != null) {
      int imgX = ((size - imageWidth) / 2) + imageUOffset;
      int imgY = ((size - imageHeight) / 2) + imageVOffset;
      g2d.drawImage(imageObject, imgX, imgY, imageWidth, imageHeight, null);
    }
    
    Font font;
    try {
      font = new Font(fontFamily, fontStyle, fontSize);
      } catch (Exception e) {
      font = new Font("Arial", fontStyle, fontSize);
    }
    g2d.setFont(font);
    
    FontMetrics fm = g2d.getFontMetrics();
    int textWidth = fm.stringWidth(word);
    int textHeight = fm.getHeight();
    int ascent = fm.getAscent();
    
    int x = ((size - textWidth) / 2) + uOffset;
    int y = ((size - textHeight) / 2) + (ascent * 2) + (textHeight / 3) + vOffset;
    
    if (gradientColorPacked != 0x00000000 && gradientColorPacked != 0) {
      int tR = (textColorPacked >> 16) & 0xFF;
      int tG = (textColorPacked >> 8) & 0xFF;
      int tB = textColorPacked & 0xFF;
      int tA = (textColorPacked >> 24) & 0xFF;
      int gR = (gradientColorPacked >> 16) & 0xFF;
      int gG = (gradientColorPacked >> 8) & 0xFF;
      int gB = gradientColorPacked & 0xFF;
      int gA = (gradientColorPacked >> 24) & 0xFF;
      GradientPaint gradient = new GradientPaint(x, y - ascent, new Color(tR, tG, tB, tA),
      x + textWidth / 3, y, new Color(gR, gG, gB, gA), true);
      g2d.setPaint(gradient);
      } else {
      int tR = (textColorPacked >> 16) & 0xFF;
      int tG = (textColorPacked >> 8) & 0xFF;
      int tB = textColorPacked & 0xFF;
      int tA = (textColorPacked >> 24) & 0xFF;
      g2d.setColor(new Color(tR, tG, tB, tA));
    }
    
    g2d.drawString(word, x, y);
    g2d.dispose();
    
    return texture;
  }
  
  public static String convertToNorwegianText(String input) {
    if (input == null || input.isEmpty()) return input;
    String result = input;
    result = result.replace("AE", "\u00C6");
    result = result.replace("O/", "\u00D8");
    result = result.replace("A0", "\u00C5");
    result = result.replace("ae", "\u00E6");
    result = result.replace("o/", "\u00F8");
    result = result.replace("a0", "\u00E5");
    return result;
  }
  
  @Override
  public void setObjectTransform(Matrix4 tm) {
    this.objectTransform = (tm != null) ? tm : Matrix4.identity();
    this.inverseTransform = this.objectTransform.inverse();
    this.inverseTransposeTransform = this.inverseTransform.inverseTransposeForNormal();
  }
  
  @Override
  public int getColorAt(Point3 point, Vector3 normal, Light light, Point3 viewerPos) {
    // 1. Transform to local space
    inverseTransform.transformPoint(point, tempLocalPoint);
    
    // 2. Transform normal
    inverseTransposeTransform.transformDirection(normal, tempTransformedNormal);
    tempLocalNormal.set(tempTransformedNormal);
    tempLocalNormal.normalize();
    
    // 3. Get texture color
    int textureColor = getTextureColor(tempLocalPoint, tempLocalNormal);
    int alpha = (textureColor >> 24) & 0xFF;
    
    int diffuseR, diffuseG, diffuseB;
    if (alpha < 10) {
      diffuseR = (diffuseColorPacked >> 16) & 0xFF;
      diffuseG = (diffuseColorPacked >> 8) & 0xFF;
      diffuseB = diffuseColorPacked & 0xFF;
      } else {
      diffuseR = (textureColor >> 16) & 0xFF;
      diffuseG = (textureColor >> 8) & 0xFF;
      diffuseB = textureColor & 0xFF;
    }
    
    // 4. Light properties - ZERO ALLOCATION
    LightProperties.getLightProperties(light, point, tempLightProps);
    tempLightDir.set(tempLightProps.direction);
    
    int lightColor = tempLightProps.color;
    int lightR = (lightColor >> 16) & 0xFF;
    int lightG = (lightColor >> 8) & 0xFF;
    int lightB = lightColor & 0xFF;
    double intensity = tempLightProps.intensity;
    
    // 5. Ambient
    int ambR = (int)(diffuseR * ambientCoefficient * lightR / 255.0 * intensity);
    int ambG = (int)(diffuseG * ambientCoefficient * lightG / 255.0 * intensity);
    int ambB = (int)(diffuseB * ambientCoefficient * lightB / 255.0 * intensity);
    
    if (light instanceof MuratAmbientLight) {
      ambR = clamp(ambR);
      ambG = clamp(ambG);
      ambB = clamp(ambB);
      return (0xFF000000 | (ambR << 16) | (ambG << 8) | ambB);
    }
    
    // 6. View direction
    tempViewerPoint.set(viewerPos);
    tempViewDir.set(tempViewerPoint);
    tempViewDir.subtract(point);
    tempViewDir.normalize();
    
    // 7. Diffuse
    double NdotL = Math.max(0, tempLocalNormal.dot(tempLightDir));
    double diffFactor = diffuseCoefficient * NdotL * intensity;
    int diffR2 = (int)(diffuseR * diffFactor * lightR / 255.0);
    int diffG2 = (int)(diffuseG * diffFactor * lightG / 255.0);
    int diffB2 = (int)(diffuseB * diffFactor * lightB / 255.0);
    
    // 8. Reflection direction
    tempReflectDir.set(tempLightDir);
    tempReflectDir.negate();
    tempReflectDir.reflect(tempLocalNormal, tempReflectDir);
    
    // 9. Specular
    double RdotV = Math.max(0, tempReflectDir.dot(tempViewDir));
    double specFactor = Math.pow(RdotV, shininess) * specularCoefficient * intensity;
    int sR = (int)(specR * specFactor * lightR / 255.0);
    int sG = (int)(specG * specFactor * lightG / 255.0);
    int sB = (int)(specB * specFactor * lightB / 255.0);
    
    // 10. Combine
    int r = ambR + diffR2 + sR;
    int g = ambG + diffG2 + sG;
    int b = ambB + diffB2 + sB;
    
    r = clamp(r);
    g = clamp(g);
    b = clamp(b);
    
    return (0xFF000000 | (r << 16) | (g << 8) | b);
  }
  
  private int getTextureColor(Point3 localPoint, Vector3 localNormal) {
    if (texture == null) {
      return diffuseColorPacked;
    }
    
    int w = texture.getWidth();
    int h = texture.getHeight();
    if (w == 0 || h == 0) {
      return diffuseColorPacked;
    }
    
    tempLocalNormal.set(localNormal);
    tempLocalNormal.normalize();
    
    double phi = Math.atan2(tempLocalNormal.z, tempLocalNormal.x);
    double theta = Math.asin(tempLocalNormal.y);
    
    double u = 1.0 - (phi + Math.PI) / (2 * Math.PI);
    double v = (theta + Math.PI / 2) / Math.PI;
    v = 1.0 - v;
    u = (u + 0.25) % 1.0;
    
    int texX = (int) (u * w);
    texX = texX % w;
    if (texX < 0) texX += w;
    
    int texY = (int) (v * h);
    if (texY < 0 || texY >= h) {
      return diffuseColorPacked;
    }
    
    int color = texture.getRGB(texX, texY);
    int alpha = (color >> 24) & 0xFF;
    
    if (alpha < 10) {
      return diffuseColorPacked;
    }
    
    return color;
  }
  
  private int clamp(int value) {
    return Math.max(0, Math.min(255, value));
  }
  
  private double clamp01(double val) {
    return Math.min(1.0, Math.max(0.0, val));
  }
  
  @Override public double getReflectivity() { return reflectivity; }
  @Override public double getIndexOfRefraction() { return ior; }
  @Override public double getTransparency() { return transparency; }
  
  public int getDiffuseColorPacked() { return diffuseColorPacked; }
  public void setDiffuseColorPacked(int color) { this.diffuseColorPacked = color; }
  public int getSpecularColorPacked() { return specularColorPacked; }
  public double getShininess() { return shininess; }
  public BufferedImage getTexture() { return texture; }
  
  public void setImagePath(String npath) { this.imagePath = npath; }
  public String getImagePath() { return this.imagePath; }
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("PhongTextMaterial phongtextmaterial {\n");
    sb.append("        imagePath = ").append(getImagePath()).append(";\n");
    sb.append("        word = ").append(word).append(";\n");
    sb.append("        textColor = ").append(ColorUtil.toColorString(textColorPacked)).append(";\n");
    sb.append("        gradientColor = ").append(ColorUtil.toColorString(gradientColorPacked)).append(";\n");
    sb.append("        gradientType = ").append(gradientType).append(";\n");
    sb.append("        bgColor = ").append(ColorUtil.toColorString(bgColorPacked)).append(";\n");
    sb.append("        fontFamily = ").append(fontFamily).append(";\n");
    sb.append("        fontStyle = ").append(fontStyle).append(";\n");
    sb.append("        fontSize = ").append(fontSize).append(";\n");
    sb.append("        uOffset = ").append(uOffset).append(";\n");
    sb.append("        vOffset = ").append(vOffset).append(";\n");
    sb.append("        imageWidth = ").append(imageWidth).append(";\n");
    sb.append("        imageHeight = ").append(imageHeight).append(";\n");
    sb.append("        imageUOffset = ").append(imageUOffset).append(";\n");
    sb.append("        imageVOffset = ").append(imageVOffset).append(";\n");
    sb.append("        diffuseColor = ").append(ColorUtil.toColorString(diffuseColorPacked)).append(";\n");
    sb.append("        specularColor = ").append(ColorUtil.toColorString(specularColorPacked)).append(";\n");
    sb.append("        shininess = ").append(shininess).append(";\n");
    sb.append("        ambientCoefficient = ").append(ambientCoefficient).append(";\n");
    sb.append("        diffuseCoefficient = ").append(diffuseCoefficient).append(";\n");
    sb.append("        specularCoefficient = ").append(specularCoefficient).append(";\n");
    sb.append("        reflectivity = ").append(reflectivity).append(";\n");
    sb.append("        ior = ").append(ior).append(";\n");
    sb.append("        transparency = ").append(transparency).append(";\n");
    sb.append("    }");
    return sb.toString();
  }
  
}
