package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-13 (D73, docs/design/ECONOMY_1965.md §3-§6): the money a League shares among its member clubs at season end, in
 * equal shares: the pools promoters' fixture-copyright money (Football League v Littlewoods, from 1959-60, England and
 * Scotland) and television rights (the BBC's <i>Match of the Day</i>, from 1964-65). The sums are data
 * ({@code gamedata/core/finances/league_distributions.json}, spec {@code league_distribution}): one record per body,
 * kind and first season, in engine pounds of that season; a record holds from its season until a later one of the
 * same body and kind. Each club's share is {@code total / members} (the body's member count in the record, so a game
 * that holds only some of its divisions pays each club the same share), booked as a one-off income record in the
 * club's own money ({@link Shortlists#receive}, ECO-06). Every member club is paid, the AI's as well as the player's
 * (D31). Before the first record (1959-60) nothing is paid. Sums are placeholders (D30) until research stages them.
 * <p>
 * ECO-12's League levy off each home gate (from 1946, {@code gate_shares.json}) is pooled here too: the levy a
 * league's clubs paid on its League gates over the season is shared back equally among them at season end.
 */
public final class LeagueDistributions {

    /** The tag of the income record, so the books can name it */
    public static final String TAG = "LEAGUE_DISTRIBUTION";
    /**
     * FU-LEVYTAG: the tag of the levy share, its own line in the books. Saves from before it hold the levy under
     * {@link #TAG}, mixed with pools and TV; the forecast cannot split those records.
     */
    public static final String LEVY_TAG = "LEAGUE_LEVY_SHARE";
    /** The message type of the letter to the player's club */
    public static final String MESSAGE_TYPE = "FINANCE_LEAGUE_DISTRIBUTION";
    public static final String POOLS = "pools";
    public static final String TV = "tv";
    /** ECO-12's gate levy, pooled over the season and paid back out here (not a data record: the season's own sum) */
    public static final String LEVY = "levy";

