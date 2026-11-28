package pl.visualsy.plus.hud;

import net.minecraft.client.gui.DrawContext;
import pl.visualsy.plus.core.Binds;
import pl.visualsy.plus.core.Module;
import pl.visualsy.plus.core.Modules;
import pl.visualsy.plus.core.Setting;
import pl.visualsy.plus.core.UI;

import java.util.ArrayList;
import java.util.List;

/** Panel listing the modules that have a key bound (bind them in the ClickGUI: click the key box on a module card). */
public class HotKeys extends HudModule {
    private final Setting title = bool("title", "Title", true);
    private final Setting onlyOn = bool("onlyon", "Only enabled", false);
    private final Setting pills = bool("pills", "Row backgrounds", true);

    public HotKeys() {
        super("hotkeys", "Hot Keys", "Modules you bound to a key (click the key box in the ClickGUI).", 10000, 300);
        w = 90;
        h = 20;
    }

    @Override
    public void draw(DrawContext c, float td) {
        List<Module> list = new ArrayList<>();
        for (Module m : Modules.ALL) {
            if (m.key >= 0 && m != Modules.gui && (!onlyOn.b || m.enabled)) list.add(m);
        }
        boolean empty = list.isEmpty();
        int n = empty ? 1 : list.size();

        int lw = 0, rw = 0;
        String[] left = new String[n], right = new String[n];
        for (int i = 0; i < n; i++) {
            left[i] = empty ? "No binds yet" : list.get(i).name;
            right[i] = empty ? "" : "[" + Binds.keyName(list.get(i).key) + "]";
            lw = Math.max(lw, UI.w(left[i]));
            rw = Math.max(rw, UI.w(right[i]));
        }

        int top = title.b ? 17 : 0, rowH = 13;
        w = 16 + lw + (rw > 0 ? 12 + rw : 0);
        if (title.b) w = Math.max(w, UI.w("Hot Keys") + 24);
        h = 8 + top + n * rowH - 2;
        Modules.style.panel(c, x, y, w, h);
        if (title.b) Modules.style.title(c, "Hot Keys", x, y + 4, w);

        for (int i = 0; i < n; i++) {
            int ly = y + 5 + top + i * rowH;
            boolean on = !empty && list.get(i).enabled;
            if (pills.b) UI.rrect(c, x + 4, ly - 1, w - 8, 12, 4, on ? UI.accent(38) : 0x1CFFFFFF);
            Modules.style.text(c, left[i], x + 8, ly + 1, empty ? 0xFF8A94A0 : on ? 0xFFFFFFFF : 0xFFB4BCC7);
            if (rw > 0) Modules.style.text(c, right[i], x + w - 8 - UI.w(right[i]), ly + 1, on ? UI.accent(255) : 0xFF7C8794);
        }
    }
}
