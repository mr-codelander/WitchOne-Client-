package witchone.hud;

public final class HudElement {
    public final String id;
    public final String title;
    public int x;
    public int y;
    public int width;
    public int height;

    public HudElement(String id, String title, int x, int y, int width, int height) {
        this.id = id; this.title = title; this.x = x; this.y = y;
        this.width = width; this.height = height;
    }
}
