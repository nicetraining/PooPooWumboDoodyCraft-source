package com.fartypoopy.sexmod.client.geo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A buffer source for code written to draw straight into buffers (before 1.21.9): it keeps the vertices, already
 * transformed by the pose they were written with, and submits them as custom geometry per render type afterwards.
 */
public final class Recorder {
    private final Map<RenderType, Recording> recordings = new LinkedHashMap<>();

    public VertexConsumer getBuffer(RenderType type) {
        return this.recordings.computeIfAbsent(type, t -> new Recording());
    }

    /** Submits what was written; the poses were applied while writing, so the geometry is drawn as it stands. */
    public void submit(OrderedSubmitNodeCollector collector) {
        PoseStack identity = new PoseStack();
        for (Map.Entry<RenderType, Recording> entry : this.recordings.entrySet()) {
            Recording recording = entry.getValue();
            if (recording.vertices.isEmpty()) {
                continue;
            }
            collector.submitCustomGeometry(identity, entry.getKey(), (pose, consumer) -> recording.replay(consumer));
        }
        this.recordings.clear();
    }

    private static final class Vertex {
        float x, y, z;
        Integer colour;
        float u, v;
        boolean hasUv;
        Integer overlayU, overlayV;
        Integer lightU, lightV;
        float nx, ny, nz;
        boolean hasNormal;
        Float lineWidth;
        Float uv3U, uv3V;
    }

    private static final class Recording implements VertexConsumer {
        final List<Vertex> vertices = new ArrayList<>();
        Vertex current;

        void replay(VertexConsumer consumer) {
            for (Vertex v : this.vertices) {
                consumer.addVertex(v.x, v.y, v.z);
                if (v.colour != null) {
                    consumer.setColor(v.colour);
                }
                if (v.hasUv) {
                    consumer.setUv(v.u, v.v);
                }
                if (v.overlayU != null) {
                    consumer.setUv1(v.overlayU, v.overlayV);
                }
                if (v.lightU != null) {
                    consumer.setUv2(v.lightU, v.lightV);
                }
                if (v.hasNormal) {
                    consumer.setNormal(v.nx, v.ny, v.nz);
                }
                if (v.uv3U != null) {
                    consumer.setUv3(v.uv3U, v.uv3V);
                }
                if (v.lineWidth != null) {
                    consumer.setLineWidth(v.lineWidth);
                }
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.current = new Vertex();
            this.current.x = x;
            this.current.y = y;
            this.current.z = z;
            this.vertices.add(this.current);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            this.current.colour = (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255);
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            this.current.colour = argb;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.current.u = u;
            this.current.v = v;
            this.current.hasUv = true;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.current.overlayU = u;
            this.current.overlayV = v;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.current.lightU = u;
            this.current.lightV = v;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.current.nx = x;
            this.current.ny = y;
            this.current.nz = z;
            this.current.hasNormal = true;
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            this.current.uv3U = u;
            this.current.uv3V = v;
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            this.current.lineWidth = width;
            return this;
        }
    }
}
