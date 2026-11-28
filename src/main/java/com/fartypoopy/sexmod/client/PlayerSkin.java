package com.fartypoopy.sexmod.client;

import java.util.UUID;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** 1.20.2's player skin record (texture and arm model), built from what 1.20.1 offers. */
public record PlayerSkin(ResourceLocation texture, Model model) {
    public enum Model {
        WIDE,
        SLIM;

        static Model byName(String name) {
            return "slim".equals(name) ? SLIM : WIDE;
        }
    }

    public static PlayerSkin of(PlayerInfo info) {
        return new PlayerSkin(info.getSkinLocation(), Model.byName(info.getModelName()));
    }

    public static PlayerSkin byDefault(UUID id) {
        return new PlayerSkin(DefaultPlayerSkin.getDefaultSkin(id), Model.byName(DefaultPlayerSkin.getSkinModelName(id)));
    }

    public static PlayerSkin of(net.minecraft.client.player.AbstractClientPlayer player) {
        return new PlayerSkin(player.getSkinTextureLocation(), Model.byName(player.getModelName()));
    }
}
