package com.npstra.stressball.capability;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;

public final class PlayerState {
    @CapabilityInject(PlayerState.class)
    public static final Capability<PlayerState> CAPABILITY = null;

    public double stressX, stressY, stressZ;
    public boolean stressPositioned;
    public int stressStandTimer;

    public long lastRightClickTick;
    public double pressureX, pressureY, pressureZ;
    public boolean pressurePositioned;
    public int movementTimer;
    public MiningProgress miningProgress;
    public long miningResumeTick = Long.MIN_VALUE;

    public static PlayerState get(EntityPlayer player) {
        if (player == null || CAPABILITY == null) return null;
        return player.getCapability(CAPABILITY, null);
    }

    public void resetStressBall() {
        stressPositioned = false;
        stressStandTimer = 0;
    }

    public void resetPressureBall() {
        lastRightClickTick = 0L;
        pressurePositioned = false;
        movementTimer = 0;
        miningProgress = null;
        miningResumeTick = Long.MIN_VALUE;
    }

    public static final class MiningProgress {
        public final BlockPos pos;
        public final IBlockState state;
        public final ItemStack tool;
        public float damage;
        public long lastTick = Long.MIN_VALUE;
        public boolean primed;

        public MiningProgress(BlockPos pos, IBlockState state, ItemStack tool) {
            this.pos = pos;
            this.state = state;
            this.tool = tool.copy();
        }

        public boolean matches(BlockPos pos, IBlockState state, ItemStack tool) {
            return this.pos.equals(pos) && this.state == state
                    && ItemStack.areItemStacksEqual(this.tool, tool);
        }
    }

    public static class Storage implements Capability.IStorage<PlayerState> {
        @Override public NBTBase writeNBT(Capability<PlayerState> capability, PlayerState instance, EnumFacing side) {
            return null;
        }
        @Override public void readNBT(Capability<PlayerState> capability, PlayerState instance, EnumFacing side, NBTBase nbt) {}
    }
}
