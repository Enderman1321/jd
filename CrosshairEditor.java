package pl.visualsy.plus.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;
import pl.visualsy.plus.core.ConfigManager;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;
import pl.visualsy.plus.hud.CustomCrosshair;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleConsumer;

/** Crosshair editor: live 3x preview on a choice of backgrounds, presets and sliders. */
public class CrosshairEditor extends Screen {
    private static class Row {
        int x, y, w, h;
        boolean list;
        String tipText;
        Runnable left, right;
        DoubleConsumer drag, wheel;

        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }

        void tip(String t) { tipText = t; }
    }

    private static final int[] BGS = {0xFF0C0C0F, 0xFFBDC1C9, 0xFF3F7A3A, 0xFF6FA0D8};
    private static final String[] BG_NAMES = {"Dark", "Light", "Grass", "Sky"};

    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private final Map<Object, Float> anim = new HashMap<>();
    private Row dragging;
    private int bg = 0;
    private double scroll, scrollTarget;
    private int listTop, listBottom, contentH;
    private long lastNs;
    private float dt = 0.016f, openAnim = 0f;

    public CrosshairEditor(Screen parent) {
        super(Text.literal("Crosshair editor"));
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x38000000);
    }

    private Row add(int x, int y, int w, int h, boolean list) {
        Row r = new Row();
        r.x = x; r.y = y; r.w = w; r.h = h; r.list = list;
        rows.add(r);
        return r;
    }

    private static boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private float an(Object key, boolean on) {
        float v = anim.getOrDefault(key, on ? 1f : 0f);
        v = MathHelper.clamp(v + (on ? dt : -dt) * 9f, 0f, 1f);
        anim.put(key, v);
        return v;
    }

    private static int mix(int a, int b, float t) { return UI.mix(a, b, t); }

    private void toggle(DrawContext c, int x, int y, float en) {
        UI.rrect(c, x, y, 26, 12, 6, mix(0xFF2A2A30, 0xFFF2F2F5, en));
        UI.rrect(c, x + 2 + (int) (14 * en), y + 2, 8, 8, 4, mix(0xFF8A8A92, 0xFF15151A, en));
    }

    private void chip(DrawContext c, String label, int x, int y, int w, int h, boolean active, int mx, int my, Runnable act) {
        boolean hov = over(mx, my, x, y, w, h);
        float he = an("chip" + label + x + y, hov), ae = an("chipa" + label + x + y, active);
        UI.rrect(c, x, y, w, h, 5, mix(mix(0x1EFFFFFF, 0x38FFFFFF, he), 0x50FFFFFF, ae));
        if (ae > 0.02f) UI.outline(c, x, y, w, h, 5, UI.accent((int) (150 * ae)));
        UI.text(c, label, x + (w - UI.w(label)) / 2, y + (h - 8) / 2, mix(0xFFB4B4BE, 0xFFFFFFFF, Math.max(ae, he)), false);
        add(x, y, w, h, false).left = act;
    }

    private static String fit(String s, int maxW) {
        if (UI.w(s) <= maxW) return s;
        while (s.length() > 1 && UI.w(s + "...") > maxW) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        CustomCrosshair cc = Modules.crosshair;
        if (cc == null) { close(); return; }
        long ns = System.nanoTime();
        dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (ns - lastNs) / 1.0e9f);
        lastNs = ns;
        super.render(c, mx, my, delta);
        rows.clear();
        openAnim = Math.min(1f, openAnim + dt * 5.5f);
        float oe = UI.easeOutCubic(openAnim);

        int W = Math.min(450, width - 12), H = Math.min(300, height - 12);
        int x0 = (width - W) / 2, y0 = (height - H) / 2 + (int) ((1f - oe) * 14f);

        UI.shadow(c, x0, y0, W, H, 8, 4, 46);
        UI.rrect(c, x0, y0, W, H, 8, 0x9E000000);
        c.fillGradient(x0 + 2, y0 + 2, x0 + W - 2, y0 + 60, UI.accent(18), 0x00000000);
        UI.outline(c, x0, y0, W, H, 8, 0x30FFFFFF);

        var ms = c.getMatrices();
        ms.push();
        ms.translate(x0 + 16, y0 + 11, 0);
        ms.scale(1.3f, 1.3f, 1f);
        UI.text(c, "Crosshair editor", 0, 0, 0xFFFFFFFF, true);
        ms.pop();
        UI.text(c, "Live preview x3 - changes are saved automatically", x0 + 16, y0 + 28, 0xFF7E7E88, false);

        int clx = x0 + W - 28, cly = y0 + 10;
        boolean clh = over(mx, my, clx, cly, 16, 16);
        UI.rrect(c, clx, cly, 16, 16, 8, mix(0x22FFFFFF, 0x44FFFFFF, an("close", clh)));
        UI.text(c, "x", clx + 5, cly + 4, 0xFFFFFFFF, false);
        add(clx, cly, 16, 16, false).left = this::close;
        UI.rect(c, x0 + 14, y0 + 40, W - 28, 1, 0x18FFFFFF);

        // ---------------------------------------------------------- left: preview + presets
        int lx = x0 + 16, lw = 170, ly = y0 + 48;
        int ph = Math.max(70, Math.min(120, H - 44 - 30 - 112));
        UI.rrect(c, lx, ly, lw, ph, 6, BGS[bg]);
        c.enableScissor(lx + 1, ly + 1, lx + lw - 1, ly + ph - 1);
        ms.push();
        ms.translate(lx + lw / 2f, ly + ph / 2f, 0);
        ms.scale(3f, 3f, 1f);
        cc.drawAt(c, 0, 0, 0f);
        ms.pop();
        c.disableScissor();
        UI.outline(c, lx, ly, lw, ph, 6, 0x40FFFFFF);
        for (int i = 0; i < BGS.length; i++) {
            int sx = lx + 6 + i * 14, sy = ly + 6;
            UI.rrect(c, sx, sy, 10, 10, 3, BGS[i]);
            UI.outline(c, sx, sy, 10, 10, 3, i == bg ? 0xFFFFFFFF : 0x66FFFFFF);
            final int idx = i;
            Row r = add(sx, sy, 10, 10, false);
            r.tip(BG_NAMES[i]);
            r.left = () -> bg = idx;
        }

        int y = ly + ph + 8;
        UI.text(c, "PRESETS", lx, y, 0xFF6A6A74, false);
        y += 11;
        int cw3 = (lw - 8) / 3;
        for (int i = 0; i < CustomCrosshair.PRESETS.length; i++) {
            final int idx = i;
            chip(c, CustomCrosshair.PRESETS[i], lx + (i % 3) * (cw3 + 4), y + (i / 3) * 22, cw3, 18, false, mx, my, () -> cc.applyPreset(idx));
        }
        y += 48;

        boolean hov = over(mx, my, lx, y, lw, 22);
        float he = an("en", hov), en = an(cc, cc.enabled);
        UI.rrect(c, lx, y, lw, 22, 6, mix(0x1CFFFFFF, 0x2CFFFFFF, he));
        UI.text(c, "Use custom crosshair", lx + 8, y + 7, 0xFFFFFFFF, false);
        toggle(c, lx + lw - 34, y + 5, en);
        add(lx, y, lw, 22, false).left = cc::toggle;

        // ---------------------------------------------------------- right: settings
        int rx = lx + lw + 16, rw = x0 + W - 22 - rx;
        listTop = y0 + 48;
        listBottom = y0 + H - 30;
        UI.text(c, "SETTINGS", rx, listTop - 1, 0xFF6A6A74, false);
        int top = listTop + 11;
        c.enableScissor(rx - 2, top, rx + rw + 2, listBottom);
        int sy = top - (int) scroll;
        for (Setting s : cc.settings) sy = setting(c, s, rx, sy, rw, mx, my, top);
        c.disableScissor();
        contentH = sy + (int) scroll - top;
        int viewH = listBottom - top;
        double maxScroll = Math.max(0, contentH - viewH);
        scrollTarget = MathHelper.clamp(scrollTarget, 0, maxScroll);
        scroll += (scrollTarget - scroll) * Math.min(1.0, dt * 16.0);
        if (Math.abs(scrollTarget - scroll) < 0.4) scroll = scrollTarget;
        scroll = MathHelper.clamp(scroll, 0, maxScroll);
        if (contentH > viewH) {
            int bh = Math.max(20, viewH * viewH / contentH);
            int by = top + (int) ((viewH - bh) * (scroll / (contentH - viewH)));
            UI.rrect(c, rx + rw + 5, top, 3, viewH, 1, 0x18FFFFFF);
            UI.rrect(c, rx + rw + 5, by, 3, bh, 1, 0xB0FFFFFF);
        }

        // ---------------------------------------------------------- footer
        UI.rect(c, x0 + 14, y0 + H - 26, W - 28, 1, 0x14FFFFFF);
        String tip = null;
        for (Row r : rows) if (r.tipText != null && r.hit(mx, my)) tip = r.tipText;
        if (tip == null) tip = "Drag a slider  |  wheel = fine tune  |  RMB = reset value  |  ESC = back";
        UI.text(c, fit(tip, W - 32), x0 + 16, y0 + H - 17, 0xFF8C8C96, false);
        UI.rrect(c, x0 + W - 86, y0 + H - 22, 70, 16, 5, mix(0x22FF5555, 0x55FF5555, an("reset", over(mx, my, x0 + W - 86, y0 + H - 22, 70, 16))));
        UI.text(c, "Reset all", x0 + W - 86 + (70 - UI.w("Reset all")) / 2, y0 + H - 18, 0xFFFFB0B0, false);
        add(x0 + W - 86, y0 + H - 22, 70, 16, false).left = () -> { cc.resetAll(); ConfigManager.saveCurrent(); };

        if (openAnim < 1f) UI.rrect(c, x0 - 8, y0 - 8, W + 16, H + 16, 12, ((int) ((1f - oe) * 200) << 24));
    }

    private int setting(DrawContext c, Setting s, int x, int y, int w, int mx, int my, int top) {
        boolean vis = my >= top && my <= listBottom;
        boolean hov = vis && over(mx, my, x, y, w, 20);
        float he = an(List.of(s, "h"), hov);
        UI.rrect(c, x, y, w, 20, 4, mix(0x14FFFFFF, 0x26FFFFFF, he));
        Row r = add(x, y, w, 20, true);
        switch (s.type) {
            case BOOL -> {
                float e = an(s, s.b);
                UI.text(c, s.label, x + 8, y + 6, 0xFFD8D8E4, false);
                toggle(c, x + w - 34, y + 4, e);
                r.left = () -> s.b = !s.b;
                r.right = s::reset;
            }
            case NUM -> {
                int fw = Math.max(0, (int) (w * s.fraction()));
                int fillCol = s.id.endsWith("_h")
                        ? (0xAA000000 | MathHelper.hsvToRgb((float) (s.n / 360.0), 1f, 1f)) : UI.accent(100);
                UI.rrect(c, x, y, fw, 20, 4, fillCol);
                UI.rrect(c, x + Math.max(0, Math.min(w - 4, fw - 2)), y + 3, 4, 14, 2, 0xFFFFFFFF);
                UI.text(c, s.label, x + 8, y + 6, 0xFFE4E4F0, false);
                String v = s.display();
                UI.text(c, v, x + w - 8 - UI.w(v), y + 6, 0xFFFFFFFF, false);
                r.drag = mxv -> s.setFraction((mxv - x) / (double) w);
                r.right = s::reset;
                r.wheel = d -> s.setFraction(s.fraction() + d * Math.max(s.step, (s.max - s.min) / 100.0) / (s.max - s.min));
            }
            case MODE -> {
                UI.text(c, s.label, x + 8, y + 6, 0xFFD8D8E4, false);
                String v = "<  " + s.modeName() + "  >";
                UI.text(c, v, x + w - 8 - UI.w(v), y + 6, UI.accent(255), false);
                r.left = () -> s.mode = (s.mode + 1) % s.modes.length;
                r.right = () -> s.mode = (s.mode + s.modes.length - 1) % s.modes.length;
            }
        }
        return y + 22;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        for (int i = rows.size() - 1; i >= 0; i--) {
            Row r = rows.get(i);
            if (!r.hit(mx, my)) continue;
            if (r.list && (my < listTop + 11 || my > listBottom)) continue;
            if (btn == 0) {
                if (r.drag != null) {
                    dragging = r;
                    r.drag.accept(mx);
                }
                if (r.left != null) r.left.run();
            } else if (btn == 1 && r.right != null) {
                r.right.run();
            }
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (dragging != null && btn == 0) {
            dragging.drag.accept(mx);
            return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        dragging = null;
        ConfigManager.saveCurrent();
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        for (Row r : rows) {
            if (r.wheel != null && r.hit(mx, my) && my >= listTop + 11 && my <= listBottom) {
                r.wheel.accept(v);
                return true;
            }
        }
        scrollTarget -= v * 24;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void close() {
        ConfigManager.saveCurrent();
        if (client != null) client.setScreen(parent);
    }
}
