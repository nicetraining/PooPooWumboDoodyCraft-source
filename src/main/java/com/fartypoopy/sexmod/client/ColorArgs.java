package com.fartypoopy.sexmod.client;

/**
 * Minecraft 1.20.6 / GeckoLib 4.5.4 pass a render colour as four floats where 1.21 passes one ARGB int; the renderers keep
 * working with the int and convert at the GeckoLib boundary.
 */
public final class ColorArgs {
    private ColorArgs() {
    }

    public static int pack(float red, float green, float blue, float alpha) {
        return (channel(alpha) << 24) | (channel(red) << 16) | (channel(green) << 8) | channel(blue);
    }

    private static int channel(float value) {
        return Math.max(0, Math.min(255, Math.round(value * 255.0F)));
    }

    public static float r(int colour) {
        return ((colour >> 16) & 0xFF) / 255.0F;
    }

    public static float g(int colour) {
        return ((colour >> 8) & 0xFF) / 255.0F;
    }

    public static float b(int colour) {
        return (colour & 0xFF) / 255.0F;
    }

    public static float a(int colour) {
        return ((colour >>> 24) & 0xFF) / 255.0F;
    }
}
