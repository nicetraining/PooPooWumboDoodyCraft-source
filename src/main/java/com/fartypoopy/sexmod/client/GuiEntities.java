package com.fartypoopy.sexmod.client;

import com.fartypoopy.sexmod.FapCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * Since 1.21.6 an entity in a screen is drawn into its own texture after the screen has been built, so the flags a screen
 * set around the old immediate draw are gone by then. The render state is marked instead while it is captured.
 */
public final class GuiEntities {
    /** The state was captured for a screen (her body yaw is the one the screen set, not the world's). */
    public static final ContextKey<Boolean> IN_GUI = new ContextKey<>(Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "in_gui"));
    /** The state was captured for the form picker (a player is drawn as himself, not as his form). */
    public static final ContextKey<Boolean> PICKER = new ContextKey<>(Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "picker"));

    private static boolean capturing;
    private static boolean capturingPicker;
    /** Ids for the screens' own copies, below the ones the server hands out, so no copy shares a real entity's id. */
    private static int nextPreviewId = -1;

    private GuiEntities() {
    }

    /**
     * The old InventoryScreen.renderEntityInInventory(graphics, x, y, scale, ...): her origin at (x, y). The texture she
     * is drawn into is a box of 2 halfWidth by 2 halfHeight around that point.
     */
    public static void draw(GuiGraphicsExtractor graphics, float x, float y, int halfWidth, int halfHeight, float scale, Vector3f translation,
                            Quaternionf pose, @Nullable Quaternionf camera, LivingEntity entity, boolean picker) {
        // InventoryScreen.renderEntityInInventory, except that a GeckoLib renderer captures through its own
        // createRenderState(entity, partialTick): its plain createRenderState() gives null
        @SuppressWarnings({"unchecked", "rawtypes"})
        EntityRenderer<LivingEntity, EntityRenderState> renderer =
                (EntityRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        EntityRenderState state;
        if (renderer instanceof com.geckolib.renderer.GeoEntityRenderer<?, ?> geo) {
            state = ((com.geckolib.renderer.GeoEntityRenderer) geo).createRenderState(entity, 1.0F);
        } else {
            state = renderer.createRenderState();
            renderer.extractRenderState(entity, state, 1.0F);
        }
        capturing = true;
        capturingPicker = picker;
        try {
            net.neoforged.neoforge.client.renderstate.RenderStateExtensions.onUpdateEntityRenderState(renderer, entity, state);
        } finally {
            capturing = false;
            capturingPicker = false;
        }
        if (state instanceof com.geckolib.renderer.base.GeoRenderState geoState) {
            // GeckoLib 5.2 draws with the light it captured in the world, not the full brightness a screen hands it
            geoState.addGeckolibData(com.geckolib.constant.DataTickets.PACKED_LIGHT,
                    net.minecraft.util.LightCoordsUtil.FULL_BRIGHT);
        }
        graphics.entity(state, scale, translation, pose, camera, Math.round(x) - halfWidth,
                Math.round(y) - halfHeight, Math.round(x) + halfWidth, Math.round(y) + halfHeight);
    }

    /**
     * A screen's preview girl is never added to the level, so she has no id; since 26.2 asking for it throws, and the
     * item model resolver asks while her render state is captured.
     */
    public static <T extends Entity> T withPreviewId(T entity) {
        entity.setId(nextPreviewId--);
        if (nextPreviewId > -1) {
            nextPreviewId = -1; // wrapped round after two billion screens
        }
        return entity;
    }

    public static boolean inGui(EntityRenderState state) {
        return Boolean.TRUE.equals(state.getRenderData(IN_GUI));
    }

    public static boolean picker(EntityRenderState state) {
        return Boolean.TRUE.equals(state.getRenderData(PICKER));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void registerModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier((Class) EntityRenderer.class, (Entity entity, EntityRenderState state) -> {
            if (capturing) {
                state.setRenderData(IN_GUI, Boolean.TRUE);
                if (capturingPicker) {
                    state.setRenderData(PICKER, Boolean.TRUE);
                }
            }
        });
    }
}
