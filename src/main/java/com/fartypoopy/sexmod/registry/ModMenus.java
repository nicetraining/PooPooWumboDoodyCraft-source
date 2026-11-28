package com.fartypoopy.sexmod.registry;

import com.fartypoopy.sexmod.FapCraft;
import com.fartypoopy.sexmod.menu.CompanionInventoryMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, FapCraft.MOD_ID);

    public static final RegistryObject<MenuType<CompanionInventoryMenu>> COMPANION_INVENTORY =
            MENUS.register("companion_inventory", () -> IForgeMenuType.create(CompanionInventoryMenu::new));

    public static final RegistryObject<MenuType<ChestMenu>> COMPANION_STORAGE =
            MENUS.register("companion_storage", () -> IForgeMenuType.create(
                    (containerId, inventory, data) -> new ChestMenu(
                            ModMenus.COMPANION_STORAGE.get(), containerId, inventory, new SimpleContainer(27), 3)));

    private ModMenus() {
    }

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}
