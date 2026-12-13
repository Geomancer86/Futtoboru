package com.rndmodgames.futtoboru.tables.competitions;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.tables.widgets.MarkedText;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.SideBySide;
import com.rndmodgames.futtoboru.engine.cup.CupBracketManager;
import com.rndmodgames.futtoboru.engine.cup.TieRules;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.time.format.DateTimeFormatter;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Cup Detail Screen Table v1.0
 * 
 * Displays detailed information about a cup competition:
 * - Cup name, country, number of participants
 * - Current round information
 * - Fixtures and Results
 * - Playoff Bracket (Graphical)
 * 
 * @author Geomancer86
 */
public class CupDetailScreenTable extends VisTable {

    private Futtoboru game;
    private SaveGame currentGame;
    private MainMenuManager menuManager;
    private Competition selectedCup;
    private CompetitionEdition currentEdition;
    
    private VisScrollPane contentScrollPane;
    private VisTable contentTable;
    
    private DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language
    
    public CupDetailScreenTable(Game parent) {
        super(true);
        
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
        
        // Create scrollable content table
        contentTable = new VisTable(true);
        contentScrollPane = UiScroll.vertical(contentTable);
        contentScrollPane.setFadeScrollBars(false);
        
        // Add scroll pane to main table
        this.add(contentScrollPane).grow().fill();
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
    
    public void setSelectedCup(Competition cup) {
        this.selectedCup = cup;
        findCurrentEdition();
        updateDynamicComponents();
    }
    
    private void findCurrentEdition() {
        if (selectedCup == null || selectedCup.getEditions() == null || selectedCup.getEditions().isEmpty()) {
            currentEdition = null;
            return;
        }
        
        java.time.LocalDateTime currentDate = currentGame.getGameDate();
        for (CompetitionEdition edition : selectedCup.getEditions()) {
            if (edition.getStartDate() != null && edition.getEndDate() != null) {
                if (!currentDate.isBefore(edition.getStartDate()) && !currentDate.isAfter(edition.getEndDate())) {
                    currentEdition = edition;
                    return;
                }
            }
        }
        
        // Fallback: use last edition
        currentEdition = selectedCup.getEditions().get(selectedCup.getEditions().size() - 1);
    }
    
    /**
     * SCO-CUP: the "why" line of a club that is not in the cup's edition: the Scottish Cup is for Scottish FA members
     * only; else no eleven or ground; else cut from a full entry. Null when the club is in (or there is no edition).
     */
    public static String whyNotEntered(Competition cup, CompetitionEdition edition, Club club) {
        return whyNotEntered(null, cup, edition, club);
    }

    /** FIX-SCO65-A: as above; {@code save} (may be null) names the other continental cup a club plays instead */
    public static String whyNotEntered(com.rndmodgames.futtoboru.system.SaveGame save, Competition cup,
            CompetitionEdition edition, Club club) {
        if (cup == null || club == null) {
            return null;
        }
        com.rndmodgames.futtoboru.engine.cup.CupEntry.Reason reason =
                com.rndmodgames.futtoboru.engine.cup.CupEntry.reasonFor(cup, edition, club);
        if (reason == com.rndmodgames.futtoboru.engine.cup.CupEntry.Reason.NOT_MEMBER) {
            com.rndmodgames.futtoboru.data.Country country = cup.getCountryId() != null
                    ? com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryById(cup.getCountryId())
                    : null;
            return LanguageModLoader.format("cup_why_not_member", club.getName(), cup.getName(),
                    country != null ? country.getCommonName() : "");
        }
        if (edition == null) {
            return null;
        }
        if (reason == com.rndmodgames.futtoboru.engine.cup.CupEntry.Reason.NOT_QUALIFIED) {
            // FIX-SCO65-A: a club in another continental cup this season plays that one only (EC > CWC > Fairs)
            String elsewhere = continentalCupOf(save, club, edition, cup);
            return elsewhere != null ? LanguageModLoader.format("cup_why_elsewhere", club.getName(), elsewhere)
                    : LanguageModLoader.format("cup_why_not_qualified", club.getName(), cup.getName());
        }
        if (reason == com.rndmodgames.futtoboru.engine.cup.CupEntry.Reason.NOT_INVITED) {
            return LanguageModLoader.format("cup_why_not_invited", club.getName(), cup.getName());
        }
        switch (reason) {
        case NO_SIDE:
            return LanguageModLoader.format("cup_why_no_side", club.getName());
        case CUT:
            return LanguageModLoader.format("cup_why_cut", club.getName());
        default:
            return null;
        }
    }

    /** FIX-SCO65-A: the name of another continental cup whose edition of the same season holds the club, or null */
    private static String continentalCupOf(com.rndmodgames.futtoboru.system.SaveGame save, Club club,
            CompetitionEdition edition, Competition cup) {
        if (save == null || save.getAllCups() == null || edition.getStartDate() == null) {
            return null;
        }
        for (Competition other : save.getAllCups()) {
            if (other == null || other == cup || !other.isContinental() || other.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : other.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == edition.getStartDate().getYear()
                        && e.getParticipantClubsIds().contains(club.getId())) {
                    return other.getName();
                }
            }
        }
        return null;
    }