    /** One share-out: {@code body} pays {@code total} pounds of {@code kind} from season {@code season} to its members. */
    public record Distribution(String id, String body, String kind, int season, BigDecimal total, int members,
            List<String> competitions) {

        /** @return one member club's share in engine pounds, to the penny's hundredth (half up) */
        public BigDecimal share(int clubsFound) {
            int n = members > 0 ? members : clubsFound;
            if (total == null || n <= 0) {
                return BigDecimal.ZERO;
            }
            return total.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP);
        }
    }

    /** A share paid to one club: the distribution and the share in pounds and in the club's own money. */
    public record Payment(Club club, Distribution distribution, BigDecimal pounds, BigDecimal books) {
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static List<Distribution> cached;

    private LeagueDistributions() {
    }

    static final String RESOURCE = "gamedata/core/finances/league_distributions.json";

    /**
     * The shipped records (the core data file read from the classpath), for a game data without the file. DC-06r
     * (D80): no body or competition is named in the code.
     */
    public static List<Distribution> defaults() {
        List<Distribution> s = new ArrayList<>();
        try (java.io.InputStream in = LeagueDistributions.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in == null) {
                return s;
            }
            com.badlogic.gdx.utils.JsonValue root = new com.badlogic.gdx.utils.JsonReader()
                    .parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            for (com.badlogic.gdx.utils.JsonValue v = root.child; v != null; v = v.next) {
                com.badlogic.gdx.utils.JsonValue comps = v.get("competitions");
                s.add(new Distribution(v.getString("id", null), v.getString("body"), v.getString("kind"),
                        v.getInt("season"), new BigDecimal(v.get("total").asString()), v.getInt("members", 0),
                        comps != null ? List.of(comps.asStringArray()) : List.of()));
            }
        } catch (java.io.IOException e) {
            return s;
        }
        return s;
    }

    /** The records of the loaded game data (the defaults without one). */
    public static synchronized List<Distribution> series() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return series(db != null ? db.getGameData() : null);
    }

    /** The records of {@code data} (the defaults when it has none), by season; cached for the last data seen. */
    public static synchronized List<Distribution> series(GameData data) {
        if (data == null) {
            return Collections.unmodifiableList(defaults());
        }
        if (GameData.keyOf(data) != cachedFor) {
            List<Distribution> s = new ArrayList<>();
            for (DataRecord r : data.records("league_distribution", null)) {
                Integer season = r.integer("season");
                BigDecimal total = r.has("total") ? r.decimal("total") : null;
                if (season == null || total == null || r.str("body", null) == null || r.str("kind", null) == null) {
                    continue;
                }
                Integer members = r.has("members") ? r.integer("members") : null;
                List<String> comps = r.has("competitions") ? r.strs("competitions") : List.of();
                s.add(new Distribution(r.str("id", null), r.str("body", null), r.str("kind", null), season, total,
                        members == null ? 0 : members, comps));
            }
            if (s.isEmpty()) {
                s = defaults();
            }
            s.sort(Comparator.comparingInt(Distribution::season));
            cached = Collections.unmodifiableList(s);
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    /**
     * @return the distributions in force for the clubs of competition {@code competitionId} in the season starting in
     *         {@code season}: per body and kind, the latest record at or before it (none before the first record)
     */
    public static List<Distribution> inForce(List<Distribution> series, String competitionId, int season) {
        Map<String, Distribution> latest = new LinkedHashMap<>();
        if (series == null || competitionId == null) {
            return List.of();
        }
        for (Distribution d : series) {
            if (d.season() <= season && d.competitions() != null && d.competitions().contains(competitionId)) {
                Distribution had = latest.get(d.body() + "|" + d.kind());
                if (had == null || d.season() >= had.season()) {
                    latest.put(d.body() + "|" + d.kind(), d);
                }
            }
        }
        return new ArrayList<>(latest.values());
    }

    /**
     * ECO-12 + ECO-13: the League's levy pool of the season, in engine pounds: the {@code leagueLevy} each member club's
     * League home gates paid between {@code from} and {@code to} (inclusive; each club's book money back to pounds).
     */
    public static BigDecimal levyPool(League league, LocalDateTime from, LocalDateTime to) {
        BigDecimal pool = BigDecimal.ZERO;
        if (league == null || league.getLeagueClubs() == null) {
            return pool;
        }
        for (Club c : league.getLeagueClubs()) {
            if (c == null || c.getMatchIncomes() == null) {
                continue;
            }
            for (MatchIncome mi : c.getMatchIncomes()) {
                if (mi == null || mi.getMatchType() == null || mi.getMatchType() != Match.LEAGUE_MATCH
                        || mi.getLeagueLevy().signum() <= 0 || mi.getMatchDate() == null
                        || from != null && mi.getMatchDate().isBefore(from)
                        || to != null && mi.getMatchDate().isAfter(to)) {
                    continue;
                }
                pool = pool.add(BookMoney.toPounds(c, mi.getLeagueLevy()));
            }
        }
        return pool.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Pays every member club of {@code league} its equal share of each distribution in force for the season starting
     * in {@code season} (D31: every club), booked as a one-off income record in the club's own money; no levy pool.
     *
     * @return the payments made (empty before 1959-60 or for a league no record names)
     */
    public static List<Payment> pay(League league, int season, LocalDateTime now, List<Distribution> series) {
        return pay(league, season, null, now, series, false);
    }

    /**
     * {@link #pay} plus, when {@code withLevy}, the season's levy pool ({@link #levyPool} from {@code from} to
     * {@code now}) shared equally among the league's clubs.
     */
    public static List<Payment> pay(League league, int season, LocalDateTime from, LocalDateTime now,
            List<Distribution> series, boolean withLevy) {
        if (league == null || league.getLeagueClubs() == null || league.getLeagueClubs().isEmpty()) {
            return List.of();
        }
        List<Payment> paid = new ArrayList<>();
        List<Club> clubs = league.getLeagueClubs();
        List<Distribution> due = new ArrayList<>(inForce(series, league.getDataId(), season));
        if (withLevy) {
            BigDecimal pool = levyPool(league, from, now);
            if (pool.signum() > 0) {
                due.add(new Distribution("levy-" + league.getDataId() + "-" + season, league.getDataId(), LEVY,
                        season, pool, 0, List.of(String.valueOf(league.getDataId()))));
            }
        }
        for (Distribution d : due) {
            BigDecimal pounds = d.share(clubs.size());
            if (pounds.signum() <= 0) {
                continue;
            }
            for (Club c : clubs) {
                if (c == null) {
                    continue;
                }
                BigDecimal books = BookMoney.toBooks(c, pounds);
                Shortlists.receive(c, pounds, now, tagOf(d));
                paid.add(new Payment(c, d, pounds, books));
            }
        }
        return paid;
    }

    /** @return the ledger tag a payment of {@code d} is booked under: the levy share has its own */
    public static String tagOf(Distribution d) {
        return d != null && LEVY.equals(d.kind()) ? LEVY_TAG : TAG;
    }

    /**
     * @return true when {@code tag} is money the League shared out (pools, TV or the levy share), for readers of total
     *         league income; the pools/TV forecast reads {@link #TAG} alone
     */
    public static boolean isLeagueIncome(String tag) {
        return TAG.equals(tag) || LEVY_TAG.equals(tag);
    }

    /** {@link #pay} with the loaded game data's records and the season's levy pool (since {@code from}). */
    public static List<Payment> pay(League league, int season, LocalDateTime from, LocalDateTime now) {
        return pay(league, season, from, now, series(), true);
    }

    /**
     * @return the letter to {@code club} about its shares in {@code paid} (one line per distribution, each with its why
     *         line), or null when it got none; {@code text} reads a language key with arguments
     */
    public static Message letter(Club club, List<Payment> paid, String seasonName, LocalDateTime now,
            java.util.function.BiFunction<String, Object[], String> text) {
        if (club == null || paid == null) {
            return null;
        }
        StringBuilder body = new StringBuilder();
        BigDecimal sum = BigDecimal.ZERO;
        for (Payment p : paid) {
            if (p.club() != club) {
                continue;
            }
            sum = sum.add(p.books());
            if (body.length() > 0) {
                body.append("\n\n");
            }
            String k = p.distribution().kind();
            String kind = TV.equals(k) || LEVY.equals(k) ? k : POOLS;
            body.append(text.apply("league_dist_line_" + kind,
                    new Object[] { BookMoney.text(club, p.books()), members(p.distribution()) }));
            body.append(' ').append(text.apply("league_dist_why_" + kind, new Object[0]));
        }
        if (body.length() == 0) {
            return null;
        }
        body.append("\n\n").append(text.apply("league_dist_total", new Object[] { BookMoney.text(club, sum) }));
        Message m = new Message();
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(MESSAGE_TYPE);
        m.setPriority(MessagePriority.NORMAL);
        String title = text.apply("league_dist_title", new Object[] { seasonName == null ? "" : seasonName });
        m.setTitle(title);
        m.setPlainTextMessage(body.toString());
        m.setMessageTime(now);
        m.setActionScreen(GameScreenId.FINANCES);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setIsMandatory(false);
        return m;
    }

    private static String members(Distribution d) {
        return d.members() > 0 ? Integer.toString(d.members()) : "";
    }

    /** a language lookup in the shape {@link #letter} takes */
    public static java.util.function.BiFunction<String, Object[], String> language() {
        return com.rndmodgames.localization.LanguageModLoader::format;
    }
}
