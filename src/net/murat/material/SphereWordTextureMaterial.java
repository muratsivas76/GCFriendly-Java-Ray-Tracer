package net.murat.material;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import net.murat.math.*;
import net.murat.light.Light;
import net.murat.light.LightProperties;
import net.murat.util.ColorUtil;

public class SphereWordTextureMaterial implements Material {
  
  private final String word;
  private final int textColor;
  private final int gradientColor;
  private final String gradientType;
  private final int bgColor;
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
  
  private final double reflectivity;
  private final double ior;
  private final double baseTransparency;
  private double currentTransparency = 0.0;
  
  private final int bgR, bgG, bgB, bgA;
  private final int textR, textG, textB;
  private final int gradR, gradG, gradB;
  
  private Matrix4 objectTransform;
  private Matrix4 inverseObjectTransform;
  
  private static class ScratchData {
    final Vector3 tempNormal = new Vector3();
    final Vector3 tempViewDir = new Vector3();
    final Vector3 tempLightDir = new Vector3();
    final Vector3 tempReflectDir = new Vector3();
    final Vector3 tempDir = new Vector3();
    final LightProperties tempLightProps = new LightProperties();
    final Point3 tempLocalPoint = new Point3();
    final Point3 tempViewerPoint = new Point3();
  }
  
  private final ThreadLocal<ScratchData> threadLocalScratch =
  ThreadLocal.withInitial(ScratchData::new);
  
  private int[] texturePixels;
  private boolean[] textMask;
  private boolean[] imageMask;
  private final int textureSize = 1024;
  private String imagePath = "textures/turkeyFlag.png";
  
  public SphereWordTextureMaterial(String word, int textColor,
    String fontFamily, int fontStyle, int fontSize) {
    this(word, textColor, 0x00000000, "horizontal", 0x00000000,
      fontFamily, fontStyle, fontSize,
    0.3, 1.0, 0.0, 0, 0, null, 0, 0, 0, 0);
  }
  
  public SphereWordTextureMaterial(String word, int textColor, int gradientColor,
    String gradientType, int bgColor,
    String fontFamily, int fontStyle, int fontSize,
    double reflectivity, double ior, double transparency,
    int uOffset, int vOffset,
    BufferedImage imageObject, int imageWidth, int imageHeight,
    int imageUOffset, int imageVOffset) {
    
    this.word = word;
    this.textColor = textColor;
    this.gradientColor = gradientColor;
    this.gradientType = (gradientType != null) ? gradientType : "horizontal";
    this.bgColor = bgColor;
    this.fontFamily = fontFamily.replaceAll("_", " ");
    this.fontStyle = fontStyle;
    this.fontSize = fontSize;
    this.reflectivity = Math.min(1.0, Math.max(0.0, reflectivity));
    this.ior = Math.max(1.0, ior);
    this.baseTransparency = Math.min(1.0, Math.max(0.0, transparency));
    this.uOffset = uOffset;
    this.vOffset = vOffset;
    this.imageObject = imageObject;
    this.imageWidth = imageWidth;
    this.imageHeight = imageHeight;
    this.imageUOffset = imageUOffset;
    this.imageVOffset = imageVOffset;
    
    this.bgR = (this.bgColor >> 16) & 0xFF;
    this.bgG = (this.bgColor >> 8) & 0xFF;
    this.bgB = this.bgColor & 0xFF;
    this.bgA = (this.bgColor >> 24) & 0xFF;
    
    this.textR = (this.textColor >> 16) & 0xFF;
    this.textG = (this.textColor >> 8) & 0xFF;
    this.textB = this.textColor & 0xFF;
    
    this.gradR = (this.gradientColor >> 16) & 0xFF;
    this.gradG = (this.gradientColor >> 8) & 0xFF;
    this.gradB = this.gradientColor & 0xFF;
    
    this.objectTransform = new Matrix4();
    this.inverseObjectTransform = new Matrix4();
    
    this.texturePixels = createTexture();
  }
  
