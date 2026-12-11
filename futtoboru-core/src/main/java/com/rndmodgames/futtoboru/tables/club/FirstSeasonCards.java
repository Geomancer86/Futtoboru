package com.rndmodgames.futtoboru.tables.club;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.GameSession;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.LeagueTableData;
import com.rndmodgames.futtoboru.ui.CardFlow;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RES-03c: the History page of a club in its first season (no finished season on record yet): the club's own record
 * so far, its founding and ground facts, this season's results to date, the honours (none yet) and what the game's
 * history data says of the club, as cards in a {@link CardFlow} that uses the width of a 1080p screen.
 */
public final class FirstSeasonCards {

    /** widget names (headless tests find the cards by them) */
    public static final String RECORD = "history_first_record", FACTS = "history_first_facts",
            RESULTS = "history_first_results", HONOURS = "history_first_honours";

    private static final int RESULTS_SHOWN = 8;

    private FirstSeasonCards() {
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** @return the cards of {@code club}'s first season, or null when there is no club */
    public static CardFlow build(GameSession session, Club club, MainMenuManager menu) {
        SaveGame save = session.getGame();
        if (club == null || save == null) {
            return null;
        }
        java.time.LocalDate today = save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
        CardFlow flow = new CardFlow(UiTheme.space("md"));
        flow.with(record(save, club));
        VisTable facts = Cards.card();
        facts.setName(FACTS);
        Cards.sectionKey(facts, "history_first_facts_heading", 2);
        ClubFacts.clubFacts(facts, club, today);
        flow.with(facts);
        VisTable ground = ClubFacts.stadiumCard(club, club, session.database().getGameData(), today);
        if (ground != null) {
            flow.with(ground);
        }
        flow.with(results(save, club));
        flow.with(honours());
        VisTable about = ClubHistoryPanel.build(club, session, menu);
        if (about != null) {
            VisTable card = Cards.card();
            card.add(about).left().top();
            flow.with(card);
        }
        return flow;
    }

    /** the club's league row so far: place, played, won/drawn/lost, goals and points */
    private static VisTable record(SaveGame save, Club club) {
        VisTable card = Cards.card();
        card.setName(RECORD);
        Cards.sectionKey(card, "history_first_record_heading", 2);
        League league = Leagues.of(save, club);
        LeagueTableData.Row own = null;
        if (league != null) {
            for (LeagueTableData.Row r : LeagueTableData.rows(league, club, Leagues.competitionIdOf(save, league))) {
                if (r.own()) {
                    own = r;
                    break;
                }
            }
        }
        if (own == null || own.played() == 0) {
            card.add(Cards.prose(t("history_first_record_none"), "text.secondary")).colspan(2).left()
                    .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            return card;
        }
        Cards.fact(card, t("history_first_league"), Leagues.shownName(save, league));
        Cards.fact(card, t("history_first_place"),
                LanguageModLoader.format("history_first_place_value", own.position(), league.getLeagueClubs().size()));
        Cards.fact(card, t("history_first_played"), LanguageModLoader.format("history_first_wdl", own.played(),
                own.won(), own.drawn(), own.lost()));
        Cards.fact(card, t("history_first_goals"), LanguageModLoader.format("history_first_goals_value",
                own.goalsFor(), own.goalsAgainst()));
        Cards.fact(card, t("history_first_points"), String.valueOf(own.points()));
        return card;
    }

    /** this season's results to date, newest first */
    private static VisTable results(SaveGame save, Club club) {
        VisTable card = Cards.card();
        card.setName(RESULTS);
        Cards.sectionKey(card, "history_first_results_heading", 3);
        List<Match> played = new ArrayList<>();
        if (club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m != null && Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null) {
                    played.add(m);
                }
            }
        }
        played.sort(Comparator.comparing(Match::getMatchDateTime).reversed());
        if (played.isEmpty()) {
            card.add(Cards.prose(t("history_first_results_none"), "text.secondary")).colspan(3).left()
                    .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            return card;
        }
        int shown = 0;
        for (Match m : played) {
            if (shown++ >= RESULTS_SHOWN) {
                break;
            }
            boolean home = club.getId() != null && club.getId().equals(m.getHomeClubId());
            Club other = save.getClubById(home ? m.getAwayClubId() : m.getHomeClubId());
            int own = value(home ? m.getHomeGoals() : m.getAwayGoals());
            int theirs = value(home ? m.getAwayGoals() : m.getHomeGoals());
            card.add(Cards.header(GameFormat.mediumDate(m.getMatchDateTime()))).left().padRight(UiTheme.space("sm"));
            card.add(Cards.tinted(LanguageModLoader.format(home ? "history_first_home" : "history_first_away",
                    other != null ? other.getName() : t("schedule_opponent_tbd")), "text.primary")).left().growX();
            card.add(Cards.tinted(own + "-" + theirs, own > theirs ? "state.positive" : own < theirs ? "state.negative"
                    : "text.heading")).right().padLeft(UiTheme.space("sm")).row();
        }
        return card;
    }

    private static int value(Integer goals) {
        return goals == null ? 0 : goals;
    }

    /** the honours: none yet in the club's first season */
    private static VisTable honours() {
        VisTable card = Cards.card();
        card.setName(HONOURS);
        Cards.sectionKey(card, "history_first_honours_heading", 2);
        card.add(Cards.prose(t("history_first_honours_none"), "text.secondary")).colspan(2).left()
                .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        return card;
    }
}
