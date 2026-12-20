package witchone.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.MovementInput;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import witchone.addons.AddonLoader;
import witchone.gui.WitchOneClickGui;
import witchone.gui.WitchOneEditHud;
import witchone.hud.WitchOneHud;

/** Runtime entry point called from the patched Minecraft tick/HUD/render methods. */
public final class WitchOneClient {
    private static final List<ClientModule> MODULES = new ArrayList<ClientModule>();
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<Long>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<Long>();
    private static final WitchOneHud HUD = new WitchOneHud();
    private static final AddonLoader ADDONS = new AddonLoader();

    private static boolean initialized;
    private static boolean oldRightShift, oldRightAlt, oldF6, oldB;
    private static File configFile;
    private static float savedGamma = 1.0F;
    private static boolean gammaCaptured;
    private static float baseFov = 70.0F;
    private static boolean zoomActive;
    private static float zoomFactor = 0.35F;
    private static EntityOtherPlayerMP freecamEntity;
    private static WorldClient freecamWorld;

    static {
        MODULES.add(new ClientModule("Motion Blur", "Custom soft frame-feedback blur", true, false));
        MODULES.add(new ClientModule("Fullbright", "Maximum world brightness", true, false));
        MODULES.add(new ClientModule("Freecam", "Local detached camera", true, false));
        MODULES.add(new ClientModule("Hit Color", "Custom hurt tint", false, false));
        MODULES.add(new ClientModule("Hit Delay Fix", "Reduce local click delay", true, false));
        MODULES.add(new ClientModule("Fast Placement", "Reduce local right-click delay", true, false));
        MODULES.add(new ClientModule("Keystrokes", "WASD, jump and mouse display", true, true));
        MODULES.add(new ClientModule("CPS", "Left/right clicks per second", true, true));
        MODULES.add(new ClientModule("FPS", "Frames per second display", true, true));
        MODULES.add(new ClientModule("Ping", "Server response time display", true, true));
        MODULES.add(new ClientModule("Mini Map", "Nearby-player radar", true, false));
        MODULES.add(new ClientModule("Auto Text", "Send a saved message with F6", true, false));
        MODULES.add(new ClientModule("Zoom Animations", "Smooth hold-C zoom with wheel control", true, false));
        MODULES.add(new ClientModule("Old Animation", "Legacy item animation set", false, false));
        MODULES.add(new ClientModule("Add Mod", "Load WitchOne add-ons from /mods", true, true));
    }

    private WitchOneClient() { }

    public static List<ClientModule> getModules() { return Collections.unmodifiableList(MODULES); }
    public static WitchOneHud getHud() { return HUD; }
    public static boolean enabled(String name) {
        for (ClientModule module : MODULES) if (module.getName().equals(name)) return module.isEnabled();
        return false;
    }

    public static void tick(Minecraft mc) {
        if (mc == null) return;
        if (mc.theWorld == null) MotionBlur.reset();
        if (!initialized) initialize(mc);
        boolean rightShift = Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        boolean rightAlt = Keyboard.isKeyDown(Keyboard.KEY_RMENU);
        boolean f6 = Keyboard.isKeyDown(Keyboard.KEY_F6);
        boolean b = Keyboard.isKeyDown(Keyboard.KEY_B);
        if (mc.currentScreen == null && rightShift && !oldRightShift) mc.displayGuiScreen(new WitchOneClickGui());
        if (mc.currentScreen == null && rightAlt && !oldRightAlt) mc.displayGuiScreen(new WitchOneEditHud());
        if (mc.currentScreen == null && f6 && !oldF6 && enabled("Auto Text") && mc.thePlayer != null) {
            String text = System.getProperty("witchone.autoText", "gg");
            if (text != null && text.trim().length() > 0) mc.thePlayer.sendChatMessage(text);
        }
        oldRightShift = rightShift;
        oldRightAlt = rightAlt;
        oldF6 = f6;
        if (mc.currentScreen == null && b && !oldB) {
            for (ClientModule module : MODULES) if (module.getName().equals("Fast Placement")) module.toggle();
            save();
        }
        oldB = b;

        applyFullbright(mc);
        applyFastPlace(mc);
        applyHitDelayFix(mc);
        applyZoom(mc);
        applyFreecam(mc);
        if (enabled("Add Mod")) {
            File root = mc.mcDataDir == null ? new File(".") : mc.mcDataDir;
            ADDONS.load(new File(root, "mods"));
            ADDONS.onTick(mc);
        }
    }

    public static void renderHud(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        HUD.render(mc);
        if (enabled("Add Mod")) ADDONS.onHudRender(mc);
    }

