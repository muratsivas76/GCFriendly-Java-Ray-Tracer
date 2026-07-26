package net.murat.material;

import net.murat.util.ColorUtil;

/**
 * Represents a participating medium (volume) with independent absorption and
 * scattering properties. Both absorption and scattering colors are stored as
 * packed ARGB values where the alpha channel serves a dual purpose:
 * <ul>
 *   <li>For the color itself: alpha is ignored in the stored RGB value</li>
 *   <li>For strength: alpha byte is extracted as a [0,1] strength multiplier</li>
 * </ul>
 * 
 * <p>The alpha channel in the packed color allows users to control the maximum
 * contribution of absorption or scattering independently of the density falloff.
 * Alpha = 0x00 is treated as "not specified" and defaults to 1.0 for backward
 * compatibility with scenes authored before alpha was meaningful here.</p>
 * 
 * <p>Example usage:
 * <pre>
 * // Opaque black absorption with full strength
 * new Volume(0xFF000000, 0x00000000, 0.5, 0.3, true);
 * 
 * // Semi-transparent black absorption with 50% strength
 * new Volume(0x80000000, 0x00000000, 0.5, 0.3, true);
 * 
 * // Red scattering with 25% strength
 * new Volume(0x00000000, 0x40FF0000, 0.0, 0.5, true);
 * </pre>
 * </p>
 * 
 * @author Murat
 * @version 1.0
 */
public class Volume {

    /**
     * Packed RGB color absorbed by the medium.
     * Alpha bits are ignored in the stored value but used for strength extraction.
     * Format: 0x00RRGGBB (alpha stripped)
     */
    private final int absorption;

    /**
     * Packed RGB color scattered/emitted by the medium.
     * Alpha bits are ignored in the stored value but used for strength extraction.
     * Format: 0x00RRGGBB (alpha stripped)
     */
    private final int scattering;

    /**
     * Density coefficient controlling how quickly absorption saturates with distance.
     * Higher values cause faster falloff. Must be >= 0.
     */
    private final double absorptionDensity;

    /**
     * Density coefficient controlling how quickly scattering saturates with distance.
     * Higher values cause faster falloff. Must be >= 0.
     */
    private final double scatteringDensity;

    /**
     * Distance-independent strength multiplier derived from the absorption
     * color's alpha channel, in [0,1]. If the caller passes alpha = 0x00
     * (i.e. did not bother setting it), this defaults to 1.0 for backward
     * compatibility with scenes authored before alpha was meaningful here.
     * 
     * <p>When alpha is explicitly set (0x01-0xFF), it scales the maximum
     * contribution of absorption independently of its density falloff.</p>
     */
    private final double absorptionStrength;

    /**
     * Distance-independent strength multiplier derived from the scattering
     * color's alpha channel, in [0,1]. Same 0x00 -> 1.0 fallback as above.
     * 
     * <p>When alpha is explicitly set (0x01-0xFF), it scales the maximum
     * contribution of scattering independently of its density falloff.</p>
     */
    private final double scatteringStrength;

    /**
     * Priority flag for volume boundary handling.
     * If true, entering volumes take precedence over exiting volumes
     * when both occur at the same intersection point.
     */
    private final boolean isEnteringHasPriority;

    /**
     * Primary constructor for creating a volume with independent absorption
     * and scattering properties.
     * 
     * @param absorption Packed ARGB color for absorption (alpha used for strength)
     * @param scattering Packed ARGB color for scattering (alpha used for strength)
     * @param absorptionDensity Density coefficient for absorption falloff (>= 0)
     * @param scatteringDensity Density coefficient for scattering falloff (>= 0)
     * @param isEnteringHasPriority Priority flag for boundary handling
     */
    public Volume(int absorption, int scattering,
                  double absorptionDensity, double scatteringDensity,
                  boolean isEnteringHasPriority) {
        // Strip alpha from RGB values, keep only 0x00RRGGBB
        this.absorption = absorption & 0x00FFFFFF;
        this.scattering = scattering & 0x00FFFFFF;
        
        // Clamp densities to non-negative values
        this.absorptionDensity = ColorUtil.clampDouble(absorptionDensity, 0.0, Double.MAX_VALUE);
        this.scatteringDensity = ColorUtil.clampDouble(scatteringDensity, 0.0, Double.MAX_VALUE);
        this.isEnteringHasPriority = isEnteringHasPriority;

        // Extract strength multipliers from alpha channels
        this.absorptionStrength = extractStrength(absorption);
        this.scatteringStrength = extractStrength(scattering);
    }