    public void updateDynamicComponents() {
        if (game != null) {
            this.currentGame = game.getSession().getGame();
        }
        
        contentTable.clear();
        contentTable.top().left();
        contentTable.defaults().left().growX();

        if (selectedCup == null) {
            contentTable.add(new WrapLabel(LanguageModLoader.getValue("cup_none_selected"))).pad(UiTheme.space("lg")).row();
            return;
        }
        float gap = UiTheme.space("md");
        float pad = UiTheme.space("sm");
        float tight = UiTheme.space("xxs");

        // U-20 lane C: title, an info line, the bracket button, then the schedule round by round
        contentTable.add(CompetitionUi.title(selectedCup.getName() != null ? selectedCup.getName() : LanguageModLoader.getValue("competitions_unnamed_cup")))
            .padLeft(pad).padTop(pad).row();
        if (currentEdition != null) {
            Integer participants = currentEdition.getParticipantClubs();
            String participantsText = participants != null ? String.valueOf(participants) : "0";
            contentTable.add(CompetitionUi.dim(LanguageModLoader.format("cup_season", currentEdition.getName()) + "   ·   "
                + LanguageModLoader.format("cup_participants", participantsText))).padLeft(pad).padTop(tight).row();
            if (currentEdition.getQualifyingRounds() > 0 || !currentEdition.getExemptClubsIds().isEmpty()) {
                // CUP-02: how this season's entry was made (exempt by last season's run, qualifying for the rest)
                contentTable.add(CompetitionUi.dim(GameFormat.plural("cup_entry_line",
                    currentEdition.getQualifyingRounds(), currentEdition.getExemptClubsIds().size(),
                    currentEdition.getQualifyingRounds())))
                    .padLeft(pad).padTop(tight).row();
            }
        }
        // SCO-CUP: why the player's club is not in this cup (not a member of its association, no side, cut)
        String why = whyNotEntered(currentGame, selectedCup, currentEdition,
            currentGame != null ? currentGame.getCurrentClub() : null);
        if (why != null) {
            VisLabel whyLine = CompetitionUi.dim(why);
            whyLine.setName("cupWhyLine");
            contentTable.add(whyLine).padLeft(pad).padTop(tight).row();
        }

        // UXP-14: the matches of the edition, grouped by round, before the primary action reads them
        List<Match> matches = getEditionMatches();
        java.util.TreeMap<Integer, List<Match>> matchesByRound = new java.util.TreeMap<>();
        for (Match m : matches) {
            if (m.getRound() != null) {
                matchesByRound.computeIfAbsent(m.getRound(), k -> new java.util.ArrayList<>()).add(m);
            }
        }
        for (List<Match> roundMatches : matchesByRound.values()) {
            roundMatches.sort((m1, m2) -> {
                Integer pos1 = m1.getBracketPosition();
                Integer pos2 = m2.getBracketPosition();
                if (pos1 == null && pos2 == null) return 0;
                if (pos1 == null) return 1;
                if (pos2 == null) return -1;
                return pos1.compareTo(pos2);
            });
        }
        TieRows ties = matches.isEmpty() ? null : new TieRows(currentGame, matches, Futtoboru.randomOf(game)); // POL-11
        Club ownClub = currentGame != null ? currentGame.getCurrentClub() : null;

        // UXP-14: the primary action with its why line (your tie / out / through / the draw is not made)
        addPrimary(matches, matchesByRound, ties, ownClub, pad);

        // the draw as rounds on the left; on a wide window the rules, the groups and the past champions beside it
        VisTable left = new VisTable();
        left.top().left();
        left.defaults().left();
        VisTable side = new VisTable();
        side.top().left();
        side.defaults().left().growX();

        // C2-12: a groups stage's sections, each a little table, before the knock-out schedule
        if (currentEdition != null && !currentEdition.getSections().isEmpty()) {
            side.add(CompetitionUi.heading(LanguageModLoader.getValue("cup_sections"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
            side.add(sectionsTable(currentEdition.getSections(),
                id -> {
                    Club c = currentGame != null ? currentGame.getClubById(id) : null;
                    return c != null ? c.getName() : LanguageModLoader.getValue("unknown");
                }, ownClub != null ? ownClub.getId() : null, (id, token) -> clubLink(id, token))).padLeft(pad).padRight(pad).row();
        }

        // UXP-14: the era's cup rules in words, from the competition's dated tie blocks
        addRules(side, pad, gap);

        left.add(CompetitionUi.heading(LanguageModLoader.getValue("cup_schedule"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
        if (!matches.isEmpty()) {
            int maxRound = matchesByRound.isEmpty() ? 0 : matchesByRound.lastKey();
            java.util.Map<Long, Integer> firstRound = new java.util.HashMap<>();
            int minRound = maxRound;
            for (java.util.Map.Entry<Integer, List<Match>> e : matchesByRound.entrySet()) {
                minRound = Math.min(minRound, e.getKey());
                for (Match m : e.getValue()) {
                    for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                        if (id != null) {
                            firstRound.merge(id, e.getKey(), Math::min);
                        }
                    }
                }
            }
            if (ownClub != null && firstRound.containsKey(ownClub.getId())) {
                left.add(CompetitionUi.dim(LanguageModLoader.getValue("uxp14_cup_path"))).padLeft(pad).padBottom(tight).row();
            }

            // Display rounds in order
            for (int round = 1; round <= maxRound; round++) {
                List<Match> roundMatches = matchesByRound.get(round);
                if (roundMatches == null || roundMatches.isEmpty()) continue;

                // Round header
                String roundName = roundNameOf(round, matchesByRound);
                VisLabel roundLabel = new WrapLabel(LanguageModLoader.format("cup_round_heading", roundName, round));
                roundLabel.setColor(UiTheme.color("text.heading"));
                left.add(roundLabel).padLeft(pad).padTop(UiTheme.space("sm")).padBottom(tight).row();
                // UXP-14: the clubs that come in at this round without having played the earlier ones, and why
                if (round > minRound) {
                    int joining = 0;
                    boolean ownJoins = false;
                    for (java.util.Map.Entry<Long, Integer> e : firstRound.entrySet()) {
                        if (e.getValue() == round) {
                            joining++;
                            ownJoins |= ownClub != null && e.getKey().equals(ownClub.getId());
                        }
                    }
                    if (joining > 0) {
                        VisLabel bye = CompetitionUi.dim(ownJoins ? LanguageModLoader.getValue("uxp14_cup_bye_own")
                            : GameFormat.plural("uxp14_cup_bye_n", joining, joining));
                        bye.setWrap(true);
                        bye.setName(BYE_NAME);
                        left.add(bye).padLeft(pad).padBottom(tight).growX().minWidth(UiTheme.space("none"))
                            .prefWidth(UiTheme.size("col.wide") * 2f).row();
                    }
                }

                // Matches in this round
                for (Match match : roundMatches) {
                    VisTable row = new VisTable();
                    boolean played = playedOut(match);

                    // Date
                    String dateStr = match.getMatchDateTime() != null ? match.getMatchDateTime().format(dateFormatter) : LanguageModLoader.getValue("competitions_tbd");
                    row.add(CompetitionUi.dim(dateStr)).width(UiTheme.size("col.label")).left();

                    // Home, score or vs, away (QOL-DASH: one shared fixture row, the middle centred)
                    com.badlogic.gdx.scenes.scene2d.Actor middle;
                    if (played) {
                        // G-03: a played tie opens its result and report
                        final Match playedMatch = match;
                        com.kotcrab.vis.ui.widget.LinkLabel scoreLink = new com.kotcrab.vis.ui.widget.LinkLabel(
                            match.getHomeGoals() + " - " + match.getAwayGoals());
                        scoreLink.setListener(url -> {
                            if (menuManager != null) {
                                menuManager.showMatchResult(playedMatch);
                            }
                        });
                        middle = scoreLink;
                    } else {
                        middle = CompetitionUi.dim(LanguageModLoader.getValue("match_vs"));
                    }
                    Long went = played ? ties.winner(match) : null;
                    CompetitionUi.fixtureRow(row, teamActor(match, true, went, Align.right), middle,
                        teamActor(match, false, went, Align.left), UiTheme.size("col.wide"), 0f);
                    // UXP-14: a replay or a second leg says why it exists
                    if (CupBracketManager.isFollowUp(match)) {
                        boolean replay = match.getBracketPath() != null && match.getBracketPath().endsWith("R");
                        VisLabel tag = CompetitionUi.dim(LanguageModLoader.getValue(replay ? "uxp14_cup_replay" : "uxp14_cup_leg2"));
                        tag.setName(FOLLOW_UP_NAME);
                        UiTooltips.tip(tag, replay ? "tip_uxp14_cup_replay" : "tip_uxp14_cup_leg2");
                        row.add(tag).padLeft(UiTheme.space("sm")).left();
                    }
                    // UXP-14: the player's own ties stand out: the path through the cup
                    if (isOwn(match, ownClub)) {
                        row.setBackground(CompetitionUi.card(UiTheme.color("accent")));
                        row.setName(OWN_TIE_PREFIX + match.getId());
                    }

                    left.add(row).padLeft(pad).padTop(tight).fill(false, false).row();
                    // POL-11: the tie's aggregate, and how a level tie was settled, under its latest match
                    String tieLine = ties.line(match);
                    if (tieLine != null) {
                        VisLabel tieLabel = CompetitionUi.dim(tieLine);
                        tieLabel.setName(TIE_LINE_NAME);
                        tieLabel.setWrap(true);
                        left.add(tieLabel).width(UiTheme.size("col.wide") * 2f).padLeft(pad).padTop(UiTheme.space("xxs")).row();
                    }
                }
            }
        } else {
            // UXP-14: before the draw
            VisTable empty = new VisTable();
            empty.setName(EMPTY_NAME);
            empty.top().left();
            VisLabel title = new WrapLabel(LanguageModLoader.getValue("uxp14_cup_empty_title"));
            title.setFontScale(UiTheme.fontScale("subheading"));
            empty.add(title).left().row();
            VisLabel emptyWhy = CompetitionUi.dim(LanguageModLoader.getValue(why != null ? "uxp14_cup_empty_out" : "uxp14_cup_empty_why"));
            emptyWhy.setWrap(true);
            empty.add(emptyWhy).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.size("col.wide") * 2f).row();
            left.add(empty).padLeft(pad).padTop(tight).growX().row();
        }

        // Past Champions Section
        if (selectedCup.getEditions() != null && !selectedCup.getEditions().isEmpty()) {
            side.add(CompetitionUi.heading(LanguageModLoader.getValue("competitions_past_champions"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
            int completedCount = 0;
            int abandonedCount = 0;
            for (CompetitionEdition edition : selectedCup.getEditions()) {
                if (edition.getChampionsId() != null) {
                    completedCount++;
                    Club champion = currentGame.getClubById(edition.getChampionsId());
                    Club runnerUp = edition.getRunnersUpId() != null ? currentGame.getClubById(edition.getRunnersUpId()) : null;
                    String seasonInfo = edition.getName() != null ? edition.getName() : LanguageModLoader.format("competitions_edition_n", completedCount);
                    String championName = champion != null ? champion.getName() : LanguageModLoader.getValue("unknown");
                    VisTable historyRow = new VisTable();
                    VisLabel seasonLabel = CompetitionUi.dim(seasonInfo);
                    seasonLabel.setWrap(true); // POL-23b: "East of Scotland Charity Cup 1964-65" wraps in its column
                    historyRow.add(seasonLabel).width(UiTheme.size("col.label")).left();
                    // UXP-17: the champion and the runner-up are club links
                    String championMark = champion != null ? LetterTokens.club(champion) : championName;
                    historyRow.add(MarkedText.line(currentGame, LanguageModLoader.format("competitions_champion", championMark),
                            "state.winner", "cupChampion", MarkedText.via(menuManager))).width(UiTheme.size("col.club")).left();
                    if (runnerUp != null) {
                        historyRow.add(MarkedText.line(currentGame, LanguageModLoader.format("competitions_runner_up",
                                LetterTokens.club(runnerUp)), "text.primary", "cupRunnerUp", MarkedText.via(menuManager))).left();
                    }
                    side.add(historyRow).padLeft(pad).padTop(tight).fill(false, false).row();
                } else if (edition.isAbandoned()) { // ARG67-19: never finished, no champion
                    abandonedCount++;
                    VisTable historyRow = new VisTable();
                    historyRow.add(CompetitionUi.dim(edition.getName() != null ? edition.getName() : "")).width(UiTheme.size("col.label")).left();
                    historyRow.add(new WrapLabel(LanguageModLoader.format("cup_edition_not_completed", edition.getAbandonedNote()))).width(UiTheme.size("col.club")).left();
                    side.add(historyRow).padLeft(pad).padTop(tight).fill(false, false).row();
                }
            }
            if (completedCount == 0 && abandonedCount == 0) {
                side.add(CompetitionUi.dim(LanguageModLoader.getValue("cup_no_completed"))).padLeft(pad).row();
            }
        }

        if (UiScale.isWide()) { // 1600 logical and more: the rounds, then the rules and the champions beside them
            contentTable.add(new SideBySide(left, side, UiTheme.space("lg"), UiTheme.size("table.league.side"), false))
                .growX().row();
        } else {
            contentTable.add(left).growX().row();
            contentTable.add(side).growX().row();
        }
        contentTable.add().height(UiTheme.space("lg")).row();

    }

    /** UXP-14: the actor names of the primary action, its why line, the empty state, the rules card, own ties (tests) */
    public static final String PRIMARY_NAME = "cup-primary";
    public static final String PRIMARY_WHY_NAME = "cup-primary-why";
    public static final String EMPTY_NAME = "cup-empty";
    public static final String RULES_NAME = "cup-rules";
    public static final String OWN_TIE_PREFIX = "cup-own-tie-";
    public static final String FOLLOW_UP_NAME = "cup-follow-up";
    public static final String BYE_NAME = "cup-bye";

    private static boolean isOwn(Match m, Club own) {
        return own != null && own.getId() != null
            && (own.getId().equals(m.getHomeClubId()) || own.getId().equals(m.getAwayClubId()));
    }

    private static boolean playedOut(Match m) {
        return m.getIsPlayed() != null && m.getIsPlayed() && m.getHomeGoals() != null && m.getAwayGoals() != null;
    }

    /** the round's name from its bracket slots (a replay or a second leg is no slot of its own) */
    private String roundNameOf(int round, java.util.Map<Integer, List<Match>> byRound) {
        List<Match> in = byRound.get(round);
        int slots = 0;
        if (in != null) {
            for (Match m : in) {
                slots += CupBracketManager.isFollowUp(m) ? 0 : 1;
            }
        }
        return getRoundName(round, Math.max(slots, 1) * 2);
    }

    /**
     * UXP-14: the primary action. The player's next tie ("Your tie: Third round v X at home, 8 Jan: pick the side"),
     * or what became of him ("Out in the second round: see who is left"), or the way forward before the draw.
     */
    private void addPrimary(List<Match> matches, java.util.TreeMap<Integer, List<Match>> byRound, TieRows ties, Club own,
            float pad) {
        VisTable bar = new VisTable(true);
        VisTextButton primary;
        String why;
        Match next = null;
        Match last = null;
        for (Match m : matches) {
            if (!isOwn(m, own)) {
                continue;
            }
            if (!playedOut(m)) {
                if (m.getMatchDateTime() != null && (next == null || m.getMatchDateTime().isBefore(next.getMatchDateTime()))) {
                    next = m;
                }
            } else if (last == null || (m.getMatchDateTime() != null && last.getMatchDateTime() != null
                    && m.getMatchDateTime().isAfter(last.getMatchDateTime()))) {
                last = m;
            }
        }
        if (matches.isEmpty()) {
            primary = new VisTextButton(LanguageModLoader.getValue("uxp14_cup_inbox"), CompetitionUi.PRIMARY);
            primary.addListener(click(() -> {
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(GameScreenId.INBOX);
                }
            }));
            UiTooltips.tip(primary, "tip_uxp14_cup_inbox");
            why = LanguageModLoader.getValue("uxp14_cup_why_draw");
        } else if (next != null) {
            final Match tie = next;
            boolean home = own.getId().equals(next.getHomeClubId());
            Club other = currentGame.getClubById(home ? next.getAwayClubId() : next.getHomeClubId());
            String opponent = other != null && other.getName() != null ? other.getName()
                : LanguageModLoader.getValue("competitions_tbd");
            String nextKey = home ? "uxp14_cup_next_home" : "uxp14_cup_next_away";
            primary = new VisTextButton(LanguageModLoader.format(nextKey,
                roundNameOf(next.getRound() != null ? next.getRound() : 1, byRound), opponent,
                next.getMatchDateTime().format(dateFormatter)), CompetitionUi.PRIMARY);
            primary.addListener(click(() -> {
                if (menuManager != null) {
                    menuManager.showMatchPreview(tie);
                }
            }));
            UiTooltips.tip(primary, "tip_uxp14_cup_next");
            why = LanguageModLoader.getValue("uxp14_cup_why_next");
        } else {
            String round = last != null && last.getRound() != null ? roundNameOf(last.getRound(), byRound) : "";
            String key;
            if (last == null) {
                key = "uxp14_cup_not_in"; // no tie of the club in this edition (why: the line under the title)
                why = LanguageModLoader.getValue("uxp14_cup_why_not_in");
            } else {
                boolean through = own.getId().equals(ties.winner(last));
                boolean finalRound = last.getRound() != null && last.getRound() == byRound.lastKey()
                    && round.equals(LanguageModLoader.getValue("cup_round_final"));
                key = through ? (finalRound ? "uxp14_cup_won" : "uxp14_cup_through") : "uxp14_cup_out";
                why = LanguageModLoader.getValue(through ? (finalRound ? "uxp14_cup_why_won" : "uxp14_cup_why_through")
                    : "uxp14_cup_why_out");
            }
            primary = new VisTextButton(LanguageModLoader.format(key, round), CompetitionUi.PRIMARY);
            primary.addListener(click(() -> {
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(GameScreenId.CUP_PLAYOFFS);
                }
            }));
            UiTooltips.tip(primary, "tip_uxp14_cup_bracket");
        }
        primary.setName(PRIMARY_NAME);
        bar.add(primary).left();
        if (next != null) { // the bracket stays one click away
            VisTextButton bracket = new VisTextButton(LanguageModLoader.getValue("cup_view_bracket"));
            UiTooltips.tip(bracket, "tip_ux_cup_bracket");
            bracket.addListener(click(() -> {
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(GameScreenId.CUP_PLAYOFFS);
                }
            }));
            bar.add(bracket).left();
        }
        contentTable.add(bar).padLeft(pad).padTop(UiTheme.space("sm")).left().fill(false, false).row();
        VisLabel line = CompetitionUi.dim(why);
        line.setName(PRIMARY_WHY_NAME);
        line.setWrap(true);
        contentTable.add(line).padLeft(pad).padTop(UiTheme.space("xxs")).growX().minWidth(UiTheme.space("none"))
            .prefWidth(UiTheme.size("col.wide") * 2f).row();
    }

    private static InputListener click(Runnable action) {
        return new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                return true;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                action.run();
            }
        };
    }

    /** UXP-14: the rules card: how a tie is settled, from the competition's dated {@code ties} blocks */
    private void addRules(VisTable into, float pad, float gap) {
        java.time.LocalDate on = currentEdition != null && currentEdition.getStartDate() != null
            ? currentEdition.getStartDate().toLocalDate()
            : currentGame != null && currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null;
        TieRules rules = TieRules.at(currentGame, on, selectedCup.getDataId());
        VisTable card = new VisTable();
        card.setName(RULES_NAME);
        card.top().left();
        card.defaults().left().growX();
        card.add(CompetitionUi.heading(LanguageModLoader.getValue("uxp14_rules_heading"))).padBottom(UiTheme.space("xs")).row();
        for (String line : ruleLines(rules)) {
            VisLabel l = new WrapLabel(line);
            l.setWrap(true);
            card.add(l).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.size("col.wide")).padTop(UiTheme.space("xxs")).row();
        }
        into.add(card).padLeft(pad).padTop(gap).growX().row();
    }

    /** UXP-14: a tie's rules in words, one line each: the legs, then each step tried in turn (unit tested) */
    public static List<String> ruleLines(TieRules rules) {
        List<String> out = new java.util.ArrayList<>();
        if (rules == null) {
            return out;
        }
        out.add(LanguageModLoader.getValue(rules.legs() >= 2 ? "uxp14_rule_legs_two" : "uxp14_rule_legs_one"));
        int n = 0;
        for (TieRules.Rule r : rules.steps()) {
            String line = stepWords(r);
            if (line != null) {
                out.add(LanguageModLoader.format("uxp14_rule_step", ++n, line));
            }
        }
        if (rules.shootout()) {
            out.add(LanguageModLoader.getValue("uxp14_rule_shootout"));
        }
        return out;
    }

    private static String stepWords(TieRules.Rule r) {
        switch (r.step) {
        case EXTRA_TIME:
            return LanguageModLoader.getValue("uxp14_rule_extra_time");
        case AWAY_GOALS:
            return LanguageModLoader.getValue("uxp14_rule_away_goals");
        case REPLAY: {
            String key = r.venue == TieRules.Venue.NEUTRAL ? "uxp14_rule_replay_neutral"
                : r.venue == TieRules.Venue.SAME ? "uxp14_rule_replay_same" : "uxp14_rule_replay_swap";
            String words = LanguageModLoader.getValue(key);
            return r.repeat ? LanguageModLoader.format("uxp14_rule_again", words) : words;
        }
        case PLAYOFF_NEUTRAL:
            return LanguageModLoader.getValue("uxp14_rule_playoff_neutral");
        case COIN_TOSS:
            return LanguageModLoader.getValue("uxp14_rule_coin");
        case LOTS:
            return LanguageModLoader.getValue("uxp14_rule_lots");
        case PENALTIES:
            return LanguageModLoader.getValue("uxp14_rule_penalties");
        case UPPER_STAYS:
            return LanguageModLoader.getValue("uxp14_rule_upper_stays");
        case SHARED:
            return LanguageModLoader.getValue("uxp14_rule_shared");
        default:
            return null;
        }
    }

    /** a side of a tie as a link to its club: the winner of a played tie in the winner colour, the player's club in the accent */
    private com.badlogic.gdx.scenes.scene2d.Actor teamActor(Match match, boolean home, Long went, int align) {
        Long id = home ? match.getHomeClubId() : match.getAwayClubId();
        Club club = id != null ? currentGame.getClubById(id) : null;
        if (club == null || club.getName() == null) {
            return teamLabel(match, home, went, align);
        }
        Club own = currentGame.getCurrentClub();
        String token = id.equals(went) ? "state.winner"
            : own != null && id.equals(own.getId()) ? "accent" : "text.primary";
        EntityLink link = new EntityLink(club.getName(), () -> EntityLink.openClub(menuManager, club), token);
        link.setAlignment(align);
        return link;
    }

    /** POL-11: the actor name of a tie's aggregate line under its latest match (tests) */
    public static final String TIE_LINE_NAME = "cupTieLine";

    /** C2-12: the actor name of the sections block (layout tests) */
    public static final String SECTIONS_NAME = "cupSections";

    /**
     * C2-12: a groups stage's sections, one small table each (position, club, played to goals against, points), the
     * clubs going through in the winner colour, the player's club in the accent; a why line on top says how many go
     * through.
     */
    public static VisTable sectionsTable(List<com.rndmodgames.futtoboru.data.CupSection> sections,
            java.util.function.Function<Long, String> name, Long ownId) {
        return sectionsTable(sections, name, ownId, null);
    }

    /** a club as a link in the given colour token (null when it has no page: the row stays plain text) */
    private EntityLink clubLink(Long id, String token) {
        Club club = id != null && currentGame != null ? currentGame.getClubById(id) : null;
        if (club == null || club.getName() == null) {
            return null;
        }
        return new EntityLink(club.getName(), () -> EntityLink.openClub(menuManager, club), token);
    }

    /** UXP-17: as above, the club names as links built by {@code link} (id, colour token), or plain text when it gives null */
    public static VisTable sectionsTable(List<com.rndmodgames.futtoboru.data.CupSection> sections,
            java.util.function.Function<Long, String> name, Long ownId,
            java.util.function.BiFunction<Long, String, EntityLink> link) {
        VisTable out = new VisTable();
        out.setName(SECTIONS_NAME);
        out.defaults().left();
        int qualify = sections.isEmpty() ? 1 : sections.get(0).getQualify();
        out.add(CompetitionUi.dim(qualify <= 1 ? LanguageModLoader.getValue("cup_sections_why_one")
            : LanguageModLoader.format("cup_sections_why", qualify))).padBottom(UiTheme.space("xs")).row();
        for (com.rndmodgames.futtoboru.data.CupSection s : sections) {
            VisTable t = new VisTable();
            t.defaults().left();
            VisLabel title = CompetitionUi.header(LanguageModLoader.format("cup_section_n", s.getNumber()), Align.left);
            t.add(title).colspan(9).left().padBottom(UiTheme.space("xxs")).row();
            t.add(CompetitionUi.header(LanguageModLoader.getValue("table_pos"), Align.left))
                .width(UiTheme.size("table.league.pos")).padRight(UiTheme.space("xs"));
            t.add(CompetitionUi.header(LanguageModLoader.getValue("table_club"), Align.left))
                .width(UiTheme.size("table.league.club"));
            for (String key : new String[] { "table_played", "table_won", "table_drawn", "table_lost", "table_gf",
                "table_ga" }) {
                t.add(CompetitionUi.header(LanguageModLoader.getValue(key), Align.right))
                    .width(UiTheme.size("table.league.stat")).right();
            }
            t.add(CompetitionUi.header(LanguageModLoader.getValue("table_pts"), Align.right))
                .width(UiTheme.size("table.league.pts")).right().row();
            for (com.rndmodgames.futtoboru.data.LeagueStandingRow r : s.getRows()) {
                boolean through = r.getPosition() != null && r.getPosition() <= s.getQualify() && r.getPlayed() != null
                    && r.getPlayed() > 0;
                boolean mine = ownId != null && ownId.equals(r.getClubId());
                com.badlogic.gdx.graphics.Color colour = mine ? UiTheme.color("accent")
                    : through ? UiTheme.color("state.winner") : null;
                t.add(cell(String.valueOf(r.getPosition()), Align.left, colour)).width(UiTheme.size("table.league.pos"))
                    .padRight(UiTheme.space("xs"));
                EntityLink linked = link != null ? link.apply(r.getClubId(),
                        mine ? "accent" : through ? "state.winner" : "text.primary") : null;
                VisLabel club = linked != null ? linked : new WrapLabel(name.apply(r.getClubId()), Align.left);
                club.setEllipsis(true);
                if (colour != null && linked == null) {
                    club.setColor(colour);
                }
                t.add(club).width(UiTheme.size("table.league.club"));
                for (Integer v : new Integer[] { r.getPlayed(), r.getWon(), r.getDrawn(), r.getLost(), r.getGoalsFor(),
                    r.getGoalsAgainst() }) {
                    t.add(cell(String.valueOf(v != null ? v : 0), Align.right, colour))
                        .width(UiTheme.size("table.league.stat")).right();
                }
                t.add(cell(String.valueOf(r.getPoints() != null ? r.getPoints() : 0), Align.right, colour))
                    .width(UiTheme.size("table.league.pts")).right().row();
            }
            out.add(t).padBottom(UiTheme.space("sm")).row();
        }
        return out;
    }

    private static VisLabel cell(String text, int align, com.badlogic.gdx.graphics.Color colour) {
        VisLabel l = new WrapLabel(text);
        l.setAlignment(align);
        if (colour != null) {
            l.setColor(colour);
        }
        return l;
    }

    /** a side of a tie: the winner of a played tie in the winner colour, the player's club in the accent */
    private VisLabel teamLabel(Match match, boolean home, Long went, int align) {
        VisLabel label = new WrapLabel(getTeamNameOrWinner(match, home), align);
        label.setEllipsis(true);
        Long id = home ? match.getHomeClubId() : match.getAwayClubId();
        Club own = currentGame.getCurrentClub();
        if (id != null && id.equals(went)) {
            label.setColor(UiTheme.color("state.winner"));
        } else if (id != null && own != null && id.equals(own.getId())) {
            label.setColor(UiTheme.color("accent"));
        } else if (id == null) {
            label.setColor(UiTheme.color("text.secondary"));
        }
        return label;
    }

    /** the club that went through a played tie: the higher score (null for a draw that is replayed) */
    static Long winnerId(Match match) {
        if (match.getHomeGoals() == null || match.getAwayGoals() == null) {
            return null;
        }
        int h = match.getHomeGoals();
        int a = match.getAwayGoals();
        return h > a ? match.getHomeClubId() : a > h ? match.getAwayClubId() : null;
    }
    
    private List<Match> getEditionMatches() {
        List<Match> matches = new java.util.ArrayList<>();
        if (currentEdition == null) return matches;
        
        // Use Set to track added match IDs (more reliable than contains())
        java.util.Set<Long> matchIdsAdded = new java.util.HashSet<>();
        
        // CRITICAL: Search BOTH scheduled AND played matches
        // Matches are moved from scheduledMatches to playedMatches after simulation
        for (Club club : currentGame.getAllClubs()) {
            if (club == null) continue;
            
            // Search scheduled matches
            if (club.getScheduledMatches() != null) {
                for (Match match : club.getScheduledMatches()) {
                    if (match != null && 
                        match.getCompetitionEditionId() != null && 
                        match.getCompetitionEditionId().equals(currentEdition.getId()) &&
                        match.getId() != null && !matchIdsAdded.contains(match.getId())) {
                        matches.add(match);
                        matchIdsAdded.add(match.getId());
                    }
                }
            }
            
            // Search played matches (where completed matches are stored)
            if (club.getPlayedMatches() != null) {
                for (Match match : club.getPlayedMatches()) {
                    if (match != null && 
                        match.getCompetitionEditionId() != null && 
                        match.getCompetitionEditionId().equals(currentEdition.getId()) &&
                        match.getId() != null && !matchIdsAdded.contains(match.getId())) {
                        matches.add(match);
                        matchIdsAdded.add(match.getId());
                    }
                }
            }
        }
        return matches;
    }
    
    /**
     * Get team name or "Winner of X" label for a match
     */
    private String getTeamNameOrWinner(Match match, boolean isHome) {
        Long teamId = isHome ? match.getHomeClubId() : match.getAwayClubId();
        Long parentMatchId = isHome ? match.getParentMatch1Id() : match.getParentMatch2Id();
        
        if (teamId != null) {
            Club club = currentGame.getClubById(teamId);
            if (club != null) {
                return club.getName();
            }
        }
        
        // Team not determined - show "Winner of X"
        if (parentMatchId != null) {
            Match parentMatch = findMatchById(parentMatchId);
            if (parentMatch != null && parentMatch.getBracketPath() != null) {
                return LanguageModLoader.format("cup_winner_of", parentMatch.getBracketPath());
            }
            return LanguageModLoader.format("cup_winner_of_match", parentMatchId);
        }

        return LanguageModLoader.getValue("competitions_tbd");
    }
    
    /**
     * Find a match by ID
     */
    private Match findMatchById(Long matchId) {
        if (matchId == null) return null;
        
        List<Match> allMatches = getEditionMatches();
        for (Match match : allMatches) {
            if (match != null && match.getId() != null && match.getId().equals(matchId)) {
                return match;
            }
        }
        
        return null;
    }
    
    /**
     * Get round name (First Round, Semi-Final, Final, etc.)
     */
    private String getRoundName(int roundNumber, int participants) {
        // CUP-02: an edition with qualifying rounds names them and counts the proper rounds after them
        int qualifying = currentEdition != null ? currentEdition.getQualifyingRounds() : 0;
        if (roundNumber <= qualifying) {
            return LanguageModLoader.format("msg_round_qualifying", roundNumber);
        }
        roundNumber -= qualifying;
        if (participants == 2) return LanguageModLoader.getValue("cup_round_final");
        if (participants == 4) return LanguageModLoader.getValue("cup_round_semi_final");
        if (participants == 8) return LanguageModLoader.getValue("cup_round_quarter_final");

        String[] ordinals = {"", LanguageModLoader.getValue("cup_round_first"), LanguageModLoader.getValue("cup_round_second"),
                LanguageModLoader.getValue("cup_round_third"), LanguageModLoader.getValue("cup_round_fourth"),
                LanguageModLoader.getValue("cup_round_fifth"), LanguageModLoader.getValue("cup_round_sixth")};
        if (roundNumber > 0 && roundNumber < ordinals.length) {
            return ordinals[roundNumber];
        }
        return LanguageModLoader.format("cup_round_n", roundNumber);
    }
}