    public static void renderMotionBlur() {
        if (!enabled("Motion Blur")) { MotionBlur.reset(); return; }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null && mc.thePlayer != null) MotionBlur.render(0.20F);
    }

    public static int getCpsLeft() { return countRecent(LEFT_CLICKS); }
    public static int getCpsRight() { return countRecent(RIGHT_CLICKS); }

    private static void initialize(Minecraft mc) {
        initialized = true;
        File root = mc.mcDataDir == null ? new File(".") : mc.mcDataDir;
        File folder = new File(root, "witchone");
        if (!folder.exists()) folder.mkdirs();
        configFile = new File(folder, "settings.properties");
        load();
        if (HUD.radar.x < 0) {
            net.minecraft.client.gui.ScaledResolution resolution =
                    new net.minecraft.client.gui.ScaledResolution(mc);
            HUD.radar.x = Math.max(0, resolution.getScaledWidth() - HUD.radar.width - 12);
        }
    }

    public static void recordLeftClick() { recordClick(LEFT_CLICKS); }
    public static void recordRightClick() { recordClick(RIGHT_CLICKS); }

    private static void recordClick(Deque<Long> clicks) {
        long now = System.currentTimeMillis();
        clicks.addLast(Long.valueOf(now));
        trim(clicks, now);
    }

    /** True only while the detached camera has actually been created. */
    public static boolean isFreecamActive() { return freecamEntity != null; }

    /** Prevent the local player from following the camera movement keys. */
    public static void suppressMovementInput(MovementInput input) {
        if (input != null && isFreecamActive()) {
            input.moveForward = 0.0F;
            input.moveStrafe = 0.0F;
            input.jump = false;
            input.sneak = false;
        }
    }

    private static void trim(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst().longValue() > 1000L) clicks.removeFirst();
    }

    private static int countRecent(Deque<Long> clicks) {
        trim(clicks, System.currentTimeMillis());
        return clicks.size();
    }

    private static void applyFullbright(Minecraft mc) {
        if (mc.gameSettings == null) return;
        if (enabled("Fullbright")) {
            if (!gammaCaptured) {
                savedGamma = mc.gameSettings.gammaSetting;
                gammaCaptured = true;
            }
            mc.gameSettings.gammaSetting = 10.0F;
        } else if (gammaCaptured) {
            mc.gameSettings.gammaSetting = savedGamma;
            gammaCaptured = false;
        }
    }

    private static void applyFastPlace(Minecraft mc) {
        if (enabled("Fast Placement") && mc.thePlayer != null && Mouse.isButtonDown(1)) {
            setIntField(mc, "rightClickDelayTimer", 0);
        }
    }

    private static void applyHitDelayFix(Minecraft mc) {
        if (enabled("Hit Delay Fix") && mc.thePlayer != null && Mouse.isButtonDown(0)) {
            setIntField(mc, "leftClickCounter", 0);
        }
    }

    private static void applyZoom(Minecraft mc) {
        if (mc.gameSettings == null) return;
        boolean active = enabled("Zoom Animations") && mc.thePlayer != null && Keyboard.isKeyDown(Keyboard.KEY_C);
        if (active && !zoomActive) baseFov = mc.gameSettings.fovSetting;
        if (active) {
            int wheel = Mouse.getDWheel();
            if (wheel != 0) zoomFactor = Math.max(0.12F, Math.min(0.8F, zoomFactor + (wheel > 0 ? -0.035F : 0.035F)));
            mc.gameSettings.fovSetting += (baseFov * zoomFactor - mc.gameSettings.fovSetting) * 0.35F;
        } else if (zoomActive) {
            mc.gameSettings.fovSetting = baseFov;
        }
        zoomActive = active;
    }

    private static void applyFreecam(Minecraft mc) {
        boolean active = enabled("Freecam") && mc.thePlayer != null && mc.theWorld != null;
        if (!active) {
            stopFreecam(mc);
            return;
        }

        // A dimension/world change invalidates the old camera entity.
        if (freecamEntity != null && freecamWorld != mc.theWorld) {
            try {
                if (freecamWorld != null) freecamWorld.removeEntityFromWorld(-1337);
            } catch (Throwable ignored) { }
            try {
                mc.setRenderViewEntity(mc.thePlayer);
            } catch (Throwable ignored) { }
            freecamEntity = null;
            freecamWorld = null;
        }

        if (freecamEntity == null) {
            try {
                freecamEntity = new EntityOtherPlayerMP(mc.theWorld, mc.thePlayer.getGameProfile());
                freecamEntity.copyLocationAndAnglesFrom(mc.thePlayer);
                freecamEntity.noClip = true;
                mc.theWorld.addEntityToWorld(-1337, freecamEntity);
                freecamWorld = mc.theWorld;
                mc.setRenderViewEntity(freecamEntity);
            } catch (Throwable ex) {
                freecamEntity = null;
                freecamWorld = null;
                try { mc.setRenderViewEntity(mc.thePlayer); } catch (Throwable ignored) { }
                System.err.println("[WitchOne] Could not start Freecam: " + ex.getMessage());
                return;
            }
        }

        // Mouse look is applied to the real local player by vanilla 1.8.9.
        // Mirror it to the detached camera so the camera can still turn freely.
        freecamEntity.prevRotationYaw = freecamEntity.rotationYaw;
        freecamEntity.prevRotationPitch = freecamEntity.rotationPitch;
        freecamEntity.rotationYaw = mc.thePlayer.rotationYaw;
        freecamEntity.rotationPitch = mc.thePlayer.rotationPitch;
        freecamEntity.rotationYawHead = mc.thePlayer.rotationYawHead;
        freecamEntity.renderYawOffset = mc.thePlayer.renderYawOffset;
        freecamEntity.noClip = true;

        double forward = (Keyboard.isKeyDown(Keyboard.KEY_W) ? 1.0D : 0.0D)
                - (Keyboard.isKeyDown(Keyboard.KEY_S) ? 1.0D : 0.0D);
        double strafe = (Keyboard.isKeyDown(Keyboard.KEY_D) ? 1.0D : 0.0D)
                - (Keyboard.isKeyDown(Keyboard.KEY_A) ? 1.0D : 0.0D);
        double vertical = (Keyboard.isKeyDown(Keyboard.KEY_SPACE) ? 1.0D : 0.0D)
                - (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) ? 1.0D : 0.0D);
        double speed = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) ? 1.2D : 0.45D;
        double yaw = Math.toRadians(freecamEntity.rotationYaw);
        double dx = (strafe * Math.cos(yaw) - forward * Math.sin(yaw)) * speed;
        double dz = (forward * Math.cos(yaw) + strafe * Math.sin(yaw)) * speed;
        freecamEntity.setPosition(freecamEntity.posX + dx,
                freecamEntity.posY + vertical * speed,
                freecamEntity.posZ + dz);
    }

    private static void stopFreecam(Minecraft mc) {
        if (freecamEntity == null) return;
        try {
            if (freecamWorld != null) freecamWorld.removeEntityFromWorld(-1337);
        } catch (Throwable ignored) { }
        try {
            if (mc != null && mc.thePlayer != null) mc.setRenderViewEntity(mc.thePlayer);
        } catch (Throwable ignored) { }
        freecamEntity = null;
        freecamWorld = null;
    }

    private static void setIntField(Object target, String name, int value) {
        if (target == null) return;
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.setInt(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            } catch (Throwable ignored) {
                return;
            }
        }
    }

    public static void save() {
        if (configFile == null) return;
        Properties properties = new Properties();
        for (ClientModule module : MODULES) properties.setProperty("module." + module.getName(), Boolean.toString(module.isEnabled()));
        for (witchone.hud.HudElement element : HUD.elements()) {
            properties.setProperty("hud." + element.id + ".x", Integer.toString(element.x));
            properties.setProperty("hud." + element.id + ".y", Integer.toString(element.y));
        }
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(configFile);
            properties.store(out, "WitchOne Client V1 settings");
        } catch (Exception ex) {
            System.err.println("[WitchOne] Could not save settings: " + ex.getMessage());
        } finally {
            if (out != null) try { out.close(); } catch (Exception ignored) { }
        }
    }

    private static void load() {
        if (configFile == null || !configFile.isFile()) return;
        Properties properties = new Properties();
        FileInputStream in = null;
        try {
            in = new FileInputStream(configFile);
            properties.load(in);
            for (ClientModule module : MODULES) {
                String value = properties.getProperty("module." + module.getName());
                if (value != null) module.setEnabled(Boolean.parseBoolean(value));
            }
            for (witchone.hud.HudElement element : HUD.elements()) {
                element.x = integer(properties, "hud." + element.id + ".x", element.x);
                element.y = integer(properties, "hud." + element.id + ".y", element.y);
            }
        } catch (Exception ex) {
            System.err.println("[WitchOne] Could not load settings: " + ex.getMessage());
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) { }
        }
    }

    private static int integer(Properties p, String key, int fallback) {
        try { return Integer.parseInt(p.getProperty(key, Integer.toString(fallback))); }
        catch (NumberFormatException ignored) { return fallback; }
    }
}
