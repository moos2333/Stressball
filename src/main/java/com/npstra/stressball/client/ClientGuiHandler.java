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
            // Not in a world: never send (this used to fire once from the main menu, where
            // currentScreen is non-null and there is no connection yet). Reset so the first
            // tick after joining always re-sends the real state.
            lastGuiState = false;
            synced = false;
            return;
        }

        boolean currentGuiOpen = mc.currentScreen != null;
        if (!synced || currentGuiOpen != lastGuiState) {
            // The initial send matters: the server's copy may be stale (e.g. restored from an
            // old save), and it would otherwise never be corrected because the client only
            // reports changes.
            synced = true;
            lastGuiState = currentGuiOpen;
            StressBall.NETWORK.sendToServer(new GuiStateMessage(currentGuiOpen));
        }
    }
}
