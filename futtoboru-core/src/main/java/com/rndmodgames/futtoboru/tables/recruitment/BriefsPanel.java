package com.rndmodgames.futtoboru.tables.recruitment;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.SigningBrief;
import com.rndmodgames.futtoboru.engine.recruitment.SigningBriefs;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BRIEF-01 (decision 4): the "Briefs" panel of the Transfers screen: the club's open signing briefs in words (what he
 * asked for, the caps, the deadline, who holds it), a Withdraw button on each, and "File a brief" which opens the
 * {@link BriefForm}. Nothing is worked here: the desk's search and shortlist are BRIEF-02.
 */
public final class BriefsPanel {

    public static final String NAME = "briefs-panel";
    public static final String NEW = "briefs-new";
    public static final String ROW_PREFIX = "briefs-row-";
    public static final String WITHDRAW_PREFIX = "briefs-withdraw-";

    private BriefsPanel() {
    }

    /** @return the panel for the club; {@code refresh} redraws the screen after a brief is filed or withdrawn */
    public static VisTable panel(SaveGame save, Club club, Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(NAME);
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("brief_panel_title"));
        title.setColor(UiTheme.color("text.heading"));
        t.add(title).left().colspan(2).growX().row();
        List<SigningBrief> open = SigningBriefs.open(save, club);
        if (open.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("brief_panel_none"));
            none.setWrap(true);
            none.setColor(UiTheme.color("text.secondary"));
            t.add(none).left().colspan(2).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        for (SigningBrief b : open) {
            VisLabel line = new WrapLabel(SigningBriefs.summary(save, club, b));
            line.setName(ROW_PREFIX + b.getId());
            line.setWrap(true);
            t.add(line).left().width(UiTheme.size("col.xwide") + UiTheme.size("col.wide"))
                    .minWidth(WrapLabel.narrowest());
            VisTextButton withdraw = new VisTextButton(LanguageModLoader.getValue("brief_panel_withdraw"));
            withdraw.setName(WITHDRAW_PREFIX + b.getId());
            withdraw.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    SigningBriefs.withdraw(save, b.getId());
                    refresh.run();
                }
            });
            t.add(withdraw).right().row();
        }
        VisTextButton file = new VisTextButton(LanguageModLoader.getValue("brief_panel_new"));
        file.setName(NEW);
        file.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                BriefForm.open(file.getStage(), save, club, refresh);
            }
        });
        t.add(file).left().colspan(2).row();
        return t;
    }
}
