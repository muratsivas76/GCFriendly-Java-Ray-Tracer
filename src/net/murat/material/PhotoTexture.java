package net.murat.material;

import net.murat.math.Point3;
import net.murat.util.ColorUtil;

import java.awt.image.BufferedImage;

/**
 * PhotoTexture is a texture that samples from a BufferedImage with tiling support.
 *
 * <p>This implementation follows the Raja Ray Tracer's Photo texture philosophy,
 * where an image is mapped to surface coordinates and repeated (tiled) across
 * the surface. It is garbage-free in the sample() method.</p>
 *
 * <p>Example usage:
 * <pre>
 * BufferedImage img = ImageIO.read(new File("textures/brick.jpg"));
 * PhotoTexture photo = new PhotoTexture(img);
 * photo.setImagePath("textures/brick.jpg");
 * </pre>
 *
 * @author Murat Ray Tracer (Raja inspired)
 * @version 1.0
 * @see RajaTexture
 * @see PlainTexture
 * @see DamierTexture
 */
public class PhotoTexture implements RajaTexture {
  
  // =========================================================================
  // FIELDS
  // =========================================================================
  
  /** The BufferedImage used for texture sampling. */
  private final BufferedImage image;
  
  /** Width of the image in pixels. */
  private final int width;
  
  /** Height of the image in pixels. */
  private final int height;
  
  /** Image path string (can be set/get). */
  private String imagePath;
  
  // =========================================================================
  // CONSTRUCTORS
  // =========================================================================
  
  /**
   * Creates a PhotoTexture with the specified BufferedImage.
   *
   * @param image The BufferedImage to use as texture (must not be null)
   * @throws IllegalArgumentException if image is null
   */
  public PhotoTexture(BufferedImage image) {
    if (image == null) {
      throw new IllegalArgumentException("Image cannot be null");
    }
    this.image = image;
    this.width = image.getWidth();
    this.height = image.getHeight();
    this.imagePath = "";
  }
  
  /**
   * Creates a PhotoTexture with the specified BufferedImage and image path.
   *
   * @param image The BufferedImage to use as texture
   * @param imagePath The path to the image file
   */
  public PhotoTexture(BufferedImage image, String imagePath) {
    this(image);
    this.imagePath = imagePath;
  }
  
  // =========================================================================
  // RAJA TEXTURE INTERFACE METHODS
  // =========================================================================
  
  /**
   * Samples the texture at the given surface point with UV coordinates.
   *
   * <p>Performs tiling by wrapping UV coordinates to [0, 1) range,
   * then mapping to pixel coordinates in the image.</p>
   *
   * @param hitPoint The surface point (ignored for photo texture)
   * @param u The U texture coordinate (tiled)
   * @param v The V texture coordinate (tiled)
   * @return Packed ARGB color from the image at the sampled position
   */
  @Override
  public int sample(Point3 hitPoint, double u, double v) {
    // Tiling: wrap UV coordinates to [0, 1) range
    double uWrapped = u - Math.floor(u);
    double vWrapped = v - Math.floor(v);
    
    // Clamp to [0, 1) to handle floating point precision issues
    if (uWrapped >= 1.0) uWrapped = 0.999999;
    if (vWrapped >= 1.0) vWrapped = 0.999999;
    if (uWrapped < 0.0) uWrapped = 0.0;
    if (vWrapped < 0.0) vWrapped = 0.0;
    
    // Map to pixel coordinates
    int x = (int) (uWrapped * width);
    int y = (int) (vWrapped * height);
    
    // Clamp pixel coordinates
    x = Math.min(x, width - 1);
    y = Math.min(y, height - 1);
    
    // Get pixel color and ensure alpha is opaque
    return image.getRGB(x, y) | 0xFF000000;
  }
  
  // =========================================================================
  // IMAGE PATH GETTER/SETTER
  // =========================================================================
  
  /**
   * Sets the image path.
   *
   * @param imagePath The path to the image file
   */
  public void setImagePath(String imagePath) {
    this.imagePath = imagePath;
  }
  
  /**
   * Returns the image path.
   *
   * @return The path to the image file
   */
  public String getImagePath() {
    return imagePath;
  }
  
  // =========================================================================
  // GETTERS
  // =========================================================================
  
  /**
   * Returns the BufferedImage used by this texture.
   *
   * @return The BufferedImage
   */
  public BufferedImage getImage() {
    return image;
  }
  
  /**
   * Returns the width of the image in pixels.
   *
   * @return Image width
   */
  public int getWidth() {
    return width;
  }
  
  /**
   * Returns the height of the image in pixels.
   *
   * @return Image height
   */
  public int getHeight() {
    return height;
  }
  
  // =========================================================================
  // TO STRING
  // =========================================================================
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("textureType = photo|plain|damier;\n");
    sb.append("        textureColor = ").append("0xFFFFFFFF").append(";\n");
    sb.append("        checkerColor = ").append("0x00000000").append(";\n");
    sb.append("        textureScale = ").append("2.0").append(";\n");
    sb.append("        textureOffset = ").append("0.0").append(";\n");
    sb.append("        imagePath = \"").append(imagePath).append("\"");
    return sb.toString();
  }
  
}
