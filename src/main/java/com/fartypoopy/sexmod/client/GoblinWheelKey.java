package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.fartypoopy.sexmod.FapCraft;
import com.fartypoopy.sexmod.entity.CompanionEntity;
import com.fartypoopy.sexmod.entity.GoblinBehavior;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;

/** Original key 34 (G): opens the wheel of the goblin on your shoulder. */
@EventBusSubscriber(modid = FapCraft.MOD_ID, value = Dist.CLIENT)
public final class GoblinWheelKey {
    public static final KeyMapping KEY = new KeyMapping("key.sexmod.goblin_wheel", InputConstants.KEY_G, "key.categories.sexmod");

    private GoblinWheelKey() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    @SubscribeEvent
    public static void tick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        while (KEY.consumeClick()) {
            if (minecraft.screen != null) {
                continue;
            }
            for (CompanionEntity goblin : minecraft.level.getEntitiesOfClass(CompanionEntity.class,
                    minecraft.player.getBoundingBox().inflate(3.0D), e -> e.goblin() != null)) {
                if (goblin.goblinState() == GoblinBehavior.SHOULDER
                        && goblin.goblinCarrier().filter(minecraft.player.getUUID()::equals).isPresent()) {
                    minecraft.setScreen(new GoblinWheelScreen(goblin));
                    break;
                }
            }
        }
    }

    /** NeoForge 21.0 (1.21) does not route events by type: the mod-bus event goes through its own subscriber. */
    @EventBusSubscriber(modid = FapCraft.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        private ModBus() {
        }

        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            GoblinWheelKey.register(event);
        }
    }
}
