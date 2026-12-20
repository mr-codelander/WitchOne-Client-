package witchone.bootstrap;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * CM-style version bootstrap. The Minecraft client itself lives in WitchOne_app.jar;
 * this tiny version JAR only loads that application JAR and forwards launcher arguments.
 */
public final class Main {
    private Main() { }

    public static void main(String[] args) throws Throwable {
        Path versionJar = Paths.get(Main.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI()).toAbsolutePath();
        File versionDirectory = versionJar.getParent().toFile();
        File clientJar = new File(versionDirectory, "WitchOne_app.jar");
        if (!clientJar.isFile()) {
            throw new IllegalStateException("WitchOne_app.jar is missing next to " + versionJar.getFileName());
        }

        URLClassLoader clientLoader = new URLClassLoader(
                new URL[] { clientJar.toURI().toURL() }, Main.class.getClassLoader());
        Thread.currentThread().setContextClassLoader(clientLoader);

        Class<?> minecraftMain = clientLoader.loadClass("net.minecraft.client.main.Main");
        Method entryPoint = minecraftMain.getMethod("main", String[].class);
        try {
            entryPoint.invoke(null, new Object[] { args });
        } catch (java.lang.reflect.InvocationTargetException ex) {
            throw ex.getCause() == null ? ex : ex.getCause();
        }
    }
}
