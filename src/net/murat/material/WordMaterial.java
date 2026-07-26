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
import net.murat.light.LightProperties;
import net.murat.light.MuratAmbientLight;
import net.murat.math.Matrix4;
import net.murat.math.Point3;
import net.murat.math.Vector3;
import net.murat.util.ColorUtil;

/**
 * Material class that generates textures with rendered text and optional image on the fly.
 * Supports custom text, fonts, colors, gradients, transparent backgrounds, and image integration.
 * Uses planar UV mapping on XY plane (Z ignored) similar to TransparentPNGMaterial.
 */
public class WordMaterial implements Material {
  private BufferedImage texture;
  private Matrix4 objectInverseTransform = new Matrix4();
  private double transparency = 1.0;
  
  private double uOffset = 0.0;
  private double vOffset = 0.0;
  private double uScale = 1.0;
  private double vScale = 1.0;
  private boolean isRepeatTexture = false;
  private boolean isTriangleEtc = false;
  private double billboardWidth = 1.0;
  private double billboardHeight = 1.0;
  
  private String text;
  private Color foregroundColor;
  private Color backgroundColor;
  private Font font;
  private boolean gradientEnabled;
  private Color gradientColor;
  private BufferedImage wordImage;
  private int width;
  private int height;
  
  // ===== GC DOSTU: PRE-ALLOCATED TEMP OBJECTS =====
  private final Point3 tempLocalPoint = new Point3();
  private final LightProperties tempLightProps = new LightProperties();
  
  private String imagePath = "null";
  
  // ============================================================
  // CONSTRUCTORS (AYNEN KORUNDU)
  // ============================================================
  
  public WordMaterial(String text) {
    this(text, Color.WHITE, new Color(0x00000000, true), new Font("Arial", Font.BOLD, 48),
    false, null, null, 256, 256);
  }
  
  public WordMaterial(String text, Color foregroundColor, Color backgroundColor, Font font) {
    this(text, foregroundColor, backgroundColor, font, false, null, null, 256, 256);
  }
  
  public WordMaterial(String text, Color foregroundColor, Color backgroundColor,
    Font font, Color gradientColor) {
    this(text, foregroundColor, backgroundColor, font, true, gradientColor, null, 256, 256);
  }
  
  public WordMaterial(String text, Color foregroundColor, Color backgroundColor,
    Font font, BufferedImage wordImage) {
    this(text, foregroundColor, backgroundColor, font, false, null, wordImage,
    wordImage != null ? 384 : 256, wordImage != null ? 384 : 256);
  }
  
  public WordMaterial(String text, Color foregroundColor, Color backgroundColor,
    Font font, int width, int height) {
    this(text, foregroundColor, backgroundColor, font, false, null, null, width, height);
  }
  
  public WordMaterial(String sentence, Color textColor, Font sentenceFont, int maxWidth,
    double uOffset, double vOffset) {
    this.text = sentence;
    this.foregroundColor = textColor;
    this.backgroundColor = new Color(0x00000000, true);
    this.font = sentenceFont;
    this.uOffset = uOffset;
    this.vOffset = vOffset;
    
    BufferedImage temp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = temp.createGraphics();
    g.setFont(sentenceFont);
    FontMetrics fm = g.getFontMetrics();
    
    int textWidth = fm.stringWidth(sentence);
    int textHeight = fm.getHeight();
    
    this.width = Math.min(textWidth + 40, maxWidth);
    this.height = textHeight + 20;
    
    g.dispose();
    
    this.texture = createTextImage(sentence, textColor, backgroundColor,
    sentenceFont, false, null, null, width, height);
  }
  
  public WordMaterial(String[] lines, Color textColor, Font sentenceFont, int maxWidth,
    double uOffset, double vOffset) {
    this.text = String.join(" ", lines);
    this.foregroundColor = textColor;
    this.backgroundColor = new Color(0x00000000, true);
    this.font = sentenceFont;
    this.uOffset = uOffset;
    this.vOffset = vOffset;
    
    BufferedImage temp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = temp.createGraphics();
    g.setFont(sentenceFont);
    FontMetrics fm = g.getFontMetrics();
    
    int maxLineWidth = 0;
    for (String line : lines) {
      maxLineWidth = Math.max(maxLineWidth, fm.stringWidth(line));
    }
    
    this.width = Math.min(maxLineWidth + 40, maxWidth);
    this.height = (fm.getHeight() * lines.length) + 20;
    
    g.dispose();
    
    this.texture = createMultiLineTextImage(lines, textColor, backgroundColor,
    sentenceFont, width, height);
  }
  
