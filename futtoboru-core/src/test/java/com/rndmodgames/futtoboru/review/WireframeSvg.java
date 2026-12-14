package com.rndmodgames.futtoboru.review;

import java.util.Locale;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;

/**
 * TACUI-SHOT (D95): draws a laid-out scene2d stage as an SVG wireframe, with no GL: every visible actor's bounds, every
 * label's text where the glyph layout put it, buttons (checked ones filled), scroll panes as clipped dashed frames, and
 * unknown widgets (the board's pitch...) as a named dashed box. The SVG's viewBox is the stage's world (so a window at UI
 * scale 2 shows the same layout twice as large); {@code title} on each box says its class and name. Test-side tool for
 * review pictures, never used by the game.
 */
public final class WireframeSvg {

    /** an actor named with this prefix is drawn as a sheet of paper (the watch screen's pop-outs) */
    public static final String PAPER = "paper";

    private final StringBuilder out = new StringBuilder();
    private final float worldH;
    private int clips;

    private WireframeSvg(float worldH) {
        this.worldH = worldH;
    }

    /** the stage as an SVG document drawn {@code pixelW x pixelH} (the window), over a dim backdrop of the page colour */
    public static String of(Stage stage, int pixelW, int pixelH, String background) {
        float w = stage.getWidth();
        float h = stage.getHeight();
        WireframeSvg svg = new WireframeSvg(h);
        svg.out.append(String.format(Locale.ROOT,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %s %s\" "
                        + "font-family=\"Verdana, Arial, sans-serif\">\n<rect width=\"%s\" height=\"%s\" fill=\"%s\"/>\n",
                pixelW, pixelH, n(w), n(h), n(w), n(h), background));
        svg.draw(stage.getRoot());
        svg.out.append("</svg>\n");
        return svg.out.toString();
    }

