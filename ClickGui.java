package pl.visualsy.plus.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;
import pl.visualsy.plus.core.Binds;
import pl.visualsy.plus.core.ConfigManager;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;
import pl.visualsy.plus.hud.HudModule;
import pl.visualsy.plus.music.MediaBridge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleConsumer;

/**
 * ClickGUI v0.7 - one floating glass panel per category (Combat, HUD, Animations, Sound, World, Client),
 * side by side, with a "Configs" dropdown and a "Type to filter..." box at the top right.
 *
 * LMB on a row = toggle module, RMB (or the chevron) = settings, MMB = bind a key.
 * Drag a panel header to move it, mouse wheel scrolls the panel under the cursor.
 */
public class ClickGui extends Screen {
    // ---- layout (virtual pixels; the whole GUI is scaled down when the window is too narrow)
    private static final int MAX_PW = 148, GAP = 14;
    private int pw = MAX_PW;
    private static final int HEAD = 26, ROW = 26, BTN = 20;
    private static final int BAR_Y = 14, BAR_H = 22, PANEL_TOP = 66;
    private static final int MUSIC_H = 36;
    private static final int POP_W = 176;
    private static final float SC = 0.85f;           // text scale inside settings

    private static final int GREY = 0xFF8A94A0;

    // 1 char = 1 pixel, '#' = filled
    private static final String[][] ICONS = {
            {"....#....", "....#....", "...###...", "...###...", "#########", "...###...", "...###...", "....#....", "....#...."}, // Combat
            {"####.####", "####.####", "####.####", "####.####", ".........", "####.####", "####.####", "####.####", "####.####"}, // HUD
            {"#......", "###....", "#####..", "#######", "#######", "#######", "#####..", "###....", "#......"},                 // Animations
            {"...#......", "..##...#..", "####....#.", "####..#.#.", "####..#.#.", "####....#.", "..##...#..", "...#......"}, // Sound
            {"..#####..", ".#..#..#.", "#...#...#", "#...#...#", "#########", "#...#...#", "#...#...#", ".#..#..#.", "..#####.."}, // World
            {"#########", "#.......#", "#.......#", "#.......#", "#########", "...###...", "..#####.."}                          // Client
    };
    private static final String[] CFG_ICON = {"####......", "##########", "#........#", "#........#", "#........#", "#........#", "#........#", "##########"};
    private static final String[] LENS = {".####....", "#....#...", "#....#...", "#....#...", ".####....", ".....#...", "......#..", ".......#.", "........#"};
    private static final String[] XICO = {"#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"};
    private static final String[] CHEV_R = {"#...", ".#..", "..#.", "...#", "..#.", ".#..", "#..."};
    private static final String[] CHEV_D = {"#.....#", ".#...#.", "..#.#..", "...#..."};
    private static final String[] CHECK = {"......#", ".....#.", "#...#..", ".#.#...", "..#...."};

    private static final Module.Category[] CATS = {
            Module.Category.COMBAT, Module.Category.HUD, Module.Category.ANIMATIONS,
            Module.Category.SOUND, Module.Category.WORLD, Module.Category.CLIENT};
    private static final String[] NAMES = {"Combat", "HUD", "Animations", "Sound", "World", "Client"};

    // ------------------------------------------------------------------ model

    /** One row of a panel: a module, or a collapsible group of modules (Cosmetics). */
    private static final class Item {
        Module m;
        boolean noToggle;
        String group;
        List<Module> kids;
    }

    private static final class Panel {
        final String name;
        final String[] icon;
        final Module.Category cat;
        double scroll, target, ox, oy;
        final List<Item> items = new ArrayList<>();
        int count, x, y, w, h;

        Panel(String name, String[] icon, Module.Category cat) {
            this.name = name;
            this.icon = icon;
            this.cat = cat;
        }
    }

    /** Panels live in a static list so their scroll position and drag offset survive closing the GUI. */
    private static final List<Panel> PANELS = new ArrayList<>();

    static {
        for (int i = 0; i < CATS.length; i++) PANELS.add(new Panel(NAMES[i], ICONS[i], CATS[i]));
    }

    private static class Row {
        int x, y, w, h, c0, c1;
        Runnable left, right, mid;
        DoubleConsumer drag, wheel;

