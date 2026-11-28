package com.fartypoopy.sexmod.client;

import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.constant.dataticket.DataTicket;

/** GeckoLib 5 item renderers draw from a render state: the stack being drawn is put into it under this ticket. */
final class ItemStackTicket {
    static final DataTicket<ItemStack> STACK = DataTicket.create("sexmod_item_stack", ItemStack.class);

    private ItemStackTicket() {
    }
}
