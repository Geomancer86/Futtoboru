package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CALL-UP (D44: call-ups before 1.0, the national side itself in 1.x): on a Home Championship day
 * ({@code gamedata/core/internationals/home_championship.json}) each country's selectors call up the best men of its
 * nationality playing for the game's clubs, every club alike (D31). {@link #NOTICE_DAYS} before the match the man is
 * chosen and his club's secretary gets a letter naming the match, the day and a why line ("Ross is wanted for
 * Scotland against England at Kennington Oval, London"); from the assemble to the release day of his away window
 * (NAT-05, {@link AwayWindows}; the match day alone by default) he is away ({@link Availability.Reason#CALLED_UP}),
 * gaining {@link #REPUTATION_GAIN} as he leaves; the day after, the call-up is cleared. The choice draws no random numbers:
 * the same world gives the same men.
 */
public final class CallUps {

    public static final String MSG_CALL_UP = "CALL_UP";

    /** Placeholder (D30): days between the selectors' letter and the match. */
    static final int NOTICE_DAYS = 7;
    /** Placeholder (D30): the score a man needs to be chosen (ability 0..1 plus his standing, see {@link #score}). */
    static final double SCORE_MIN = 0.55;
    /**
     * NAT-03: the side size, the per-club cap, the amateur favour (England's sides of 1888-92 were mostly gentlemen,
     * R-11) and the SFA ban are dated {@code national_selection} rows ({@code selection.json}); these two are only the
     * answer for a country that has no row for the day.
     */
    static final int SIDE = 11;
    static final int PER_CLUB = 3;
    /** The match kind whose squad size the row names for these days. */
    static final String KIND = "home-championship";
    /** Placeholder (D30): reputation (0..100) a man gains on the day he plays for his country. */
    static final int REPUTATION_GAIN = 3;

    /** One international: its data id, day, sides (country ids), ground and competition. */
    public record Fixture(String id, LocalDate date, String home, String away, String venue, String competition) {
    }

    /** A man chosen for a fixture, his club and the country he plays for. */
    public record Pick(Player player, Club club, Fixture fixture, String country) {
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static List<Fixture> cached = List.of();

    private CallUps() {
    }

    private static Object nationalFor; // GameData.keyOf: never the data itself
    private static NationalData national;

    /** NAT-03: the selection rows of the loaded game data (null when nothing is loaded). */
    public static synchronized NationalData national() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return null;
        }
        if (GameData.keyOf(data) != nationalFor) {
            national = NationalData.of(data);
            nationalFor = GameData.keyOf(data);
        }
        return national;
    }

    /** The selection row of {@code country} that covers {@code day}, or null. */
    static NationalData.Selection rule(NationalData data, String country, LocalDate day) {
        return data == null || country == null ? null : data.selection(country, day);
    }

    /** The fixtures of the loaded game data (none when nothing is loaded). */
    public static synchronized List<Fixture> current() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return List.of();
        }
        if (GameData.keyOf(data) != cachedFor) {
            cached = from(data);
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    /** @return the fixtures of {@code internationals/home_championship.json}, by day then file order */
    public static List<Fixture> from(GameData data) {
        List<Fixture> out = new ArrayList<>();
        for (DataRecord r : data.records("international_match", null)) {
            String date = r.str("date");
            if (date == null || date.length() != 10) {
                continue;
            }
            // NAT-08 (D31): the data id from the record (an international_match is a kind without ids: r.id() is null)
            out.add(new Fixture(r.str("id"),LocalDate.parse(date), r.str("home"), r.str("away"), r.str("venue", ""),
                    r.str("competition", "")));
        }
        // NAT66B-07: one fixture set: the round-robins of the tournament files (the Home Championship) are internationals too,
        // so their men are called up, the manager gets his squad letter and the match day finds them
        Set<String> known = new HashSet<>();
        for (Fixture f : out) {
            known.add(f.id());
        }
        for (String competition : Tournament.competitions(data)) {
            NationalData.Competition meta = Tournament.meta(data, competition);
            if (meta == null || !"round-robin".equals(meta.kind())) {
                continue;
            }
            for (Tournament.Fixture t : Tournament.sourced(data, competition)) { // the sourced editions only
                if (t.home() != null && t.away() != null && t.id() != null && known.add(t.id())) {
                    out.add(new Fixture(t.id(), t.date(), t.home(), t.away(), t.venue() == null ? "" : t.venue(),
                            t.competition()));
                }
            }
        }
        out.sort(Comparator.comparing(Fixture::date));
        return out;
    }

    /** NAT66B-07: the name a letter gives a fixture's competition: a tournament's period name, else the data's text. */
    static String competitionName(Fixture f) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db == null ? null : db.getGameData();
        NationalData.Competition meta = data == null || f.competition() == null ? null
                : Tournament.meta(data, f.competition());
        return meta == null ? f.competition() : meta.nameOn(f.date());
    }

    /**
     * NATREV-03: where a friendly or tour of {@code home} is played: the side's national ground from {@code sides.json},
     * else (placeholder, D30) the host country's name; never empty.
     */
    public static String groundOf(String home) {
        NationalData.Side side = national().side(home);
        if (side != null && side.homeGrounds() != null && !side.homeGrounds().isEmpty()) {
            return side.homeGrounds().get(0);
        }
        return countryName(home);
    }

    /** A country's name from the loaded database (its id when unknown). */
    public static String countryName(String id) {
        Country c = DatabaseLoader.getInstance().getCountryByDataId(id);
        com.rndmodgames.futtoboru.system.SaveGame game = com.rndmodgames.futtoboru.engine.era.EraRules.currentGame();
        if (c != null && game != null && game.getGameDate() != null) { // NATREV-09: the name the side bore that day
            LocalDate day = game.getGameDate().toLocalDate();
            NationalData.Side side = national() == null ? null : national().side(id);
            String own = side == null ? null : side.nameOn(day); // NATREV-11: the side's name before its country's
            String dated = own != null ? own : c.getNameOn(day);
            if (dated != null) {
                return dated;
            }
        }
        return c != null && c.getCommonName() != null ? c.getCommonName() : id;
    }

    /** The day's step for every club, on the loaded data. */
    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        if (today != null) { // NATARG-14: the player's side's AI-arranged matches come as an offer letter, not silently
            NationalInvites.daily(game, today.toLocalDate(), messages, aiRaw(game, today.toLocalDate(), current()));
        }
        daily(game, today, messages, today == null ? current() : withAi(game, today.toLocalDate(), current()),
                CallUps::countryName);
    }

    /**
     * The sourced fixtures plus those only this career has: the matches the player arranged (NAT-18) and the play-offs
     * of qualifying groups whose leaders ended level (NAT66C-01b).
     */
    private static List<Fixture> withCareers(SaveGame game, LocalDate day, List<Fixture> sourced) {
        if (game == null) {
            return sourced;
        }
        List<Fixture> playOffs = QualifyingGroups.playOffs(game, day);
        if (playOffs.isEmpty() && game.getArrangedFriendlies().isEmpty()) {
            return sourced;
        }
        List<Fixture> all = new ArrayList<>(sourced);
        all.addAll(playOffs);
        all.addAll(game.getArrangedFriendlies());
        return all;
    }

    /** NAT-12: the AI windows' fixtures of the coming weeks, every side's, beside the sourced and arranged ones. */
    static List<Fixture> aiRaw(SaveGame game, LocalDate day, List<Fixture> sourced) {
        List<Fixture> base = withCareers(game, day, sourced);
        return AiWindows.upcoming(game, day, AiWindows.LOOKAHEAD_DAYS, base);
    }

    /** NAT-12: the sourced fixtures plus the AI friendlies and tours of the coming weeks (none without window rows). */
    static List<Fixture> withAi(SaveGame game, LocalDate day, List<Fixture> sourced) {
        List<Fixture> base = withCareers(game, day, sourced);
        List<Fixture> ai = NationalInvites.withoutMine(game, AiWindows.upcoming(game, day, AiWindows.LOOKAHEAD_DAYS, base));
        if (ai.isEmpty()) {
            return base;
        }
        List<Fixture> all = new ArrayList<>(base);
        all.addAll(ai);
        return all;
    }

    /**
     * Clears call-ups whose day has passed, chooses the men for every fixture within {@link #NOTICE_DAYS} not chosen
     * yet (letters to the player's club), then sends away the men whose match is today (reputation gain).
     *
     * @return the men chosen today, every club
     */
    public static List<Pick> daily(SaveGame game, LocalDateTime today, MessageManager messages, List<Fixture> fixtures,
            Function<String, String> countryName) {
        return daily(game, today, messages, fixtures, countryName, AwayWindows.current());
    }

    /**
     * NAT-05 (D88): as above, each man away from his window's assemble day to its release day ({@link AwayWindows}):
     * the letter goes {@link #NOTICE_DAYS} before the assemble day, he is away (and gains his standing) from the
     * assemble day, and back the day after the release day.
     */
    public static List<Pick> daily(SaveGame game, LocalDateTime today, MessageManager messages, List<Fixture> fixtures,
            Function<String, String> countryName, AwayWindows windows) {
        AwayWindows w = windows != null ? windows : AwayWindows.NONE;
        List<Pick> picked = new ArrayList<>();
        if (game == null || today == null || fixtures == null || fixtures.isEmpty()) {
            return picked;
        }
        LocalDate day = today.toLocalDate();
        List<Club> clubs = NationalCapped.uniqueClubs(game, today.toLocalDate());
        Set<String> chosen = new HashSet<>();
        for (Club club : clubs) {
            for (Player p : squad(club)) {
                if (p.getCallUpDate() != null && p.callUpMatches().size() > 1
                        && p.getCallUpDate().toLocalDate().isBefore(day)) { // NATARG-13: his first match is played
                    p.dropCallUp(p.getCallUpMatch());
                }
                if (p.getCallUpDate() != null && p.callUpAwayUntil().isBefore(day)) {
                    p.setCallUp(null, null);
                }
                chosen.addAll(p.callUpMatches());
            }
        }
        NationalWithdrawals.daily(game, today, messages, fixtures, clubs, w, countryName); // NAT66C-02
        List<Club> pool = null;
        for (Fixture f : fixtures) {
            AwayWindows.Span home = w.span(f, f.home());
            AwayWindows.Span away = w.span(f, f.away());
            LocalDate assemble = home.assemble().isBefore(away.assemble()) ? home.assemble() : away.assemble();
            if (f.date().isBefore(day) || assemble.isAfter(day.plusDays(NOTICE_DAYS)) || chosen.contains(f.id())) {
                continue;
            }
            pool = pool != null ? pool : withMen(game, clubs);
            NationalData nat = national();
            List<Pick> picks = new ArrayList<>(NationalPool.picks(game, pool, f, f.home(), nat, managerNudge(game, nat, f, f.home())));
            picks.addAll(NationalPool.picks(game, pool, f, f.away(), nat, managerNudge(game, nat, f, f.away())));
            for (Pick pick : picks) {
                callUp(pick.player(), f, pick.country().equals(f.home()) ? home : away);
                if (messages != null && pick.club() == game.getCurrentClub()) {
                    messages.deliverMessage(letter(pick, countryName));
                }
            }
            picked.addAll(picks);
            String mine = NationalJob.country(game);
            if (messages != null && mine != null && (mine.equals(f.home()) || mine.equals(f.away()))) {
                messages.deliverMessage(squadLetter(f, mine, picks, countryName)); // NAT-14a: the desk's own letter
            }
        }
        for (Club club : clubs) {
            for (Player p : squad(club)) {
                if (p.getCallUpDate() != null && !day.isBefore(p.callUpAwayFrom()) && !day.isAfter(p.callUpAwayUntil())
                        && !p.isCallUpActive()) {
                    p.setCallUpActive(true);
                    Person person = p.getPerson();
                    if (person != null && p.getInjury() == null) { // a man hurt since the letter does not play
                        int rep = person.getReputation() != null ? person.getReputation() : 50;
                        person.setReputation(Math.min(100, rep + REPUTATION_GAIN));
                    }
                }
            }
        }
        return picked;
    }

    /**
     * Calls {@code p} for {@code f} on its window (NAT-05: null window = the match day alone). NATARG-13: a man already
     * called for another match keeps it and gains this one; his window grows to cover both.
     */
    static void callUp(Player p, Fixture f, AwayWindows.Span span) {
        boolean matchDayOnly = span.assemble().equals(f.date()) && span.release().equals(f.date());
        if (p.getCallUpMatch() == null || p.getCallUpDate() == null || p.isCalledFor(f.id())) {
            p.setCallUp(f.date().atStartOfDay(), f.id());
            p.setCallUpWindow(matchDayOnly ? null : span.assemble().atStartOfDay(),
                    matchDayOnly ? null : span.release().atStartOfDay());
            return;
        }
        LocalDate from = p.callUpAwayFrom().isBefore(span.assemble()) ? p.callUpAwayFrom() : span.assemble();
        LocalDate until = p.callUpAwayUntil().isAfter(span.release()) ? p.callUpAwayUntil() : span.release();
        p.addCallUp(f.date().atStartOfDay(), f.id());
        p.setCallUpWindow(from.atStartOfDay(), until.atStartOfDay());
    }

    /**
     * LD-12 (LEAGUE_DETAIL 3.6): the clubs selectors may draw men from: those whose level holds men (Squads or more);
     * a club of a Scores, Names or Off level has no squad to call up, so the pool holds only men who exist.
     */
    static List<Club> withMen(SaveGame game, List<Club> clubs) {
        List<Club> out = new ArrayList<>();
        for (Club c : clubs) {
            if (NationalCapped.isHolder(c) || com.rndmodgames.futtoboru.system.newgame.LeagueDetail.hasMen(game, c)) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * The men {@code country}'s selectors choose for {@code fixture}: men of that nationality, available on the day
     * and not chosen for another match of it, whose {@link #score} reaches {@link #SCORE_MIN}; best first (ties by
     * id), at most the row's side size, at most its per-club cap of one club that day.
     */
    static List<Pick> choose(List<Club> clubs, Fixture fixture, String country) {
        return choose(clubs, fixture, country, national());
    }

    static List<Pick> choose(List<Club> clubs, Fixture fixture, String country, NationalData national) {
        return choose(clubs, fixture, country, national, null);
    }

    /** NAT-13: the trait nudge of the manager of {@code country} on the fixture's day (null: a committee picks). */
    static java.util.function.ToDoubleFunction<NationalSelection.Chosen> managerNudge(SaveGame game, NationalData national,
            Fixture f, String country) {
        return NationalManagers.nudge(NationalManagers.ensure(game, national, country, f.date()), country);
    }

    static List<Pick> choose(List<Club> clubs, Fixture fixture, String country, NationalData national,
            java.util.function.ToDoubleFunction<NationalSelection.Chosen> nudge) {
        NationalData.Selection row = rule(national, country, fixture.date());
        NationalSelection.Params params = NationalSelection.Params.of(row == null ? null : row.rules(), KIND, SIDE,
                PER_CLUB, null, SCORE_MIN);
        NationalSelection.Squad squad = NationalSelection.choose(clubs, country, fixture.date(), params,
                p -> p.getCallUpDate() != null && p.getCallUpDate().toLocalDate().equals(fixture.date()), nudge);
        List<Pick> out = new ArrayList<>();
        for (NationalSelection.Chosen c : squad.xi(params.size())) {
            out.add(new Pick(c.player(), c.club(), fixture, country));
        }
        return out;
    }

    /** The country he can play for: his birth country's id (null when unknown). */
    static String nationality(Player p) {
        return NationalSelection.nationality(p);
    }

    /** The selectors' score, see {@link NationalSelection#score}. */
    static double score(Player p, String country, LocalDate day) {
        NationalData.Selection row = rule(national(), country, day);
        return score(p, country, row == null ? null : row.rules());
    }

    static double score(Player p, String country, NationalData.SelectionRules rules) {
        return NationalSelection.score(p, rules);
    }

    private static List<Player> squad(Club club) {
        if (club == null || club.getPlayers() == null) {
            return List.of();
        }
        List<Player> out = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    private static String surname(Player p) {
        Person person = p.getPerson();
        if (person == null) {
            return String.valueOf(p.getId());
        }
        String last = person.getLastname();
        return last != null && !last.isBlank() ? last : fullName(p);
    }

    static String fullName(Player p) {
        Person person = p.getPerson();
        if (person == null) {
            return String.valueOf(p.getId());
        }
        return fullNameOf(person);
    }

    static String fullNameOf(Person person) {
        String first = person.getName() == null ? "" : person.getName();
        String last = person.getLastname() == null ? "" : person.getLastname();
        return (first + " " + last).trim();
    }

    /**
     * NAT-03: the letter's wording follows the row's {@code mode}: a committee (or a technical commission) "has chosen",
     * a manager "has named" (Mr Surname from the row's {@code person}); both when the committee keeps the final say.
     */
    static String body(Pick pick, String country, String date, NationalData.Selection row) {
        return body(pick, country, date, row, fullName(pick.player()));
    }

    /** LINK-ALL-01: {@link #body} with the man's name as the caller wrote it (a {@link LetterTokens} link, or plain) */
    static String body(Pick pick, String country, String date, NationalData.Selection row, String man) {
        String mode = row == null ? "committee" : row.mode();
        String person = row == null ? null : row.person();
        if (person != null && !person.isBlank()) {
            String mr = LanguageModLoader.getValue("form_of_address_title") + " " + person.substring(person.lastIndexOf(' ') + 1);
            if ("manager".equals(mode)) {
                return LanguageModLoader.format("msg_callup_text_manager", country, competitionName(pick.fixture()), man,
                        date, mr);
            }
            if ("committee-manager".equals(mode)) {
                return LanguageModLoader.format("msg_callup_text_both", country, competitionName(pick.fixture()), man,
                        date, mr);
            }
        }
        return LanguageModLoader.format("msg_callup_text_committee", country, competitionName(pick.fixture()), man, date);
    }

    /** The why line: "Ross is wanted for Scotland against England at Kennington Oval, London." */
    public static String why(Pick pick, Function<String, String> countryName) {
        return LetterTokens.strip(whyMarked(pick, countryName, surname(pick.player())));
    }

    /** LINK-ALL-03: a country named in a letter, marked so the letter links to its page (plain when it has no record) */
    public static String linked(String id, Function<String, String> countryName) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return LetterTokens.country(db == null || id == null ? null : db.getCountryByDataId(id), countryName.apply(id));
    }

    /** LINK-ALL-03: {@link #linked(String, Function)} with the loaded database's name */
    public static String linked(String id) {
        return linked(id, CallUps::countryName);
    }

    /** LINK-ALL-01: {@link #why} with the man's short name as the caller wrote it (a link, or plain) */
    static String whyMarked(Pick pick, Function<String, String> countryName, String shortName) {
        Fixture f = pick.fixture();
        String opponent = pick.country().equals(f.home()) ? f.away() : f.home();
        String caps = capsWhy(pick); // NAT-ARG67b: "capped 12 times by 1967" for a sourced international
        if (f.venue() == null || f.venue().isBlank()) { // ENGREV-02: no venue on record: no "at ."
            return LanguageModLoader.format("msg_callup_why_novenue", shortName,
                    linked(pick.country(), countryName), linked(opponent, countryName)) + caps;
        }
        return LanguageModLoader.format("msg_callup_why", shortName, linked(pick.country(), countryName),
                linked(opponent, countryName), f.venue()) + caps;
    }

    /** NAT-ARG67b: the sourced-caps clause of a pick's why line (with its leading space), or "" for any other man. */
    static String capsWhy(Pick pick) {
        LocalDate day = pick.fixture().date();
        int n = NationalCapped.sourcedCaps(pick.player(), day);
        return n <= 0 ? "" : " " + LanguageModLoader.format("nat67b_why", n, day.getYear());
    }

    /** NAT-14a: the player's side's squad for {@code f}, one letter to the national manager naming every man and club. */
    static Message squadLetter(Fixture f, String country, List<Pick> picks, Function<String, String> countryName) {
        StringBuilder men = new StringBuilder();
        for (Pick pick : picks) {
            if (country.equals(pick.country())) {
                men.append(LanguageModLoader.format("nat_squad_letter_man",
                        LetterTokens.player(pick.player(), fullName(pick.player())), // LINK-ALL-01
                        pick.club() == null || pick.club().getName() == null ? "" : LetterTokens.club(pick.club())))
                        .append('\n');
            }
        }
        if (men.length() == 0) {
            men.append(LanguageModLoader.getValue("nat_squad_letter_none")).append('\n');
        }
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(NationalJob.MSG_SQUAD);
        m.setPriority(MessagePriority.NORMAL);
        // NATARG-18: home v away, whichever side the player manages
        m.setTitle(LanguageModLoader.format("nat_squad_letter_title", countryName.apply(f.home()),
                countryName.apply(f.away()), GameFormat.mediumDate(f.date())));
        LetterTokens.set(m, LanguageModLoader.format("nat_squad_letter_text", linked(f.home(), countryName),
                linked(f.away(), countryName), GameFormat.mediumDate(f.date())) + "\n\n" + men.toString().stripTrailing());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    static Message letter(Pick pick, Function<String, String> countryName) {
        Fixture f = pick.fixture();
        String date = GameFormat.mediumDate(f.date());
        String country = countryName.apply(pick.country());
        String text = body(pick, linked(pick.country(), countryName), date, rule(national(), pick.country(), f.date()),
                LetterTokens.player(pick.player(), fullName(pick.player()))) + "\n\n"
                + whyMarked(pick, countryName, LetterTokens.player(pick.player(), surname(pick.player())));
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_CALL_UP);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("msg_callup_title", fullName(pick.player()), country, date));
        LetterTokens.set(m, text); // LINK-ALL-01
        m.setActionData("natspare:" + pick.player().getId()); // NAT-22: the inbox offers "ask to spare him"
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
