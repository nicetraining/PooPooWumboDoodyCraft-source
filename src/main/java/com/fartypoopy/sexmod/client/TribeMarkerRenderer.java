package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.fartypoopy.sexmod.FapCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.joml.Matrix4f;

/** Original gm: a textured cross-hair on every marked block, seen through walls. Beds blue, chests green, tasks red. */
@EventBusSubscriber(modid = FapCraft.MOD_ID, value = Dist.CLIENT)
public final class TribeMarkerRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "textures/mark.png");
    private static final RenderType TYPE = RenderTypes.textSeeThrough(TEXTURE);

    private TribeMarkerRenderer() {
    }

    @SubscribeEvent
    public static void onRender(net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent event) {
        if (TribeClient.marked().isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        // original gm: only drawn while the Dragon Staff is in either hand
        if (!minecraft.player.getMainHandItem().is(com.fartypoopy.sexmod.registry.ModItems.DRAGON_STAFF.get())
                && !minecraft.player.getOffhandItem().is(com.fartypoopy.sexmod.registry.ModItems.DRAGON_STAFF.get())) {
            return;
        }
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack pose = event.getPoseStack();
        java.util.List<BlockPos> marked = java.util.List.copyOf(TribeClient.marked());
        java.util.List<BlockState> states = new java.util.ArrayList<>();
        for (BlockPos pos : marked) {
            states.add(minecraft.level.getBlockState(pos));
        }
        event.getSubmitNodeCollector().submitCustomGeometry(pose, TYPE, (last, buffer) -> {
        for (int i = 0; i < marked.size(); i++) {
            BlockPos pos = marked.get(i);
            BlockState state = states.get(i);
            int r = 255;
            int g = 0;
            int b = 0;
            if (state.getBlock() instanceof BedBlock) {
                r = 0;
                b = 255;
            } else if (state.getBlock() instanceof ChestBlock) {
                r = 0;
                g = 255;
            }
            Matrix4f m = new Matrix4f(last.pose()).translate((float) (pos.getX() - camera.x), (float) (pos.getY() - camera.y), (float) (pos.getZ() - camera.z));
            float e = 0.002F;
            // the six faces, slightly outside the block
            quad(buffer, m, -e, -e, -e, 1 + e, -e, -e, 1 + e, 1 + e, -e, -e, 1 + e, -e, r, g, b);
            quad(buffer, m, -e, -e, 1 + e, 1 + e, -e, 1 + e, 1 + e, 1 + e, 1 + e, -e, 1 + e, 1 + e, r, g, b);
            quad(buffer, m, -e, -e, -e, -e, -e, 1 + e, -e, 1 + e, 1 + e, -e, 1 + e, -e, r, g, b);
            quad(buffer, m, 1 + e, -e, -e, 1 + e, -e, 1 + e, 1 + e, 1 + e, 1 + e, 1 + e, 1 + e, -e, r, g, b);
            quad(buffer, m, -e, -e, -e, 1 + e, -e, -e, 1 + e, -e, 1 + e, -e, -e, 1 + e, r, g, b);
            quad(buffer, m, -e, 1 + e, -e, 1 + e, 1 + e, -e, 1 + e, 1 + e, 1 + e, -e, 1 + e, 1 + e, r, g, b);
        }
        });
    }

    private static void quad(VertexConsumer buffer, Matrix4f m,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             int r, int g, int b) {
        int a = 255;
        int light = 0xF000F0;
        buffer.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(0, 1).setLight(light);
        buffer.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setLight(light);
        buffer.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(1, 0).setLight(light);
        buffer.addVertex(m, x4, y4, z4).setColor(r, g, b, a).setUv(0, 0).setLight(light);
    }
}
