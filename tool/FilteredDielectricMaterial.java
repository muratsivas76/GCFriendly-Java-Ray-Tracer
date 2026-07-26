package net.murat.material;

import java.awt.*;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Random;

import net.murat.math.*;
import net.murat.light.Light;
import net.murat.util.ColorUtil;

/**
 * FilteredDielectricMaterial - Combines text rendering capability with dielectric material properties
 * Creates transparent glass-like text on a sphere with refraction and reflection effects
 */
public class FilteredDielectricMaterial implements Material {
  
  // Text properties (from SphereWordTextureMaterial)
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
  private BufferedImage texture;
  
  private String imagePath = "textures/turkeyFlag.png";
  
  // Dielectric properties (from DielectricMaterial)
  private int diffuseColor;
  private double indexOfRefraction;
  private double transparency;
  private double reflectivity;
  private int filterColorInside;
  private int filterColorOutside;
  private Matrix4 objectTransform;
  private final Random random;
  private double currentReflectivity;
  private double currentTransparency;
  
  /**
   * Constructor with text and dielectric properties
   */
  public FilteredDielectricMaterial(String word, int textColor, int gradientColor,
    String gradientType, int bgColor,
    String fontFamily, int fontStyle, int fontSize,
    int uOffset, int vOffset,
    BufferedImage imageObject, int imageWidth, int imageHeight,
    int imageUOffset, int imageVOffset,
    int diffuseColor, double ior, double transparency, double reflectivity,
    int filterColorInside, int filterColorOutside) {
    
    // Text properties
    this.word = word;
    this.textColor = textColor;
    this.gradientColor = gradientColor;
    this.gradientType = gradientType != null ? gradientType : "horizontal";
    this.bgColor = bgColor;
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
    
    // Dielectric properties
    this.diffuseColor = diffuseColor;
    this.indexOfRefraction = ior;
    this.transparency = transparency;
    this.reflectivity = reflectivity;
    //this.fixTransparency = transparency;
    //this.fixReflectivity = reflectivity;
    
    this.filterColorInside = filterColorInside;
    this.filterColorOutside = filterColorOutside;
    
    this.random = new Random();
    this.currentReflectivity = reflectivity;
    this.currentTransparency = transparency;
    this.objectTransform = new Matrix4().identity();
    
    this.texture = createTexture();
  }
  
  /**
   * Simplified constructor with default dielectric properties
   */
  public FilteredDielectricMaterial(String word, int textColor,
    String fontFamily, int fontStyle, int fontSize) {
    this(word, textColor, 0xFF00DD00, "horizontal", 0x00000000,
      fontFamily, fontStyle, fontSize, 0, 0,
      null, 0, 0, 0, 0,
    0xFFEEEEEE, 1.5, 0.8, 0.1, 0xFFFFFFFF, 0xFFFFFFFF);
  }
  
  /**
   * Creates the texture image with the word drawn centered, optionally with a gradient and background image.
   * The texture size is fixed at 1024x1024 pixels.
   *
   * @return BufferedImage containing the rendered word texture.
   */
  private BufferedImage createTexture() {
    final int size = 1024;
    BufferedImage texture = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g2d = texture.createGraphics();
    
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    
    g2d.setBackground(new Color(bgColor, true));
    g2d.clearRect(0, 0, size, size);
    
    if (imageObject != null) {
      int imgX = ((size - imageWidth) / 2) + imageUOffset;
      int imgY = ((size - imageHeight) / 2) + imageVOffset;
      g2d.drawImage(imageObject, imgX, imgY, imageWidth, imageHeight, null);
    }
    
    Font font;
    try {
      font = new Font(fontFamily, fontStyle, fontSize);
      } catch (Exception e) {
      font = new Font("Arial", fontStyle, fontSize); // Fallback font
    }
    g2d.setFont(font);
    
    FontMetrics fm = g2d.getFontMetrics();
    int textWidth = fm.stringWidth(word);
    int textHeight = fm.getHeight();
    int ascent = fm.getAscent();
    
    int x = ((size - textWidth) / 2) + uOffset;
    int y = ((size - textHeight) / 2) + (ascent * 2) + (textHeight / 3) + vOffset;
    
    GradientPaint gradient = createGradient(x, y - ascent, textWidth, textHeight);
    g2d.setPaint(gradient);
    
    g2d.drawString(word, x, y);
    g2d.dispose();
    
    return texture;
  }
  
  private GradientPaint createGradient(float x, float y, float width, float height) {
    switch (gradientType.toLowerCase()) {
      case "vertical":
      return new GradientPaint(x, y, new Color(textColor, true), x, y + height/2,
      new Color(gradientColor, true), true);
      case "diagonal":
      return new GradientPaint(x, y, new Color(textColor, true), x + width/3, y + height/5,
      new Color(gradientColor, true), true);
      case "horizontal":
      default:
      return new GradientPaint(x, y, new Color(textColor, true), x + width/3, y,
      new Color(gradientColor, true), true);
    }
  }
  
