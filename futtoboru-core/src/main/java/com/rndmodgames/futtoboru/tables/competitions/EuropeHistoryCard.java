package com.rndmodgames.futtoboru.tables.competitions;

import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.cup.EuropeHistory;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-12: the Europe history card of the Competitions screen: the club's own European record and trophies first, then
 * the past finals (newest first, {@link #SHOWN} rows). One wrapped line per final, so it fits any width. Widgets only;
 * the rows come from {@link EuropeHistory}.
 */
public final class EuropeHistoryCard {

    public static final String NAME = "europeHistoryCard";
    public static final String RECORD_NAME = "europeHistoryRecord";
    public static final String ROW_PREFIX = "europeHistoryRow-";
    /** the most finals the card lists (placeholder, D30) */
    public static final int SHOWN = 14;

    private EuropeHistoryCard() {
    }

    /**
     * FIX-REV3-ARG (REV3-06): whether the European finals belong on the player's page: his club's country sits in
     * Europe (no club, country or continent known: shown as before)
     */
    public static boolean offeredTo(Club mine) {
        if (mine == null || mine.getCountry() == null || mine.getCountry().getContinent() == null) {
            return true;
        }
        com.rndmodgames.futtoboru.data.Continent c = mine.getCountry().getContinent();
        return "europe".equals(c.getDataId()) || "Europe".equalsIgnoreCase(c.getName());
    }

    /** @return the card, or null when there is nothing to show (no final before today, no European match) */
    public static VisTable build(Club mine, List<EuropeHistory.Row> rows) {
        EuropeHistory.Record rec = EuropeHistory.recordOf(mine, rows);
        if (rows.isEmpty() && rec.played() == 0) {
            return null;
        }
        VisTable card = new VisTable(true);
        card.setName(NAME);
        card.top().left();
        card.add(CompetitionUi.heading(LanguageModLoader.getValue("europe_history_title"))).left().growX().row();
        float wrap = CompetitionUi.PARAGRAPH_WIDTH;
        if (mine != null) {
            VisLabel line = new WrapLabel(recordLine(mine, rec));
            line.setName(RECORD_NAME);
            line.setWrap(true);
            card.add(line).left().width(wrap).minWidth(WrapLabel.narrowest()).row();
            for (EuropeHistory.Row t : rec.titles()) {
                VisLabel honour = new WrapLabel(LanguageModLoader.format("europe_history_honour", t.competition(),
                        t.season()));
                honour.setWrap(true);
                honour.setColor(UiTheme.color("text.heading"));
                card.add(honour).left().width(wrap).minWidth(WrapLabel.narrowest()).row();
            }
        }
        if (rows.isEmpty()) {
            card.add(CompetitionUi.dim(LanguageModLoader.getValue("europe_history_none"))).left().row();
            return card;
        }
        int n = 0;
        for (EuropeHistory.Row r : rows) {
            if (n >= SHOWN) {
                break;
            }
            VisLabel line = new WrapLabel(rowLine(r));
            line.setName(ROW_PREFIX + n);
            line.setWrap(true);
            card.add(line).left().width(wrap).minWidth(WrapLabel.narrowest()).row();
            n++;
        }
        return card;
    }

    /** @return one final as a line: "1964-65 · European Champion Clubs' Cup: Internazionale 1-0 Benfica" */
    public static String rowLine(EuropeHistory.Row r) {
        return LanguageModLoader.format(r.extraTime() ? "europe_history_row_aet" : "europe_history_row", r.season(),
                r.competition(), r.winner(), r.score(), r.runnerUp());
    }

    /** @return the club's record line (a different line before its first European match) */
    public static String recordLine(Club mine, EuropeHistory.Record rec) {
        if (rec.played() == 0) {
            return LanguageModLoader.format("europe_history_record_none", mine.getName());
        }
        return LanguageModLoader.format("europe_history_record", mine.getName(), rec.played(), rec.won(), rec.drawn(),
                rec.lost(), rec.goalsFor(), rec.goalsAgainst(), rec.finals());
    }
}
