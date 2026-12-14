package com.rndmodgames.futtoboru.tables.main;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.SeasonVerdict;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.season.SeasonVerdicts;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WK-04: the manager's season-end card on Home: the aims against the outcome (a word and stars each), the money of the
 * year, three men of the year and the board's verdict with its why. The same sections as the letter
 * ({@link SeasonVerdicts#sections}); the manager rung only.
 */
public final class SeasonVerdictCard extends VisTable {

    public static final String NAME = "season-verdict-card";

    public SeasonVerdictCard(Club club, SeasonVerdict verdict) {
        setName(NAME);
        pad(UiTheme.space("md"));
        top().left();
        VisLabel title = new WrapLabel(LanguageModLoader.format("wk04_card_title", Season.shown(verdict.getSeasonYear())));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setColor(UiTheme.color("text.heading"));
        add(title).left().growX();
        row();
        addSeparator();
        for (SeasonVerdicts.Section s : SeasonVerdicts.sections(club, verdict)) {
            VisLabel head = new WrapLabel(s.head());
            head.setColor(UiTheme.color("text.heading"));
            add(head).left().growX().padTop(UiTheme.space("sm"));
            row();
            for (String line : s.lines()) {
                VisLabel l = new WrapLabel(line);
                l.setColor(UiTheme.color("text.primary"));
                add(l).left().growX().padBottom(UiTheme.space("xxs"));
                row();
            }
        }
    }

    /**
     * @return the verdict the card shows: the club's last, from the season just judged until the new season's first
     *         match is played; null for any other
     */
    public static SeasonVerdict shown(Club club, ClubCommittee c) {
        SeasonVerdict v = c == null ? null : c.getVerdict();
        if (v == null || c.getSeasonYear() == null || club == null) {
            return null;
        }
        if (v.getSeasonYear() == c.getSeasonYear()) {
            return v;
        }
        boolean next = v.getSeasonYear() + 1 == c.getSeasonYear();
        return next && (club.getMatchesPlayed() == null || club.getMatchesPlayed() == 0) ? v : null;
    }
}
