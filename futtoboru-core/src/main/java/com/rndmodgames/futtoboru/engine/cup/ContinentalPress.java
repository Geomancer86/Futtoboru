package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CONT-15 (CONTINENTAL_CUPS 6.3, D76 Q5): the continental cups in the inbox and the press.
 * <ul>
 * <li><b>Entry letter</b> ({@link #entered}): the organiser's letter when the club's edition is made, with the why
 * line of the qualification edge that put it in (champions, cup winners, the cup's runners-up, holders...).</li>
 * <li><b>Draw letter</b> ({@link #drawn}): the round's opponent and the leg days, or a bye; the opponent's card
 * ({@link #opponent}): country, strength in a word and 1-5 stars (D46, the doubt of an observer who has not seen
 * them), last season's honours when the competition tells them.</li>
 * <li><b>Report line</b> ({@link #reportLine}): the result letter of a continental tie names the round and the leg,
 * and after the last match the aggregate and who goes through.</li>
 * <li><b>Foreign press</b> ({@link #afterMatch}): after an away leg abroad, the home paper's line (English text).</li>
 * </ul>
 * Letters go to the player's club only; AI clubs pass the same path with no inbox (D31). Each letter is sent once
 * (keyed by its type and edition or match). The news-only competitions (African Cup of Champions 1966, CONCACAF 1965
 * void) are dated press events in {@code era/events.json}, announced to every career.
 */
public final class ContinentalPress {

    public static final String MSG_ENTRY = "CONT_ENTRY";
    public static final String MSG_DRAW = "CONT_DRAW";
    public static final String MSG_FOREIGN_PRESS = "CONT_FOREIGN_PRESS";
    /** The sender of the foreign press line. */
    public static final String SENDER_PRESS = "press";

    /** Placeholder (D30): a side's strength (Elo-style points, the field's scale) cut into five words. */
    public static final double[] STRENGTH_CUTS = { 1400, 1500, 1580, 1660 };
    /** Placeholder (D30): the doubt (attribute points either side) of a club that has never seen a foreign side. */
    public static final double SPREAD_FOREIGN = 2.0;
    /** Placeholder (D30): the doubt about a side of the world's own leagues (results in the paper every week). */
    public static final double SPREAD_KNOWN = 1.0;

    /** The bundle key prefixes of the round names (CONT-11), the five strength words and the three press lines. */
    private static final String ROUND_KEY = "cont_round_";
    private static final String STRENGTH_KEY = "cont15_strength_";
    private static final String PRESS_KEY = "cont15_press_";

    private ContinentalPress() {
    }

    // ------------------------------------------------------------------------------------------ the entry letter

    /**
     * The entry letter of edition {@code e} to the player's club, when it is an entrant; {@code edge} the qualification
     * edge that put it in (null: the organisers' list). Sent once per edition.
     *
     * @return the letter, or null (not the player's edition, or already sent)
     */
    public static Message entered(SaveGame game, ContinentalCompetitions.Competition c, CompetitionEdition e,
            Qualification.Edge edge, LocalDate today) {
        Club club = game != null ? game.getCurrentClub() : null;
        if (club == null || e == null || c == null || !e.getParticipantClubsIds().contains(club.getId())) {
            return null;
        }
        String key = e.getDataId().substring(c.id().length() + 1);
        String renamed = c.renamedFrom(key); // ER66-04: the first edition under a new name
        c = c.at(key);
        String data = e.getId() + "|" + why(game, club, edge, c);
        if (sent(game, MSG_ENTRY, data)) {
            return null;
        }
        String body = LanguageModLoader.format("cont15_entry_body", organiser(c), club.getName(), c.name(), key,
                why(game, club, edge, c), GameFormat.integer(e.getParticipantClubsIds().size()));
        if (renamed != null) {
            body += " " + LanguageModLoader.format("er66_04_renamed", c.name(), renamed, organiser(c));
        }
        return post(game, MSG_ENTRY, LanguageModLoader.format("cont15_entry_title", c.name(), key), body, data, today,
                MessagePriority.NORMAL);
    }

    /** The why line of an entry letter: the edge that put {@code club} in, in words. */
    static String why(SaveGame game, Club club, Qualification.Edge edge, ContinentalCompetitions.Competition c) {
        League league = Leagues.of(game, club);
        String leagueName = league != null && league.getName() != null ? league.getName()
                : LanguageModLoader.getValue("cont15_the_league");
        if (edge == null || edge.source() == null) {
            return LanguageModLoader.getValue("cont15_why_listed");
        }
        switch (edge.source()) {
        case Qualification.HOLDER:
            return LanguageModLoader.format("cont15_why_holders", c.name());
        case Qualification.CHAMPION:
            return LanguageModLoader.format("cont15_why_champions", leagueName);
        case Qualification.RUNNER_UP:
            return LanguageModLoader.format("cont15_why_runners_up", leagueName);
        case Qualification.CUP_WINNER:
        case Qualification.CUP_RUNNER_UP_IF_DOUBLE: {
            Competition cup = cupByDataId(game, edge.competition());
            String name = cup != null && cup.getName() != null ? cup.getName() : LanguageModLoader.getValue("cont15_the_cup");
            CompetitionEdition last = cup != null ? lastFinished(cup) : null;
            if (Qualification.PASSED_ON.equals(edge.fallback())) { // ER66-03: the cup winner could not take the place
                return LanguageModLoader.format("er66_why_cup_place_passed_on", name);
            }
            boolean won = last == null || club.getId().equals(last.getChampionsId());
            return LanguageModLoader.format(won ? "cont15_why_cup_winners" : "cont15_why_cup_runners_up", name);
        }
        case Qualification.WINNER_OF:
            return LanguageModLoader.format("cont15_why_winner_of", edge.competition() != null ? edge.competition() : "");
        case Qualification.LEAGUE_PLACE:
            if (edge.places() != null && edge.places().size() == 1 && edge.places().get(0) == 1) {
                return LanguageModLoader.format("cont15_why_champions", leagueName);
            }
            return LanguageModLoader.format("cont15_why_place", leagueName);
        default:
            return LanguageModLoader.getValue("cont15_why_listed");
        }
    }

    /** The why line stored with an entry letter (the text after the edition id), or null when not one. */
    public static String whyOf(Message m) {
        if (m == null || !MSG_ENTRY.equals(m.getMessageType()) || !(m.getActionData() instanceof String)) {
            return null;
        }
        String s = (String) m.getActionData();
        int bar = s.indexOf('|');
        return bar < 0 ? null : s.substring(bar + 1);
    }

    /** The edition of an entry letter, or null. */
    public static CompetitionEdition editionOf(SaveGame game, Message m) {
        if (game == null || m == null || !MSG_ENTRY.equals(m.getMessageType())
                || !(m.getActionData() instanceof String)) {
            return null;
        }
        String s = (String) m.getActionData();
        int bar = s.indexOf('|');
        long id;
        try {
            id = Long.parseLong(bar < 0 ? s : s.substring(0, bar));
        } catch (NumberFormatException ex) {
            return null;
        }
        for (Competition comp : game.getAllCups() != null ? game.getAllCups() : List.<Competition>of()) {
            if (comp != null && comp.isContinental() && comp.getEditions() != null) {
                for (CompetitionEdition e : comp.getEditions()) {
                    if (e != null && e.getId() != null && e.getId() == id) {
                        return e;
                    }
                }
            }
        }
        return null;
    }

    static String organiser(ContinentalCompetitions.Competition c) {
        if (c.organiser() == null) {
            return c.name();
        }
        // CONT-SRC: a committee organiser (Fairs Cup, Mitropa Cup) is named in words, a confederation by its initials
        String key = "cont_src_organiser_" + c.organiser().replace('-', '_');
        return LanguageModLoader.hasValue(key) ? LanguageModLoader.getValue(key) : c.organiser().toUpperCase(Locale.ROOT);
    }

    // ------------------------------------------------------------------------------------------ the draw letter

    /**
     * The draw letter of round {@code round} to the player's club: its tie among {@code ties} (the opponent, home or
     * away first, the leg days), or a bye when it is among {@code byes}. Sent once per tie (bye: per edition and round).
     *
     * @return the letter, or null (the player's club not in the round, or already sent)
     */
    public static Message drawn(SaveGame game, ContinentalCompetitions.Competition c, CompetitionEdition e, int round,
            List<Match> ties, List<Long> byes, LocalDate today) {
        Club club = game != null ? game.getCurrentClub() : null;
        if (club == null || c == null || e == null) {
            return null;
        }
        String key = e.getDataId().substring(c.id().length() + 1);
        c = c.at(key); // ER66-04
        String roundName = roundName(c, round);
        if (byes != null && byes.contains(club.getId())) {
            String data = "bye:" + e.getId() + ":" + round;
            if (sent(game, MSG_DRAW, data)) {
                return null;
            }
            return post(game, MSG_DRAW, LanguageModLoader.format("cont15_draw_bye_title", c.name(), roundName),
                    LanguageModLoader.format("cont15_draw_bye_body", club.getName(), c.name(), key, roundName), data,
                    today, MessagePriority.NORMAL);
        }
        for (Match first : ties != null ? ties : List.<Match>of()) {
            boolean home = club.getId().equals(first.getHomeClubId());
            if (!home && !club.getId().equals(first.getAwayClubId())) {
                continue;
            }
            if (sent(game, MSG_DRAW, first.getId())) {
                return null;
            }
            Opponent o = opponent(game, first, c);
            Match second = secondLeg(game, e, first);
            StringBuilder body = new StringBuilder(LanguageModLoader.format("cont15_draw_body", club.getName(),
                    o.club().getName(), o.country(), c.name(), key, roundName));
            body.append("\n\n").append(LanguageModLoader.format(home ? "cont15_draw_first_home" : "cont15_draw_first_away",
                    GameFormat.mediumDate(first.getMatchDateTime().toLocalDate())));
            if (second != null) {
                body.append("\n").append(LanguageModLoader.format("cont15_draw_second",
                        GameFormat.mediumDate(second.getMatchDateTime().toLocalDate())));
            }
            body.append("\n\n").append(LanguageModLoader.format("cont15_card_strength_line", o.word(),
                    PerceptionStars.text(o.stars())));
            body.append("\n").append(LanguageModLoader.format("cont15_honours_line", o.honours()));
            return post(game, MSG_DRAW, LanguageModLoader.format("cont15_draw_title", c.name(), roundName,
                    o.club().getName()), body.toString(), first.getId(), today, MessagePriority.NORMAL);
        }
        return null;
    }

    /**
     * CONT-16a: the group-draw letter when the player's club is in {@code section} of a groups stage: its group mates
     * (with their country) and the day of its first group match. Once per edition and round.
     *
     * @param matches the stage's matches made so far (the section's among them)
     * @return the letter, or null
     */
    public static Message groupDrawn(SaveGame game, ContinentalCompetitions.Competition c, CompetitionEdition e,
            int round, com.rndmodgames.futtoboru.data.CupSection section, List<Match> matches, LocalDate today) {
        Club club = game != null ? game.getCurrentClub() : null;
        if (club == null || c == null || e == null || section == null || !section.getClubIds().contains(club.getId())) {
            return null;
        }
        String data = "group:" + e.getId() + ":" + round;
        if (sent(game, MSG_DRAW, data)) {
            return null;
        }
        String key = e.getDataId().substring(c.id().length() + 1);
        c = c.at(key); // ER66-04
        StringBuilder mates = new StringBuilder();
        for (Long id : section.getClubIds()) {
            Club o = game.getClubById(id);
            if (o == null || id.equals(club.getId())) {
                continue;
            }
            String country = countryId(c, key, o);
            if (mates.length() > 0) {
                mates.append(", ");
            }
            mates.append(o.getName()).append(country != null ? " (" + ContinentalCups.countryName(gameData(), country)
                    + ")" : "");
        }
        Match first = null;
        for (Match m : matches != null ? matches : List.<Match>of()) {
            if ((club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))
                    && (first == null || m.getMatchDateTime().isBefore(first.getMatchDateTime()))) {
                first = m;
            }
        }
        String roundName = roundName(c, round);
        String body = LanguageModLoader.format("cont16_group_body", club.getName(), section.getNumber(), c.name(), key,
                roundName, mates.toString(), first != null ? GameFormat.mediumDate(first.getMatchDateTime().toLocalDate())
                        : "-");
        return post(game, MSG_DRAW, LanguageModLoader.format("cont16_group_title", c.name(), roundName), body, data,
                today, MessagePriority.NORMAL);
    }

    /** The first match of a draw letter's tie, or null (not a draw letter, or a bye). */
    public static Match tieOf(SaveGame game, Message m) {
        if (game == null || m == null || !MSG_DRAW.equals(m.getMessageType()) || !(m.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) m.getActionData()).longValue();
        for (Club club : game.getAllClubs() != null ? game.getAllClubs() : List.<Club>of()) {
            if (club == null) {
                continue;
            }
            for (List<Match> list : java.util.Arrays.asList(club.getScheduledMatches(), club.getPlayedMatches())) {
                for (Match x : list != null ? list : List.<Match>of()) {
                    if (x != null && x.getId() != null && x.getId() == id) {
                        return x;
                    }
                }
            }
        }
        return null;
    }

    /** The second leg of the tie {@code first} opens, or null (a one-match tie). */
    public static Match secondLeg(SaveGame game, CompetitionEdition e, Match first) {
        String path = first.getBracketPath() + "L2";
        for (Match m : ContinentalCups.matches(game, e)) {
            if (path.equals(m.getBracketPath()) && first.getId().equals(m.getParentMatch1Id())) {
                return m;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------ the opponent's card

    /**
     * The opponent's card: name, country, strength (word and stars as seen by a club that has not watched them, D46)
     * and last season's honours.
     */
    public record Opponent(Club club, String country, double rating, String word, PerceptionStars.Rating stars,
            String honours) {
    }

    /** The card of the player's opponent in the tie {@code first} opens (the away side when the player is not in it). */
    public static Opponent opponent(SaveGame game, Match first, ContinentalCompetitions.Competition c) {
        Club me = game.getCurrentClub();
        boolean meHome = me != null && me.getId().equals(first.getHomeClubId());
        Club o = game.getClubById(meHome ? first.getAwayClubId() : me != null && me.getId().equals(first.getAwayClubId())
                ? first.getHomeClubId() : first.getAwayClubId());
        if (o == null) {
            o = new Club("?");
        }
        CompetitionEdition e = edition(game, first);
        String key = e != null && c != null ? e.getDataId().substring(c.id().length() + 1) : null;
        String countryId = countryId(c, key, o);
        String country = countryId != null ? ContinentalCups.countryName(gameData(), countryId)
                : LanguageModLoader.getValue("cont15_country_unknown");
        double rating = ContinentalBackground.rating(c, key, o);
        boolean known = Leagues.of(game, o) != null;
        PerceptionStars.Rating stars = PerceptionStars.around(rating, STRENGTH_CUTS, known ? SPREAD_KNOWN : SPREAD_FOREIGN);
        String word = LanguageModLoader.getValue(STRENGTH_KEY + PerceptionStars.band(rating, STRENGTH_CUTS));
        return new Opponent(o, country, rating, word, stars, honours(game, c, key, o, country));
    }

    /** The opponent's country id: the club's own, a placeholder entrant's slot, a staged entrant's, else null. */
    static String countryId(ContinentalCompetitions.Competition c, String key, Club o) {
        if (o.getCountry() != null && o.getCountry().getDataId() != null) {
            return o.getCountry().getDataId();
        }
        if (c != null && o.getDataId() != null && o.getDataId().startsWith(c.id() + "-")) {
            return o.getDataId().substring(c.id().length() + 1);
        }
        ContinentalCompetitions.Edition row = c != null && key != null ? c.edition(key) : null;
        for (ContinentalCompetitions.Entrant en : row != null ? row.entries() : List.<ContinentalCompetitions.Entrant>of()) {
            if (en.country() != null && (en.club().equalsIgnoreCase(o.getName()) || en.club().equals(o.getDataId()))) {
                return en.country();
            }
        }
        return null;
    }

    /**
     * Last season's honours when the competition tells them: the holders of this cup; else the champions (European
     * Cup) or cup winners (Cup Winners' Cup) of their country; else not known.
     */
    static String honours(SaveGame game, ContinentalCompetitions.Competition c, String key, Club o, String country) {
        if (c == null || key == null) {
            return LanguageModLoader.getValue("cont15_honours_unknown");
        }
        int start = ContinentalSeasonKeys.startYear(key);
        String last = ContinentalSeasonKeys.key(start - 1, c.seasonKey());
        CompetitionEdition before = ContinentalCups.edition(game, c.id(), last);
        ContinentalCompetitions.Edition row = c.edition(last);
        boolean holders = (before != null && o.getId() != null && o.getId().equals(before.getChampionsId()))
                || (row != null && row.fin() != null && row.fin().winner() != null
                        && row.fin().winner().equalsIgnoreCase(o.getName()));
        if (holders) {
            return LanguageModLoader.format("cont15_honours_holders", c.name(), last);
        }
        if ("european-cup".equals(c.id())) {
            return LanguageModLoader.format("cont15_honours_champions", country, last);
        }
        if ("cup-winners-cup".equals(c.id())) {
            return LanguageModLoader.format("cont15_honours_cup_winners", country, last);
        }
        return LanguageModLoader.getValue("cont15_honours_unknown");
    }

    // ------------------------------------------------------------------------------------------ the report line

    /**
     * The result letter's line for a continental match: the competition, round and leg; after a decided tie's last
     * match the aggregate (two legs) and who goes through. Null for any other match.
     */
    public static String reportLine(SaveGame game, Match m) {
        if (game == null || m == null || !ContinentalCups.isContinentalTie(game, m)) {
            return null;
        }
        Competition comp = com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar.competitionOf(game,
                m.getCompetitionId());
        ContinentalCompetitions data = ContinentalCups.data();
        ContinentalCompetitions.Competition c = comp != null && data != null ? data.get(comp.getDataId()) : null;
        CompetitionEdition e = edition(game, m);
        if (c == null || e == null || c.calendar() == null || m.getRound() == null) {
            return null;
        }
        c = c.at(e.getDataId().substring(c.id().length() + 1)); // ER66-04
        String path = m.getBracketPath() != null ? m.getBracketPath() : "";
        String leg = path.endsWith("R") ? "cont15_leg_playoff" : path.endsWith("L2") ? "cont15_leg_second"
                : secondLeg(game, e, m) != null ? "cont15_leg_first" : "cont15_leg_single";
        StringBuilder out = new StringBuilder(LanguageModLoader.format("cont15_report_line", c.name(),
                roundName(c, m.getRound()), LanguageModLoader.getValue(leg)));
        List<Match> chain = ContinentalCups.tieChain(game, m);
        if (path.endsWith("L2") && chain.size() >= 2) {
            Match first = chain.get(0);
            int a = goals(first, first.getHomeClubId()) + goals(m, first.getHomeClubId());
            int b = goals(first, first.getAwayClubId()) + goals(m, first.getAwayClubId());
            out.append(" ").append(LanguageModLoader.format("cont15_report_aggregate", name(game, first.getHomeClubId()),
                    a, b, name(game, first.getAwayClubId())));
        }
        Long through = through(game, e, m);
        if (m.getShootoutHome() != null && m.getShootoutAway() != null) {
            // ER66-09: "Honved won 5-4 on penalties"
            boolean homeWon = m.getShootoutHome() > m.getShootoutAway();
            out.append(" ").append(LanguageModLoader.format("er66_09_single_penalties",
                    name(game, homeWon ? m.getHomeClubId() : m.getAwayClubId()),
                    Math.max(m.getShootoutHome(), m.getShootoutAway()),
                    Math.min(m.getShootoutHome(), m.getShootoutAway())));
        }
        if (through != null) {
            out.append(" ").append(LanguageModLoader.format(Objects.equals(through, e.getChampionsId())
                    ? "cont15_report_won_cup" : "cont15_report_through", name(game, through), c.name()));
        }
        return out.toString();
    }

    /** The club of {@code m}'s tie that is through (a later round, the next pool, the cup), or null while level. */
    static Long through(SaveGame game, CompetitionEdition e, Match m) {
        Long[] sides = { m.getHomeClubId(), m.getAwayClubId() };
        for (Long side : sides) {
            if (side == null) {
                continue;
            }
            if (side.equals(e.getChampionsId())) {
                return side;
            }
            if (Objects.equals(e.getDrawnRounds(), m.getRound()) && e.getDrawPool().contains(side)
                    && !e.getExemptClubsIds().contains(side)) {
                return side;
            }
            for (Match x : ContinentalCups.matches(game, e)) {
                if (x.getRound() != null && x.getRound() > m.getRound()
                        && (side.equals(x.getHomeClubId()) || side.equals(x.getAwayClubId()))) {
                    return side;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------ the foreign press

    /**
     * After a continental match: when the player's club played away abroad, the home paper's line (once per match).
     *
     * @return the letter, or null
     */
    public static Message afterMatch(SaveGame game, Match m) {
        Club me = game != null ? game.getCurrentClub() : null;
        if (me == null || m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || !me.getId().equals(m.getAwayClubId())
                || !ContinentalCups.isContinentalTie(game, m)) {
            return null;
        }
        Club host = game.getClubById(m.getHomeClubId());
        if (host == null || !abroad(game, me, host) || sent(game, MSG_FOREIGN_PRESS, m.getId())) {
            return null;
        }
        Competition comp = com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar.competitionOf(game,
                m.getCompetitionId());
        ContinentalCompetitions data = ContinentalCups.data();
        ContinentalCompetitions.Competition c = comp != null && data != null ? data.get(comp.getDataId()) : null;
        CompetitionEdition e = edition(game, m);
        String key = e != null && c != null ? e.getDataId().substring(c.id().length() + 1) : null;
        String countryId = countryId(c, key, host);
        String country = countryId != null ? ContinentalCups.countryName(gameData(), countryId)
                : LanguageModLoader.getValue("cont15_country_unknown");
        int ours = m.getAwayGoals() != null ? m.getAwayGoals() : 0;
        int theirs = m.getHomeGoals() != null ? m.getHomeGoals() : 0;
        String result = ours > theirs ? "won" : ours == theirs ? "drawn" : "lost";
        String body = LanguageModLoader.format(PRESS_KEY + result, me.getName(), host.getName(), theirs, ours,
                country);
        LocalDate day = m.getMatchDateTime() != null ? m.getMatchDateTime().toLocalDate().plusDays(1)
                : game.getGameDate().toLocalDate();
        Message letter = post(game, MSG_FOREIGN_PRESS, LanguageModLoader.format("cont15_press_title", country,
                host.getName(), me.getName()), body, m.getId(), day, MessagePriority.LOW);
        letter.setSender(SENDER_PRESS);
        return letter;
    }

    /** True when {@code host} is a foreign side to {@code me}: another country, or a club of none of the save's leagues. */
    static boolean abroad(SaveGame game, Club me, Club host) {
        String mine = me.getCountry() != null ? me.getCountry().getDataId() : null;
        String theirs = host.getCountry() != null ? host.getCountry().getDataId() : null;
        if (mine != null && theirs != null) {
            return !mine.equals(theirs);
        }
        return Leagues.of(game, host) == null;
    }

    // ------------------------------------------------------------------------------------------ helpers

    private static Message post(SaveGame game, String type, String title, String body, java.io.Serializable data,
            LocalDate day, MessagePriority priority) {
        Message m = new Message();
        m.setId(game.getIdAllocator().nextId());
        m.setCategory(MessageCategory.CUP);
        m.setMessageType(type);
        m.setPriority(priority);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setMessageTime(day != null ? day.atStartOfDay() : game.getGameDate());
        m.setActionData(data);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setIsMandatory(false);
        if (game.getAllMessages() == null) {
            game.setAllMessages(new java.util.ArrayList<>());
        }
        game.getAllMessages().add(m);
        return m;
    }

    /** True when a letter of {@code type} with {@code data} is already in the save. */
    static boolean sent(SaveGame game, String type, Object data) {
        for (Message m : game.getAllMessages() != null ? game.getAllMessages() : List.<Message>of()) {
            if (m != null && type.equals(m.getMessageType()) && same(data, m.getActionData())) {
                return true;
            }
        }
        return false;
    }

    private static boolean same(Object a, Object b) {
        if (a instanceof Number && b instanceof Number) {
            return ((Number) a).longValue() == ((Number) b).longValue();
        }
        if (a instanceof String && b instanceof String) {
            return head((String) a).equals(head((String) b)); // an entry letter: keyed by its edition id
        }
        return Objects.equals(a, b);
    }

    private static String head(String s) {
        int bar = s.indexOf('|');
        return bar < 0 ? s : s.substring(0, bar);
    }

    private static CompetitionEdition edition(SaveGame game, Match m) {
        Competition comp = com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar.competitionOf(game,
                m.getCompetitionId());
        if (comp == null || comp.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : comp.getEditions()) {
            if (e != null && e.getId() != null && e.getId().equals(m.getCompetitionEditionId())) {
                return e;
            }
        }
        return null;
    }

    private static Competition cupByDataId(SaveGame game, String dataId) {
        for (Competition c : game.getAllCups() != null ? game.getAllCups() : List.<Competition>of()) {
            if (c != null && dataId != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    private static CompetitionEdition lastFinished(Competition cup) {
        CompetitionEdition out = null;
        for (CompetitionEdition e : cup.getEditions() != null ? cup.getEditions() : List.<CompetitionEdition>of()) {
            if (e != null && e.getChampionsId() != null) {
                out = e;
            }
        }
        return out;
    }

    /** The round's name in words ({@code cont_round_*}), else its data id. */
    static String roundName(ContinentalCompetitions.Competition c, int round) {
        String id = ContinentalCups.roundName(c, round);
        String t = LanguageModLoader.getValue(ROUND_KEY + id);
        return t == null || t.isEmpty() || t.startsWith(ROUND_KEY) || t.startsWith("!") ? id : t;
    }

    private static int goals(Match m, Long club) {
        if (club == null) {
            return 0;
        }
        Integer g = club.equals(m.getHomeClubId()) ? m.getHomeGoals() : club.equals(m.getAwayClubId()) ? m.getAwayGoals()
                : null;
        return g != null ? g : 0;
    }

    private static String name(SaveGame game, Long id) {
        Club c = game.getClubById(id);
        return c != null ? c.getName() : String.valueOf(id);
    }

    private static GameData gameData() {
        DatabaseLoader db = ContinentalCups.testData != null ? null : DatabaseLoader.getInstance();
        return db != null ? db.getGameData() : null;
    }
}
