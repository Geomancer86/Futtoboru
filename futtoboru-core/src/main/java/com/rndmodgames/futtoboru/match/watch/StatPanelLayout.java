package com.rndmodgames.futtoboru.match.watch;

import java.util.Locale;

/**
 * STAT-WIDGETS: where the watch screen's match-stat panels sit and which are shown. Pure data and arithmetic (no
 * widgets), so it saves, loads and clamps without a screen. A position is a fraction (0..1) of the room the panel has
 * left in the window over the pitch, so it survives a change of window size and of text size; clamping keeps every
 * panel wholly inside that area. Kept in the preferences ("game.stat_panels"), never in the save.
 */
public final class StatPanelLayout {

    /** The panels, in saved order. Never reorder or rename: ids are saved; append only. */
    public enum Panel {
        POSSESSION("watch_panel_possession", false, 0f, 0.04f),
        SHOTS("watch_panel_shots", false, 1f, 0.04f),
        SET_PIECES("watch_panel_set_pieces", false, 0f, 0.40f),
        FOULS("watch_panel_fouls", false, 1f, 0.40f),
        MEN("watch_panel_men", false, 0f, 1f);

        private final String titleKey;
        private final boolean shownByDefault;
        private final float defaultX;
        private final float defaultY;

        Panel(String titleKey, boolean shownByDefault, float defaultX, float defaultY) {
            this.titleKey = titleKey;
            this.shownByDefault = shownByDefault;
            this.defaultX = defaultX;
            this.defaultY = defaultY;
        }

        /** bundle key of the panel's title */
        public String titleKey() {
            return titleKey;
        }

        /** the saved id: {@code possession}, {@code set_pieces} */
        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final int N = Panel.values().length;
    private final boolean[] shown = new boolean[N];
    private final float[] fx = new float[N];
    private final float[] fy = new float[N];

    public StatPanelLayout() {
        reset();
    }

    /** back to the defaults (the "reset layout" control) */
    public void reset() {
        for (Panel p : Panel.values()) {
            shown[p.ordinal()] = p.shownByDefault;
            fx[p.ordinal()] = p.defaultX;
            fy[p.ordinal()] = p.defaultY;
        }
    }

    public boolean isShown(Panel p) {
        return shown[p.ordinal()];
    }

    public void setShown(Panel p, boolean on) {
        shown[p.ordinal()] = on;
    }

    /** the stored fraction across the panel's free width (0 = left edge of the area, 1 = right edge) */
    public float fractionX(Panel p) {
        return fx[p.ordinal()];
    }

    /** the stored fraction down the panel's free height (0 = top of the area) */
    public float fractionY(Panel p) {
        return fy[p.ordinal()];
    }

    /** the panel's left edge in the area, clamped wholly inside it */
    public float x(Panel p, float width, float areaW) {
        return clamp(fx[p.ordinal()]) * Math.max(0f, areaW - width);
    }

    /** the panel's top edge measured down from the top of the area, clamped wholly inside it */
    public float yFromTop(Panel p, float height, float areaH) {
        return clamp(fy[p.ordinal()]) * Math.max(0f, areaH - height);
    }

    /**
     * Records a drag: the panel's left edge at {@code x} and top edge at {@code yFromTop} (area units), clamped so
     * it stays inside the area, whatever the pointer did.
     */
    public void moveTo(Panel p, float x, float yFromTop, float width, float height, float areaW, float areaH) {
        float freeW = Math.max(0f, areaW - width);
        float freeH = Math.max(0f, areaH - height);
        fx[p.ordinal()] = freeW <= 0f ? 0f : clamp(x / freeW);
        fy[p.ordinal()] = freeH <= 0f ? 0f : clamp(yFromTop / freeH);
    }

    private static float clamp(float f) {
        return Float.isNaN(f) ? 0f : Math.max(0f, Math.min(1f, f));
    }

    /** {@code id:1:0.25:0.5;...} (shown flag, fractions) */
    public String encode() {
        StringBuilder sb = new StringBuilder();
        for (Panel p : Panel.values()) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(p.id()).append(':').append(shown[p.ordinal()] ? 1 : 0).append(':')
                    .append(String.format(Locale.ROOT, "%.4f", fx[p.ordinal()])).append(':')
                    .append(String.format(Locale.ROOT, "%.4f", fy[p.ordinal()]));
        }
        return sb.toString();
    }

    /** reads a saved layout; a missing, damaged or unknown part leaves that panel at its default */
    public static StatPanelLayout decode(String saved) {
        StatPanelLayout layout = new StatPanelLayout();
        if (saved == null || saved.isBlank()) {
            return layout;
        }
        for (String part : saved.split(";")) {
            String[] f = part.trim().split(":");
            if (f.length != 4) {
                continue;
            }
            for (Panel p : Panel.values()) {
                if (p.id().equals(f[0])) {
                    try {
                        float x = Float.parseFloat(f[2]);
                        float y = Float.parseFloat(f[3]);
                        layout.shown[p.ordinal()] = "1".equals(f[1]);
                        layout.fx[p.ordinal()] = clamp(x);
                        layout.fy[p.ordinal()] = clamp(y);
                    } catch (NumberFormatException damaged) {
                        // keep the default for this panel
                    }
                }
            }
        }
        return layout;
    }
}
