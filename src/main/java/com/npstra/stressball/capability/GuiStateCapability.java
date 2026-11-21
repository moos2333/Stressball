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

    /**
     * Deliberately <b>not</b> {@code ICapabilitySerializable}: this is transient client state.
     * Persisting it into the player's NBT (Forge writes entity capabilities into {@code ForgeCaps})
     * meant that quitting to the title screen while any screen was open left {@code guiOpen = true}
     * on disk, and since the client only sends a packet when the state <i>changes</i>, the server
     * would keep believing a GUI was open forever - disabling the Stress Ball until the player
     * happened to open and close some screen.
     */
    public static class Provider implements ICapabilityProvider {
        private final IGuiState instance = new Implementation();
        @Override public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
            return capability == GUI_STATE;
        }
        @Override public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
            return capability == GUI_STATE ? GUI_STATE.cast(instance) : null;
        }
    }

    public static IGuiState get(EntityPlayer player) {
        if (player == null || GUI_STATE == null) return null;
        return player.getCapability(GUI_STATE, null);
    }
}