  @Override
  public int getColorAt(Point3 point, Vector3 normal, Light light, Point3 viewerPoint) {
    Point3 localPoint = objectTransform.inverse().transformPoint(point);
    int textureColor = getTextureColor(localPoint, normal);
    
    Vector3 lightDir = light.getDirectionTo(point).normalize();
    double diffuseFactor = Math.max(0.3, normal.dot(lightDir));
    
    Vector3 viewDir = point.subtractToVector(viewerPoint).normalize();
    double fresnel = Vector3.calculateFresnel(viewDir, normal, 1.0, indexOfRefraction);
    
    int diffuse = ColorUtil.multiplyColor(textureColor, diffuseFactor * light.getIntensity());
    
    Vector3 reflectDir = lightDir.reflect(normal);
    double specularFactor = Math.pow(Math.max(0, viewDir.dot(reflectDir)), 128);
    int specular = ColorUtil.multiplyColor(light.getColor(), specularFactor * 1.2 * light.getIntensity());
    
    int result = ColorUtil.add(diffuse, specular);
    
    double swirl1 = Math.sin(normal.y * 3.0 + normal.x * 2.0);
    double swirl2 = Math.sin(normal.x * 4.0 - normal.z * 2.5 + 1.0);
    double swirlRaw = swirl1 * 0.6 + swirl2 * 0.4; // [-1, 1]
    double swirl = swirlRaw * 0.5 + 0.5; // [0, 1]
    
    double rimStrength = swirl;
    
    int rimColor = ColorUtil.blendColors(filterColorInside, filterColorOutside, swirl);
    
    result = ColorUtil.blendColors(result, rimColor, (float)(rimStrength * 0.5));
    
    return ColorUtil.clampColor(result);
  }
  
  private int getTextureColor(Point3 localPoint, Vector3 worldNormal) {
    if (texture == null) return textColor;
    
    // Normal normalize
    Vector3 dir = worldNormal.normalize();
    
    double phi = Math.atan2(dir.z, dir.x);
    double theta = Math.asin(dir.y);
    
    double u = 1.0 - (phi + Math.PI) / (2 * Math.PI);
    double v = (theta + Math.PI / 2) / Math.PI;
    v = 1.0 - v;
    
    u = (u + 0.25) % 1.0; // Offset
    
    int texX = (int) (u * texture.getWidth());
    texX = texX % texture.getWidth();
    if (texX < 0) texX += texture.getWidth();
    
    int texY = (int) (v * texture.getHeight());
    if (texY < 0 || texY >= texture.getHeight()) {
      return 0x00000000;
    }
    return texture.getRGB(texX, texY);
  }
  
  // Material interface methods
  @Override
  public void setObjectTransform(Matrix4 tm) {
    this.objectTransform = (tm != null) ? tm : new Matrix4();
  }
  
  @Override
  public double getIndexOfRefraction() {
    return indexOfRefraction;
  }
  
  @Override
  public double getTransparency() {
    //return currentTransparency;
    return transparency;
  }
  
  @Override
  public double getReflectivity() {
    //return currentReflectivity;
    return reflectivity;
  }
  
  // Getters and setters for dielectric properties
  public int getFilterColorInside() { return filterColorInside; }
  public int getFilterColorOutside() { return filterColorOutside; }
  
  public void setFilterColorInside(int filterInside) {
    this.filterColorInside = filterInside;
  }
  
  public void setFilterColorOutside(int filterOutside) {
    this.filterColorOutside = filterOutside;
  }
  
  public int getDiffuseColor() { return diffuseColor; }
  public void setDiffuseColor(int color) { this.diffuseColor = color; }
  
  public void setIndexOfRefraction(double ior) { this.indexOfRefraction = ior; }
  public void setTransparency(double transparency) { this.transparency = transparency; }
  public void setReflectivity(double reflectivity) { this.reflectivity = reflectivity; }
  
  public void setImagePath(String npath) { this.imagePath = npath; }
  public String getImagePath() { return this.imagePath; }
  
  @Override
  public String toString() {
    StringBuffer sb = new StringBuffer();
    sb.append("FilteredDielectricMaterial filtereddielectricmaterial {\n");
    sb.append("        imagePath = ").append(getImagePath()).append(";\n");
    sb.append("        word = ").append(word).append(";\n");
    sb.append("        textColor = ").append(ColorUtil.toColorString(textColor)).append(";\n");
    sb.append("        gradientColor = ").append(ColorUtil.toColorString(gradientColor)).append(";\n");
    sb.append("        gradientType = ").append(gradientType).append(";\n");
    sb.append("        bgColor = ").append(ColorUtil.toColorString(bgColor)).append(";\n");
    sb.append("        fontFamily = ").append(fontFamily).append(";\n");
    sb.append("        fontStyle = ").append(fontStyle).append(";\n");
    sb.append("        fontSize = ").append(fontSize).append(";\n");
    sb.append("        uOffset = ").append(uOffset).append(";\n");
    sb.append("        vOffset = ").append(vOffset).append(";\n");
    sb.append("        imageWidth = ").append(imageWidth).append(";\n");
    sb.append("        imageHeight = ").append(imageHeight).append(";\n");
    sb.append("        imageUOffset = ").append(imageUOffset).append(";\n");
    sb.append("        imageVOffset = ").append(imageVOffset).append(";\n");
    sb.append("        diffuseColor = ").append(ColorUtil.toColorString(diffuseColor)).append(";\n");
    sb.append("        ior = ").append(indexOfRefraction).append(";\n");
    sb.append("        transparency = ").append(transparency).append(";\n");
    sb.append("        reflectivity = ").append(reflectivity).append(";\n");
    sb.append("        filterColorInside = ").append(ColorUtil.toColorString(filterColorInside)).append(";\n");
    sb.append("        filterColorOutside = ").append(ColorUtil.toColorString(filterColorOutside)).append(";\n");
    sb.append("    }");
    return sb.toString();
  }
  
}