    /**
     * Convenience constructor for volume with equal absorption and scattering densities.
     * 
     * @param absorption Packed ARGB color for absorption (alpha used for strength)
     * @param scattering Packed ARGB color for scattering (alpha used for strength)
     * @param density Density coefficient for both absorption and scattering (>= 0)
     */
    public Volume(int absorption, int scattering, double density) {
        this(absorption, scattering, density, density, true);
    }

    /**
     * Convenience constructor for neutral volume with no color effects.
     * 
     * @param density Density coefficient for both absorption and scattering (>= 0)
     */
    public Volume(double density) {
        this(0x00000000, 0x00000000, density, density, true);
    }

    /**
     * Extracts the strength multiplier from the alpha byte of a packed ARGB color.
     * Alpha == 0x00 is treated as "not specified" and maps to full strength (1.0),
     * preserving the exact behavior of scenes written before this field existed.
     * Any explicit non-zero alpha (0x01-0xFF) is used as-is, allowing users to
     * dial down a volume's maximum contribution independently of its density falloff.
     * 
     * <p><strong>Important:</strong> The alpha channel serves two purposes:
     * <ul>
     *   <li>If alpha = 0x00: No strength scaling applied (full strength)</li>
     *   <li>If alpha = 0x01-0xFF: Scales the effect linearly from 0 to 1</li>
     * </ul>
     * The RGB portion of the color is unaffected by this extraction.</p>
     * 
     * @param packedColor the packed ARGB color as supplied by the caller
     * @return strength multiplier in [0,1]
     */
    private static double extractStrength(int packedColor) {
        int alphaByte = (packedColor >>> 24) & 0xFF;
        if (alphaByte == 0x00) {
            return 1.0;  // Default to full strength when alpha not specified
        }
        return alphaByte / 255.0;
    }

    /**
     * Applies the volume's absorption and scattering effects to an incoming color
     * over a given distance through the medium.
     * 
     * <p>The absorption effect darkens the incoming color by blending it with
     * the absorption color, while scattering adds new color to the result.</p>
     * 
     * @param incomingColor The incoming light color (packed ARGB)
     * @param distance The distance traveled through the volume (must be >= 0)
     * @return The modified color after passing through the volume
     */
    public int apply(int incomingColor, double distance) {
        if (distance <= 0.0) {
            return incomingColor;
        }

        double absorptionTransmittance = getAbsorptionTransmittance(distance);
        double scatteringTransmittance = getScatteringTransmittance(distance);

        int result = incomingColor;

        // Apply absorption: blend incoming color with absorption color
        if (absorptionDensity > 0.0 && absorption != 0x00000000 && absorptionStrength > 0.0) {
            int absorptionColor = absorption | 0xFF000000;  // Make fully opaque for blending
            double effectiveTint = (1.0 - absorptionTransmittance) * absorptionStrength;
            int tintColor = ColorUtil.multiplyDouble(absorptionColor, effectiveTint);
            result = ColorUtil.blendColors(result, tintColor, (float) effectiveTint);
        }

        // Apply scattering: add scattered light to the result
        if (scatteringDensity > 0.0 && scattering != 0x00000000 && scatteringStrength > 0.0) {
            double effectiveScatter = scatteringTransmittance * scatteringStrength;
            int scatteredLight = ColorUtil.multiplyDouble(scattering, effectiveScatter);
            result = ColorUtil.addEnergyConserving(result, scatteredLight);
        }

        return result;
    }

