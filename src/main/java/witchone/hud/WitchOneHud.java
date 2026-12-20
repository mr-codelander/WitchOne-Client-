package witchone.hud;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import witchone.core.WitchOneClient;

/** Lightweight HUD widgets; the minimap is a nearby-player radar, not a terrain map. */
public final class WitchOneHud {
    public final HudElement keys = new HudElement("keys", "Keystrokes", 10, 58, 90, 92);
    public final HudElement info = new HudElement("info", "Stats", 10, 10, 110, 42);
    public final HudElement radar = new HudElement("radar", "Player Radar", 0, 10, 96, 96);

    public void render(Minecraft mc) {
        if (mc == null || mc.thePlayer == null || mc.gameSettings == null || mc.gameSettings.hideGUI) return;
        if (WitchOneClient.enabled("Keystrokes")) drawKeys(mc);
        if (WitchOneClient.enabled("FPS") || WitchOneClient.enabled("Ping") || WitchOneClient.enabled("CPS")) drawInfo(mc);
        if (WitchOneClient.enabled("Mini Map")) drawRadar(mc);
    }

    private void drawKeys(Minecraft mc) {
        int x = keys.x, y = keys.y;
        key(mc, "W", x + 30, y, mc.gameSettings.keyBindForward.isKeyDown());
        key(mc, "A", x, y + 30, mc.gameSettings.keyBindLeft.isKeyDown());
        key(mc, "S", x + 30, y + 30, mc.gameSettings.keyBindBack.isKeyDown());
        key(mc, "D", x + 60, y + 30, mc.gameSettings.keyBindRight.isKeyDown());
        key(mc, "JUMP", x, y + 60, mc.gameSettings.keyBindJump.isKeyDown(), 90);
        key(mc, "LMB", x, y + 78, org.lwjgl.input.Mouse.isButtonDown(0), 42);
        key(mc, "RMB", x + 48, y + 78, org.lwjgl.input.Mouse.isButtonDown(1), 42);
    }

    private void key(Minecraft mc, String text, int x, int y, boolean down) { key(mc, text, x, y, down, 26); }
    private void key(Minecraft mc, String text, int x, int y, boolean down, int width) {
        Gui.drawRect(x, y, x + width, y + 24, down ? 0xD06B20A8 : 0xA51A1026);
        Gui.drawRect(x, y, x + width, y + 1, 0xFF9C4BDF);
        mc.fontRendererObj.drawStringWithShadow(text,
                x + (width - mc.fontRendererObj.getStringWidth(text)) / 2.0F,
                y + 8, 0xFFFFFF);
    }

    private void drawInfo(Minecraft mc) {
        int x = info.x, y = info.y;
        Gui.drawRect(x - 4, y - 3, x + info.width, y + info.height, 0xA51A1026);
        int row = 0;
        if (WitchOneClient.enabled("FPS")) {
            mc.fontRendererObj.drawStringWithShadow("FPS: " + Minecraft.getDebugFPS(), x, y + row * 12, 0xFFFFFF); row++;
        }
        if (WitchOneClient.enabled("Ping")) {
            mc.fontRendererObj.drawStringWithShadow("Ping: " + ping(mc) + " ms", x, y + row * 12, 0xFFFFFF); row++;
        }
        if (WitchOneClient.enabled("CPS")) {
            mc.fontRendererObj.drawStringWithShadow("CPS: " + WitchOneClient.getCpsLeft() + " | " + WitchOneClient.getCpsRight(), x, y + row * 12, 0xFFFFFF);
        }
    }

    private int ping(Minecraft mc) {
        try {
            if (mc.thePlayer == null || mc.getNetHandler() == null) return 0;
            NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
            return info == null ? 0 : info.getResponseTime();
        } catch (Throwable ignored) { return 0; }
    }

    private void drawRadar(Minecraft mc) {
        if (mc.thePlayer == null || mc.theWorld == null) return;
        int x = mc.displayWidth / 2; // overwritten with scaled coordinates below
        net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(mc);
        if (radar.x == 0) radar.x = sr.getScaledWidth() - radar.width - 12;
        x = radar.x;
        int y = radar.y;
        Gui.drawRect(x, y, x + radar.width, y + radar.height, 0xA51A1026);
        Gui.drawRect(x, y, x + radar.width, y + 1, 0xFF9C4BDF);
        int cx = x + radar.width / 2, cy = y + radar.height / 2;
        Gui.drawRect(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF);
        double scale = 3.0D;
        List<Entity> entities = mc.theWorld.loadedEntityList;
        for (Entity entity : entities) {
            if (!(entity instanceof EntityPlayer) || entity == mc.thePlayer) continue;
            double dx = entity.posX - mc.thePlayer.posX;
            double dz = entity.posZ - mc.thePlayer.posZ;
            int px = cx + MathHelper.clamp_int((int) Math.round(dx * scale), -40, 40);
            int py = cy + MathHelper.clamp_int((int) Math.round(dz * scale), -40, 40);
            Gui.drawRect(px - 1, py - 1, px + 2, py + 2, 0xFFFF4C8B);
        }
        mc.fontRendererObj.drawStringWithShadow("RADAR", x + 4, y + radar.height - 10, 0xFFCAA7FF);
    }

    public HudElement[] elements() { return new HudElement[] { keys, info, radar }; }
}