  public WordMaterial(String text, Color foregroundColor, Color backgroundColor,
    Font font, boolean useGradient, Color gradientColor, BufferedImage wordImage,
    int width, int height, double uOffset, double vOffset) {
    this.text = text;
    this.foregroundColor = foregroundColor;
    this.backgroundColor = backgroundColor;
    this.font = font;
    this.gradientEnabled = useGradient;
    this.gradientColor = gradientColor;
    this.wordImage = wordImage;
    this.width = width;
    this.height = height;
    this.uOffset = uOffset;
    this.vOffset = vOffset;
    
    this.texture = createTextImage(text, foregroundColor, backgroundColor, font,
    useGradient, gradientColor, wordImage, width, height);
  }
  
  public WordMaterial(String text, Color foregroundColor, Color backgroundColor,
    Font font, boolean useGradient, Color gradientColor, BufferedImage wordImage,
    int width, int height) {
    this(text, foregroundColor, backgroundColor, font, useGradient, gradientColor,
    wordImage, width, height, 0.0, 0.0);
  }
  
  // ============================================================
  // STATIC HELPER METHODS
  // ============================================================
  
  private static BufferedImage createTextImage(String text, Color fgColor, Color bgColor,
    Font font, boolean useGradient, Color gradientColor,
    BufferedImage wordImage, int width, int height) {
    BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g2d = image.createGraphics();
    
    // Clear background
    g2d.setComposite(AlphaComposite.Clear);
    g2d.fillRect(0, 0, width, height);
    g2d.setComposite(AlphaComposite.SrcOver);
    
    // Draw background color
    g2d.setColor(bgColor);
    g2d.fillRect(0, 0, width, height);
    
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    
    if (wordImage != null) {
      int imageSize = Math.min(width, height) - 64;
      int imageX = (width - imageSize) / 2;
      int imageY = 32;
      
      BufferedImage opaqueImage = new BufferedImage(imageSize, imageSize, BufferedImage.TYPE_INT_ARGB);
      Graphics2D imgG2d = opaqueImage.createGraphics();
      imgG2d.drawImage(wordImage, 0, 0, imageSize, imageSize, null);
      imgG2d.dispose();
      
      for (int i = 0; i < imageSize; i++) {
        for (int j = 0; j < imageSize; j++) {
          int rgb = opaqueImage.getRGB(i, j);
          int alpha = (rgb >> 24) & 0xFF;
          if (alpha > 10) {
            opaqueImage.setRGB(i, j, (255 << 24) | (rgb & 0x00FFFFFF));
          }
        }
      }
      
      g2d.drawImage(opaqueImage, imageX, imageY, null);
    }
    
    if (useGradient && gradientColor != null) {
      int textY = (wordImage != null) ? (height * 2 / 3) : (height / 2);
      GradientPaint gradient = new GradientPaint(0, textY, makeOpaque(fgColor),
      width, textY + 50, makeOpaque(gradientColor));
      g2d.setPaint(gradient);
      } else {
      g2d.setColor(makeOpaque(fgColor));
    }
    
    g2d.setFont(font);
    FontMetrics metrics = g2d.getFontMetrics();
    int textWidth = metrics.stringWidth(text);
    int textX = (width - textWidth) / 2;
    int textY = (wordImage != null) ? height * 3 / 4 : (height - metrics.getHeight()) / 2 + metrics.getAscent();
    
    g2d.drawString(text, textX, textY);
    g2d.dispose();
    
    return image;
  }
  
  private static Color makeOpaque(Color color) {
    return new Color(color.getRed(), color.getGreen(), color.getBlue(), 255);
  }
  
