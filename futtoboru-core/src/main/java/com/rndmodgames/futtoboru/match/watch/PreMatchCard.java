package com.rndmodgames.futtoboru.match.watch;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * F-21: the newspaper card shown over the pitch before kick-off: competition, ground, gate, state of the ground and
 * both elevens. View only; sizes and colours come from {@link UiTheme} tokens.
 */
final class PreMatchCard extends VisTable {

    PreMatchCard(String competition, String ground, String gate, String weather, String home, String away,
            String[] homeEleven, String[] awayEleven) {
        setBackground(VisUI.getSkin().newDrawable("white", UiTheme.color("ticker.paper")));
        pad(UiTheme.space("md"));
        add(rule()).colspan(2).growX().height(UiTheme.size("ticker.rule.heavy")).row();
        if (competition != null) {
            add(label(competition, "heading", "ticker.ink")).colspan(2).center().padTop(UiTheme.space("xs")).row();
        }
        add(label(ground == null ? "" : ground, "subheading", "ticker.ink")).colspan(2).center().row();
        add(label(gate + "  -  " + weather, "body", "ticker.ink.soft")).colspan(2).center()
                .padBottom(UiTheme.space("xs")).row();
        add(rule()).colspan(2).growX().height(UiTheme.size("ticker.rule")).padBottom(UiTheme.space("xs")).row();
        add(label(home, "subheading", "ticker.goal")).center().width(UiTheme.size("ticker.w") * 0.5f);
        add(label(away, "subheading", "ticker.goal")).center().width(UiTheme.size("ticker.w") * 0.5f).row();
        for (int i = 0; i < 11; i++) {
            add(label(name(homeEleven, i), "body", "ticker.ink")).center();
            add(label(name(awayEleven, i), "body", "ticker.ink")).center().row();
        }
        add(rule()).colspan(2).growX().height(UiTheme.size("ticker.rule.heavy")).padTop(UiTheme.space("xs")).row();
        pack();
    }

    private static String name(String[] eleven, int i) {
        return eleven != null && i < eleven.length && eleven[i] != null ? eleven[i] : "";
    }

    private static VisLabel label(String text, String font, String colour) {
        VisLabel l = new WrapLabel(text);
        l.setFontScale(UiTheme.fontScale(font));
        l.setColor(UiTheme.color(colour));
        l.setAlignment(Align.center);
        return l;
    }

    private static Image rule() {
        return new Image(VisUI.getSkin().newDrawable("white", UiTheme.color("ticker.ink")));
    }
}
