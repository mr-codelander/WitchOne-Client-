package witchone.core;

import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

/**
 * WitchOne's own motion-blur pass. It blends a low-opacity history texture over the
 * current frame, then stores the blended result for the next frame. It intentionally
 * avoids copying CM's blur implementation.
 */
public final class MotionBlur {
    private static int historyTexture = -1;
    private static int lastWidth = -1;
    private static int lastHeight = -1;
    private static boolean initialized;

    private MotionBlur() { }

    public static void render(float strength) {
        int width = Display.getWidth();
        int height = Display.getHeight();
        if (width <= 0 || height <= 0) return;
        if (historyTexture == -1) historyTexture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, historyTexture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);

        if (width != lastWidth || height != lastHeight) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8,
                    width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
            lastWidth = width;
            lastHeight = height;
            initialized = false;
        }
        if (!initialized) {
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
            initialized = true;
            return;
        }

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0.0D, width, height, 0.0D, -1.0D, 1.0D);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, Math.max(0.03F, Math.min(0.35F, strength)));
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, historyTexture);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0.0F, 1.0F); GL11.glVertex2f(0.0F, 0.0F);
        GL11.glTexCoord2f(1.0F, 1.0F); GL11.glVertex2f(width, 0.0F);
        GL11.glTexCoord2f(1.0F, 0.0F); GL11.glVertex2f(width, height);
        GL11.glTexCoord2f(0.0F, 0.0F); GL11.glVertex2f(0.0F, height);
        GL11.glEnd();

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, historyTexture);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopAttrib();
    }

    public static void reset() {
        if (historyTexture != -1) {
            try { GL11.glDeleteTextures(historyTexture); } catch (Throwable ignored) { }
        }
        historyTexture = -1;
        lastWidth = -1;
        lastHeight = -1;
        initialized = false;
    }
}
