package com.misterd.agritechevolved.util;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuConstructor;

public class PosMenuProvider extends SimpleMenuProvider {
    private final BlockPos pos;

    public PosMenuProvider(MenuConstructor constructor, Component title, BlockPos pos) {
        super(constructor, title);
        this.pos = pos;
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
    }
}