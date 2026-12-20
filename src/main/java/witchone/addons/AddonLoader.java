package witchone.addons;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import net.minecraft.client.Minecraft;

/** Loads only WitchOne API add-ons from the .minecraft/mods folder; it is not a Forge loader. */
public final class AddonLoader {
    private final List<URLClassLoader> classLoaders = new ArrayList<URLClassLoader>();
    private final List<WitchOneAddon> addons = new ArrayList<WitchOneAddon>();
    private boolean loaded;

    public void load(File directory) {
        if (loaded) return;
        loaded = true;
        if (directory == null || !directory.isDirectory()) return;
        File[] files = directory.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (!file.isFile() || !file.getName().toLowerCase().endsWith(".jar")) continue;
            try {
                URLClassLoader loader = new URLClassLoader(new URL[] { file.toURI().toURL() },
                        WitchOneAddon.class.getClassLoader());
                classLoaders.add(loader);
                for (WitchOneAddon addon : ServiceLoader.load(WitchOneAddon.class, loader)) {
                    addons.add(addon);
                    addon.onEnable(Minecraft.getMinecraft());
                    System.out.println("[WitchOne] Loaded add-on: " + addon.getClass().getName());
                }
            } catch (Throwable ex) {
                System.err.println("[WitchOne] Add-on failed: " + file.getName() + " - " + ex.getMessage());
            }
        }
    }

    public void onTick(Minecraft minecraft) {
        for (WitchOneAddon addon : addons) {
            try { addon.onTick(minecraft); } catch (Throwable ex) { System.err.println("[WitchOne] Add-on tick error: " + ex.getMessage()); }
        }
    }

    public void onHudRender(Minecraft minecraft) {
        for (WitchOneAddon addon : addons) {
            try { addon.onHudRender(minecraft); } catch (Throwable ex) { System.err.println("[WitchOne] Add-on HUD error: " + ex.getMessage()); }
        }
    }
}
