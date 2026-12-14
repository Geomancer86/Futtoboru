package com.rndmodgames.futtoboru.engine.season;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ARG65-07 (START_1965): the year-end moves of a pyramid whose sourced links promote without relegating (Argentina
 * 1965: Colon and Quilmes up from B, Almirante Brown from C, General Mitre from D; the Primera grows from 18 to 20).
 * Every level's final table of the season that ended goes through {@link PyramidRollover}; the leagues of the game
 * then take their new members as each rolls over (the result does not depend on the order of the levels). A pyramid
 * with an exchange link (England, Scotland) is never governed here: it keeps its votes (Argentina's are, from 1967:
 * {@link #exchangesHere}). The player's club moves as the AI's do (ER66-06c, D31). Membership only: the fixtures are generated from it as always (D17, real 1966 results are never read).
 */
public final class PyramidRollCall {

    private PyramidRollCall() {
    }

    /**
     * ER66-06c: a pyramid whose relegation links are moved here too (no votes: Argentina's Primera sends its bottom
     * clubs down from 1967, the printed counts, 1969 one down and nobody up); D80: the pyramid's data says so
     * ({@code movesByTable}).
     */
    static boolean exchangesHere(String pyramidId) {
        return Pyramids.movesByTable(pyramidId);
    }

    /** @return the pyramid's links that move clubs in the season starting in {@code year}; null when it is not governed here */
    static List<PyramidSeason.Link> governing(String pyramidId, int year) {
        if (pyramidId == null) {
            return null;
        }
        List<PyramidSeason.Link> out = new ArrayList<>();
        for (PyramidSeason.Link l : Pyramids.links(pyramidId)) {
            if (l.upper() == null || l.lower() == null || !l.holdsIn(year) || l.closed()
                    || (l.up("auto") == null && l.down("auto") == null && l.down("averages") == null
                            && ReclassificationStage.of(l) == null)) {
                continue;
            }
            if ((l.down("auto") != null || l.down("averages") != null || ReclassificationStage.of(l) != null)
                    && !exchangesHere(pyramidId)) {
                return null; // an exchange: the game's own votes
            }
            out.add(l);
        }
        return out.isEmpty() ? null : out;
    }

    private static List<League> levels(SaveGame save, String pyramidId) {
        List<League> out = new ArrayList<>();
        for (League l : Leagues.all(save)) {
            if (pyramidId.equals(Leagues.pyramidOf(save, l)) && !l.isLapsed()) {
                out.add(l);
            }
        }
        return out;
    }

    /** the edition of the season that started in {@code year}, or null */
    static CompetitionEdition edition(League league, int year) {
        String label = SeasonCalendar.forSeason(year, league.getCountryDataId()).label();
        CompetitionEdition found = null;
        if (league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e.getName() != null && e.getName().contains(label)) {
                    found = e;
                }
            }
        }
        return found;
    }

    /**
     * @return false while a level of the pyramid has not finished the season that ended (its table is not final): the
     *         league waits for it so the moves are made from every final table
     */
    public static boolean ready(SaveGame save, League league, int startYear) {
        if (save == null) {
            return true;
        }
        String pyramid = Leagues.pyramidOf(save, league);
        if (governing(pyramid, startYear - 1) == null) {
            return true;
        }
        for (League l : levels(save, pyramid)) {
            CompetitionEdition e = edition(l, startYear - 1);
            if (e != null && e.getFinalStandings().isEmpty()) {
                return false;
            }
        }
        // FIX-NAC67-E: and a reclassification stage between two levels (the Reclasificatorio) is decided
        return !ReclassificationStage.pending(save, pyramid, startYear - 1);
    }

    /** the club ids of the edition, its final table's order first */
    private static List<Long> table(CompetitionEdition e) {
        Set<Long> out = new LinkedHashSet<>();
        List<LeagueStandingRow> rows = new ArrayList<>(e.getFinalStandings());
        rows.sort(Comparator.comparing(r -> r.getPosition() != null ? r.getPosition() : Integer.MAX_VALUE));
        for (LeagueStandingRow r : rows) {
            out.add(r.getClubId());
        }
        out.addAll(e.getParticipantClubsIds());
        return new ArrayList<>(out);
    }

    /** @return the members of each level of the league's pyramid in the season starting in {@code startYear}, by level; empty when not governed */
    public static Map<Integer, List<Long>> members(SaveGame save, League league, int startYear) {
        String pyramid = Leagues.pyramidOf(save, league);
        List<PyramidSeason.Link> links = governing(pyramid, startYear - 1);
        if (links == null) {
            return new LinkedHashMap<>();
        }
        Map<Integer, List<Long>> tables = new LinkedHashMap<>();
        for (League l : levels(save, pyramid)) {
            CompetitionEdition e = edition(l, startYear - 1);
            if (e != null && !e.getFinalStandings().isEmpty()) {
                tables.put(Leagues.levelOf(save, l), table(e));
            }
        }
        // FIX-NAC67-E: a decided reclassification stage moves the clubs its table sent up and down
        List<PyramidSeason.Link> moves = ReclassificationStage.resolve(save, pyramid,
                withFormats(save, pyramid, links, startYear), startYear - 1, tables);
        return PyramidRollover.next(moves, startYear - 1, tables, rules(save, league, pyramid, startYear));
    }

    /**
     * ASM-17b: a passed format row of the upper level's league ({@code up}/{@code down} places) sets the counts of the
     * link below it for the season starting in {@code startYear}; a link no row covers stays as the data has it.
     */
    static List<PyramidSeason.Link> withFormats(SaveGame save, String pyramid, List<PyramidSeason.Link> links,
            int startYear) {
        List<PyramidSeason.Link> out = new ArrayList<>();
        for (PyramidSeason.Link l : links) {
            com.rndmodgames.futtoboru.engine.era.FormatProposal.Proposal row = null;
            for (League lg : levels(save, pyramid)) {
                if (l.upper() != null && l.upper() == Leagues.levelOf(save, lg)) {
                    row = com.rndmodgames.futtoboru.engine.era.FormatProposal.row(save, Leagues.dataIdOf(save, lg),
                            startYear);
                }
            }
            out.add(row == null ? l : withRow(l, row));
        }
        return out;
    }

    /** ASM-17b: the link with a passed row's {@code up}/{@code down} places in place of its {@code auto} counts */
    static PyramidSeason.Link withRow(PyramidSeason.Link l,
            com.rndmodgames.futtoboru.engine.era.FormatProposal.Proposal row) {
        List<PyramidSeason.Mechanism> up = l.up() == null ? new ArrayList<>() : new ArrayList<>(l.up());
        List<PyramidSeason.Mechanism> down = l.down() == null ? new ArrayList<>() : new ArrayList<>(l.down());
        up.removeIf(m -> "auto".equals(m.kind()));
        down.removeIf(m -> "auto".equals(m.kind()));
        if (row.up() > 0) {
            up.add(new PyramidSeason.Mechanism("auto", row.up(), null, null));
        }
        if (row.down() > 0) {
            down.add(new PyramidSeason.Mechanism("auto", row.down(), null, null));
        }
        return new PyramidSeason.Link(l.from(), l.until(), l.upper(), l.lower(), up, down, l.exit());
    }

    /**
     * ARGD-12: the era's word on relegation on the day of the roll (data: {@code league.relegation}, the promedios of
     * 1957, the NONE spell of 1963-67) with each club's seasons at the level, read from the editions' final tables.
     */
    static PyramidRollover.Rules<Long> rules(SaveGame save, League league, String pyramid, int startYear) {
        if (save.getGameDate() == null || league.getCountryDataId() == null) {
            return null;
        }
        EraProfile.Resolved era = EraRules.at(save.getGameDate().toLocalDate(), league.getCountryDataId(), null);
        List<League> levels = levels(save, pyramid);
        java.util.function.Function<Long, List<PyramidSeason.SeasonRecord>> history = clubId -> {
            List<PyramidSeason.SeasonRecord> out = new ArrayList<>();
            for (int y = startYear - 1; y >= startYear - 1 - 10; y--) {
                PyramidSeason.SeasonRecord found = null;
                for (League l : levels) {
                    CompetitionEdition e = edition(l, y);
                    for (LeagueStandingRow r : e != null ? e.getFinalStandings() : List.<LeagueStandingRow>of()) {
                        if (clubId.equals(r.getClubId()) && r.getPoints() != null && r.getPlayed() != null) {
                            found = new PyramidSeason.SeasonRecord(r.getPoints(), r.getPlayed());
                        }
                    }
                }
                if (found == null) {
                    break;
                }
                out.add(found);
            }
            return out;
        };
        int seasons = PostwarRules.averageSeasons(era);
        return new PyramidRollover.Rules<>(PostwarRules.relegation(era), seasons > 0 ? seasons : null, history);
    }

    /**
     * ARG65-07b (FIX-LEAGUE-ENTRY for a pyramid): the clubs the season's sourced edition of this league lists that the
     * game's world holds and no league of it lists: new affiliates (Primera D 1966: Defensores Unidos, Pilar), in the
     * world from the start in no league. The links move clubs between levels; they never bring a club from outside.
     *
     * @return the clubs, in the edition's order; empty when the season has no edition of the league
     */
    static List<Club> newAffiliates(SaveGame save, League league, int startYear) {
        List<Club> out = new ArrayList<>();
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data == null || league.getDataId() == null || league.getCountryDataId() == null) {
            return out;
        }
        DataRecord season = data.get(GameData.SEASON, SeasonCalendar.forSeason(startYear, league.getCountryDataId()).label());
        if (season == null) {
            return out;
        }
        for (DataRecord e : season.children()) {
            if (!league.getDataId().equals(e.ref("competition"))) {
                continue;
            }
            for (String id : new LinkedHashSet<>(e.refs("participants"))) {
                Club record = db.getClubByDataId(id);
                Club club = record != null ? save.getClubById(record.getId()) : null;
                if (club != null && Leagues.all(save).stream().noneMatch(l -> Leagues.lists(l, club))) {
                    out.add(club);
                }
            }
            break;
        }
        return out;
    }

    /**
     * Sets the league's members to the pyramid's moves after the season that ended. Clubs that leave stay in the
     * world, those that arrive join (they were built with their league). ER66-06c (D31): the player's club moves as
     * the AI's do (it stayed put while the links only promoted; from 1967 the Primera relegates).
     *
     * @return the clubs that joined
     */
    public static List<Club> apply(SaveGame save, League league, int startYear) {
        return apply(save, league, startYear, null);
    }

    /** As {@link #apply(SaveGame, League, int)}; the player's club that moves gets its letter (rule and place, D46) from {@code messages}. */
    public static List<Club> apply(SaveGame save, League league, int startYear, MessageManager messages) {
        List<Club> joined = new ArrayList<>();
        if (save == null) {
            return joined;
        }
        List<Long> target = members(save, league, startYear).get(Leagues.levelOf(save, league));
        if (target == null) {
            return joined;
        }
        target = new ArrayList<>(target);
        for (Club club : newAffiliates(save, league, startYear)) { // ARG65-07b: the season's edition lists them (Primera D 1966)
            if (!target.contains(club.getId())) {
                target.add(club.getId());
            }
        }
        for (Club club : new ArrayList<>(league.getLeagueClubs() != null ? league.getLeagueClubs() : List.<Club>of())) {
            if (club != null && !target.contains(club.getId())) {
                if (messages != null && club.equals(save.getCurrentClub())) {
                    ownLetter(save, league, startYear, club, messages);
                }
                Leagues.leave(league, club);
                Log.info(Log.ENGINE_AUTHORITY, "PyramidRollCall", club.getName() + " leaves the " + league.getName());
            }
        }
        for (Long id : target) {
            Club club = save.getClubById(id);
            if (club == null || Leagues.lists(league, club)) {
                continue;
            }
            Leagues.join(save, league, club);
            joined.add(club);
            Log.info(Log.ENGINE_AUTHORITY, "PyramidRollCall", club.getName() + " joins the " + league.getName());
        }
        return joined;
    }

    /**
     * FIX-SQUADTARGET (D31, D46): the letter to the player's club that goes up or down the pyramid: where it goes, the
     * rule of the link and the table place it finished at. The AI's clubs get none.
     */
    static void ownLetter(SaveGame save, League league, int startYear, Club own, MessageManager messages) {
        String pyramid = Leagues.pyramidOf(save, league);
        List<PyramidSeason.Link> links = governing(pyramid, startYear - 1);
        if (links == null) {
            return;
        }
        int level = Leagues.levelOf(save, league);
        Integer destLevel = null;
        for (Map.Entry<Integer, List<Long>> e : members(save, league, startYear).entrySet()) {
            if (e.getValue().contains(own.getId())) {
                destLevel = e.getKey();
            }
        }
        League dest = null;
        for (League l : levels(save, pyramid)) {
            if (destLevel != null && Leagues.levelOf(save, l) == destLevel) {
                dest = l;
            }
        }
        if (dest == null || destLevel == level) {
            return;
        }
        boolean promoted = destLevel < level;
        String season = com.rndmodgames.futtoboru.data.Season.label(startYear - 1);
        String why = ReclassificationStage.why(save, pyramid, links, startYear - 1, own); // FIX-NAC67-E
        if (why.isEmpty()) {
            why = why(links, league, dest, startYear, own, promoted, level, destLevel);
        }
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_MOVES);
        m.setPriority(MessagePriority.URGENT);
        // ARG-RULES: the country's own relegation word (era league.relegation, data) rather than the English one
        PostwarRules.Relegation rel = save.getGameDate() == null ? PostwarRules.Relegation.PLACES
                : PostwarRules.relegation(EraRules.at(save.getGameDate().toLocalDate(), EraRules.countryOf(own), null));
        String titleKey = moveKey(promoted, rel, "title");
        String textKey = moveKey(promoted, rel, "text");
        String upper = promoted ? dest.getName() : league.getName();
        String lower = promoted ? league.getName() : dest.getName();
        m.setTitle(LanguageModLoader.format(titleKey, own.getName(), season));
        m.setPlainTextMessage(com.rndmodgames.futtoboru.engine.messages.LetterTokens.tidy(
                LanguageModLoader.format(textKey, own.getName(), upper, lower, why)));
        m.setIsRead(false);
        m.setIsDeleted(false);
        messages.deliverMessage(m);
    }

    /**
     * ARG-RULES: the bundle key of the own-club move letter; a drop under the averages system (the Argentine
     * promedios, era {@code league.relegation} AVERAGES) has its own words, the descenso.
     *
     * @param part "title" or "text"
     */
    static String moveKey(boolean promoted, PostwarRules.Relegation rel, String part) {
        if (promoted) {
            return "move_pyr_up_" + part;
        }
        return "move_pyr_down_" + (rel == PostwarRules.Relegation.AVERAGES ? "avg_" : "") + part;
    }

    /** the rule and the place; empty when the final table or the link's count is not known */
    private static String why(List<PyramidSeason.Link> links, League league, League dest, int startYear, Club own,
            boolean promoted, int level, int destLevel) {
        CompetitionEdition e = edition(league, startYear - 1);
        if (e == null) {
            return "";
        }
        List<Long> order = table(e);
        int index = order.indexOf(own.getId());
        for (PyramidSeason.Link l : links) {
            boolean match = promoted ? (l.upper() == destLevel && l.lower() == level)
                    : (l.upper() == level && l.lower() == destLevel);
            PyramidSeason.Mechanism rule = match ? (promoted ? l.up("auto") : l.down("auto")) : null;
            if (rule == null || rule.count() == null || index < 0) {
                continue;
            }
            int n = rule.count();
            String key = promoted ? "move_why_pyr_up" : "move_why_pyr_down";
            String[] names = promoted ? new String[] {dest.getName(), league.getName()} : new String[] {league.getName()};
            return MoveWhy.line(key + (n == 1 ? "_one" : ""), n == 1 ? 0 : n, index + 1, order.size(), names);
        }
        return "";
    }

    public static final String MSG_MOVES = "PYRAMID_MOVES";
}
