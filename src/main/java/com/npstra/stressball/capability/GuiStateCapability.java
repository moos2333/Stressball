package com.npstra.stressball.capability;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import javax.annotation.Nullable;

public class GuiStateCapability {
    @CapabilityInject(IGuiState.class)
    public static final Capability<IGuiState> GUI_STATE = null;

    public static class Implementation implements IGuiState {
        private boolean guiOpen = false;
        @Override public boolean isGuiOpen() { return guiOpen; }
        @Override public void setGuiOpen(boolean open) { guiOpen = open; }
    }

    public static class Storage implements Capability.IStorage<IGuiState> {
        @Override public NBTBase writeNBT(Capability<IGuiState> capability, IGuiState instance, EnumFacing side) {
            return new NBTTagByte((byte) (instance.isGuiOpen() ? 1 : 0));
        }
        @Override public void readNBT(Capability<IGuiState> capability, IGuiState instance, EnumFacing side, NBTBase nbt) {
            instance.setGuiOpen(nbt instanceof NBTTagByte && ((NBTTagByte) nbt).getByte() == 1);
        }
    }

    public static class Provider implements ICapabilityProvider {
        private final IGuiState guiState = new Implementation();
        private final PlayerState playerState = new PlayerState();
        @Override public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
            return capability == GUI_STATE || capability == PlayerState.CAPABILITY;
        }
        @Override public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
            if (capability == GUI_STATE) return GUI_STATE.cast(guiState);
            if (capability == PlayerState.CAPABILITY) return PlayerState.CAPABILITY.cast(playerState);
            return null;
        }
    }

    public static IGuiState get(EntityPlayer player) {
        if (player == null || GUI_STATE == null) return null;
        return player.getCapability(GUI_STATE, null);
    }
}