  private static BufferedImage createMultiLineTextImage(String[] lines, Color fgColor, Color bgColor,
    Font font, int width, int height) {
    BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g2d = image.createGraphics();
    
    g2d.setComposite(AlphaComposite.Clear);
    g2d.fillRect(0, 0, width, height);
    g2d.setComposite(AlphaComposite.SrcOver);
    
    g2d.setColor(bgColor);
    g2d.fillRect(0, 0, width, height);
    
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    
    g2d.setColor(fgColor);
    g2d.setFont(font);
    
    FontMetrics metrics = g2d.getFontMetrics();
    int lineHeight = metrics.getHeight();
    
    int startY = (height - (lineHeight * lines.length)) / 2 + metrics.getAscent();
    
    for (int i = 0; i < lines.length; i++) {
      String line = lines[i];
      int textWidth = metrics.stringWidth(line);
      int textX = (width - textWidth) / 2;
      int textY = startY + (i * lineHeight);
      
      g2d.drawString(line, textX, textY);
    }
    
    g2d.dispose();
    return image;
  }
  
  // ============================================================
  // MATERIAL INTERFACE
  // ============================================================
  
  @Override
  public void setObjectTransform(Matrix4 inverseTransform) {
    if (inverseTransform != null) {
      this.objectInverseTransform = inverseTransform;
      } else {
      this.objectInverseTransform = new Matrix4();
    }
  }
  
  @Override
  public int getColorAt(Point3 point, Vector3 normal, Light light, Point3 viewerPos) {
    if (texture == null) {
      return 0x00000000;
    }
    
    objectInverseTransform.transformPoint(point, tempLocalPoint);
    
    double u = 0.0;
    double v = 0.0;
    
    if (isTriangleEtc) {
      u = tempLocalPoint.x + 0.5;
      v = tempLocalPoint.z + 0.5;
      } else {
      u = (tempLocalPoint.x / billboardWidth) + 0.5;
      v = (tempLocalPoint.y / billboardHeight) + 0.5;
      v = 1.0 - v;
    }
    
    double scaledU = u / uScale + uOffset;
    double scaledV = v / vScale + vOffset;
    
    double finalU, finalV;
    if (isRepeatTexture) {
      finalU = scaledU - Math.floor(scaledU);
      finalV = scaledV - Math.floor(scaledV);
      } else {
      if (scaledU < 0.0 || scaledU > 1.0 || scaledV < 0.0 || scaledV > 1.0) {
        return 0x00000000;
      }
      finalU = scaledU;
      finalV = scaledV;
    }
    
    int px = (int) (finalU * (texture.getWidth() - 1));
    int py = (int) (finalV * (texture.getHeight() - 1));
    
    px = Math.max(0, Math.min(px, texture.getWidth() - 1));
    py = Math.max(0, Math.min(py, texture.getHeight() - 1));
    
    int argb = texture.getRGB(px, py);
    int alpha = (argb >> 24) & 0xFF;
    int baseR = (argb >> 16) & 0xFF;
    int baseG = (argb >> 8) & 0xFF;
    int baseB = argb & 0xFF;
    
    // Light properties - ZERO ALLOCATION
    LightProperties.getLightProperties(light, point, tempLightProps);
    
    int lightColor = tempLightProps.color;
    int lightR = (lightColor >> 16) & 0xFF;
    int lightG = (lightColor >> 8) & 0xFF;
    int lightB = lightColor & 0xFF;
    double intensity = tempLightProps.intensity;
    
    int r, g, b;
    if (light instanceof MuratAmbientLight) {
      r = (int) (baseR * intensity * lightR / 255.0);
      g = (int) (baseG * intensity * lightG / 255.0);
      b = (int) (baseB * intensity * lightB / 255.0);
      } else {
      double NdotL = Math.max(0.0, normal.dot(tempLightProps.direction));
      double factor = NdotL * intensity;
      r = (int) (baseR * factor * lightR / 255.0);
      g = (int) (baseG * factor * lightG / 255.0);
      b = (int) (baseB * factor * lightB / 255.0);
    }
    
    r = Math.max(0, Math.min(255, r));
    g = Math.max(0, Math.min(255, g));
    b = Math.max(0, Math.min(255, b));
    
    this.transparency = 1.0 - (alpha / 255.0);
    
    return (alpha << 24) | (r << 16) | (g << 8) | b;
  }
  
  @Override
  public double getReflectivity() {
    return 0.0;
  }
  
  @Override
  public double getIndexOfRefraction() {
    return 1.0;
  }
  
  @Override
  public double getTransparency() {
    return transparency;
  }
  
  // ============================================================
  // GETTERS & SETTERS
  // ============================================================
  
  public void setTriangleEtc(boolean nbool) {
    this.isTriangleEtc = nbool;
  }
  
  public double getBillboardWidth() {
    return billboardWidth;
  }
  
