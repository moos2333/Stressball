package com.npstra.stressball.items;

import baubles.api.BaubleType;
import baubles.api.IBauble;
import baubles.api.cap.BaublesCapabilities;
import baubles.api.cap.IBaublesItemHandler;
import com.npstra.stressball.StressBall;
import com.npstra.stressball.capability.GuiStateCapability;
import com.npstra.stressball.capability.IGuiState;
import com.npstra.stressball.capability.PlayerState;
import com.npstra.stressball.config.ConfigHandler;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketAnimation;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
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

@Mod.EventBusSubscriber(modid = StressBall.MODID)
public class StressBallItem extends Item implements IBauble {
    @GameRegistry.ObjectHolder(StressBall.MODID + ":stressball")
    public static final StressBallItem STRESS_BALL = null;

    private static final double ATTACK_RANGE = 3.0;
    private static final double MOVEMENT_THRESHOLD = 0.001;
    private static final int STAND_DELAY = 2;

    public StressBallItem() {
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.TOOLS);
        setTranslationKey(StressBall.MODID + ".stressball");
        setRegistryName("stressball");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        String full = net.minecraft.client.resources.I18n.format(StressBall.MODID + ".tooltip.stressball");
        for (String line : full.split("\\\\n")) {
            tooltip.add(TextFormatting.GRAY + line);
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new StressBallItem());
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

        boolean moved = false;
        if (state.stressPositioned) {
            double dx = entityPlayer.posX - state.stressX;
            double dy = entityPlayer.posY - state.stressY;
            double dz = entityPlayer.posZ - state.stressZ;
            if (dx * dx + dy * dy + dz * dz > MOVEMENT_THRESHOLD) {
                moved = true;
            }
        }
        state.stressX = entityPlayer.posX;
        state.stressY = entityPlayer.posY;
        state.stressZ = entityPlayer.posZ;
        state.stressPositioned = true;

        IGuiState guiState = GuiStateCapability.get(entityPlayer);
        boolean guiOpen = guiState != null && guiState.isGuiOpen();

        if (moved || guiOpen) {
            state.stressStandTimer = 0;
            return;
        }

        if (state.stressStandTimer < STAND_DELAY) {
            state.stressStandTimer++;
            return;
        }

        if (!shouldAttack(entityPlayer)) return;
        if (entityPlayer.getCooledAttackStrength(0.5F) < 1.0F) return;

        Entity target = findTarget(entityPlayer);
        if (target == null) return;
        if (target instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) target;
            if (living.hurtResistantTime > living.maxHurtResistantTime / 2) return;
        }

        entityPlayer.attackTargetEntityWithCurrentItem(target);
        swingArm(entityPlayer);
    }

    private boolean shouldAttack(EntityPlayer player) {
        if (player.isSpectator()) return false;
        if (player.moveForward != 0 || player.moveStrafing != 0) return false;
        if (!player.onGround) return false;
        if (player.isHandActive()) return false;
        if (player.isPlayerSleeping()) return false;
        ResourceLocation heldId = player.getHeldItemMainhand().getItem().getRegistryName();
        if (ConfigHandler.isItemBlacklisted(heldId)) return false;
        return true;
    }

    private Entity findTarget(EntityPlayer player) {
        Vec3d lookVec = player.getLook(1.0F);
        AxisAlignedBB searchBox = player.getEntityBoundingBox()
                .expand(lookVec.x * ATTACK_RANGE, lookVec.y * ATTACK_RANGE, lookVec.z * ATTACK_RANGE)
                .grow(1.0);

        List<Entity> entities = player.world.getEntitiesWithinAABBExcludingEntity(player, searchBox);
        if (entities.isEmpty()) return null;

        Vec3d eyePos = player.getPositionEyes(1.0F);
        Vec3d endPos = eyePos.add(lookVec.scale(ATTACK_RANGE));

        Entity targetEntity = null;
        double closestSq = ATTACK_RANGE * ATTACK_RANGE;

        for (Entity entity : entities) {
            if (!entity.canBeCollidedWith() && !entity.canBeAttackedWithItem()) continue;
            if (entity instanceof EntityBoat) continue;
            if (entity instanceof EntityItemFrame) continue;
            if (entity instanceof EntityPainting) continue;
            if (entity instanceof EntityArmorStand) continue;
            if (entity instanceof EntityTameable && ((EntityTameable) entity).isTamed()) continue;
            if (entity instanceof EntityHorse && ((EntityHorse) entity).isTame()) continue;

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
        if (targetEntity == null) return null;

        RayTraceResult blockHit = player.world.rayTraceBlocks(eyePos, endPos, false, true, false);
        if (blockHit != null && blockHit.typeOfHit == RayTraceResult.Type.BLOCK
                && eyePos.squareDistanceTo(blockHit.hitVec) <= closestSq) {
            return null;
        }
        return targetEntity;
    }

    static void swingArm(EntityPlayer player) {
        if (player.world.isRemote) return;
        player.swingArm(EnumHand.MAIN_HAND);
        if (player instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) player;
            if (mp.connection != null) {
                mp.connection.sendPacket(new SPacketAnimation(player, 0));
            }
        }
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
            if (state != null) state.resetStressBall();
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
