package net.murat.material;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import net.murat.light.Light;
import net.murat.light.MuratAmbientLight;
import net.murat.math.Matrix4;
import net.murat.math.Point3;
import net.murat.math.Vector3;
import net.murat.util.ColorUtil;

/**
 * TextDielectricMaterial - Center hotspot dampening and safe alpha composite matrix pipeline.
 * Attenuates convex internal lens refraction artifacts without changing main tracer logic.
 */
public class TextDielectricMaterial implements Material {
  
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
  private String imagePath = "textures/turkeyFlag.png";
  
  private final double[] normalBuffer = new double[3];

  private int diffuseColorPacked;
  private double indexOfRefraction;
  private double transparency;
  private double reflectivity;
  private int filterColorInsidePacked;
  private int filterColorOutsidePacked;
  private Matrix4 objectTransform;
  private double currentReflectivity;
  private double currentTransparency;
  
  private int diffR, diffG, diffB;
  
  public TextDielectricMaterial(String word, int textColor, int gradientColor,
    String gradientType, int bgColor,
    String fontFamily, int fontStyle, int fontSize,
    int uOffset, int vOffset,
    BufferedImage imageObject, int imageWidth, int imageHeight,
    int imageUOffset, int imageVOffset,
    int diffuseColor, double ior, double transparency, double reflectivity,
    int filterColorInside, int filterColorOutside) {
    
    this.word = convertToNorwegianText(word).replaceAll("_", " ");
    this.textColorPacked = textColor;
    this.gradientColorPacked = gradientColor;
    this.gradientType = gradientType != null ? gradientType : "horizontal";
    this.bgColorPacked = bgColor;
    this.fontFamily = fontFamily.replaceAll("_", " ");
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
    this.indexOfRefraction = ior;
    this.transparency = transparency;
    this.reflectivity = reflectivity;
    this.filterColorInsidePacked = filterColorInside;
    this.filterColorOutsidePacked = filterColorOutside;
    
    this.diffR = (diffuseColor >> 16) & 0xFF;
    this.diffG = (diffuseColor >> 8) & 0xFF;
    this.diffB = diffuseColor & 0xFF;
    
    this.currentReflectivity = reflectivity;
    this.currentTransparency = transparency;
    this.objectTransform = new Matrix4().identity();
    
    this.texture = createTexture();
  }
  
  public TextDielectricMaterial(String word, int textColor,
    String fontFamily, int fontStyle, int fontSize) {
    this(word, textColor, 0x00000000, "horizontal", 0x00000000,
      fontFamily, fontStyle, fontSize, 0, 0,
      null, 0, 0, 0, 0,
      0xFFE5E5E5, 1.5, 0.8, 0.1,
    0xFFFFFFFF, 0xFFFFFFFF);
  }
  
  private BufferedImage createTexture() {
    final int size = 1024;
    BufferedImage texture = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g2d = texture.createGraphics();
    
    g2d.setComposite(AlphaComposite.Clear);
    g2d.fillRect(0, 0, size, size);
    
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    g2d.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
    g2d.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
    
    g2d.setComposite(AlphaComposite.Src);
    int bgB = bgColorPacked & 0xFF;
    int bgG = (bgColorPacked >> 8) & 0xFF;
    int bgR = (bgColorPacked >> 16) & 0xFF;
    int bgA = (bgColorPacked >> 24) & 0xFF;
    g2d.setColor(new Color(bgR, bgG, bgB, bgA));
    g2d.fillRect(0, 0, size, size);
    
    g2d.setComposite(AlphaComposite.SrcOver);
    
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
    
    g2d.drawString(word, x, y);
    g2d.dispose();
    
    return texture;
  }
  
