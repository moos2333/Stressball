package com.npstra.stressball.items;

import baubles.api.BaubleType;
import baubles.api.IBauble;
import baubles.api.cap.BaublesCapabilities;
import baubles.api.cap.IBaublesItemHandler;
import com.npstra.stressball.StressBall;
import com.npstra.stressball.capability.PlayerState;
import com.npstra.stressball.config.ConfigHandler;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityOwnable;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;

@Mod.EventBusSubscriber(modid = StressBall.MODID)
public class PressureBallItem extends Item implements IBauble {
    @GameRegistry.ObjectHolder(StressBall.MODID + ":pressure_ball")
    public static final PressureBallItem PRESSURE_BALL = null;

    private static final double ATTACK_RANGE = 3.0;
    private static final int RIGHT_CLICK_INTERVAL = 2;
    private static final int MOVEMENT_COOLDOWN = 10;
    private static final double MOVEMENT_THRESHOLD = 0.001;
    private static final int BREAK_DELAY_TICKS = 5;

    public PressureBallItem() {
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.TOOLS);
        setTranslationKey(StressBall.MODID + ".pressure_ball");
        setRegistryName("pressure_ball");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        String full = I18n.format(StressBall.MODID + ".tooltip.pressure_ball");
        for (String line : full.split("\\\\n")) {
            tooltip.add(TextFormatting.GRAY + line);
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new PressureBallItem());
    }

    @Override
    public BaubleType getBaubleType(ItemStack itemstack) {
        return BaubleType.TRINKET;
    }

    @Override
    public void onWornTick(ItemStack itemstack, EntityLivingBase player) {
        if (player.world.isRemote) return;
        if (!(player instanceof EntityPlayer)) return;
        EntityPlayer entityPlayer = (EntityPlayer) player;
        PlayerState state = PlayerState.get(entityPlayer);
        if (state == null) return;

        if (entityPlayer.isSpectator() || entityPlayer.isPlayerSleeping()) {
            state.miningProgress = null;
            return;
        }

        ItemStack mainhand = entityPlayer.getHeldItemMainhand();
        ResourceLocation id = mainhand.isEmpty() ? null : mainhand.getItem().getRegistryName();

        if (ConfigHandler.isItemBlacklisted(id)) {
            state.miningProgress = null;
            return;
        }

        boolean moved = false;
        if (state.pressurePositioned) {
            double dx = entityPlayer.posX - state.pressureX;
            double dy = entityPlayer.posY - state.pressureY;
            double dz = entityPlayer.posZ - state.pressureZ;
            if (dx * dx + dy * dy + dz * dz > MOVEMENT_THRESHOLD) {
                moved = true;
            }
        }
        state.pressureX = entityPlayer.posX;
        state.pressureY = entityPlayer.posY;
        state.pressureZ = entityPlayer.posZ;
        state.pressurePositioned = true;

        if (moved) {
            state.movementTimer = MOVEMENT_COOLDOWN;
            state.miningProgress = null;
            return;
        }

        if (state.movementTimer > 0) {
            state.movementTimer--;
            state.miningProgress = null;
            return;
        }

        if (entityPlayer.isHandActive()) {
            state.miningProgress = null;
            return;
        }

        if (ConfigHandler.isRightClickItem(id)) {
            long now = entityPlayer.world.getTotalWorldTime();
            if (now - state.lastRightClickTick >= RIGHT_CLICK_INTERVAL
                    && !entityPlayer.getCooldownTracker().hasCooldown(mainhand.getItem())) {
                processRightClickAttack(entityPlayer, mainhand);
                state.lastRightClickTick = now;
            }
            return;
        }

        if (!entityPlayer.onGround) {
            state.miningProgress = null;
            return;
        }

        boolean canAttack = entityPlayer.getCooledAttackStrength(0.5F) >= 1.0F;
        boolean canMine = ConfigHandler.isAutoMineItem(id);
        if (!canAttack && !canMine) {
            state.miningProgress = null;
            return;
        }

        Vec3d eyePos = entityPlayer.getPositionEyes(1.0F);
        Vec3d lookVec = entityPlayer.getLook(1.0F);
        Vec3d endPos = eyePos.add(lookVec.scale(ATTACK_RANGE));

        if (canAttack && performAutoAttack(entityPlayer, state, eyePos, lookVec, endPos)) {
            return;
        }
        if (canMine) {
            tryMine(entityPlayer, state, mainhand, eyePos, endPos);
        }
    }

    private void processRightClickAttack(EntityPlayer player, ItemStack mainhand) {
        if (player.isCreative()) {
            int count = mainhand.getCount();
            mainhand.getItem().onItemRightClick(player.world, player, EnumHand.MAIN_HAND);
            mainhand.setCount(count);
        } else {
            ActionResult<ItemStack> result = mainhand.getItem().onItemRightClick(player.world, player, EnumHand.MAIN_HAND);
            if (result != null) {
                ItemStack returned = result.getResult();
                if (returned != null && returned != mainhand) {
                    player.setHeldItem(EnumHand.MAIN_HAND, returned);
                }
            }
        }
    }

    private boolean performAutoAttack(EntityPlayer player, PlayerState state, Vec3d eyePos, Vec3d lookVec, Vec3d endPos) {
        AxisAlignedBB searchBox = player.getEntityBoundingBox()
                .expand(lookVec.x * ATTACK_RANGE, lookVec.y * ATTACK_RANGE, lookVec.z * ATTACK_RANGE)
                .grow(1.0);

        List<Entity> entities = player.world.getEntitiesWithinAABBExcludingEntity(player, searchBox);
        if (entities.isEmpty()) return false;

        Entity targetEntity = null;
        double closestSq = ATTACK_RANGE * ATTACK_RANGE;

        for (Entity entity : entities) {
            if (!entity.canBeCollidedWith() && !entity.canBeAttackedWithItem()) continue;
            if (isExcluded(entity)) continue;

            ResourceLocation entityId = EntityList.getKey(entity.getClass());
            if (ConfigHandler.isEntityBlacklisted(entityId)) continue;

            if (entity instanceof IEntityOwnable) {
                Entity owner = ((IEntityOwnable) entity).getOwner();
                if (owner instanceof EntityPlayer
                        && Objects.equals(owner.getUniqueID(), player.getUniqueID())) continue;
            }

            AxisAlignedBB entityBB = entity.getEntityBoundingBox().grow(entity.getCollisionBorderSize());
            RayTraceResult result = entityBB.calculateIntercept(eyePos, endPos);
            if (result != null) {
                double distSq = eyePos.squareDistanceTo(result.hitVec);
                if (distSq < closestSq) {
                    closestSq = distSq;
                    targetEntity = entity;
                }
            }
        }
        if (targetEntity == null) return false;

        RayTraceResult blockResult = player.world.rayTraceBlocks(eyePos, endPos, false, true, false);
        if (blockResult != null && blockResult.typeOfHit == RayTraceResult.Type.BLOCK
                && eyePos.squareDistanceTo(blockResult.hitVec) <= closestSq) {
            return false;
        }

        if (targetEntity instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) targetEntity;
            if (living.hurtResistantTime > living.maxHurtResistantTime / 2) return true;
        }

        player.attackTargetEntityWithCurrentItem(targetEntity);
        StressBallItem.swingArm(player);
        state.miningProgress = null;
        return true;
    }

    private void tryMine(EntityPlayer player, PlayerState state, ItemStack mainhand, Vec3d eyePos, Vec3d endPos) {
        long now = player.world.getTotalWorldTime();
        if (now <= state.miningResumeTick) return;

        RayTraceResult blockResult = player.world.rayTraceBlocks(eyePos, endPos, false, true, false);
        if (blockResult == null || blockResult.typeOfHit != RayTraceResult.Type.BLOCK) {
            state.miningProgress = null;
            return;
        }

        if (player.isCreative()) return;

        BlockPos pos = blockResult.getBlockPos();
        IBlockState blockState = player.world.getBlockState(pos);
        if (!mainhand.canHarvestBlock(blockState) && mainhand.getDestroySpeed(blockState) <= 1.0F) return;

        boolean canHarvest = blockState.getBlock().canHarvestBlock(player.world, pos, player);

        PlayerState.MiningProgress progress = state.miningProgress;
        if (progress != null && !progress.matches(pos, blockState, mainhand)) {
            progress = null;
        }
        if (progress == null) {
            progress = new PlayerState.MiningProgress(pos, blockState, mainhand);
            state.miningProgress = progress;
        }

        if (progress.lastTick == now) return;
        progress.lastTick = now;

        if (!progress.primed) {
            progress.primed = true;
            return;
        }

        progress.damage += blockState.getPlayerRelativeBlockHardness(player, player.world, pos);

        if (progress.damage >= 1.0F) {
            if (player.world.destroyBlock(pos, canHarvest)) {
                mainhand.onBlockDestroyed(player.world, blockState, pos, player);
                StressBallItem.swingArm(player);
            }
            state.miningProgress = null;
            state.miningResumeTick = now + BREAK_DELAY_TICKS;
        }
    }

    private boolean isExcluded(Entity entity) {
        if (entity instanceof EntityBoat) return true;
        if (entity instanceof EntityItemFrame) return true;
        if (entity instanceof EntityPainting) return true;
        if (entity instanceof EntityArmorStand) return true;
        if (entity instanceof EntityTameable && ((EntityTameable) entity).isTamed()) return true;
        if (entity instanceof EntityHorse && ((EntityHorse) entity).isTame()) return true;
        return false;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (!world.isRemote) {
            IBaublesItemHandler baubles = player.getCapability(BaublesCapabilities.CAPABILITY_BAUBLES, null);
            if (baubles == null) return new ActionResult<>(EnumActionResult.PASS, player.getHeldItem(hand));
            baubles.setPlayer(player);
            ItemStack held = player.getHeldItem(hand);
            for (int i = 0; i < baubles.getSlots(); i++) {
                if (baubles.getStackInSlot(i).isEmpty() && baubles.isItemValidForSlot(i, held, player)) {
                    baubles.setStackInSlot(i, held.copy());
                    held.setCount(0);
                    return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
                }
            }
            return new ActionResult<>(EnumActionResult.PASS, player.getHeldItem(hand));
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public void onEquipped(ItemStack itemstack, EntityLivingBase player) {
        player.playSound(SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 0.75F, 1.9F);
    }

    @Override
    public void onUnequipped(ItemStack itemstack, EntityLivingBase player) {
        player.playSound(SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 0.75F, 2.0F);
        if (player instanceof EntityPlayer) {
            PlayerState state = PlayerState.get((EntityPlayer) player);
            if (state != null) state.resetPressureBall();
        }
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }
}
