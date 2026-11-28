package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import software.bernie.geckolib.cache.model.BakedGeoModel;

import javax.annotation.Nullable;

/** The wardrobe's turning model icon (original gq$a.a), drawn into a screen texture as 1.21.6 draws 3D in screens. */
public final class ModelIconRenderer extends PictureInPictureRenderer<ModelIconRenderer.State> {
    public record State(BakedGeoModel model, Identifier texture, float angle, int x0, int y0, int x1, int y1, float scale,
                        @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {
    }

    public ModelIconRenderer(MultiBufferSource.BufferSource buffers) {
        super(buffers);
    }

    /** Her model with its origin at (x, y), scale pixels per block, turned by angle; the box reaches half out each way. */
    public static void submit(GuiGraphics graphics, BakedGeoModel model, Identifier texture, float angle, int x, int y,
                              int half, float scale) {
        ScreenRectangle scissor = graphics.peekScissorStack();
        graphics.guiRenderState.submitPicturesInPictureState(new State(model, texture, angle, x - half, y - half, x + half, y + half,
                scale, scissor, PictureInPictureRenderState.getBounds(x - half, y - half, x + half, y + half, scissor)));
    }

    static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(State.class, ModelIconRenderer::new);
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected void renderToTexture(State state, PoseStack poseStack) {
        Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        // the old screen pose was scale(s, -s, s); the texture's is scale(s, s, -s)
        poseStack.scale(1.0F, -1.0F, -1.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.angle()));
        CustomModelRender.drawModel(poseStack, state.model(), this.bufferSource.getBuffer(RenderTypes.entityCutoutNoCull(state.texture())),
                LightTexture.FULL_BRIGHT);
    }

    /** Her origin in the middle of the box, as submit places it (the default is the bottom edge). */
    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "sexmod_model_icon";
    }
}
