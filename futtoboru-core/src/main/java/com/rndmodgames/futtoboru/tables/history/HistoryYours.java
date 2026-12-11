package com.rndmodgames.futtoboru.tables.history;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.cup.EuropeHistory;
import com.rndmodgames.futtoboru.engine.season.MoveWhy;
import com.rndmodgames.futtoboru.engine.season.SeasonPage;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.ClubRecordsPanel;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.CardFlow;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-23: the top of the History screen is the player's own club: one primary action (its last honour, else its best
 * season, else the way to its league table) with a why line, its honours as cards with the season's table and page
 * links, its records with person and club links, and the note that seasons before the start are the real results, read
 * for display only (D17). No UI state here beyond the widgets; the picking is {@link #bestOf}.
 */
public final class HistoryYours {

    public static final String PRIMARY = "history-primary", WHY = "history-primary-why", HONOURS = "history-honours-cards",
            HONOUR_PREFIX = "history-honour-", EMPTY = "history-honours-empty", RECORDS = "history-records",
            BEFORE = "history-before-start", TOP_SCORER = "history-top-scorer", MOST_GAMES = "history-most-games";

    /** honour cards shown; the rest are on the list below */
    public static final int CARDS = 6;

    private HistoryYours() {
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** the entries (newest first) the club won (league champions or cup winners) */
    public static List<HistoryEntry> won(List<HistoryEntry> entries, Club club) {
        List<HistoryEntry> out = new ArrayList<>();
        for (HistoryEntry e : entries) {
            if (e.winner != null && EuropeHistory.isClub(club, e.winner)) {
                out.add(e);
            }
        }
        return out;
    }

    /** the club's place in a final table (0: not in it) */
    public static int placeIn(HistoryEntry e, Club club) {
        for (HistoryEntry.TableRow r : e.table) {
            if (EuropeHistory.isClub(club, r.club)) {
                return r.position;
            }
        }
        return 0;
    }

    /** the club's best league season on record that it did not win (the best place, then the newest); null: none */
    public static HistoryEntry bestOf(List<HistoryEntry> entries, Club club) {
        HistoryEntry best = null;
        int bestPlace = 0;
        for (HistoryEntry e : entries) {
            if (e.cup) {
                continue;
            }
            int place = placeIn(e, club);
            if (place > 0 && (best == null || place < bestPlace)) {
                best = e;
                bestPlace = place;
            }
        }
        return best;
    }

    /** the table link of an entry reads "the table" for a league and "the results" for a cup */
    private static String viewText(HistoryEntry e) {
        return t(e.cup ? "uxp23_view_results" : "uxp23_view_table");
    }

    private static boolean hasDetail(HistoryEntry e) {
        return !e.table.isEmpty() || !e.ties.isEmpty();
    }

    /**
     * @param select shows an entry's table or results on the screen
     * @return the top of the page: primary + why, honour cards, records, and the note on the real history
     */
    public static VisTable build(SaveGame save, Club club, List<HistoryEntry> entries, MainMenuManager menu,
            Consumer<HistoryEntry> select, boolean cardsPart) {
        VisTable top = new VisTable();
        top.top().left();
        if (club == null) {
            return top;
        }
        List<HistoryEntry> won = won(entries, club);
        HistoryEntry best = won.isEmpty() ? bestOf(entries, club) : null;
        if (!cardsPart) {
        String text;
        String why;
        Runnable go;
        if (!won.isEmpty()) {
            HistoryEntry last = won.get(0);
            text = LanguageModLoader.format(hasDetail(last) ? "uxp23_primary_honour" : "uxp23_primary_honour_nodetail",
                    last.competition, last.season, viewText(last));
            why = t("uxp23_why_honour");
            go = () -> select.accept(last);
        } else if (best != null) {
            int place = placeIn(best, club);
            text = LanguageModLoader.format("uxp23_primary_best", MoveWhy.ordinal(place), best.competition, best.season,
                    viewText(best));
            why = t("uxp23_why_best");
            go = () -> select.accept(best);
        } else {
            text = t("uxp23_primary_none");
            why = t("uxp23_why_none");
            go = () -> {
                if (menu != null) {
                    com.rndmodgames.futtoboru.data.League mine =
                            com.rndmodgames.futtoboru.engine.season.Leagues.of(save, club);
                    if (mine != null) {
                        menu.setSelectedLeague(mine);
                    }
                    menu.setActiveMainScreen(mine != null ? GameScreenId.LEAGUE_DETAIL : GameScreenId.COMPETITIONS);
                }
            };
        }
        VisTextButton primary = new VisTextButton(text, CompetitionUi.PRIMARY);
        primary.setName(PRIMARY);
        UiTooltips.tip(primary, "tip_uxp23_history_primary");
        primary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                go.run();
            }
        });
        top.add(primary).left().padLeft(UiTheme.space("xs")).padTop(UiTheme.space("xs")).row();
        VisLabel whyLine = new WrapLabel(why);
        whyLine.setWrap(true);
        whyLine.setColor(UiTheme.color("text.secondary"));
        whyLine.setName(WHY);
        top.add(whyLine).left().growX().minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("xs"))
                .padTop(UiTheme.space("xxs")).row();
        }
        if (!cardsPart) {
            return top;
        }
        CardFlow flow = new CardFlow(UiTheme.space("md"));
        flow.setName(HONOURS);
        flow.with(honoursCard(club, won, save, menu, select));
        for (int i = 0; i < Math.min(CARDS, won.size()); i++) {
            flow.with(honourCard(club, won.get(i), save, menu, select, i));
        }
        flow.with(recordsCard(save, club, menu));
        top.add(flow).left().growX().padLeft(UiTheme.space("xs")).padTop(UiTheme.space("sm")).row();

        boolean reference = false;
        for (HistoryEntry e : entries) {
            reference |= e.source == HistoryEntry.Source.REFERENCE;
        }
        if (reference) { // the real results, for display only (D17)
            VisLabel before = new WrapLabel(t("uxp23_before_start"));
            before.setWrap(true);
            before.setColor(UiTheme.color("text.secondary"));
            before.setName(BEFORE);
            top.add(before).left().growX().minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("xs"))
                    .padTop(UiTheme.space("sm")).row();
        }
        return top;
    }

    /** the first card: how many honours, or the empty state with the way to earn the first */
    private static VisTable honoursCard(Club club, List<HistoryEntry> won, SaveGame save, MainMenuManager menu,
            Consumer<HistoryEntry> select) {
        VisTable card = Cards.card();
        card.setName(won.isEmpty() ? EMPTY : HONOURS + "-count");
        Cards.section(card, t("uxp23_honours_heading"), 1);
        if (won.isEmpty()) {
            card.add(Cards.prose(t("uxp23_honours_none"), "text.secondary")).left()
                    .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        } else {
            int titles = 0;
            for (HistoryEntry e : won) {
                titles += e.cup ? 0 : 1;
            }
            card.add(Cards.prose(LanguageModLoader.format("uxp23_honours_count", titles, won.size() - titles), "text.primary"))
                    .left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            card.add(EntityLink.toClub(menu, club, club.getName())).left().row();
        }
        return card;
    }

    private static VisTable honourCard(Club club, HistoryEntry e, SaveGame save, MainMenuManager menu,
            Consumer<HistoryEntry> select, int index) {
        VisTable card = Cards.card();
        card.setName(HONOUR_PREFIX + index);
        Cards.section(card, e.competition, 2);
        Cards.fact(card, t("history_season"), e.season);
        Cards.fact(card, t("history_runner_up"), e.runnerUp != null ? e.runnerUp : "-");
        VisTable links = new VisTable(true);
        if (hasDetail(e)) {
            VisTextButton view = new VisTextButton(viewText(e));
            UiTooltips.tip(view, "tip_ux_history_view");
            view.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    select.accept(e);
                }
            });
            links.add(view).left();
        }
        if (menu != null && SeasonPage.years(save, club).contains(e.startYear)) {
            VisTextButton page = new VisTextButton(t("uxp23_season_page"));
            UiTooltips.tip(page, "tip_uxp23_season_page");
            page.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    menu.openSeasonPage(e.startYear);
                }
            });
            links.add(page).left();
        }
        card.add(links).colspan(2).left().row();
        return card;
    }

    /** the records: the record book's lines, then the top scorer and the most-picked man over the seasons kept */
    private static VisTable recordsCard(SaveGame save, Club club, MainMenuManager menu) {
        VisTable card = ClubRecordsPanel.records(save, club);
        card.setName(RECORDS);
        Map<String, Integer> goals = new LinkedHashMap<>();
        Map<String, Integer> games = new LinkedHashMap<>();
        for (Integer year : SeasonPage.years(save, club)) {
            SeasonPage page = SeasonPage.of(save, club, year);
            if (page == null) {
                continue;
            }
            if (page.topScorer != null && !page.topScorer.isBlank()) {
                goals.merge(page.topScorer, page.topScorerGoals, Integer::sum);
            }
            for (AnnualMeetingRecord.Pick p : page.eleven) {
                games.merge(p.getName(), p.getGames(), Integer::sum);
            }
        }
        String none = t("records_not_yet");
        addPerson(card, club, menu, t("uxp23_record_scorer"), goals, "uxp23_record_goals", TOP_SCORER, none);
        addPerson(card, club, menu, t("uxp23_record_games"), games, "uxp23_record_games_value", MOST_GAMES, none);
        return card;
    }

    private static void addPerson(VisTable card, Club club, MainMenuManager menu, String label, Map<String, Integer> by,
            String valueKey, String name, String none) {
        String who = null;
        int most = 0;
        for (Map.Entry<String, Integer> e : by.entrySet()) {
            if (e.getValue() > most) {
                who = e.getKey();
                most = e.getValue();
            }
        }
        if (who == null) {
            Cards.fact(card, label, none);
            return;
        }
        Player man = null;
        for (Player p : club.getPlayers() == null ? List.<Player>of() : club.getPlayers()) {
            if (p != null && p.getPerson() != null && who.equals(p.getPerson().getName() + " " + p.getPerson().getLastname())) {
                man = p;
                break;
            }
        }
        VisTable value = new VisTable(true);
        VisLabel link = EntityLink.toPlayer(menu, man, who);
        link.setName(name);
        value.add(link).left();
        value.add(Cards.prose(LanguageModLoader.format(valueKey, most), "text.secondary")).left();
        Cards.fact(card, label, value);
    }
}
