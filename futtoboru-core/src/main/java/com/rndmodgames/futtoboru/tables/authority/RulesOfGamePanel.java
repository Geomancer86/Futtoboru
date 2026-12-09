package com.rndmodgames.futtoboru.tables.authority;

import java.util.List;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.era.RulesOfGame;
import com.rndmodgames.futtoboru.engine.era.RulesOfGame.Row;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * W-12: "Rules of the game: when and how", one block per era rule in force or pending: its name, when it came in or is
 * expected, how (a historical date, a vote with its body and count, custom, a technology floor, a Sandbox pick) and,
 * for a pending Living History law, the pressure toward it in words. Read only; the Sandbox picks are edited in
 * {@link RuleBookPanel}, never here.
 */
public final class RulesOfGamePanel extends VisTable {

    public static final String NAME = "authority-rules-of-game";
    public static final String ROW = "rules-row-";

    private final List<Row> rows;

    public RulesOfGamePanel(SaveGame game) {
        super(false);
        this.rows = RulesOfGame.of(game);
        setName(NAME);
        top().left();
        defaults().left();
        build();
    }

    /** the rows shown, for the headless tests */
    public List<Row> rows() {
        return rows;
    }

    private void build() {
        ShellSkin skin = ShellSkin.acquire();
        float w = UiTheme.size("newcareer.content.w");
        WrapLabel intro = new WrapLabel(LanguageModLoader.getValue("rules_intro"), skin.smallDimStyle);
        intro.setWrap(true);
        add(intro).width(w).minWidth(WrapLabel.narrowest()).left().padBottom(UiTheme.space("xs")).row();
        if (rows.isEmpty()) {
            add(new WrapLabel(LanguageModLoader.getValue("rules_none"), skin.smallDimStyle)).left().row();
            return;
        }
        for (Row r : rows) {
            VisTable t = new VisTable(false);
            t.setName(ROW + r.eventId());
            t.defaults().left();
            WrapLabel name = new WrapLabel(r.name(), skin.textStyle);
            name.setWrap(true);
            t.add(name).width(w).minWidth(WrapLabel.narrowest()).row();
            line(t, r.when(), skin.smallAccentStyle, w);
            String how = r.howText();
            if (!how.isEmpty()) {
                line(t, how, skin.smallDimStyle, w);
            }
            String pressure = r.pressureText();
            if (r.state() == RulesOfGame.State.PENDING) {
                line(t, pressure.isEmpty() ? LanguageModLoader.getValue("rules_pressure_none") : pressure,
                        skin.smallDimStyle, w);
            }
            add(t).width(w).minWidth(WrapLabel.narrowest()).left().padBottom(UiTheme.space("sm")).row();
        }
    }

    private static void line(VisTable t, String text, com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle style,
            float w) {
        WrapLabel l = new WrapLabel(text, style);
        l.setWrap(true);
        t.add(l).width(w).minWidth(WrapLabel.narrowest()).left().row();
    }
}
