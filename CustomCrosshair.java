package pl.visualsy.plus.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import pl.visualsy.plus.core.ColorSet;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;

/** Replaces the vanilla crosshair (see InGameHudMixin). */
public class CustomCrosshair extends Module {
    private final Setting style = mode("style", "Style", 0, "Cross", "T-shape", "Dot", "Circle", "Cross + dot");
    private final Setting size = num("size", "Size", 5, 1, 20, 1);
    private final Setting gap = num("gap", "Gap", 3, 0, 15, 1);
    private final Setting thick = num("thick", "Thickness", 1, 1, 4, 1);
    private final Setting opacity = num("opacity", "Opacity", 255, 40, 255, 5);
    private final Setting outline = bool("outline", "Outline", true);
    private final Setting dynamic = bool("dynamic", "Dynamic gap (move / attack)", true);
    private final ColorSet color = color("color", "Colour", 120, 0);

    private float spread;

    public CustomCrosshair() {
        super("crosshair", "Custom Crosshair", "Replaces the vanilla crosshair with a configurable one.", Category.HUD);
    }

    private static void bar(DrawContext c, int x1, int y1, int x2, int y2, int col, boolean outl) {
        if (outl) c.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xCC000000);
        c.fill(x1, y1, x2, y2, col);
    }

    @Override
    public void onHud(DrawContext c, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || !mc.options.getPerspective().isFirstPerson()) return;

        float target = 0f;
        if (dynamic.b) {
            target = (p.isSprinting() ? 3f : p.getVelocity().horizontalLengthSquared() > 0.002 ? 1.5f : 0f)
                    + (1f - Math.min(1f, p.getAttackCooldownProgress(0f))) * 3f;
        }
        spread += (target - spread) * 0.2f;

        drawAt(c, c.getScaledWindowWidth() / 2, c.getScaledWindowHeight() / 2, spread);
    }

    /** Draws the crosshair centred on (cx, cy). Also used by the editor preview. */
    public void drawAt(DrawContext c, int cx, int cy, float spreadNow) {
        int g = (int) Math.round(gap.n + spreadNow), len = (int) size.n, th = (int) thick.n;
        int col = color.argb((int) opacity.n);
        boolean o = outline.b;
        int a = th / 2, b = th - a;

        switch (style.mode) {
            case 0, 1, 4 -> {
                bar(c, cx - g - len, cy - a, cx - g, cy + b, col, o);
                bar(c, cx + g, cy - a, cx + g + len, cy + b, col, o);
                bar(c, cx - a, cy + g, cx + b, cy + g + len, col, o);
                if (style.mode != 1) bar(c, cx - a, cy - g - len, cx + b, cy - g, col, o);
                if (style.mode == 4) bar(c, cx - a, cy - a, cx + b, cy + b, col, o);
            }
            case 2 -> {
                int r = Math.max(1, th);
                bar(c, cx - r + 1, cy - r + 1, cx + r, cy + r, col, o);
            }
            default -> {
                int r = Math.max(3, len);
                int n = Math.max(24, r * 6);
                for (int i = 0; i < n; i++) {
                    double ang = Math.PI * 2 * i / n;
                    int px = cx + (int) Math.round(Math.cos(ang) * (r + g)) - a;
                    int py = cy + (int) Math.round(Math.sin(ang) * (r + g)) - a;
                    bar(c, px, py, px + th, py + th, col, false);
                }
            }
        }
    }

    public static final String[] PRESETS = {"Classic", "Dot", "Tight", "Circle", "Cross+dot", "T-shape"};

    private void set(int st, int sz, int gp, int th, double hue, double sat, boolean dyn) {
        style.mode = st;
        size.n = sz;
        gap.n = gp;
        thick.n = th;
        opacity.n = 255;
        outline.b = true;
        dynamic.b = dyn;
        color.rainbow.b = false;
        color.hue.n = hue;
        color.sat.n = sat;
    }

    public void applyPreset(int i) {
        switch (i) {
            case 0 -> set(0, 5, 3, 1, 120, 0, true);
            case 1 -> set(2, 5, 0, 2, 120, 0, false);
            case 2 -> set(0, 3, 1, 1, 120, 0, false);
            case 3 -> set(3, 4, 1, 1, 120, 0, false);
            case 4 -> set(4, 6, 3, 1, 120, 100, true);
            default -> set(1, 6, 2, 1, 200, 100, false);
        }
    }
}
