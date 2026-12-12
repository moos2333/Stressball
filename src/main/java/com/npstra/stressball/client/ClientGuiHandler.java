package com.npstra.stressball.client;

import com.npstra.stressball.StressBall;
import com.npstra.stressball.network.GuiStateMessage;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientGuiHandler {
    private static boolean lastGuiState = false;
    private static boolean synced = false;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.getConnection() == null) {
            lastGuiState = false;
            synced = false;
            return;
        }

        boolean currentGuiOpen = mc.currentScreen != null;
        if (!synced || currentGuiOpen != lastGuiState) {
            synced = true;
            lastGuiState = currentGuiOpen;
            StressBall.NETWORK.sendToServer(new GuiStateMessage(currentGuiOpen));
        }
    }
}
