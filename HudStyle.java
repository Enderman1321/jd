package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

/** Global look shared by every HUD panel. When disabled, the default glass style is used. */
public class HudStyle extends Module {
    private final Setting style = mode("style", "Style", 0, "Frost", "Glass", "Solid", "Outline", "Minimal", "Neon");
    private final Setting alpha = num("alpha", "Background opacity", 175, 0, 255, 5);
    private final Setting round = num("round", "Corner radius", 6, 0, 8, 1);
    private final Setting bar = bool("bar", "Accent line", false);
    private final Setting shadow = bool("shadow", "Text shadow", true);
    private final Setting drop = bool("drop", "Drop shadow", true);

    public HudStyle() {
        super("hudstyle", "Hud Style", "Look of all HUD panels (enable to customise).", Category.HUD);
        enabled = true;
    }

    public void panel(DrawContext c, int x, int y, int w, int h) {
        int s = enabled ? style.mode : 0; // 0 = Frost (look of the reference video)
        int r = enabled ? (int) round.n : 6;
        int a = enabled ? (int) alpha.n : 175;
        boolean line = enabled && bar.b;
        boolean sh = !enabled || drop.b;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        switch (s) {
            case 0 -> { // frost: blue-grey glass, light rim, soft top highlight (reference video)
                if (sh) UI.shadow(c, x, y, w, h, r, 3, 44);
                UI.rrectGrad(c, x, y, w, h, r, (Math.min(255, a + 30) << 24) | 0x262D38, (a << 24) | 0x0D1117);
                UI.outline(c, x, y, w, h, r, 0x3CFFFFFF);
                if (w > 2 * r + 2) UI.hgrad(c, x + r, y + 1, w - 2 * r, 1, 0x18FFFFFF, 0x52FFFFFF);
                if (line) UI.hgrad(c, x + r, y + h - 2, Math.max(0, w - 2 * r), 1, UI.accent(255), UI.accent2(255));
            }
            case 1 -> { // black glass: near-black, rounded, hairline border
                if (sh) UI.shadow(c, x, y, w, h, r, 2, 36);
                UI.rrect(c, x, y, w, h, r, (a << 24) | 0x050508);
                UI.outline(c, x, y, w, h, r, 0x1EFFFFFF);
                if (line) UI.hgrad(c, x + r, y, Math.max(0, w - 2 * r), 1, UI.accent(255), UI.accent2(255));
            }
            case 2 -> { // solid
                if (sh) UI.shadow(c, x, y, w, h, r, 3, 80);
                UI.rrectGrad(c, x, y, w, h, r, 0xFF1B1B26, 0xFF111118);
                UI.outline(c, x, y, w, h, r, 0xFF2C2C3C);
                if (line) UI.rrect(c, x + 1, y + 3, 2, Math.max(0, h - 6), 1, UI.accent(255));
            }
            case 3 -> { // outline
                UI.rrect(c, x, y, w, h, r, (a / 3) << 24);
                UI.outline(c, x, y, w, h, r, UI.accent(255));
                if (line) UI.outline(c, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), UI.accent(50));
            }
            case 4 -> { // minimal: just a faint scrim so text stays readable
                if (a > 0) UI.rrect(c, x, y, w, h, r, ((a / 4) << 24));
            }
            default -> { // neon
                UI.rrectGrad(c, x, y, w, h, r, 0xE60C0C16, 0xE6050509);
                UI.glow(c, x, y, w, h, r, UI.accent(255), 3);
                UI.outline(c, x, y, w, h, r, UI.accent(255));
                if (line) UI.hgrad(c, x + r, y + 1, Math.max(0, w - 2 * r), 1, UI.accent(200), UI.accent2(200));
            }
        }
    }

    /** Centered panel title with a short accent underline (like "Hot Keys" / "Potions" in the video). Returns the height used. */
    public int title(DrawContext c, String s, int x, int y, int w) {
        text(c, s, x + (w - UI.w(s)) / 2, y, 0xFFFFFFFF);
        int uw = Math.max(14, UI.w(s) * 3 / 4);
        UI.rrect(c, x + (w - uw) / 2, y + 11, uw, 2, 1, UI.accent(255));
        return 17;
    }

    public void text(DrawContext c, String s, int x, int y, int color) {
        UI.text(c, s, x, y, color, !enabled || shadow.b || style.mode == 4);
    }
}