  private GradientPaint createGradient(float x, float y, float width, float height, Color start, Color end) {
    if ("vertical".toLowerCase().equals(gradientType.toLowerCase())) {
      return new GradientPaint(x, y, start, x, y + height / 2, end, true);
      } else if ("diagonal".toLowerCase().equals(gradientType.toLowerCase())) {
      return new GradientPaint(x, y, start, x + width / 3, y + height / 5, end, true);
      } else {
      return new GradientPaint(x, y, start, x + width / 3, y, end, true);
    }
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
  
  public void setImagePath(String npath) { this.imagePath = npath; }
  public String getImagePath() { return this.imagePath; }
  
  @Override
  public void setObjectTransform(Matrix4 tm) {
    this.objectTransform = (tm != null) ? tm : new Matrix4().identity();
  }
 
 /** 
  private int getTextureColor(Point3 localPoint, Vector3 worldNormal) {
    if (texture == null) return diffuseColorPacked;
    
    Vector3 dir = worldNormal.normalize();
    
    // Pole singularity protection to avoid mathematical instability at the very top of the sphere
    double phi = 0.0;
    if (Math.abs(dir.z) > 1e-6 || Math.abs(dir.x) > 1e-6) {
      phi = Math.atan2(dir.z, dir.x);
    }
    double theta = Math.asin(Math.max(-1.0, Math.min(1.0, dir.y)));
    
    double u = 1.0 - (phi + Math.PI) / (2 * Math.PI);
    double v = (theta + Math.PI / 2) / Math.PI;
    v = 1.0 - v;
    
    u = (u + 0.25) % 1.0;
    
    int texX = (int) (u * texture.getWidth());
    texX = texX % texture.getWidth();
    if (texX < 0) texX += texture.getWidth();
    
    int texY = (int) (v * texture.getHeight());
    if (texY < 0 || texY >= texture.getHeight()) {
      return 0x00000000;
    }
    
    return texture.getRGB(texX, texY);
  }
  */
  
  private int getTextureColor(Point3 localPoint, Vector3 worldNormal) {
    if (texture == null) return diffuseColorPacked;
    
    normalBuffer[0] = worldNormal.x;
    normalBuffer[1] = worldNormal.y;
    normalBuffer[2] = worldNormal.z;
    
    if (objectTransform != null) {
        objectTransform.transformNormalAndNormalize(normalBuffer);
    }
    
    double phi = Math.atan2(normalBuffer[2], normalBuffer[0]);
    double theta = Math.asin(Math.max(-1.0, Math.min(1.0, normalBuffer[1])));
    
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

  @Override
  public int getColorAt(Point3 point, Vector3 normal, Light light, Point3 viewerPoint) {
    Point3 localPoint = objectTransform.inverse().transformPoint(point);
    int textureColor = getTextureColor(localPoint, normal);
    int alpha = (textureColor >> 24) & 0xFF;
    
    int baseR = (textureColor >> 16) & 0xFF;
    int baseG = (textureColor >> 8) & 0xFF;
    int baseB = textureColor & 0xFF;
    
    Vector3 lightDir = light.getDirectionTo(point).negate().normalize();
    Vector3 viewDir = viewerPoint.subtract(point).normalize();
    
    double cosTheta = Math.abs(viewDir.dot(normal));
    
    // CRITICAL HOTSPOT FIX: Calculate dampening for the lens refraction hotspot at the exact center.
    // When cosTheta is close to 1.0 (looking straight at the center), we fade out the aggressive refraction peak.
    double centerDampening = 1.0;
    if (cosTheta > 0.85) {
      double t = (cosTheta - 0.85) / 0.15; // Normalized factor [0.0 - 1.0] at the very center core
      centerDampening = 1.0 - (t * 0.55);   // Smoothly dampens the center intensity by 55%
    }
    
    // Balanced stable light factor influenced by center lens correction
    double NdotL = normal.dot(lightDir);
    double diffuseFactor = ((NdotL > 0.4) ? NdotL : 0.4) * centerDampening;
    
    // Fresnel calculation for dielectric transparency curves
    double r0 = (1.0 - indexOfRefraction) / (1.0 + indexOfRefraction);
    r0 = r0 * r0;
    double fresnel = r0 + (1.0 - r0) * Math.pow(1.0 - cosTheta, 5.0);
    
    currentReflectivity = Math.min(0.85, reflectivity + (fresnel * 0.7));
    currentTransparency = Math.max(0.1, transparency * (1.0 - fresnel * 0.15));
    
    double intensity = light.getIntensity();
    int lightColor = light.getColor();
    int lightR = (lightColor >> 16) & 0xFF;
    int lightG = (lightColor >> 8) & 0xFF;
    int lightB = lightColor & 0xFF;
    
    double diffRVal = 0, diffGVal = 0, diffBVal = 0;
    
    // Strict evaluation tied to the texture source alpha map channel baseline
    if (alpha < 128) {
      // BACKGROUND MATRIX ZONE (Responds cleanly to both bgColor and transparency bounds)
      diffRVal = baseR * diffuseFactor * intensity * lightR / 255.0;
      diffGVal = baseG * diffuseFactor * intensity * lightG / 255.0;
      diffBVal = baseB * diffuseFactor * intensity * lightB / 255.0;
      
      if (light instanceof MuratAmbientLight) {
        double upFactor = Math.max(0.0, normal.y);
        double skyGlow = Math.pow(upFactor, 1.4) * 110.0 * intensity * (1.0 - fresnel);
        diffGVal += skyGlow * 0.45;
        diffBVal += skyGlow * 1.00;
      }
      } else {
      // OVERLAY MATRIX ZONE (FLAG/TEXT).
      // CRITICAL HOTSPOT FIX (true root cause): this branch previously ignored lighting
      // entirely (flat "rawEmissiveFactor = 1.65" applied with no NdotL/centerDampening
      // term at all). Any bright/white texture pixel here — most notably the flag's own
      // white crescent+star symbol — got multiplied flat and clamped straight to 255,
      // with zero shading variation. That produced a flat, hard-edged, glowing white
      // patch sitting in the middle of the sphere ("ters hilal şeklinde yoğun aydınlık")
      // instead of a naturally shaded crescent, and made the whole overlay look flat/
      // lifeless next to the properly-shaded background ("canlı değil"). We now drive the
      // overlay brightness off diffuseFactor (which already carries NdotL + centerDampening)
      // on top of a vivid baseline, so the crescent/text shade like the rest of the sphere
      // instead of sitting as a flat emissive hot patch.
      double overlayFactor = 1.15 + (diffuseFactor * 0.35);
      diffRVal = baseR * overlayFactor * intensity;
      diffGVal = baseG * overlayFactor * intensity;
      diffBVal = baseB * overlayFactor * intensity;
    }
    
    // HIGH-CONTRAST SPECULAR HIGHLIGHT: Pure pinpoint glossy bounce
    Vector3 reflectDir = lightDir.negate().reflect(normal).normalize();
    double RdotV = Math.max(0.0, reflectDir.dot(viewDir));
    double specFactor = Math.pow(RdotV, 140.0) * intensity;
    specFactor *= centerDampening;
    specFactor = Math.min(specFactor, 1.0);
    
    double specR = lightR * 0.94 * specFactor;
    double specG = lightG * specFactor;
    double specB = lightB * specFactor;
    
    int r = clamp((int)(diffRVal + specR));
    int g = clamp((int)(diffGVal + specG));
    int b = clamp((int)(diffBVal + specB));
    
    // TRANSMISSION FRESNEL FIELD FILTERS
    if (alpha < 128 && fresnel > 0.12 && filterColorInsidePacked != 0 && filterColorOutsidePacked != 0) {
      int insideR = (filterColorInsidePacked >> 16) & 0xFF;
      int insideG = (filterColorInsidePacked >> 8) & 0xFF;
      int insideB = filterColorInsidePacked & 0xFF;
      int outsideR = (filterColorOutsidePacked >> 16) & 0xFF;
      int outsideG = (filterColorOutsidePacked >> 8) & 0xFF;
      int outsideB = filterColorOutsidePacked & 0xFF;
      
      double blend = Math.min(1.0, fresnel * 1.3);
      double strength = Math.min(0.8, fresnel * 0.6);
      
      double filtR = insideR * (1.0 - blend) + outsideR * blend;
      double filtG = insideG * (1.0 - blend) + outsideG * blend;
      double filtB = insideB * (1.0 - blend) + outsideB * blend;
      
      r = clamp((int)(r * (1.0 - strength * 0.4) + filtR * strength * 0.6));
      g = clamp((int)(g * (1.0 - strength * 0.4) + filtG * strength * 0.6));
      b = clamp((int)(b * (1.0 - strength * 0.4) + filtB * strength * 0.6));
    }
    
    return (0xFF000000 | (r << 16) | (g << 8) | b);
  }
  
  private int clamp(int value) {
    return Math.max(0, Math.min(255, value));
  }
  
  @Override
  public double getIndexOfRefraction() {
    return indexOfRefraction;
  }
  
  @Override
  public double getTransparency() {
    return currentTransparency;
  }
  
  @Override
  public double getReflectivity() {
    return currentReflectivity;
  }
  
  public int getFilterColorInsidePacked() { return filterColorInsidePacked; }
  public int getFilterColorOutsidePacked() { return filterColorOutsidePacked; }
  public int getDiffuseColorPacked() { return diffuseColorPacked; }
  
  @Override
  public String toString() {
    StringBuffer sb = new StringBuffer();
    sb.append("TextDielectricMaterial textdielectricmaterial {\n");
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
    sb.append("        ior = ").append(indexOfRefraction).append(";\n");
    sb.append("        transparency = ").append(currentTransparency).append(";\n");
    sb.append("        reflectivity = ").append(currentReflectivity).append(";\n");
    sb.append("        filterColorInside = ").append(ColorUtil.toColorString(filterColorInsidePacked)).append(";\n");
    sb.append("        filterColorOutside = ").append(ColorUtil.toColorString(filterColorOutsidePacked)).append(";\n");
    sb.append("    }");
    return sb.toString();
  }
  
}