  private int[] createTexture() {
    int size = textureSize;
    
    BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D bgG2d = canvas.createGraphics();
    bgG2d.setComposite(AlphaComposite.Src);
    bgG2d.setColor(new Color(bgR, bgG, bgB, bgA));
    bgG2d.fillRect(0, 0, size, size);
    bgG2d.dispose();
    
    BufferedImage imageLayer = null;
    int imgX = 0, imgY = 0, scaledW = 0, scaledH = 0;
    if (imageObject != null) {
      imageLayer = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
      Graphics2D imgG2d = imageLayer.createGraphics();
      imgG2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      imgG2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      
      scaledW = imageWidth;
      scaledH = imageHeight;
      imgX = (size - scaledW) / 2 + imageUOffset;
      imgY = (size - scaledH) / 2 + imageVOffset;
      
      imgG2d.drawImage(imageObject, imgX, imgY, scaledW, scaledH, null);
      imgG2d.dispose();
    }
    
    BufferedImage textLayer = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g2d = textLayer.createGraphics();
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    
    int fontPointSize = Math.max(1, fontSize);
    Font font = new Font(fontFamily, fontStyle, fontPointSize);
    g2d.setFont(font);
    FontMetrics fm = g2d.getFontMetrics();
    int textWidth = fm.stringWidth(word);
    int textAscent = fm.getAscent();
    int textDescent = fm.getDescent();
    
    int textX = (size - textWidth) / 2 + uOffset;
    int textY = (size + textAscent - textDescent) / 2 + vOffset;
    
    Paint textPaint = createTextPaint(textX, textY, textWidth, textAscent, textDescent);
    g2d.setPaint(textPaint);
    g2d.drawString(word, textX, textY);
    g2d.dispose();
    
    Graphics2D finalG2d = canvas.createGraphics();
    finalG2d.setComposite(AlphaComposite.SrcOver);
    if (imageLayer != null) {
      finalG2d.drawImage(imageLayer, 0, 0, null);
    }
    finalG2d.drawImage(textLayer, 0, 0, null);
    finalG2d.dispose();
    
    int[] pixels = new int[size * size];
    canvas.getRGB(0, 0, size, size, pixels, 0, size);
    
    int[] textLayerPixels = new int[size * size];
    textLayer.getRGB(0, 0, size, size, textLayerPixels, 0, size);
    boolean[] tMask = new boolean[size * size];
    for (int i = 0; i < textLayerPixels.length; i++) {
      tMask[i] = ((textLayerPixels[i] >>> 24) & 0xFF) > 10;
    }
    this.textMask = tMask;
    
    boolean[] iMask = new boolean[size * size];
    if (imageLayer != null) {
      int[] imageLayerPixels = new int[size * size];
      imageLayer.getRGB(0, 0, size, size, imageLayerPixels, 0, size);
      for (int i = 0; i < imageLayerPixels.length; i++) {
        iMask[i] = ((imageLayerPixels[i] >>> 24) & 0xFF) > 10;
      }
    }
    this.imageMask = iMask;
    
    return pixels;
  }
  
  private Paint createTextPaint(int textX, int textY, int textWidth, int textAscent, int textDescent) {
    if (gradientColor == 0x00000000) {
      return new Color(textR, textG, textB, 255);
    }
    
    Color startColor = new Color(textR, textG, textB, 255);
    Color endColor = new Color(gradR, gradG, gradB, 255);
    
    if ("vertical".equalsIgnoreCase(gradientType)) {
      return new GradientPaint(textX, textY - textAscent, startColor,
      textX, textY + textDescent, endColor);
      } else if ("radial".equalsIgnoreCase(gradientType)) {
      float cx = textX + textWidth / 2.0f;
      float cy = textY - textAscent / 2.0f;
      float radius = Math.max(1.0f, textWidth / 2.0f);
      return new RadialGradientPaint(new Point2D.Float(cx, cy), radius,
        new float[]{0.0f, 1.0f},
      new Color[]{startColor, endColor});
      } else {
      return new GradientPaint(textX, textY, startColor,
      textX + textWidth, textY, endColor);
    }
  }
  
  private int getTextureColor(Vector3 worldNormal) {
    if (texturePixels == null) return 0x00000000;
    
    ScratchData scratch = threadLocalScratch.get();
    scratch.tempDir.set(worldNormal.x, worldNormal.y, worldNormal.z).normalize();
    
    double phi = Math.atan2(scratch.tempDir.z, scratch.tempDir.x);
    double theta = Math.acos(clamp(scratch.tempDir.y, -1.0, 1.0));
    
    double u = 1.0 - (phi + Math.PI) / (2 * Math.PI);
    double v = theta / Math.PI;
    
    u = Math.max(0, Math.min(1, u));
    v = Math.max(0, Math.min(1, v));
    
    int texX = (int) (u * textureSize);
    int texY = (int) (v * textureSize);
    texX = Math.min(texX, textureSize - 1);
    texY = Math.min(texY, textureSize - 1);
    
    return texturePixels[texY * textureSize + texX];
  }
  
