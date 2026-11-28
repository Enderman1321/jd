package pl.visualsy.plus.core;

import net.minecraft.client.MinecraftClient;

/** Settings for the ClickGUI itself (always "enabled"). */
public class GuiSettings extends Module {
    private static final double[] HUES = {262, 200, 20, 150, 350, 45, 203};
    private static final double[] SATS = {100, 100, 100, 100, 100, 100, 58};

    public final Setting font = mode("font", "GUI font", 0,
            "Default", "Uniform", "Alt (galactic)", "Illager", "Custom (resource pack)");
    public final Setting theme = mode("theme", "Colour theme", 0,
            "Custom", "Purple", "Ocean", "Sunset", "Mint", "Crimson", "Gold", "Ice", "Rainbow");
    public final ColorSet accent = color("accent", "Accent", 203, 58);

    private int lastTheme = -1;

    public GuiSettings() {
        super("gui", "GUI", "ClickGUI font, theme and accent colour.", Category.SETTINGS);
        enabled = true;
    }

    /** A theme is applied once when selected; the accent sliders still work afterwards. */
    @Override
    public void onTick(MinecraftClient mc) {
        int m = theme.mode;
        if (m == lastTheme) return;
        lastTheme = m;
        if (m == 0) return;
        accent.sat.n = m <= SATS.length ? SATS[m - 1] : 100;
        accent.rainbow.b = m == HUES.length + 1;
        if (m <= HUES.length) accent.hue.n = HUES[m - 1];
    }
}