        boolean hit(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h && my >= c0 && my < c1;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final Set<Module> open = new HashSet<>();
    private final Set<String> openGroups = new HashSet<>();
    private final Set<Setting> openModes = new HashSet<>();
    private final Map<Object, Float> anim = new HashMap<>();

    private long lastNs;
    private float dt = 0.016f;
    private float openAnim = 0f;
    private float scale = 1f;
    private int clip0 = Integer.MIN_VALUE, clip1 = Integer.MAX_VALUE;
    private boolean blockHover;
    private Module hoverModule;

    private String query = "";
    private Row dragging;
    private Panel dragPanel;
    private Module binding;
    private long ignoreCharUntil;
    private String status = "";
    private long statusAt;
    private float spin;

    private boolean cfgOpen;
    private List<String> cfgNames = new ArrayList<>();
    private int popX, popY, popH, cfgX, cfgY, cfgW;
    private static final int cfgW0 = 100;

    public ClickGui() {
        super(Text.literal("Visualsy+"));
    }

    @Override
    public boolean shouldPause() { return false; }

    // ------------------------------------------------------------------ small helpers

    private Row add(int x, int y, int w, int h) {
        Row r = new Row();
        r.x = x; r.y = y; r.w = w; r.h = h; r.c0 = clip0; r.c1 = clip1;
        rows.add(r);
        return r;
    }

    private static boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean hov(int mx, int my, int x, int y, int w, int h) {
        return !blockHover && over(mx, my, x, y, w, h) && my >= clip0 && my < clip1;
    }

    private void status(String s) {
        status = s;
        statusAt = System.currentTimeMillis();
    }

    private float an(Object key, boolean on) {
        float v = anim.getOrDefault(key, on ? 1f : 0f);
        v = MathHelper.clamp(v + (on ? dt : -dt) * 9f, 0f, 1f);
        anim.put(key, v);
        return v;
    }

    private static int mix(int a, int b, float t) {
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    private boolean matches(Module m) {
        String q = query.toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return true;
        if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.desc.toLowerCase(Locale.ROOT).contains(q)) return true;
        for (Setting st : m.settings) if (st.label.toLowerCase(Locale.ROOT).contains(q)) return true;
        return false;
    }

    private static String tail(String s, int maxW) {
        while (s.length() > 1 && UI.w(s) > maxW) s = s.substring(1);
        return s;
    }

    private static String fit(String s, int maxW, float sc) {
        if (UI.w(s) * sc <= maxW) return s;
        while (s.length() > 1 && UI.w(s + "..") * sc > maxW) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    /** Text at a custom scale (used for the smaller text inside the settings). */
    private void stext(DrawContext c, String s, int x, int y, int color, float sc) {
        var ms = c.getMatrices();
        ms.push();
        ms.translate(x, y, 0);
        ms.scale(sc, sc, 1f);
        UI.text(c, s, 0, 0, color, false);
        ms.pop();
    }

    private void rtext(DrawContext c, String s, int right, int y, int color, float sc) {
        stext(c, s, right - (int) (UI.w(s) * sc), y, color, sc);
    }

    private void fillCircle(DrawContext c, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            UI.rect(c, cx - half, cy + dy, half * 2 + 1, 1, color);
        }
    }

    private void ring(DrawContext c, int cx, int cy, int r, int color) {
        int ri = r - 1;
        for (int dy = -r; dy <= r; dy++) {
            int outer = (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            if (Math.abs(dy) >= r) {
                UI.rect(c, cx - outer, cy + dy, outer * 2 + 1, 1, color);
                continue;
            }
            int inner = (int) Math.round(Math.sqrt(Math.max(0, ri * ri - dy * dy)));
            int seg = Math.max(1, outer - inner);
            UI.rect(c, cx - outer, cy + dy, seg, 1, color);
            UI.rect(c, cx + outer - seg + 1, cy + dy, seg, 1, color);
        }
    }

    private void toggle(DrawContext c, int x, int y, float en) {
        int on = mix(UI.accent(255), 0xFFFFFFFF, 0.12f);
        UI.rrect(c, x, y, 22, 11, 5, mix(0xFF39424F, on, en));
        UI.rrect(c, x + 2 + (int) (11 * en), y + 2, 7, 7, 3, mix(0xFF98A2AE, 0xFFFFFFFF, en));
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x30000000);
    }

    // ------------------------------------------------------------------ building the panels

    private Item item(Module m, boolean noToggle) {
        Item it = new Item();
        it.m = m;
        it.noToggle = noToggle;
        return it;
    }

    private void build(Panel p) {
        p.items.clear();
        p.count = 0;
        boolean q = !query.isEmpty();
        boolean client = p.cat == Module.Category.CLIENT;
        if (client && Modules.gui != null && (!q || matches(Modules.gui))) {
            p.items.add(item(Modules.gui, true));
            p.count++;
        }
        for (Module m : Modules.ALL) {
            if (m.cat != p.cat || (q && !matches(m))) continue;
            p.items.add(item(m, m == Modules.style));
            p.count++;
        }
        if (client) {
            List<Module> kids = new ArrayList<>();
            for (Module m : Modules.ALL) if (m.cat == Module.Category.COSMETICS && (!q || matches(m))) kids.add(m);
            if (!kids.isEmpty()) {
                Item g = new Item();
                g.group = "Cosmetics";
                g.kids = kids;
                p.items.add(g);
                p.count += kids.size();
            }
        }
    }

    // ------------------------------------------------------------------ heights (must mirror the drawing code)

    private int setH(Setting s) {
        return switch (s.type) {
            case BOOL -> 19;
            case NUM -> 26;
            case MODE -> 19 + (openModes.contains(s) ? s.modes.length * 14 + 2 : 0);
        };
    }

    private int blockH(Module m) {
        int h = 4;
        if (m == Modules.music) h += MUSIC_H;
        for (Setting s : m.settings) h += setH(s);
        if (m == Modules.style) h += 2 * BTN;
        if (m == Modules.crosshair) h += BTN;
        return h + BTN + 3;
    }

    private int moduleH(Module m) {
        return ROW + (open.contains(m) ? blockH(m) : 0);
    }

    private boolean groupOpen(Item it) {
        return !query.isEmpty() || openGroups.contains(it.group);
    }

    private int itemH(Item it) {
        if (it.group == null) return moduleH(it.m);
        int h = ROW;
        if (groupOpen(it)) for (Module k : it.kids) h += moduleH(k);
        return h;
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(DrawContext c, int mxr, int myr, float delta) {
        long ns = System.nanoTime();
        dt = lastNs == 0 ? 0.016f : Math.min(0.05f, (ns - lastNs) / 1.0e9f);
        lastNs = ns;

        super.render(c, mxr, myr, delta);
        rows.clear();
        clip0 = Integer.MIN_VALUE;
        clip1 = Integer.MAX_VALUE;
        hoverModule = null;

        // No matrix scaling at all (scissor + scaled matrices behave differently between versions):
        // the panel width adapts to the window and the panels wrap into more rows when it is narrow.
        scale = 1f;
        int vw = width, vh = height;
        int mx = mxr, my = myr;
        int availW = (int) (vw * 0.94);
        pw = MathHelper.clamp((availW - 5 * GAP) / 6, 112, MAX_PW);
        int cols = Math.max(1, Math.min(6, (availW + GAP) / (pw + GAP)));
        int full = cols * pw + (cols - 1) * GAP;
        openAnim = Math.min(1f, openAnim + dt * 5f);
        int oy = (int) ((1f - UI.easeOutCubic(openAnim)) * 14f);
        spin += dt;

        // top bar geometry
        int sw = 190;
        int right = Math.min(vw - 8, Math.max((vw - full) / 2 + full, 8 + cfgW0 + 8 + sw));
        int sx = right - sw;
        cfgW = cfgW0;
        cfgX = sx - 8 - cfgW;
        cfgY = BAR_Y;
        popX = Math.max(4, Math.min(cfgX, vw - POP_W - 4));
        popY = BAR_Y + BAR_H + 4;
        popH = 6 + 4 * 20 + 6 + 14 + Math.max(16, cfgNames.size() * 20) + 6;
        blockHover = cfgOpen && over(mx, my, popX, popY, POP_W, popH);

        // panels
        List<Panel> vis = new ArrayList<>();
        for (Panel p : PANELS) {
            build(p);
            if (query.isEmpty() || !p.items.isEmpty()) vis.add(p);
        }
        int n = vis.size();
        int rowsN = Math.max(1, (n + cols - 1) / cols);
        int maxH = Math.max(HEAD + 40, (vh - PANEL_TOP - 14 - (rowsN - 1) * GAP) / rowsN);
        for (int i = 0; i < n; i++) {
            Panel p = vis.get(i);
            int r = i / cols, k = Math.min(cols, n - r * cols), col = i % cols;
            int px0 = (vw - (k * pw + (k - 1) * GAP)) / 2;
            drawPanel(c, p, px0 + col * (pw + GAP) + (int) p.ox, PANEL_TOP + oy + r * (maxH + GAP) + (int) p.oy, maxH, mx, my);
        }
        for (Panel p : PANELS) if (!vis.contains(p)) { p.w = 0; p.h = 0; }
        if (n == 0) {
            String msg = "No modules match \"" + query + "\"";
            UI.text(c, msg, (vw - UI.w(msg)) / 2, PANEL_TOP + 20, 0xFFB4BDC8, true);
        }

        // top bar: Configs dropdown + filter box
        searchBox(c, sx, BAR_Y, sw, mx, my);
        configsButton(c, mx, my);

        // bottom line: bind prompt / status / description of the hovered module
        String tip = null;
        boolean accent = true;
        if (binding != null) tip = "Press a key for " + binding.name + "   (Backspace = clear, Esc = cancel)";
        else if (System.currentTimeMillis() - statusAt < 4000) tip = status;
        else if (hoverModule != null) {
            tip = hoverModule.desc + "   -   LMB toggle, RMB settings, MMB bind key";
            accent = false;
        }
        if (tip != null) {
            int tw = (int) (UI.w(tip) * SC);
            stext(c, tip, (vw - tw) / 2, vh - 12, accent ? UI.accent(255) : 0xCCFFFFFF, SC);
        }

        if (cfgOpen) drawPopup(c, mx, my);
    }

    // ------------------------------------------------------------------ panels

    private void drawPanel(DrawContext c, Panel p, int px, int py, int maxH, int mx, int my) {
        int contentH = 0;
        for (Item it : p.items) contentH += itemH(it);
        int avail = maxH - HEAD - 6;
        int viewH = Math.min(contentH, avail);
        int ph = HEAD + viewH + 6;
        double maxScroll = Math.max(0, contentH - viewH);
        p.target = MathHelper.clamp(p.target, 0, maxScroll);
        p.scroll += (p.target - p.scroll) * Math.min(1.0, dt * 16.0);
        if (Math.abs(p.target - p.scroll) < 0.4) p.scroll = p.target;
        p.scroll = MathHelper.clamp(p.scroll, 0, maxScroll);
        p.x = px; p.y = py; p.w = pw; p.h = ph;

        // glass
        UI.shadow(c, px, py, pw, ph, 8, 4, 44);
        UI.rrectGrad(c, px, py, pw, ph, 8, 0xB8364252, 0xB82B3543);
        UI.outline(c, px, py, pw, ph, 8, 0x30FFFFFF);
        UI.hgrad(c, px + 8, py + 1, pw - 16, 1, 0x10FFFFFF, 0x40FFFFFF);

        // header: icon, title, count
        UI.bmp(c, p.icon, px + 11 + (9 - p.icon[0].length()) / 2, py + (HEAD - p.icon.length) / 2, 0xFFE6EDF5);
        UI.text(c, p.name, px + 28, py + 9, 0xFFFFFFFF, false);
        String cnt = String.valueOf(p.count);
        UI.text(c, cnt, px + pw - 12 - UI.w(cnt), py + 9, 0xFF8E9AA8, false);
        clip0 = Integer.MIN_VALUE;
        clip1 = Integer.MAX_VALUE;
        Row hr = add(px, py, pw, HEAD);
        hr.left = () -> dragPanel = p;

        // body
        int top = py + HEAD, bottom = top + viewH;
        c.enableScissor(px, top, px + pw, bottom);
        clip0 = top;
        clip1 = bottom;
        int y = top - (int) p.scroll;
        for (Item it : p.items) {
            if (it.group != null) y += groupRow(c, it, px, y, pw, mx, my);
            else y += moduleRow(c, it.m, px, y, pw, it.noToggle, mx, my);
        }
        c.disableScissor();
        clip0 = Integer.MIN_VALUE;
        clip1 = Integer.MAX_VALUE;

        if (maxScroll > 0) {
            int bh = Math.max(14, (int) (viewH * (viewH / (double) contentH)));
            int by = top + (int) ((viewH - bh) * (p.scroll / maxScroll));
            UI.rrect(c, px + pw - 5, top, 2, viewH, 1, 0x14FFFFFF);
            UI.rrect(c, px + pw - 5, by, 2, bh, 1, 0x66FFFFFF);
        }
    }

    private void toggleOpen(Module m) {
        if (!open.remove(m)) open.add(m);
    }

    private boolean hasBlock(Module m) {
        return !m.settings.isEmpty() || m == Modules.style || m == Modules.crosshair || m == Modules.music;
    }

    private int moduleRow(DrawContext c, Module m, int x, int y, int w, boolean noToggle, int mx, int my) {
        boolean isOpen = open.contains(m);
        boolean hv = hov(mx, my, x + 4, y, w - 8, ROW);
        if (hv) hoverModule = m;
        float he = an(List.of(m, "h"), hv);
        float en = noToggle ? an(List.of(m, "o"), isOpen) : an(m, m.enabled);

        UI.rrect(c, x + 4, y + 1, w - 8, ROW - 2, 5, mix(mix(0x00FFFFFF, 0x14FFFFFF, he), 0x20FFFFFF, en));
        if (en > 0.02f && !noToggle) UI.rect(c, x + 4, y + 5, 2, ROW - 10, UI.alpha(0xFFFFFFFF, en));
        int nameCol = mix(0xFFB4BDC8, 0xFFFFFFFF, Math.max(en, he * 0.85f));

        int rx = x + w - 10;
        if (!noToggle) {
            toggle(c, rx - 22, y + (ROW - 11) / 2, en);
            rx -= 30;
        }
        int chx = rx - 7;
        boolean block = hasBlock(m);
        String shownName = fit(m.name, (block ? chx : rx) - 8 - (x + 12), 1f);
        UI.text(c, shownName, x + 12, y + (ROW - 8) / 2, nameCol, false);
        if (block) {
            boolean ch = hv && over(mx, my, chx - 4, y, 16, ROW);
            int cc = ch || isOpen ? 0xFFFFFFFF : 0xFF9AA4B0;
            if (isOpen) UI.bmp(c, CHEV_D, chx, y + (ROW - 4) / 2, cc);
            else UI.bmp(c, CHEV_R, chx + 3, y + (ROW - 7) / 2, cc);
        }
        String keyLabel = binding == m ? "..." : m.key >= 0 ? "[" + Binds.keyName(m.key) + "]" : null;
        if (keyLabel != null) rtext(c, keyLabel, (block ? chx : rx) - 5, y + (ROW - 6) / 2, binding == m ? UI.accent(255) : 0xFF7C8794, 0.8f);

        Row r = add(x + 4, y, w - 8, ROW);
        r.left = noToggle ? () -> toggleOpen(m) : m::toggle;
        r.right = () -> toggleOpen(m);
        r.mid = () -> binding = binding == m ? null : m;
        if (block && !noToggle) {
            Row cr = add(chx - 4, y, 16, ROW);
            cr.left = () -> toggleOpen(m);
            cr.right = () -> toggleOpen(m);
            cr.mid = r.mid;
        }

        int h = ROW;
        if (isOpen) h += settingsBlock(c, m, x, y + ROW, w, mx, my);
        return h;
    }

    private int groupRow(DrawContext c, Item it, int x, int y, int w, int mx, int my) {
        boolean isOpen = groupOpen(it);
        boolean hv = hov(mx, my, x + 4, y, w - 8, ROW);
        float he = an(List.of(it.group, "h"), hv);
        float en = an(List.of(it.group, "o"), isOpen);
        UI.rrect(c, x + 4, y + 1, w - 8, ROW - 2, 5, mix(mix(0x00FFFFFF, 0x14FFFFFF, he), 0x14FFFFFF, en));
        UI.text(c, it.group, x + 12, y + (ROW - 8) / 2, mix(0xFFB4BDC8, 0xFFFFFFFF, Math.max(en, he * 0.85f)), false);
        int chx = x + w - 10 - 7;
        int cc = hv || isOpen ? 0xFFFFFFFF : 0xFF9AA4B0;
        if (isOpen) UI.bmp(c, CHEV_D, chx, y + (ROW - 4) / 2, cc);
        else UI.bmp(c, CHEV_R, chx + 3, y + (ROW - 7) / 2, cc);
        Row r = add(x + 4, y, w - 8, ROW);
        Runnable t = () -> { if (!openGroups.remove(it.group)) openGroups.add(it.group); };
        r.left = t;
        r.right = t;

        int h = ROW;
        if (isOpen) {
            for (Module k : it.kids) h += moduleRow(c, k, x + 8, y + h, w - 8, false, mx, my);
            UI.rect(c, x + 8, y + ROW, 1, h - ROW - 2, 0x24FFFFFF);
        }
        return h;
    }

    // ------------------------------------------------------------------ settings block

    private int settingsBlock(DrawContext c, Module m, int x, int y, int w, int mx, int my) {
        int bh = blockH(m);
        UI.rrect(c, x + 4, y, w - 8, bh, 4, 0x30000000);
        int ix = x + 14, iw = w - 28;
        int yy = y + 4;
        if (m == Modules.music) yy += musicPlayer(c, ix, yy, iw, mx, my);
        for (Setting s : m.settings) yy += setting(c, s, ix, yy, iw, mx, my);
        if (m == Modules.style) {
            yy += button(c, "edit", "Edit HUD positions", ix, yy, iw, 0x24FFFFFF, mx, my, () -> client.setScreen(new HudEditor()));
            yy += button(c, "hudreset", "Reset HUD layout", ix, yy, iw, 0x24FFFFFF, mx, my, () -> {
                for (Module hm : Modules.ALL) if (hm instanceof HudModule hh) hh.resetPos();
                ConfigManager.saveCurrent();
                status("HUD layout reset");
            });
        }
        if (m == Modules.crosshair) {
            yy += button(c, "xh", "Open crosshair editor", ix, yy, iw, 0x24FFFFFF, mx, my, () -> client.setScreen(new CrosshairEditor(this)));
        }
        button(c, m, "Reset to defaults", ix, yy, iw, 0x22FF5555, mx, my, m::resetAll);
        return bh;
    }

    private int button(DrawContext c, Object key, String label, int x, int y, int w, int base, int mx, int my, Runnable act) {
        boolean hv = hov(mx, my, x, y, w, 16);
        float he = an(List.of("btn", key), hv);
        UI.rrect(c, x, y, w, 16, 4, mix(base, mix(base, 0x50FFFFFF, 0.5f), he));
        int tw = (int) (UI.w(label) * SC);
        stext(c, label, x + (w - tw) / 2, y + 5, mix(0xFFD5DBE3, 0xFFFFFFFF, he), SC);
        add(x, y, w, 16).left = act;
        return BTN;
    }

    private int setting(DrawContext c, Setting s, int ix, int y, int iw, int mx, int my) {
        int h = setH(s);
        boolean hv = hov(mx, my, ix - 4, y, iw + 8, Math.min(h, s.type == Setting.Type.MODE ? 19 : h));
        float he = an(List.of(s, "h"), hv);
        int labCol = mix(0xFFC3CCD6, 0xFFFFFFFF, he);
        switch (s.type) {
            case BOOL -> {
                float e = an(s, s.b);
                stext(c, fit(s.label, iw - 16, SC), ix, y + 6, labCol, SC);
                int bx = ix + iw - 9, by = y + 5;
                UI.rrect(c, bx, by, 9, 9, 2, mix(0x24FFFFFF, mix(UI.accent(255), 0xFFFFFFFF, 0.1f), e));
                if (e < 0.98f) UI.outline(c, bx, by, 9, 9, 2, UI.alpha(0x66FFFFFF, 1f - e));
                if (e > 0.5f) UI.bmp(c, CHECK, bx + 1, by + 2, 0xFFFFFFFF);
                Row r = add(ix - 4, y, iw + 8, 19);
                r.left = () -> s.b = !s.b;
                r.right = s::reset;
            }
            case NUM -> {
                String v = s.display();
                int vw = (int) (UI.w(v) * SC);
                stext(c, fit(s.label, iw - vw - 8, SC), ix, y + 4, labCol, SC);
                rtext(c, v, ix + iw, y + 4, 0xFFFFFFFF, SC);
                int ty = y + 18;
                int fw = MathHelper.clamp((int) Math.round(iw * s.fraction()), 0, iw);
                UI.rrect(c, ix, ty, iw, 2, 1, 0x3CFFFFFF);
                int fill = s.id.endsWith("_h") ? (0xFF000000 | MathHelper.hsvToRgb((float) (s.n / 360.0), 1f, 1f)) : mix(UI.accent(255), 0xFFFFFFFF, 0.25f);
                if (fw > 0) UI.rrect(c, ix, ty, fw, 2, 1, fill);
                fillCircle(c, ix + fw, ty, hv ? 4 : 3, 0xFFFFFFFF);
                Row r = add(ix - 4, y, iw + 8, 26);
                r.drag = mxv -> s.setFraction((mxv - ix) / (double) iw);
                r.right = s::reset;
                r.wheel = d -> s.setFraction(s.fraction() + d * Math.max(s.step, (s.max - s.min) / 100.0) / (s.max - s.min));
            }
            case MODE -> {
                boolean isOpen = openModes.contains(s);
                String v = fit(s.modeName(), iw - 14 - (int) (UI.w(s.label) * SC), SC);
                stext(c, s.label, ix, y + 6, labCol, SC);
                int cc = hv || isOpen ? 0xFFFFFFFF : 0xFFAAB4C0;
                UI.bmp(c, CHEV_D, ix + iw - 7, y + 8, cc);
                rtext(c, v, ix + iw - 12, y + 6, 0xFFFFFFFF, SC);
                Row r = add(ix - 4, y, iw + 8, 19);
                r.left = () -> { if (!openModes.remove(s)) openModes.add(s); };
                r.right = s::reset;
                if (isOpen) {
                    for (int i = 0; i < s.modes.length; i++) {
                        final int idx = i;
                        int oy = y + 19 + i * 14;
                        boolean sel = s.mode == i;
                        boolean oh = hov(mx, my, ix - 4, oy, iw + 8, 14);
                        int oc = sel ? 0xFFFFFFFF : oh ? 0xFFE0E6EE : 0xFF98A2AE;
                        stext(c, fit(s.modes[i], iw - 16, SC), ix + 2, oy + 4, oc, SC);
                        int rcx = ix + iw - 4, rcy = oy + 7;
                        ring(c, rcx, rcy, 4, sel ? UI.accent(255) : 0xFF6B7683);
                        if (sel) fillCircle(c, rcx, rcy, 2, UI.accent(255));
                        add(ix - 4, oy, iw + 8, 14).left = () -> s.mode = idx;
                    }
                }
            }
        }
        return h;
    }

    // ------------------------------------------------------------------ mini music player (inside the Music module)

    private void tri(DrawContext c, int px, int py, int ih, int tw, boolean right, int color) {
        for (int i = 0; i < ih; i++) {
            int wd = Math.max(1, (int) Math.ceil(tw * (1.0 - Math.abs((i + 0.5) / ih * 2 - 1))));
            if (right) UI.rect(c, px, py + i, wd, 1, color);
            else UI.rect(c, px + tw - wd, py + i, wd, 1, color);
        }
    }

    /** kind: 0 = previous, 1 = play / pause, 2 = next. */
    private void ctl(DrawContext c, int cx, int cy, int size, int kind, boolean playing, int mx, int my, Runnable act) {
        int x = cx - size / 2, y = cy - size / 2;
        boolean hv = hov(mx, my, x, y, size, size);
        float he = an(List.of("ctl", kind), hv);
        int bg = kind == 1 ? mix(0xFFE4E4EA, 0xFFFFFFFF, he) : mix(0x26FFFFFF, 0x48FFFFFF, he);
        int fg = kind == 1 ? 0xFF111116 : 0xFFFFFFFF;
        UI.rrect(c, x, y, size, size, size / 2, bg);
        int ih = (size / 2) & ~1, py = cy - ih / 2;
        if (kind == 1) {
            if (playing) {
                int bw = Math.max(2, ih / 4);
                UI.rect(c, cx - bw - 1, py, bw, ih, fg);
                UI.rect(c, cx + 1, py, bw, ih, fg);
            } else {
                int tw = (int) (ih * 0.8);
                tri(c, cx - tw / 2 + 1, py, ih, tw, true, fg);
            }
        } else {
            int tw = (int) (ih * 0.6);
            if (kind == 2) {
                int px = cx - tw / 2 - 1;
                tri(c, px, py, ih, tw, true, fg);
                UI.rect(c, px + tw + 1, py, 2, ih, fg);
            } else {
                int px = cx - tw / 2 + 1;
                UI.rect(c, px - 3, py, 2, ih, fg);
                tri(c, px, py, ih, tw, false, fg);
            }
        }
        add(x, y, size, size).left = act;
    }

    private int musicPlayer(DrawContext c, int x, int y, int w, int mx, int my) {
        MediaBridge.start();
        MediaBridge.Track t = MediaBridge.track();
        boolean playing = t != null && t.playing();
        String title = t == null ? "Nothing playing" : t.title();
        String artist = t == null ? "Start Spotify" : t.artist();
        stext(c, fit(title, w, SC), x, y + 1, 0xFFFFFFFF, SC);
        stext(c, fit(artist, w, SC), x, y + 11, 0xFF9AA4B0, SC);
        int mid = x + w / 2, cy = y + 27;
        ctl(c, mid - 24, cy, 14, 0, playing, mx, my, MediaBridge::prev);
        ctl(c, mid, cy, 16, 1, playing, mx, my, MediaBridge::playPause);
        ctl(c, mid + 24, cy, 14, 2, playing, mx, my, MediaBridge::next);
        return MUSIC_H;
    }

    // ------------------------------------------------------------------ top bar

    private void searchBox(DrawContext c, int x, int y, int w, int mx, int my) {
        boolean typing = !query.isEmpty();
        UI.shadow(c, x, y, w, BAR_H, 7, 3, 36);
        UI.rrectGrad(c, x, y, w, BAR_H, 7, 0xB8364252, 0xB82B3543);
        UI.outline(c, x, y, w, BAR_H, 7, typing ? UI.accent(170) : 0x30FFFFFF);
        String shown = typing ? tail(query, w - 40) + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : " ") : "Type to filter...";
        UI.text(c, shown, x + 10, y + 7, typing ? 0xFFFFFFFF : 0xFF8E9AA8, false);
        if (typing) {
            boolean hv = hov(mx, my, x + w - 22, y, 22, BAR_H);
            UI.bmp(c, XICO, x + w - 17, y + 8, hv ? 0xFFFFFFFF : 0xFFB0B8C4);
            add(x + w - 22, y, 22, BAR_H).left = () -> { query = ""; resetScroll(); };
        } else {
            UI.bmp(c, LENS, x + w - 20, y + 7, 0xFF9AA4B0);
        }
    }

    private void configsButton(DrawContext c, int mx, int my) {
        boolean hv = hov(mx, my, cfgX, cfgY, cfgW, BAR_H);
        float he = an("cfgbtn", hv || cfgOpen);
        UI.shadow(c, cfgX, cfgY, cfgW, BAR_H, 7, 3, 36);
        UI.rrectGrad(c, cfgX, cfgY, cfgW, BAR_H, 7, mix(0xCC2C3746, 0xE03A4659, he), mix(0xCC202935, 0xE02B3545, he));
        UI.outline(c, cfgX, cfgY, cfgW, BAR_H, 7, cfgOpen ? UI.accent(170) : 0x30FFFFFF);
        UI.bmp(c, CFG_ICON, cfgX + 10, cfgY + (BAR_H - CFG_ICON.length) / 2, 0xFFE6EDF5);
        UI.text(c, "Configs", cfgX + 26, cfgY + 7, 0xFFFFFFFF, false);
        if (cfgOpen) UI.bmp(c, CHEV_D, cfgX + cfgW - 16, cfgY + 9, 0xFFFFFFFF);
        else UI.bmp(c, CHEV_D, cfgX + cfgW - 16, cfgY + 9, 0xFFAAB4C0);
        add(cfgX, cfgY, cfgW, BAR_H).left = () -> {
            cfgOpen = !cfgOpen;
            if (cfgOpen) refreshCfg();
        };
    }

    private void refreshCfg() {
        cfgNames = new ArrayList<>(ConfigManager.list());
    }

    private void popupItem(DrawContext c, int x, int y, int w, String label, int mx, int my, Runnable left, Runnable right) {
        boolean hv = hov(mx, my, x, y, w, 20);
        float he = an(List.of("pop", label), hv);
        UI.rrect(c, x + 4, y + 1, w - 8, 18, 5, mix(0x00FFFFFF, 0x1CFFFFFF, he));
        UI.text(c, label, x + 12, y + 6, mix(0xFFC3CCD6, 0xFFFFFFFF, he), false);
        Row r = add(x + 4, y, w - 8, 20);
        r.left = left;
        r.right = right;
    }

    private void drawPopup(DrawContext c, int mx, int my) {
        int x = popX, y = popY, w = POP_W, h = popH;
        clip0 = Integer.MIN_VALUE;
        clip1 = Integer.MAX_VALUE;
        blockHover = false;
        UI.shadow(c, x, y, w, h, 8, 4, 56);
        UI.rrectGrad(c, x, y, w, h, 8, 0xF8364252, 0xF82B3543);
        UI.outline(c, x, y, w, h, 8, 0x38FFFFFF);
        add(x, y, w, h); // swallows clicks so nothing underneath reacts

        int yy = y + 6;
        popupItem(c, x, yy, w, "Save current as new config", mx, my, () -> {
            int i = 1;
            while (cfgNames.contains("config" + i)) i++;
            ConfigManager.saveNamed("config" + i);
            status("Saved as config" + i);
            refreshCfg();
        }, null);
        yy += 20;
        popupItem(c, x, yy, w, "Copy share code", mx, my, () -> {
            String code = ConfigManager.export();
            client.keyboard.setClipboard(code);
            status("Share code copied (" + code.length() + " chars)");
        }, null);
        yy += 20;
        popupItem(c, x, yy, w, "Paste share code", mx, my, () ->
                status(ConfigManager.importCode(client.keyboard.getClipboard()) ? "Config imported" : "Clipboard does not hold a valid code"), null);
        yy += 20;
        popupItem(c, x, yy, w, "Reset everything", mx, my, () -> {
            ConfigManager.resetAll();
            status("All settings reset");
        }, null);
        yy += 20 + 6;
        UI.rect(c, x + 10, yy - 3, w - 20, 1, 0x1CFFFFFF);
        stext(c, "SAVED  (LMB load, RMB delete)", x + 12, yy + 1, 0xFF7C8794, 0.8f);
        yy += 14;
        if (cfgNames.isEmpty()) stext(c, "none yet", x + 12, yy + 4, 0xFF6F7885, SC);
        for (String nm : new ArrayList<>(cfgNames)) {
            popupItem(c, x, yy, w, nm, mx, my,
                    () -> status(ConfigManager.loadNamed(nm) ? "Loaded " + nm : "Could not load " + nm),
                    () -> {
                        status(ConfigManager.deleteNamed(nm) ? "Deleted " + nm : "Could not delete " + nm);
                        refreshCfg();
                    });
            yy += 20;
        }
    }

    private void resetScroll() {
        for (Panel p : PANELS) {
            p.scroll = 0;
            p.target = 0;
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mxr, double myr, int btn) {
        double mx = mxr / scale, my = myr / scale;
        if (cfgOpen && !over((int) mx, (int) my, popX, popY, POP_W, popH) && !over((int) mx, (int) my, cfgX, cfgY, cfgW, BAR_H)) {
            cfgOpen = false;
        }
        for (int i = rows.size() - 1; i >= 0; i--) {
            Row r = rows.get(i);
            if (!r.hit(mx, my)) continue;
            if (btn == 0) {
                if (r.drag != null) {
                    dragging = r;
                    r.drag.accept(mx);
                }
                if (r.left != null) r.left.run();
            } else if (btn == 1) {
                if (r.right != null) r.right.run();
            } else if (btn == 2) {
                if (r.mid != null) r.mid.run();
            }
            return true;
        }
        return super.mouseClicked(mxr, myr, btn);
    }

    @Override
    public boolean mouseDragged(double mxr, double myr, int btn, double dx, double dy) {
        if (btn == 0) {
            if (dragging != null) {
                dragging.drag.accept(mxr / scale);
                return true;
            }
            if (dragPanel != null) {
                dragPanel.ox += dx / scale;
                dragPanel.oy += dy / scale;
                return true;
            }
        }
        return super.mouseDragged(mxr, myr, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        dragging = null;
        dragPanel = null;
        return super.mouseReleased(mx, my, btn);
    }

    private boolean shiftDown() {
        return client != null && GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS;
    }

    @Override
    public boolean mouseScrolled(double mxr, double myr, double h, double v) {
        double mx = mxr / scale, my = myr / scale;
        if (cfgOpen && over((int) mx, (int) my, popX, popY, POP_W, popH)) return true;
        if (shiftDown()) { // shift + wheel over a slider = fine tune the value
            for (Row r : rows) {
                if (r.wheel != null && r.hit(mx, my)) {
                    r.wheel.accept(v);
                    return true;
                }
            }
        }
        for (Panel p : PANELS) {
            if (p.w > 0 && mx >= p.x && mx < p.x + p.w && my >= p.y && my < p.y + p.h) {
                p.target -= v * 26;
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (binding != null || System.currentTimeMillis() < ignoreCharUntil) return true;
        if (chr >= 32 && chr != 127 && query.length() < 24) {
            query += chr;
            resetScroll();
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (binding != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                status("Binding cancelled");
            } else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
                binding.key = -1;
                status("Bind cleared for " + binding.name);
            } else if (key != GLFW.GLFW_KEY_UNKNOWN) {
                binding.key = key;
                status(binding.name + " bound to " + Binds.keyName(key));
            } else {
                return true;
            }
            binding = null;
            ignoreCharUntil = System.currentTimeMillis() + 80;
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            resetScroll();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (cfgOpen) { cfgOpen = false; return true; }
            if (!query.isEmpty()) { query = ""; resetScroll(); return true; }
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void close() {
        ConfigManager.saveCurrent();
        super.close();
    }
}