  private boolean isSpecialPixel(Vector3 worldNormal) {
    if (textMask == null && imageMask == null) return false;
    
    ScratchData scratch = threadLocalScratch.get();
    scratch.tempDir.set(worldNormal.x, worldNormal.y, worldNormal.z).normalize();
    
    double phi = Math.atan2(scratch.tempDir.z, scratch.tempDir.x);
    double theta = Math.acos(clamp(scratch.tempDir.y, -1.0, 1.0));
    
    double u = 1.0 - (phi + Math.PI) / (2 * Math.PI);
    double v = theta / Math.PI;
    
    u = Math.max(0, Math.min(1, u));
    v = Math.max(0, Math.min(1, v));
    
    int texX = (int) (u * textureSize);
    int texY = (int) (v * textureSize);
    texX = Math.min(texX, textureSize - 1);
    texY = Math.min(texY, textureSize - 1);
    
    int index = texY * textureSize + texX;
    
    if (textMask != null && index < textMask.length && textMask[index]) {
      return true;
    }
    
    if (imageMask != null && index < imageMask.length && imageMask[index]) {
      return true;
    }
    
    return false;
  }
  
  private static double clamp(double value, double min, double max) {
    return Math.max(min, Math.min(max, value));
  }
  
  @Override
  public void setObjectTransform(Matrix4 tm) {
    if (tm == null) {
      this.objectTransform = new Matrix4();
      } else {
      this.objectTransform = tm;
    }
    this.inverseObjectTransform = this.objectTransform.inverse();
  }
  
  @Override
  public int getColorAt(Point3 point, Vector3 normal, Light light, Point3 viewerPoint) {
    int texColor = getTextureColor(normal);
    int alpha = (texColor >> 24) & 0xFF;
    
    boolean isSpecial = isSpecialPixel(normal);
    
    if (isSpecial) {
      currentTransparency = 0.0;
      return 0xFF000000 | (texColor & 0x00FFFFFF);
    }
    
    if (alpha < 5) {
      currentTransparency = 1.0;
      return 0x00000000;
    }
    
    currentTransparency = 1.0 - (alpha / 255.0);
    
    int litColor = applyDimmedLighting(texColor, point, normal, light, viewerPoint);
    return (alpha << 24) | (litColor & 0x00FFFFFF);
  }
  
  private int applyFullLighting(int baseColor, Point3 point, Vector3 normal,
    Light light, Point3 viewerPoint) {
    ScratchData scratch = threadLocalScratch.get();
    
    scratch.tempNormal.set(normal).normalize();
    
    LightProperties.getLightProperties(light, point, scratch.tempLightProps);
    scratch.tempLightDir.set(scratch.tempLightProps.direction);
    
    int lightColor = scratch.tempLightProps.color;
    double intensity = scratch.tempLightProps.intensity;
    
    int baseR = (baseColor >> 16) & 0xFF;
    int baseG = (baseColor >> 8) & 0xFF;
    int baseB = baseColor & 0xFF;
    
    int lightR = (lightColor >> 16) & 0xFF;
    int lightG = (lightColor >> 8) & 0xFF;
    int lightB = lightColor & 0xFF;
    
    double diffuse = Math.max(0.0, scratch.tempNormal.dot(scratch.tempLightDir));
    
    double specular = 0.0;
    if (reflectivity > 0.0 && viewerPoint != null) {
      scratch.tempViewerPoint.set(viewerPoint);
      scratch.tempViewDir.set(scratch.tempViewerPoint).subtract(point).normalize();
      scratch.tempReflectDir.set(scratch.tempLightDir).negate()
      .reflect(scratch.tempNormal, scratch.tempReflectDir);
      double RdotV = Math.max(0.0, scratch.tempReflectDir.dot(scratch.tempViewDir));
      specular = Math.pow(RdotV, 32.0) * reflectivity;
    }
    
    double ambient = 0.3;
    double totalLight = ambient + intensity * (0.9 * diffuse + specular);
    
    totalLight = Math.min(1.0, totalLight);
    
    int r = (int) Math.min(255, baseR * totalLight * lightR / 255.0);
    int g = (int) Math.min(255, baseG * totalLight * lightG / 255.0);
    int b = (int) Math.min(255, baseB * totalLight * lightB / 255.0);
    
    return (0xFF << 24) | (r << 16) | (g << 8) | b;
  }
  
