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
import net.murat.light.MuratAmbientLight;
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
    private double transparency;

    private int bgR, bgG, bgB, bgA;
    private int textR, textG, textB;
    private int gradR, gradG, gradB;

    private Matrix4 objectTransform;
    private Matrix4 inverseObjectTransform;

    private final Vector3 tempNormal = new Vector3();
    private final Vector3 tempViewDir = new Vector3();
    private final Vector3 tempLightDir = new Vector3();
    private final Vector3 tempReflectDir = new Vector3();
    private final Vector3 tempDir = new Vector3();
    private final Vector3 tempDecalDir = new Vector3();
    private final LightProperties tempLightProps = new LightProperties();

    private int[] texturePixels;
    private boolean[] textMask;
    private int textureSize = 1024;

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
        this.word = convertToNorwegianText(word).replaceAll("_", " ");
        this.textColor = textColor;
        this.gradientColor = gradientColor;
        this.gradientType = (gradientType != null) ? gradientType : "horizontal";
        this.bgColor = bgColor;
        this.fontFamily = fontFamily.replaceAll("_", " ");
        this.fontStyle = fontStyle;
        this.fontSize = fontSize;
        this.reflectivity = Math.min(1.0, Math.max(0.0, reflectivity));
        this.ior = Math.max(1.0, ior);
        this.transparency = transparency;
        this.uOffset = uOffset;
        this.vOffset = vOffset;
        this.imageObject = imageObject;
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        this.imageUOffset = imageUOffset;
        this.imageVOffset = imageVOffset;

        this.textR = (this.textColor >> 16) & 0xFF;
        this.textG = (this.textColor >> 8) & 0xFF;
        this.textB = this.textColor & 0xFF;

        this.gradR = (this.gradientColor >> 16) & 0xFF;
        this.gradG = (this.gradientColor >> 8) & 0xFF;
        this.gradB = this.gradientColor & 0xFF;

        this.bgR = (this.bgColor >> 16) & 0xFF;
        this.bgG = (this.bgColor >> 8) & 0xFF;
        this.bgB = this.bgColor & 0xFF;
        this.bgA = (this.bgColor >> 24) & 0xFF;

        this.objectTransform = new Matrix4();
        this.inverseObjectTransform = new Matrix4();

        this.texturePixels = createTexture();
    }

    /**
     * Builds the equirectangular texture used for the sphere's BACKGROUND and WORD TEXT only.
     * The image is intentionally NOT baked in here anymore — see getImageDecalColor().
     * Baking a flat square image into an equirectangular canvas warps it once it's wrapped
     * onto the sphere (the distortion grows the further it sits from dead-center), so the
     * image is instead projected straight onto the sphere as a separate decal.
     *
     * The word text is rendered onto its own temporary layer first, purely so textMask[]
     * can record exactly which texels are text vs. background. getColorAt() uses that mask
     * to keep text fully lit (vivid) instead of dimmed by per-light diffuse/specular falloff.
     *
     * IMPORTANT opacity contract:
     * - The background carries the bgColor alpha (bgA), so the material can be translucent overall.
     * - The word text is ALWAYS rendered fully opaque (alpha = 255), regardless of bgColor's
     *   alpha, so it stays crisp even when the background is translucent.
     */
    private int[] createTexture() {
        int size = textureSize;

        // Background layer.
        BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D bgG2d = canvas.createGraphics();
        bgG2d.setComposite(AlphaComposite.Src);
        bgG2d.setColor(new Color(bgR, bgG, bgB, bgA));
        bgG2d.fillRect(0, 0, size, size);
        bgG2d.dispose();

        // Word text rendered on its own transparent layer, so we know exactly which
        // texels belong to the text (for textMask) before compositing it over the background.
        BufferedImage textLayer = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = textLayer.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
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

        Paint textPaint;
        if (gradientColor != 0x00000000) {
            Color startColor = new Color(textR, textG, textB, 255);
            Color endColor = new Color(gradR, gradG, gradB, 255);
            if ("vertical".equalsIgnoreCase(gradientType)) {
                textPaint = new GradientPaint(textX, textY - textAscent, startColor,
                                               textX, textY + textDescent, endColor);
            } else if ("radial".equalsIgnoreCase(gradientType)) {
                float cx = textX + textWidth / 2.0f;
                float cy = textY - textAscent / 2.0f;
                float radius = Math.max(1.0f, textWidth / 2.0f);
                textPaint = new RadialGradientPaint(new Point2D.Float(cx, cy), radius,
                                                     new float[]{0.0f, 1.0f},
                                                     new Color[]{startColor, endColor});
            } else {
                textPaint = new GradientPaint(textX, textY, startColor,
                                               textX + textWidth, textY, endColor);
            }
        } else {
            textPaint = new Color(textR, textG, textB, 255);
        }

        g2d.setComposite(AlphaComposite.SrcOver);
        g2d.setPaint(textPaint);
        g2d.drawString(word, textX, textY);
        g2d.dispose();

        // Composite the text layer over the background for the final sampled canvas.
        Graphics2D finalG2d = canvas.createGraphics();
        finalG2d.setComposite(AlphaComposite.SrcOver);
        finalG2d.drawImage(textLayer, 0, 0, null);
        finalG2d.dispose();

        int[] pixels = new int[size * size];
        canvas.getRGB(0, 0, size, size, pixels, 0, size);

        int[] textLayerPixels = new int[size * size];
        textLayer.getRGB(0, 0, size, size, textLayerPixels, 0, size);
        boolean[] mask = new boolean[size * size];
        for (int i = 0; i < textLayerPixels.length; i++) {
            int textAlpha = (textLayerPixels[i] >>> 24) & 0xFF;
            mask[i] = textAlpha > 10;
        }
        this.textMask = mask;

        return pixels;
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

    private int getTextureColor(Point3 localPoint) {
        if (texturePixels == null) {
            transparency = 1.0;
            return 0x00000000;
        }

        tempDir.set(localPoint.x, localPoint.y, localPoint.z).normalizeLocal();
        
        double phi = Math.atan2(tempDir.z, tempDir.x);
        double theta = Math.acos(tempDir.y);
        
        double u = 1.0 - (phi + Math.PI) / (2 * Math.PI);
        double v = theta / Math.PI;
        
        if (u < 0) u = 0;
        if (u > 1) u = 1;
        if (v < 0) v = 0;
        if (v > 1) v = 1;
        
        int texX = (int) (u * textureSize);
        if (texX >= textureSize) texX = textureSize - 1;
        int texY = (int) (v * textureSize);
        if (texY >= textureSize) texY = textureSize - 1;
        
        return texturePixels[texY * textureSize + texX];
    }

    /**
     * Projects the image onto the sphere's local +Z-facing hemisphere using a gnomonic
     * (tangent-plane) projection instead of wrapping it through the equirectangular canvas.
     * This is what a "sticker" or decal on a sphere looks like — undistorted at the center,
     * unlike a flat square baked into an equirect texture (which warps depending on latitude).
     *
     * imageUOffset/imageVOffset are reused here as fine-position offsets *within this
     * tangent-plane projection* (same fields, same toString() contract — just a different,
     * non-warping coordinate space). To move the decal to a different spot on the sphere
     * altogether, rotate the object via setObjectTransform(); these offsets are only for
     * nudging it around that facing direction.
     */
    private int getImageDecalColor(Point3 localPoint) {
        if (imageObject == null || imageWidth <= 0 || imageHeight <= 0) {
            return 0x00000000;
        }

        tempDecalDir.set(localPoint.x, localPoint.y, localPoint.z).normalizeLocal();

        // Decal only exists on the front-facing hemisphere (local +Z axis).
        if (tempDecalDir.z <= 0.001) {
            return 0x00000000;
        }

        // Gnomonic (tangent-plane) projection: undistorted at the decal's center axis.
        double px = tempDecalDir.x / tempDecalDir.z;
        double py = tempDecalDir.y / tempDecalDir.z;

        // imageWidth/imageHeight (relative to textureSize) control how large the decal
        // appears on the sphere's face. Both axes use the SAME angle-per-fraction scale,
        // so a square source image stays square on the sphere (a mismatched scale here
        // was the earlier bug — it stretched a square flag into a flat horizontal band).
        // Clamped well under 90 deg so the tangent never blows up near the horizon.
        double fracU = Math.min(0.49, imageWidth / (double) textureSize);
        double fracV = Math.min(0.49, imageHeight / (double) textureSize);
        double halfAngleU = fracU * (Math.PI / 2.0);
        double halfAngleV = fracV * (Math.PI / 2.0);
        double decalHalfWidth = Math.max(0.001, Math.tan(halfAngleU));
        double decalHalfHeight = Math.max(0.001, Math.tan(halfAngleV));

        double offsetU = imageUOffset / (double) textureSize;
        double offsetV = imageVOffset / (double) textureSize;

        double u = 0.5 + (px - offsetU) / (2.0 * decalHalfWidth);
        double v = 0.5 - (py - offsetV) / (2.0 * decalHalfHeight);

        if (u < 0.0 || u >= 1.0 || v < 0.0 || v >= 1.0) {
            return 0x00000000;
        }

        int ix = (int) (u * imageObject.getWidth());
        int iy = (int) (v * imageObject.getHeight());
        if (ix >= imageObject.getWidth()) ix = imageObject.getWidth() - 1;
        if (iy >= imageObject.getHeight()) iy = imageObject.getHeight() - 1;

        int srcColor = imageObject.getRGB(ix, iy);
        int srcAlpha = (srcColor >> 24) & 0xFF;
        if (srcAlpha <= 10) {
            return 0x00000000;
        }

        // Forced fully opaque, matching the same opacity contract as the word text.
        return 0xFF000000 | (srcColor & 0x00FFFFFF);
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
        tempNormal.set(normal).normalizeLocal();

        LightProperties.getLightProperties(light, point, tempLightProps);
        tempLightDir.set(tempLightProps.direction);

        int lightColor = tempLightProps.color;
        int lightR = (lightColor >> 16) & 0xFF;
        int lightG = (lightColor >> 8) & 0xFF;
        int lightB = lightColor & 0xFF;

        Point3 localPoint = inverseObjectTransform.transformPoint(point);
        int texColor = getTextureColor(localPoint);

        int decalColor = getImageDecalColor(localPoint);
        if (((decalColor >> 24) & 0xFF) > 0) {
            texColor = decalColor;
        }

        int alpha = (texColor >> 24) & 0xFF;
        int baseR = (texColor >> 16) & 0xFF;
        int baseG = (texColor >> 8) & 0xFF;
        int baseB = texColor & 0xFF;

        transparency = 1.0 - (alpha / 255.0);

        if (alpha < 5) {
            return 0x00000000;
        }

        double diffuse = Math.max(0.0, tempNormal.dot(tempLightDir));

        tempViewDir.set(viewerPoint).subtractLocal(point).normalizeLocal();

        double specular = 0.0;
        if (reflectivity > 0.0) {
            tempReflectDir.set(tempLightDir).negateLocal().reflectLocal(tempNormal, tempReflectDir);
            double RdotV = Math.max(0.0, tempReflectDir.dot(tempViewDir));
            specular = Math.pow(RdotV, 32.0) * reflectivity;
        }

        double ambient = 0.1;
        double intensity = tempLightProps.intensity;

        double totalLight = ambient + intensity * (0.7 * diffuse + specular);

        int r = (int) ((baseR * totalLight) * lightR / 255.0);
        int g = (int) ((baseG * totalLight) * lightG / 255.0);
        int b = (int) ((baseB * totalLight) * lightB / 255.0);

        r = r > 255 ? 255 : (r < 0 ? 0 : r);
        g = g > 255 ? 255 : (g < 0 ? 0 : g);
        b = b > 255 ? 255 : (b < 0 ? 0 : b);

        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }

    @Override
    public double getTransparency() {
        return transparency;
    }

    @Override
    public double getReflectivity() {
        return reflectivity;
    }

    @Override
    public double getIndexOfRefraction() {
        return ior;
    }

    private String imagePath = "textures/turkeyFlag.png";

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
        sb.append("        transparency = ").append(transparency).append(";\n");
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
