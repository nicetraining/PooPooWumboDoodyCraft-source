package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/**
 * Minecraft 1.21's vertex style ({@code addVertex(...).setColor(...)...}, ended by the next vertex) on 1.20.6's
 * {@link VertexConsumer} ({@code vertex(...).color(...)... endVertex()}): one instance per vertex, {@link #end()} closes it.
 * The elements must be given in the order of the buffer's vertex format, as they are throughout the mod.
 */
public final class Vtx {
    private final VertexConsumer out;

    private Vtx(VertexConsumer out) {
        this.out = out;
    }

    public static Vtx of(VertexConsumer out) {
        return new Vtx(out);
    }

    public Vtx addVertex(Matrix4f matrix, float x, float y, float z) {
        this.out.vertex(matrix, x, y, z);
        return this;
    }

    public Vtx addVertex(PoseStack.Pose pose, float x, float y, float z) {
        this.out.vertex(pose.pose(), x, y, z);
        return this;
    }

    public Vtx addVertex(float x, float y, float z) {
        this.out.vertex(x, y, z);
        return this;
    }

    public Vtx setColor(int red, int green, int blue, int alpha) {
        this.out.color(red, green, blue, alpha);
        return this;
    }

    public Vtx setColor(float red, float green, float blue, float alpha) {
        this.out.color(red, green, blue, alpha);
        return this;
    }

    /** ARGB, as 1.21's setColor(int). */
    public Vtx setColor(int argb) {
        this.out.color(argb);
        return this;
    }

    public Vtx setUv(float u, float v) {
        this.out.uv(u, v);
        return this;
    }

    public Vtx setOverlay(int overlay) {
        this.out.overlayCoords(overlay);
        return this;
    }

    public Vtx setLight(int light) {
        this.out.uv2(light);
        return this;
    }

    public Vtx setNormal(float x, float y, float z) {
        this.out.normal(x, y, z);
        return this;
    }

    public Vtx setNormal(PoseStack.Pose pose, float x, float y, float z) {
        this.out.normal(pose.normal(), x, y, z);
        return this;
    }

    public void end() {
        this.out.endVertex();
    }

    /** 1.21's addVertex(x, y, z, colour, u, v, overlay, light, nx, ny, nz) on a whole vertex. */
    public static void full(VertexConsumer out, float x, float y, float z, int argb, float u, float v, int overlay, int light,
                            float nx, float ny, float nz) {
        out.vertex(x, y, z, ColorArgs.r(argb), ColorArgs.g(argb), ColorArgs.b(argb), ColorArgs.a(argb), u, v, overlay, light,
                nx, ny, nz);
    }
}