  private int applyDimmedLighting(int baseColor, Point3 point, Vector3 normal,
    Light light, Point3 viewerPoint) {
    ScratchData scratch = threadLocalScratch.get();
    
    scratch.tempNormal.set(normal).normalize();
    
    LightProperties.getLightProperties(light, point, scratch.tempLightProps);
    scratch.tempLightDir.set(scratch.tempLightProps.direction);
    
    int lightColor = scratch.tempLightProps.color;
    double intensity = scratch.tempLightProps.intensity;
    
    int baseR = (baseColor >> 16) & 0xFF;
    int baseG = (baseColor >> 8) & 0xFF;
    int baseB = baseColor & 0xFF;
    
    int lightR = (lightColor >> 16) & 0xFF;
    int lightG = (lightColor >> 8) & 0xFF;
    int lightB = lightColor & 0xFF;
    
    double diffuse = Math.max(0.0, scratch.tempNormal.dot(scratch.tempLightDir));
    
    double specular = 0.0;
    if (reflectivity > 0.0 && viewerPoint != null) {
      scratch.tempViewerPoint.set(viewerPoint);
      scratch.tempViewDir.set(scratch.tempViewerPoint).subtract(point).normalize();
      scratch.tempReflectDir.set(scratch.tempLightDir).negate()
      .reflect(scratch.tempNormal, scratch.tempReflectDir);
      double RdotV = Math.max(0.0, scratch.tempReflectDir.dot(scratch.tempViewDir));
      specular = Math.pow(RdotV, 32.0) * reflectivity * 0.3;
    }
    
    double ambient = 0.1;
    double totalLight = ambient + intensity * (0.5 * diffuse + specular);
    totalLight = Math.min(1.0, totalLight);
    
    int r = (int) Math.min(255, baseR * totalLight * lightR / 255.0);
    int g = (int) Math.min(255, baseG * totalLight * lightG / 255.0);
    int b = (int) Math.min(255, baseB * totalLight * lightB / 255.0);
    
    return (0xFF << 24) | (r << 16) | (g << 8) | b;
  }
  
  @Override
  public double getTransparency() {
    return currentTransparency;
  }
  
  @Override
  public double getReflectivity() {
    return reflectivity;
  }
  
  @Override
  public double getIndexOfRefraction() {
    return ior;
  }
  
  public void setImagePath(String npath) {
    this.imagePath = npath;
  }
  
  public String getImagePath() {
    return this.imagePath;
  }
  
  public String getWord() { return word; }
  public int getTextColor() { return textColor; }
  public int getGradientColor() { return gradientColor; }
  public String getGradientType() { return gradientType; }
  public int getBgColor() { return bgColor; }
  public String getFontFamily() { return fontFamily; }
  public int getFontStyle() { return fontStyle; }
  public int getFontSize() { return fontSize; }
  public int getUOffset() { return uOffset; }
  public int getVOffset() { return vOffset; }
  public BufferedImage getImageObject() { return imageObject; }
  public int getImageWidth() { return imageWidth; }
  public int getImageHeight() { return imageHeight; }
  public int getImageUOffset() { return imageUOffset; }
  public int getImageVOffset() { return imageVOffset; }
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("SphereWordTextureMaterial spherewordtexturematerial {\n");
    sb.append("        imagePath = ").append(getImagePath()).append(";\n");
    sb.append("        word = ").append(word).append(";\n");
    sb.append("        textColor = ").append(ColorUtil.toColorString(textColor)).append(";\n");
    sb.append("        gradientColor = ").append(ColorUtil.toColorString(gradientColor)).append(";\n");
    sb.append("        gradientType = ").append(gradientType).append(";\n");
    sb.append("        bgColor = ").append(ColorUtil.toColorString(bgColor)).append(";\n");
    sb.append("        fontFamily = ").append(fontFamily).append(";\n");
    sb.append("        fontStyle = ").append(fontStyle).append(";\n");
    sb.append("        fontSize = ").append(fontSize).append(";\n");
    sb.append("        reflectivity = ").append(reflectivity).append(";\n");
    sb.append("        ior = ").append(ior).append(";\n");
    sb.append("        transparency = ").append(baseTransparency).append(";\n");
    sb.append("        uOffset = ").append(uOffset).append(";\n");
    sb.append("        vOffset = ").append(vOffset).append(";\n");
    sb.append("        imageWidth = ").append(imageWidth).append(";\n");
    sb.append("        imageHeight = ").append(imageHeight).append(";\n");
    sb.append("        imageUOffset = ").append(imageUOffset).append(";\n");
    sb.append("        imageVOffset = ").append(imageVOffset).append(";\n");
    sb.append("    }");
    return sb.toString();
  }
  
}
