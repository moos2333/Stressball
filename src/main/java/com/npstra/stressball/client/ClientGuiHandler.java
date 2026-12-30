package com.npstra.stressball.client;

import com.npstra.stressball.StressBall;
import com.npstra.stressball.network.GuiStateMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = StressBall.MODID, value = Side.CLIENT)
public class ClientGuiHandler {
    private static boolean lastGuiState;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGuiOpen(GuiOpenEvent event) {
        if (event.isCanceled()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.getConnection() == null) return;
        boolean open = event.getGui() != null;
        if (open == lastGuiState) return;
        lastGuiState = open;
        StressBall.NETWORK.sendToServer(new GuiStateMessage(open));
    }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote || !(event.getEntity() instanceof EntityPlayer)) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != event.getEntity() || mc.getConnection() == null) return;
        lastGuiState = mc.currentScreen != null;
        StressBall.NETWORK.sendToServer(new GuiStateMessage(lastGuiState));
    }
}
