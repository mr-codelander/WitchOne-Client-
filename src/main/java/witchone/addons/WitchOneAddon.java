package witchone.addons;

import net.minecraft.client.Minecraft;

/** SPI for optional WitchOne extensions. Add a META-INF/services/witchone.addons.WitchOneAddon file in an add-on JAR. */
public interface WitchOneAddon {
    void onEnable(Minecraft minecraft);
    void onTick(Minecraft minecraft);
    void onHudRender(Minecraft minecraft);
}