  public void setBillboardWidth(double billboardWidth) {
    this.billboardWidth = billboardWidth;
  }
  
  public double getBillboardHeight() {
    return billboardHeight;
  }
  
  public void setBillboardHeight(double billboardHeight) {
    this.billboardHeight = billboardHeight;
  }
  
  public double getUOffset() {
    return uOffset;
  }
  
  public void setUOffset(double uOffset) {
    this.uOffset = uOffset;
  }
  
  public double getVOffset() {
    return vOffset;
  }
  
  public void setVOffset(double vOffset) {
    this.vOffset = vOffset;
  }
  
  public double getUScale() {
    return uScale;
  }
  
  public void setUScale(double uScale) {
    this.uScale = (uScale > 0.0) ? uScale : 1.0;
  }
  
  public double getVScale() {
    return vScale;
  }
  
  public void setVScale(double vScale) {
    this.vScale = (vScale > 0.0) ? vScale : 1.0;
  }
  
  public boolean isRepeatTexture() {
    return isRepeatTexture;
  }
  
  public void setRepeatTexture(boolean repeat) {
    this.isRepeatTexture = repeat;
  }
  
  public String getText() {
    return text;
  }
  
  public Color getForegroundColor() {
    return foregroundColor;
  }
  
  public Color getBackgroundColor() {
    return backgroundColor;
  }
  
  public Font getFont() {
    return font;
  }
  
  public boolean isGradientEnabled() {
    return gradientEnabled;
  }
  
  public Color getGradientColor() {
    return gradientColor;
  }
  
  public BufferedImage getWordImage() {
    return wordImage;
  }
  
  public int getWidth() {
    return width;
  }
  
  public void setWidth(int width) {
    this.width = width;
    regenerateTexture();
  }
  
  public int getHeight() {
    return height;
  }
  
  public void setHeight(int height) {
    this.height = height;
    regenerateTexture();
  }
  
  public void setSize(int width, int height) {
    this.width = width;
    this.height = height;
    regenerateTexture();
  }
  
  public void setText(String newText) {
    this.text = newText;
    regenerateTexture();
  }
  
  public void setColors(Color newForeground, Color newBackground) {
    this.foregroundColor = newForeground;
    this.backgroundColor = newBackground;
    regenerateTexture();
  }
  
  public void setFont(Font newFont) {
    this.font = newFont;
    regenerateTexture();
  }
  
  public void setGradient(boolean useGradient, Color newGradientColor) {
    this.gradientEnabled = useGradient;
    this.gradientColor = newGradientColor;
    regenerateTexture();
  }
  
  public void setWordImage(BufferedImage newWordImage) {
    this.wordImage = newWordImage;
    regenerateTexture();
  }
  
  public void regenerateTexture() {
    this.texture = createTextImage(text, foregroundColor, backgroundColor, font,
    gradientEnabled, gradientColor, wordImage, width, height);
  }
  
  public void setImagePath(String npath) {
    this.imagePath = npath;
  }
  
  public String getImagePath() {
    return this.imagePath;
  }
  
  // ============================================================
  // TOSTRING
  // ============================================================
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("WordMaterial wordmaterial {\n");
    sb.append("        text = " + text + ";\n");
    sb.append("        foregroundColor = " + ColorUtil.toColorString(foregroundColor.getRGB()) + ";\n");
    sb.append("        backgroundColor = " + ColorUtil.toColorString(backgroundColor.getRGB()) + ";\n");
    sb.append("        fontName = " + font.getFamily() + ";\n");
    sb.append("        fontStyle = " + font.getStyle() + ";\n");
    sb.append("        fontSize = " + font.getSize() + ";\n");
    sb.append("        useGradient = " + gradientEnabled + ";\n");
    sb.append("        gradientColor = " + (gradientColor != null ? ColorUtil.toColorString(gradientColor.getRGB()) : "0x00000000") + ";\n");
    sb.append("        width = " + width + ";\n");
    sb.append("        height = " + height + ";\n");
    sb.append("        uOffset = " + uOffset + ";\n");
    sb.append("        vOffset = " + vOffset + ";\n");
    sb.append("        billboardWidth = " + billboardWidth + ";\n");
    sb.append("        billboardHeight = " + billboardHeight + ";\n");
    sb.append("    }");
    return sb.toString();
  }
  
}
