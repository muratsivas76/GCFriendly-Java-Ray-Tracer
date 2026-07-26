package net.murat.util;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.File;
import java.io.Serializable;
import javax.imageio.ImageIO;

/**
 * TextAddInfo class stores information about text overlays on rendered images.
 * It maintains the original image before text was added, allowing undo operations
 * to restore previous states.
 *
 * @author Murat Inan
 */
public class TextAddInfo implements Serializable {
  private static final long serialVersionUID = 1L;
  
  // Text properties
  private ImageCoordinates imageCoordinates;
  private Font font;
  private Color color;
  private double rotationDegrees;
  private String text;
  private int x;
  private int y;
  
  // ORIGINAL IMAGE COPY (state before text was added)
  private transient BufferedImage originalImage;
  
  // Cached image with text applied (optional for performance)
  private transient BufferedImage cachedImage;
  
  /**
   * Constructor for TextAddInfo
   *
   * @param font the font to use for text rendering
   * @param color the color of the text
   * @param rotationDegrees rotation angle in degrees
   * @param text the text content to display
   * @param x X coordinate position
   * @param y Y coordinate position
   */
  public TextAddInfo(ImageCoordinates imageCoordinates, Font font, Color color, double rotationDegrees, String text, int x, int y) {
    this.imageCoordinates = imageCoordinates;
    this.font = font;
    this.color = color;
    this.rotationDegrees = rotationDegrees;
    if (text == null || text.isEmpty()) {
      text = " ";
    }
    if (text.startsWith ("AR:::")) {
      text = text.substring(5);
      text = net.murat.gui.ArabicTool.toArabic(text);
    }
    this.text = text;
    this.x = x;
    this.y = y;
  }
  
  /**
   * Sets the original image (before text was added) and clears the cache
   *
   * @param image the original BufferedImage to store
   */
  public void setOriginalImage(BufferedImage image) {
    if (image != null) {
      this.originalImage = deepCopy(image);
      this.cachedImage = null; // Clear cache
    }
  }
  
  /**
   * Creates a deep copy of a BufferedImage
   *
   * @param src the source image to copy
   * @return a deep copy of the source image, or null if source is null
   */
  private BufferedImage deepCopy(BufferedImage src) {
    if (src == null) return null;
    
    BufferedImage copy = new BufferedImage(
      src.getWidth(),
      src.getHeight(),
      src.getType()
    );
    
    Graphics2D g2d = copy.createGraphics();
    g2d.drawImage(src, 0, 0, null);
    g2d.dispose();
    
    return copy;
  }
  
  public ImageCoordinates getImageCoordinates() {
    return imageCoordinates;
  }
  
  /**
   * Gets the BufferedImage with text applied
   *
   * @return the image with text, or null if original image is not available
   */
  public BufferedImage getBufferedImage() {
    // Try cached image first
    if (cachedImage != null) {
      return cachedImage;
    }
    
    // If original image exists, apply text and cache it
    if (originalImage != null) {
      cachedImage = deepCopy(originalImage);
      drawTextOnImage(cachedImage);
      return cachedImage;
    }
    
    return null;
  }
  
  /**
   * Draws text on the given image and stores the original state
   *
   * @param image the image to draw text on
   */
  public void drawText(BufferedImage image) {
    if (image == null || text == null || text.isEmpty()) return;
    
    // Save original image if not already saved
    if (originalImage == null) {
      originalImage = deepCopy(image);
      cachedImage = null;
    }
    
    drawTextOnImage(image);
  }
  
  /**
   * Internal method to draw text on an image without saving state
   *
   * @param image the image to draw text on
   */
  private void drawTextOnImage(BufferedImage image) {
    if (image == null) return;
    
    Graphics2D g2d = image.createGraphics();
    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    
    g2d.setFont(font);
    g2d.setColor(color);
    
    if (imageCoordinates != null) {
      String path = imageCoordinates.getImagePath();
      BufferedImage cimg = null;
      if (path != null && !path.isEmpty()) {
        try {
          cimg = ImageIO.read(new File(path));
          } catch (IOException ioe) {
          ioe.printStackTrace();
          cimg = null;
        }
        } else {
        cimg = null;
      }
      
      if (cimg != null) {
        g2d.drawImage(cimg, imageCoordinates.getX(),
          imageCoordinates.getY(), imageCoordinates.getWidth(),
        imageCoordinates.getHeight(), null);
      }
    }
    
    // Apply rotation
    if (rotationDegrees != 0) {
      AffineTransform origTransform = g2d.getTransform();
      AffineTransform at = new AffineTransform();
      at.rotate(Math.toRadians(rotationDegrees), x, y);
      g2d.setTransform(at);
      g2d.drawString(text, x, y);
      g2d.setTransform(origTransform);
      } else {
      g2d.drawString(text, x, y);
    }
    
    g2d.dispose();
  }
  
  // Getter and Setter methods
  public Font getFont() { return font; }
  public void setFont(Font font) { this.font = font; }
  
  public Color getColor() { return color; }
  public void setColor(Color color) { this.color = color; }
  
  public double getRotationDegrees() { return rotationDegrees; }
  public void setRotationDegrees(double rotationDegrees) { this.rotationDegrees = rotationDegrees; }
  
  public String getText() { return text; }
  public void setText(String text) { this.text = text; }
  
  public int getX() { return x; }
  public void setX(int x) { this.x = x; }
  
  public int getY() { return y; }
  public void setY(int y) { this.y = y; }
  
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("TextAddInfo textaddinfo {\n");
    if (imageCoordinates != null) {
      sb.append(imageCoordinates.toString());
      } else {
      sb.append("    imageCoordinates = \"\", 0, 0, 1, 1;\n");
    }
    sb.append("    fontFamily = \"").append(font.getFamily()).append("\";\n");
    sb.append("    fontStyle = ").append(font.getStyle()).append(";\n");
    sb.append("    fontSize = ").append(font.getSize()).append(";\n");
    sb.append("    color = 0x").append(String.format("%08X", color.getRGB())).append(";\n");
    sb.append("    rotate = ").append(rotationDegrees).append(";\n");
    sb.append("    text = \"").append(text).append("\";\n");
    sb.append("    x = ").append(x).append(";\n");
    sb.append("    y = ").append(y).append(";\n");
    sb.append("}");
    return sb.toString();
  }
  
}
