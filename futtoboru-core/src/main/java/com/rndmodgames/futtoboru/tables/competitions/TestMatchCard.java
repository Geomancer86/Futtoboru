package com.rndmodgames.futtoboru.tables.competitions;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.season.TestMatchReport;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LG-1892g: the test-match card (the ties of the First and Second Division, their ground, days, results, replays and,
 * once decided, what the tie means), drawn from {@link TestMatchReport}. Words only from the bundles.
 */
public final class TestMatchCard {

    private TestMatchCard() {
    }

    /** @return the card for a series */
    public static VisTable build(TestMatchReport.Series series) {
        VisTable card = new VisTable(true);
        card.top().left();
        card.add(CompetitionUi.heading(LanguageModLoader.format("test_card_title", series.season()))).growX().left().row();
        card.add(wrapped(LanguageModLoader.format("test_card_text", series.firstDivision().getName(),
                series.secondDivision().getName()), "text.secondary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
        for (TestMatchReport.Tie tie : series.ties()) {
            card.add(wrapped(LanguageModLoader.format("test_card_tie", tie.first(), tie.tie().getFirstPlace(),
                    series.firstDivision().getName(), tie.second(), tie.tie().getSecondPlace(),
                    series.secondDivision().getName(), tie.ground()), "text.primary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                    .padTop(UiTheme.space("sm")).row();
            for (TestMatchReport.Game g : tie.games()) {
                String line = g.played() ? LanguageModLoader.format("test_card_game_played", g.when(), g.score())
                        : LanguageModLoader.format("test_card_game_next", g.when());
                if (g.replay()) {
                    line = LanguageModLoader.getValue("test_card_replay") + ", " + line;
                }
                card.add(wrapped(line, "text.secondary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("md")).row();
            }
            if (tie.meaning() != null) {
                card.add(wrapped(tie.meaning(), "state.winner")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("md")).row();
            }
        }
        if (series.applied()) {
            card.add(wrapped(LanguageModLoader.getValue("test_card_applied"), "text.muted")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                    .padTop(UiTheme.space("xs")).row();
        }
        return card;
    }

    private static VisLabel wrapped(String text, String colour) {
        VisLabel label = new WrapLabel(text);
        label.setWrap(true);
        label.setColor(UiTheme.color(colour));
        return label;
    }
}
