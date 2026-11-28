package pl.visualsy.plus.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Key binds for modules (set them in the ClickGUI by clicking the key box on a module card). */
public final class Binds {
    private Binds() {}

    private static final Set<Module> down = new HashSet<>();

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.currentScreen != null) {
            down.clear();
            return;
        }
        long h = mc.getWindow().getHandle();
        for (Module m : Modules.ALL) {
            if (m.key < 0 || m == Modules.gui) continue;
            boolean now = InputUtil.isKeyPressed(h, m.key);
            if (now) {
                if (down.add(m)) {
                    m.toggle();
                    mc.player.sendMessage(Text.literal(m.name + "  ")
                            .append(Text.literal(m.enabled ? "ON" : "OFF").formatted(m.enabled ? Formatting.GREEN : Formatting.RED)), true);
                }
            } else {
                down.remove(m);
            }
        }
    }

    /** Short label for a key: "-" when unbound, otherwise at most 4 upper-case characters. */
    public static String keyName(int key) {
        if (key < 0) return "-";
        String s;
        try {
            s = InputUtil.fromKeyCode(key, 0).getLocalizedText().getString();
        } catch (Exception e) {
            return "?";
        }
        s = s.toUpperCase(Locale.ROOT)
                .replace("RIGHT ", "R").replace("LEFT ", "L")
                .replace("KEYPAD ", "N").replace("CONTROL", "CTL")
                .replace("SHIFT", "SHF").replace("BACKSPACE", "BKSP")
                .replace("SPACE", "SPC").replace(" ", "");
        return s.length() > 4 ? s.substring(0, 4) : s;
    }
}
