package com.fartypoopy.sexmod.client;

import com.fartypoopy.sexmod.FapCraft;
import com.fartypoopy.sexmod.entity.CompanionKind;
import com.fartypoopy.sexmod.registry.ModEntities;
import com.fartypoopy.sexmod.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

// NeoForge 21.0 (1.21) does not route events by type: mod-bus subscribers must say so
@EventBusSubscriber(modid = FapCraft.MOD_ID, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    /** The mod's key bindings (1.21.9 groups keys under registered categories, not free-form names). */
    public static final net.minecraft.client.KeyMapping.Category KEYS =
            new net.minecraft.client.KeyMapping.Category(net.minecraft.resources.Identifier.fromNamespaceAndPath(com.fartypoopy.sexmod.FapCraft.MOD_ID, "keys"));

    @SubscribeEvent
    public static void registerKeyCategory(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) {
        event.registerCategory(KEYS);
    }

    @SubscribeEvent
    public static void registerRenderStateModifiers(net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent event) {
        GuiEntities.registerModifiers(event);
    }

    @SubscribeEvent
    public static void registerPictureInPicture(net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent event) {
        ModelIconRenderer.register(event);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (CompanionKind kind : CompanionKind.values()) {
            event.registerEntityRenderer(ModEntities.get(kind), CompanionRenderer::new);
        }
        for (var type : ModEntities.compatibilityTypes()) {
            event.registerEntityRenderer(type, CompanionRenderer::new);
        }
        event.registerEntityRenderer(ModEntities.KOBOLD_EGG.get(), KoboldEggRenderer::new);
        event.registerEntityRenderer(ModEntities.FRIENDLY_SLIME.get(), FriendlySlimeRenderer::new);
        event.registerEntityRenderer(ModEntities.CUSTOM_MODEL.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.PYROCINICAL.get(), PyrocinicalRenderer::new);
        event.registerEntityRenderer(ModEntities.LUNA_HOOK.get(), LunaHookRenderer::new);
        event.registerEntityRenderer(ModEntities.ENERGY_BALL.get(), EnergyBallRenderer::new);
    }

    @SubscribeEvent
    public static void registerItemConditions(net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent event) {
        ItemConditions.register(event);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FriendlySlimeRenderer.LAYER, FriendlySlimeRenderer::createLayer);
    }

    @SubscribeEvent
    public static void clientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        CustomModelClient.install();
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.COMPANION_INVENTORY.get(), CompanionInventoryScreen::new);
        event.register(ModMenus.COMPANION_STORAGE.get(), net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
    }

    /** 1.12 EntityRenderer: the in-game overlay (and every RenderGameOverlayEvent HUD) is skipped while F1 hides the GUI. */
    private static boolean overlayShown() {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        return !minecraft.gui.hud.isHidden() || minecraft.gui.screen() != null;
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "transition"),
                (graphics, delta) -> { if (overlayShown()) TransitionOverlay.render(graphics, delta); });
        event.registerAboveAll(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "scene_hud"),
                (graphics, delta) -> { if (overlayShown()) SceneHud.render(graphics, delta); });
        event.registerAboveAll(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "flight_hud"),
                (graphics, delta) -> { if (overlayShown()) FlightHud.render(graphics, delta); });
        event.registerAboveAll(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "escape_hud"),
                (graphics, delta) -> { if (overlayShown()) EscapeHud.render(graphics, delta); });
    }
}