    private static String n(float v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String css(Color c) {
        return String.format(Locale.ROOT, "rgb(%d,%d,%d)", Math.round(c.r * 255), Math.round(c.g * 255),
                Math.round(c.b * 255));
    }

    /** left, top (svg, y down), width, height of an actor in stage units */
    private float[] box(Actor a) {
        Vector2 low = a.localToStageCoordinates(new Vector2(0, 0));
        return new float[] { low.x, worldH - low.y - a.getHeight(), a.getWidth(), a.getHeight() };
    }

    private String label(Actor a) {
        String name = a.getName() == null ? "" : " #" + a.getName();
        return esc(a.getClass().getSimpleName() + name);
    }

    private void draw(Actor a) {
        if (!a.isVisible()) {
            return;
        }
        if (a instanceof Label l) {
            drawLabel(l);
            return;
        }
        boolean visibleBox = a.getWidth() > 0 && a.getHeight() > 0 && a != a.getStage().getRoot();
        float[] b = box(a);
        if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.SelectBox<?> pick && visibleBox) {
            Object chosen = pick.getSelected();
            box(b, "#2c3440", "#8895a8", a);
            text(b[0] + 3, b[1] + b[3] / 2 + 3, 8f, "rgb(235,235,235)", chosen == null ? "" : chosen.toString(),
                    Math.max(1f, b[2] - 14));
            text(b[0] + b[2] - 9, b[1] + b[3] / 2 + 3, 7f, "rgb(235,235,235)", "v", 5);
            return;
        }
        if (a instanceof com.kotcrab.vis.ui.widget.VisTextField field && visibleBox) {
            box(b, "#2c3440", "#8895a8", a);
            text(b[0] + 3, b[1] + b[3] / 2 + 3, 8f, "rgb(235,235,235)", field.getText(), Math.max(1f, b[2] - 6));
            return;
        }
        if (a.getName() != null && a.getName().startsWith("tactic-disc") && visibleBox) {
            float r = Math.min(b[2], b[3]) / 2f;
            out.append(String.format(Locale.ROOT,
                    "<circle cx=\"%s\" cy=\"%s\" r=\"%s\" fill=\"#d8b84a\" stroke=\"#fff\" stroke-width=\"1\">"
                            + "<title>%s</title></circle>\n",
                    n(b[0] + b[2] / 2), n(b[1] + b[3] / 2), n(Math.max(2f, r)), label(a)));
            return;
        }
        if (a instanceof ScrollPane pane && visibleBox) {
            out.append(String.format(Locale.ROOT,
                    "<rect x=\"%s\" y=\"%s\" width=\"%s\" height=\"%s\" fill=\"none\" stroke=\"#7a8\" "
                            + "stroke-dasharray=\"6 3\"><title>%s</title></rect>\n",
                    n(b[0]), n(b[1]), n(b[2]), n(b[3]), label(a)));
            String id = "c" + (clips++);
            out.append(String.format(Locale.ROOT,
                    "<clipPath id=\"%s\"><rect x=\"%s\" y=\"%s\" width=\"%s\" height=\"%s\"/></clipPath><g clip-path=\"url(#%s)\">\n",
                    id, n(b[0]), n(b[1]), n(b[2]), n(b[3]), id));
            for (Actor c : pane.getChildren()) {
                draw(c);
            }
            out.append("</g>\n");
            return;
        }
        if (a instanceof Button btn && visibleBox) {
            String fill = btn.isChecked() ? "#5d83b8" : "#3d4756";
            String stroke = btn.isDisabled() ? "#777" : (btn.isChecked() ? "#bcd" : "#8895a8");
            out.append(String.format(Locale.ROOT,
                    "<rect x=\"%s\" y=\"%s\" width=\"%s\" height=\"%s\" rx=\"3\" fill=\"%s\" stroke=\"%s\" "
                            + "stroke-width=\"%s\"%s><title>%s%s</title></rect>\n",
                    n(b[0]), n(b[1]), n(b[2]), n(b[3]), fill, stroke, btn.isChecked() ? "1.6" : "1",
                    btn.isDisabled() ? " opacity=\"0.55\"" : "", label(a),
                    a instanceof TextButton t ? " '" + esc(t.getText().toString()) + "'" : ""));
        } else if (a instanceof Group g) {
            boolean backed = g instanceof Table t && t.getBackground() != null && visibleBox;
            if (backed) {
                out.append(String.format(Locale.ROOT,
                        "<rect x=\"%s\" y=\"%s\" width=\"%s\" height=\"%s\" fill=\"%s\" "
                                + "stroke=\"#999\" stroke-width=\"0.6\"><title>%s</title></rect>\n",
                        n(b[0]), n(b[1]), n(b[2]), n(b[3]),
                        a.getName() != null && a.getName().startsWith(PAPER) ? "#e9e2c8" : "rgba(255,255,255,0.10)",
                        label(a)));
            }
            if (g.getChildren().size == 0 && visibleBox && !backed) {
                leaf(a, b);
            }
        } else if (visibleBox) {
            leaf(a, b);
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                draw(c);
            }
        }
    }

    private void box(float[] b, String fill, String stroke, Actor a) {
        out.append(String.format(Locale.ROOT,
                "<rect x=\"%s\" y=\"%s\" width=\"%s\" height=\"%s\" rx=\"2\" fill=\"%s\" stroke=\"%s\" "
                        + "stroke-width=\"0.8\"><title>%s</title></rect>\n",
                n(b[0]), n(b[1]), n(b[2]), n(b[3]), fill, stroke, label(a)));
    }

    private void text(float x, float y, float size, String fill, String text, float length) {
        if (text == null || text.isBlank()) {
            return;
        }
        out.append(String.format(Locale.ROOT,
                "<text x=\"%s\" y=\"%s\" font-size=\"%s\" fill=\"%s\" textLength=\"%s\" "
                        + "lengthAdjust=\"spacingAndGlyphs\">%s</text>\n",
                n(x), n(y), n(size), fill, n(Math.min(length, text.length() * size * 0.6f)), esc(text)));
    }

    private void leaf(Actor a, float[] b) {
        out.append(String.format(Locale.ROOT,
                "<rect x=\"%s\" y=\"%s\" width=\"%s\" height=\"%s\" fill=\"rgba(120,160,120,0.12)\" stroke=\"#8a8\" "
                        + "stroke-width=\"0.6\" stroke-dasharray=\"3 2\"><title>%s</title></rect>\n",
                n(b[0]), n(b[1]), n(b[2]), n(b[3]), label(a)));
        if (b[2] > 40 && b[3] > 14) {
            out.append(String.format(Locale.ROOT,
                    "<text x=\"%s\" y=\"%s\" font-size=\"7\" fill=\"#6a8a6a\">%s</text>\n", n(b[0] + 2), n(b[1] + 8),
                    label(a)));
        }
    }

    /** the label's text where its glyph layout puts it (alignment as Label.layout does), one SVG text per run */
    private void drawLabel(Label l) {
        if (l.getText().length() == 0 || l.getWidth() <= 0) {
            return;
        }
        GlyphLayout layout = l.getGlyphLayout();
        BitmapFont font = l.getStyle().font;
        float sy = l.getFontScaleY();
        float cap = font.getData().capHeight * sy;
        float lineH = font.getData().lineHeight * sy;
        float[] b = box(l);
        int align = l.getLabelAlign();
        float x0 = 0f; // the glyph runs are already placed by the label's own alignment
        float top = (align & Align.top) != 0 ? 0 : (align & Align.bottom) != 0 ? l.getHeight() - layout.height
                : (l.getHeight() - layout.height) / 2f;
        Color c = new Color(l.getColor()).mul(l.getStyle().fontColor == null ? Color.WHITE : l.getStyle().fontColor);
        float fontPx = Math.max(3f, Math.abs(cap) / 0.716f);
        float firstY = layout.runs.size > 0 ? layout.runs.get(0).y : 0;
        for (GlyphLayout.GlyphRun run : layout.runs) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < run.glyphs.size; i++) {
                s.append((char) run.glyphs.get(i).id);
            }
            String text = s.toString().stripTrailing();
            if (text.isEmpty()) {
                continue;
            }
            float baseline = b[1] + top + Math.abs(cap) + Math.abs(firstY - run.y);
            out.append(String.format(Locale.ROOT,
                    "<text x=\"%s\" y=\"%s\" font-size=\"%s\" fill=\"%s\" textLength=\"%s\" "
                            + "lengthAdjust=\"spacingAndGlyphs\" xml:space=\"preserve\">%s</text>\n",
                    n(b[0] + x0 + run.x), n(baseline), n(fontPx), css(c), n(Math.max(1f, run.width)), esc(text)));
        }
        if (lineH <= 0) {
            out.append("<!-- zero line height -->\n");
        }
    }
}
