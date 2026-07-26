package net.murat.material;

import java.awt.image.BufferedImage;
import net.murat.math.*;
import net.murat.util.ColorUtil;

/**
 * Image-based texture with spherical mapping.
 * Zero-allocation using packed ARGB integers.
 */
public class ImageTexture {
  private final BufferedImage image;
  private final double scaleU;
  private final double scaleV;
  private final double offsetU;
  private final double offsetV;
  
  // Pre-allocated temp vector
  private final Vector3 tempNormal = new Vector3();
  
  public ImageTexture(BufferedImage image, double scale) {
    this(image, scale, scale, 0.0, 0.0);
  }
  
  public ImageTexture(BufferedImage image, double scaleU, double scaleV, double offsetU, double offsetV) {
    this.image = image;
    this.scaleU = scaleU;
    this.scaleV = scaleV;
    this.offsetU = offsetU;
    this.offsetV = offsetV;
  }
  
  /**
   * Gets color from UV coordinates - ZERO ALLOCATION
   * Returns packed ARGB int (0xAARRGGBB)
   */
  public int getColorFromUV(double u, double v) {
    if (image == null) {
      return 0xFF000000;
    }
    
    u = u * scaleU + offsetU;
    v = v * scaleV + offsetV;
    
    int imgX = floorMod((int)(u * image.getWidth()), image.getWidth());
    int imgY = floorMod((int)(v * image.getHeight()), image.getHeight());
    
    imgX = Math.max(0, Math.min(image.getWidth() - 1, imgX));
    imgY = Math.max(0, Math.min(image.getHeight() - 1, imgY));
    
    return image.getRGB(imgX, imgY);
  }
  
  /**
   * Gets color from 3D point with spherical mapping - ZERO ALLOCATION
   * Returns packed ARGB int (0xAARRGGBB)
   */
  public int getColorFrom3DPoint(Point3 point, Vector3 normal) {
    if (image == null) {
      return 0xFF000000;
    }
    
    tempNormal.set(normal);
    tempNormal.normalize();
    
    double theta = Math.acos(Math.max(-1.0, Math.min(1.0, tempNormal.y)));
    double phi = Math.atan2(tempNormal.z, tempNormal.x);
    if (phi < 0) phi += 2 * Math.PI;
    
    double u = phi / (2 * Math.PI);
    double v = theta / Math.PI;
    
    return getColorFromUV(u, v);
  }
  
  /**
   * Java 8 compatible floorMod
   */
  private static int floorMod(int x, int y) {
    int mod = x % y;
    if (mod < 0) {
      mod += y;
    }
    return mod;
  }
  
  public int getWidth() {
    return image != null ? image.getWidth() : 0;
  }
  
  public int getHeight() {
    return image != null ? image.getHeight() : 0;
  }
  
  public boolean isValid() {
    return image != null;
  }
  
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("ImageTexture imagetexture {\n");
    sb.append("        scaleU = ").append(scaleU).append(";\n");
    sb.append("        scaleV = ").append(scaleV).append(";\n");
    sb.append("        offsetU = ").append(offsetU).append(";\n");
    sb.append("        offsetV = ").append(offsetV).append(";\n");
    sb.append("    }");
    return sb.toString();
  }
  
}
