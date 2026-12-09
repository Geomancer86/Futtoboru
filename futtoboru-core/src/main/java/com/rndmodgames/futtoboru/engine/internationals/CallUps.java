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
    /** Placeholder (D30): what a reputation of 100 (0) adds to (takes off) the score; 50 is neutral. */
    static final double REPUTATION_WEIGHT = 0.15;
    /**
     * Placeholder (D30): England's sides of 1888-92 were mostly amateurs and gentlemen (the Corinthians gave 38 caps,
     * R-11), so the English selectors favour a gentleman amateur ({@code Player.isGentlemanAmateur}) by this much.
     */
    static final double ENGLISH_AMATEUR_BONUS = 0.05;
    /** Men on an international side. */
    static final int SIDE = 11;
    /** Placeholder (D30): at most this many men of one club are called away on one day, all matches of the day. */
    static final int PER_CLUB = 3;
    /** Placeholder (D30): reputation (0..100) a man gains on the day he plays for his country. */
    static final int REPUTATION_GAIN = 3;

    /** One international: its data id, day, sides (country ids), ground and competition. */
    public record Fixture(String id, LocalDate date, String home, String away, String venue, String competition) {
    }

    /** A man chosen for a fixture, his club and the country he plays for. */
    public record Pick(Player player, Club club, Fixture fixture, String country) {
    }

    private static GameData cachedFor;
    private static List<Fixture> cached = List.of();

    private CallUps() {
    }

    /** The fixtures of the loaded game data (none when nothing is loaded). */
    public static synchronized List<Fixture> current() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return List.of();
        }
        if (data != cachedFor) {
            cached = from(data);
            cachedFor = data;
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
            out.add(new Fixture(r.id(), LocalDate.parse(date), r.str("home"), r.str("away"), r.str("venue", ""),
                    r.str("competition", "")));
        }
        out.sort(Comparator.comparing(Fixture::date));
        return out;
    }

    /** A country's name from the loaded database (its id when unknown). */
    public static String countryName(String id) {
        Country c = DatabaseLoader.getInstance().getCountryByDataId(id);
        return c != null && c.getCommonName() != null ? c.getCommonName() : id;
    }

    /** The day's step for every club, on the loaded data. */
    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        daily(game, today, messages, current(), CallUps::countryName);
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
        List<Club> clubs = ContractManager.uniqueClubs(game);
        Set<String> chosen = new HashSet<>();
        for (Club club : clubs) {
            for (Player p : squad(club)) {
                if (p.getCallUpDate() != null && p.callUpAwayUntil().isBefore(day)) {
                    p.setCallUp(null, null);
                }
                if (p.getCallUpMatch() != null) {
                    chosen.add(p.getCallUpMatch());
                }
            }
        }
        List<Club> pool = null;
        for (Fixture f : fixtures) {
            AwayWindows.Span home = w.span(f, f.home());
            AwayWindows.Span away = w.span(f, f.away());
            LocalDate assemble = home.assemble().isBefore(away.assemble()) ? home.assemble() : away.assemble();
            if (f.date().isBefore(day) || assemble.isAfter(day.plusDays(NOTICE_DAYS)) || chosen.contains(f.id())) {
                continue;
            }
            pool = pool != null ? pool : withMen(game, clubs);
            List<Pick> picks = new ArrayList<>(choose(pool, f, f.home()));
            picks.addAll(choose(pool, f, f.away()));
            for (Pick pick : picks) {
                pick.player().setCallUp(f.date().atStartOfDay(), f.id());
                AwayWindows.Span span = pick.country().equals(f.home()) ? home : away;
                boolean matchDayOnly = span.assemble().equals(f.date()) && span.release().equals(f.date());
                pick.player().setCallUpWindow(matchDayOnly ? null : span.assemble().atStartOfDay(),
                        matchDayOnly ? null : span.release().atStartOfDay()); // NAT-05: null = the old one-day save
                if (messages != null && pick.club() == game.getCurrentClub()) {
                    messages.deliverMessage(letter(pick, countryName));
                }
            }
            picked.addAll(picks);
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
     * LD-12 (LEAGUE_DETAIL 3.6): the clubs selectors may draw men from: those whose level holds men (Squads or more);
     * a club of a Scores, Names or Off level has no squad to call up, so the pool holds only men who exist.
     */
    static List<Club> withMen(SaveGame game, List<Club> clubs) {
        List<Club> out = new ArrayList<>();
        for (Club c : clubs) {
            if (com.rndmodgames.futtoboru.system.newgame.LeagueDetail.hasMen(game, c)) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * The men {@code country}'s selectors choose for {@code fixture}: men of that nationality, available on the day
     * and not chosen for another match of it, whose {@link #score} reaches {@link #SCORE_MIN}; best first (ties by
     * id), at most {@link #SIDE}, at most {@link #PER_CLUB} of one club that day.
     */
    static List<Pick> choose(List<Club> clubs, Fixture fixture, String country) {
        LocalDateTime when = fixture.date().atStartOfDay();
        List<Pick> candidates = new ArrayList<>();
        Map<Club, Integer> away = new IdentityHashMap<>();
        Map<Player, Double> scores = new IdentityHashMap<>();
        Set<Player> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Club club : clubs) {
            for (Player p : squad(club)) {
                if (!seen.add(p)) {
                    continue;
                }
                if (p.getCallUpDate() != null && p.getCallUpDate().toLocalDate().equals(fixture.date())) {
                    away.merge(club, 1, Integer::sum);
                    continue;
                }
                if (!country.equals(nationality(p)) || !Availability.of(p, when).isAvailable()) {
                    continue;
                }
                if ("scotland".equals(country) && com.rndmodgames.futtoboru.engine.recruitment.Bars.sfaBarred(p, fixture.date())
                        && com.rndmodgames.futtoboru.engine.recruitment.Registrations.scottishBan(fixture.date())) {
                    continue; // SCOT-PRO: a man the SFA barred for going south is never capped while barred
                }
                if (com.rndmodgames.futtoboru.engine.recruitment.StateFootball.lostTo(p, country)) {
                    continue; // TRF-15: a strict amateur who turned professional abroad is lost to his side
                }
                double s = score(p, country);
                if (s >= SCORE_MIN) {
                    scores.put(p, s);
                    candidates.add(new Pick(p, club, fixture, country));
                }
            }
        }
        candidates.sort(Comparator.comparingDouble((Pick c) -> -scores.get(c.player()))
                .thenComparing(c -> c.player().getId() != null ? c.player().getId() : Long.MAX_VALUE));
        List<Pick> out = new ArrayList<>();
        for (Pick c : candidates) {
            if (out.size() >= SIDE) {
                break;
            }
            if (away.getOrDefault(c.club(), 0) >= PER_CLUB) {
                continue;
            }
            away.merge(c.club(), 1, Integer::sum);
            out.add(c);
        }
        return out;
    }

    /** The country he can play for: his birth country's id (null when unknown). */
    static String nationality(Player p) {
        Person person = p.getPerson();
        return person != null && person.getCountry() != null ? person.getCountry().getDataId() : null;
    }

    /**
     * The selectors' score: his ability (0..1, {@link ContractTerms#ability}), his standing ({@code (reputation - 50)
     * / 50 * REPUTATION_WEIGHT}) and, for England, the gentleman amateur's favour.
     */
    static double score(Player p, String country) {
        Integer rep = p.getPerson() != null ? p.getPerson().getReputation() : null;
        double s = ContractTerms.ability(p) + ((rep != null ? rep : 50) - 50) / 50.0 * REPUTATION_WEIGHT;
        if ("england".equals(country) && p.isGentlemanAmateur()) {
            s += ENGLISH_AMATEUR_BONUS;
        }
        return s;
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

    private static String fullName(Player p) {
        Person person = p.getPerson();
        if (person == null) {
            return String.valueOf(p.getId());
        }
        String first = person.getName() == null ? "" : person.getName();
        String last = person.getLastname() == null ? "" : person.getLastname();
        return (first + " " + last).trim();
    }

    /** The why line: "Ross is wanted for Scotland against England at Kennington Oval, London." */
    public static String why(Pick pick, Function<String, String> countryName) {
        Fixture f = pick.fixture();
        String opponent = pick.country().equals(f.home()) ? f.away() : f.home();
        return LanguageModLoader.format("msg_callup_why", surname(pick.player()), countryName.apply(pick.country()),
                countryName.apply(opponent), f.venue());
    }

    static Message letter(Pick pick, Function<String, String> countryName) {
        Fixture f = pick.fixture();
        String date = GameFormat.mediumDate(f.date());
        String country = countryName.apply(pick.country());
        String text = LanguageModLoader.format("msg_callup_text", country, f.competition(), fullName(pick.player()),
                date) + "\n\n" + why(pick, countryName);
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_CALL_UP);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("msg_callup_title", fullName(pick.player()), country, date));
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