    /**
     * Calculates the transmittance of the absorption component over a given distance.
     * 
     * @param distance The distance through the medium (must be >= 0)
     * @return The absorption transmittance in [0,1], where 1 means fully transparent
     */
    public double getAbsorptionTransmittance(double distance) {
        if (distance <= 0.0 || absorptionDensity <= 0.0) {
            return 1.0;
        }
        double t = Math.exp(-absorptionDensity * distance);
        return ColorUtil.clampDouble(t, 0.0, 1.0);
    }

    /**
     * Calculates the transmittance of the scattering component over a given distance.
     * 
     * @param distance The distance through the medium (must be >= 0)
     * @return The scattering transmittance in [0,1], where 1 means fully transparent
     */
    public double getScatteringTransmittance(double distance) {
        if (distance <= 0.0 || scatteringDensity <= 0.0) {
            return 1.0;
        }
        double t = Math.exp(-scatteringDensity * distance);
        return ColorUtil.clampDouble(t, 0.0, 1.0);
    }

    /**
     * Calculates the combined transmittance of both absorption and scattering.
     * 
     * @param distance The distance through the medium (must be >= 0)
     * @return The combined transmittance in [0,1]
     */
    public double getTransmittance(double distance) {
        return getAbsorptionTransmittance(distance) * getScatteringTransmittance(distance);
    }

    // ========== Getters ==========

    /**
     * Returns the absorption color (RGB only, alpha stripped).
     * 
     * @return The packed RGB absorption color (0x00RRGGBB)
     */
    public int getAbsorption() {
        return absorption;
    }

    /**
     * Returns the scattering color (RGB only, alpha stripped).
     * 
     * @return The packed RGB scattering color (0x00RRGGBB)
     */
    public int getScattering() {
        return scattering;
    }

    /**
     * Returns the absorption density coefficient.
     * 
     * @return The absorption density (>= 0)
     */
    public double getAbsorptionDensity() {
        return absorptionDensity;
    }

    /**
     * Returns the scattering density coefficient.
     * 
     * @return The scattering density (>= 0)
     */
    public double getScatteringDensity() {
        return scatteringDensity;
    }

    /**
     * Returns the absorption strength multiplier derived from alpha channel.
     * 
     * @return The absorption strength in [0,1]
     */
    public double getAbsorptionStrength() {
        return absorptionStrength;
    }

    /**
     * Returns the scattering strength multiplier derived from alpha channel.
     * 
     * @return The scattering strength in [0,1]
     */
    public double getScatteringStrength() {
        return scatteringStrength;
    }

    /**
     * @deprecated Use {@link #getAbsorptionDensity()} instead.
     * This method is maintained for backward compatibility.
     * 
     * @return The absorption density (same as absorptionDensity)
     */
    @Deprecated
    public double getDensity() {
        return absorptionDensity;
    }

    /**
     * Returns the priority flag for volume boundary handling.
     * 
     * @return true if entering volumes take priority over exiting volumes
     */
    public boolean getEnteringHasPriority() {
        return isEnteringHasPriority;
    }

    /**
     * Checks if this volume has any actual effect (absorption or scattering).
     * 
     * @return true if either absorption or scattering is active
     */
    public boolean hasEffect() {
        boolean hasAbsorption = absorptionDensity > 0.0 && absorption != 0x00000000 && absorptionStrength > 0.0;
        boolean hasScattering = scatteringDensity > 0.0 && scattering != 0x00000000 && scatteringStrength > 0.0;
        return hasAbsorption || hasScattering;
    }

    /**
     * Returns a human-readable string representation of this volume.
     * The format matches the scene file syntax for easy copy-paste.
     * 
     * @return A formatted string describing the volume properties
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("volumeAbsorption = ").append(ColorUtil.toColorString(absorption)).append(";\n");
        sb.append("        volumeScattering = ").append(ColorUtil.toColorString(scattering)).append(";\n");
        sb.append("        volumeAbsorptionDensity = ").append(absorptionDensity).append(";\n");
        sb.append("        volumeScatteringDensity = ").append(scatteringDensity).append(";\n");
        sb.append("        isEnteringHasPriority = ").append(isEnteringHasPriority);
        return sb.toString();
    }
    
}
