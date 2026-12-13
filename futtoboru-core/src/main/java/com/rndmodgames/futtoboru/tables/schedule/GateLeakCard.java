package com.rndmodgames.futtoboru.tables.schedule;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.grounds.GateLeakage;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GRD-02: the gate and the gatemen on the Schedule screen, under the gate book: why some of the gate goes missing
 * (the ground, the gatemen as word and stars, a watch) and the two cheap committee choices, change the gatemen or
 * watch the gate. Turnstiles are a ground work on the Committee screen. {@code refresh} redraws the screen.
 */
final class GateLeakCard {

    private GateLeakCard() {
    }

    static VisTable build(SaveGame save, Club club, ShellSkin skin, RandomSource random, Runnable refresh) {
        VisTable card = MonthView.card("gate_leak_title", skin);
        if (save == null || club == null || club.getCommittee() == null) {
            return card;
        }
        VisLabel why = small(GateLeakage.gateLine(club, random), "text.secondary");
        why.setName("gate-leak");
        // FILLER-MARK: every leakage number in GateLeakage is a gameplay guess (D30), no record of the share survives
        com.rndmodgames.futtoboru.ui.FillerMark.source(why, com.rndmodgames.futtoboru.system.data.Provenance.GUESS,
                java.util.List.of());
        card.add(why).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs")).row();
        String changeWhy = GateLeakage.changeWhyNot(club, save.getGameDate());
        VisTextButton change = new VisTextButton(LanguageModLoader.format("gatemen_change",
                Money.format(Shortlists.pounds(GateLeakage.CHANGE_PENCE))));
        change.setName("gatemen-change");
        change.setDisabled(refresh == null || changeWhy != null);
        if (changeWhy != null) {
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(change, changeWhy); // HELP-CTX-02: the reason itself
        }
        change.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (!change.isDisabled() && GateLeakage.change(club, save.getGameDate(), random)) {
                    refresh.run();
                }
            }
        });
        boolean watched = GateLeakage.watched(club);
        VisTextButton watch = new VisTextButton(watched ? LanguageModLoader.getValue("gatemen_unwatch")
                : LanguageModLoader.format("gatemen_watch", Money.format(Shortlists.pounds(GateLeakage.WATCH_PENCE))));
        watch.setName("gatemen-watch");
        watch.setDisabled(refresh == null);
        watch.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (!watch.isDisabled()) {
                    GateLeakage.setWatched(club, !watched);
                    refresh.run();
                }
            }
        });
        // UI-SCHED: the two gate choices stack, one per row; side by side they forced the card past the panel edge
        card.add(change).left().padBottom(UiTheme.space("xs")).row();
        card.add(watch).left().padBottom(UiTheme.space("xs")).row();
        if (changeWhy != null) {
            card.add(small(LanguageModLoader.getValue(changeWhy), "text.muted")).growX()
                    .minWidth(UiTheme.space("none")).row();
        }
        return card;
    }

    /** @return the book's "paid v counted" line for a played home gate of the club, or null */
    static String rowLine(Club club, GateBook.Row row) {
        if (club == null || row == null || !row.played() || !row.home() || row.matchId() == null) {
            return null;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && row.matchId().equals(m.getId())) {
                return GateLeakage.rowLine(m);
            }
        }
        return null;
    }

    private static VisLabel small(String text, String colour) {
        VisLabel label = new WrapLabel(text, UiTheme.style("label.small"));
        label.setWrap(true);
        label.setColor(UiTheme.color(colour));
        return label;
    }
}
