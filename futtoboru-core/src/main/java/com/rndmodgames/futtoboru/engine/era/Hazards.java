package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.GroundBuilt;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * W-09 (WORLD_SETTINGS 4.6 and 5): hazards of the world's own state, Living History only (Sandbox when its
 * {@link #SANDBOX_KEY} tick is on; Historical never rolls). Once a month, on the 1st, each club (the player's and the AI's
 * alike) is drawn for each kind: chance {@code base x cause}, from {@code fork("hazards").fork(kind).fork(yyyymm)}
 * (and a fork per club). Two kinds:
 * <ul>
 * <li>{@link #CROWD}: cause = how far a recent gate rose over the ground's safe capacity (the best gate of the last 60
 * days; "ground condition" is not tracked, so ground age from {@code builtYear}/the built list scales it). Effect: dead
 * and injured spectators, a fine, the condemned part of the ground (capacity cut). Feeds {@code crowd-safety}.</li>
 * <li>{@link #CLUB}: cause = the club's debt level (BudgetManager; level 2 and 3). Effect: the club is taken over, its
 * debt written off (the club is never deleted: no place opens). Feeds {@code solvency}.</li>
 * </ul>
 * The news goes to the secretary on the day, the follow-up (inquest or campaign, a letter) {@code followUpDays} later.
 * Each hazard is a line of {@link SaveGame#getHazardLog()} (optional), and raises the pressure word it feeds
 * ({@link #bump}) for {@code windowMonths}, so W-05's meetings can respond. Numbers are placeholders (D30), read from
 * {@code era/livinghistory.json} under {@code hazards}.
 */
public final class Hazards {

    public static final String CROWD = "crowd-collapse";
    public static final String CLUB = "club-collapse";
    public static final List<String> KINDS = List.of(CROWD, CLUB);

    /** world key: "true" turns hazards on in a Sandbox career (its hazards tick) */
    public static final String SANDBOX_KEY = "sandboxHazards";

    private static final String TITLE = "_title";
    private static final String TEXT = "_text";

    public static final String MSG_NEWS = "HAZARD_NEWS";
    public static final String MSG_FOLLOW_UP = "HAZARD_FOLLOW_UP";

    /** One kind's numbers. */
    public record Kind(String id, String pressure, Map<String, Double> n) {
        double num(String key, double dflt) {
            Double v = n.get(key);
            return v == null ? dflt : v;
        }
    }

    private static volatile Map<String, Kind> shipped;

    private Hazards() {
    }

    // ------------------------------------------------------------------------------------------------ data

    public static Map<String, Kind> data() {
        Map<String, Kind> d = shipped;
        if (d == null) {
            d = parse(read());
            shipped = d;
        }
        return d;
    }

    static Map<String, Kind> parse(String json) {
        Map<String, Kind> out = new LinkedHashMap<>();
        if (json == null) {
            return out;
        }
        JsonValue h = new JsonReader().parse(json).get("hazards");
        if (h == null) {
            return out;
        }
        for (JsonValue k = h.child; k != null; k = k.next) {
            Map<String, Double> n = new LinkedHashMap<>();
            String pressure = null;
            for (JsonValue v = k.child; v != null; v = v.next) {
                if (v.isNumber()) {
                    n.put(v.name(), v.asDouble());
                } else if ("pressure".equals(v.name())) {
                    pressure = v.asString();
                }
            }
            out.put(k.name(), new Kind(k.name(), pressure, n));
        }
        return out;
    }

    private static String read() {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = Hazards.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(LivingHistoryData.CONSTANTS)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    /** True when this game rolls hazards: Living History, or Sandbox with its hazards tick on. */
    public static boolean active(SaveGame game) {
        WorldMode mode = WorldOptions.worldMode(game);
        return mode == WorldMode.LIVING_HISTORY
                || mode == WorldMode.SANDBOX && "true".equals(game.getWorld().get(SANDBOX_KEY));
    }

    // ------------------------------------------------------------------------------------------------ causes

    /** The crowd cause of a club's ground (0 = none, 1 = a full gate at the limit, more over it), scaled by ground age. */
    public static double crowdCause(Club club, LocalDate today, Kind k) {
        Stadium s = club.getStadium();
        if (s == null || s.getCapacity() == null || s.getCapacity() <= 0 || club.getPlayedMatches() == null) {
            return 0;
        }
        double best = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null
                    || m.getAttendance() == null || !club.getId().equals(m.getHomeClubId())) {
                continue;
            }
            LocalDate d = m.getMatchDateTime().toLocalDate();
            if (d.isAfter(today) || d.isBefore(today.minusDays((long) k.num("gateDays", 60)))) {
                continue;
            }
            best = Math.max(best, (double) m.getAttendance() / s.getCapacity());
        }
        double from = k.num("fullFrom", 0.8);
        double over = Math.min(2.0, Math.max(0, (best - from) / (1 - from)));
        if (over <= 0) {
            return 0;
        }
        double ageYears = Math.max(1, k.num("ageYears", 40));
        return over * (1 + Math.min(groundAge(s, today), ageYears) / ageYears);
    }

    private static int groundAge(Stadium s, LocalDate today) {
        Integer built = s.getBuiltYear();
        if (built == null && s.getBuilt() != null) {
            for (GroundBuilt g : s.getBuilt()) {
                built = built == null ? g.getYear() : Math.min(built, g.getYear());
            }
        }
        return built == null ? 0 : Math.max(0, today.getYear() - built);
    }

    /** The club cause: 0 below {@code minDebtLevel}, then 1 at that level and 2 at the next (BudgetManager.debtLevel). */
    public static double clubCause(Club club, Kind k) {
        int level = BudgetManager.debtLevel(club);
        int min = (int) k.num("minDebtLevel", 2);
        return level < min ? 0 : level - min + 1;
    }

    /** The monthly chance of a club's hazard: {@code base x cause}, at most 1. */
    public static double chance(Kind k, double cause) {
        return Math.min(1.0, k.num("base", 0) * cause);
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * The daily hook: on the 1st, the month's draw for every club and kind; every day, the follow-ups that are due.
     *
     * @return the log keys of the hazards that fired today
     */
    public static List<String> daily(SaveGame game, LocalDate today, RandomSource root, MessageManager messages) {
        return daily(game, today, root, messages, data());
    }

    static List<String> daily(SaveGame game, LocalDate today, RandomSource root, MessageManager messages,
            Map<String, Kind> data) {
        List<String> fired = new ArrayList<>();
        if (game == null || today == null || root == null || !active(game)) {
            return fired;
        }
        if (today.getDayOfMonth() == 1) {
            List<Club> clubs = new ArrayList<>(ContractManager.uniqueClubs(game));
            clubs.sort(Comparator.comparing(Club::getId, Comparator.nullsFirst(Comparator.naturalOrder())));
            String ym = String.format(Locale.ROOT, "%04d%02d", today.getYear(), today.getMonthValue());
            for (String id : KINDS) {
                Kind k = data.get(id);
                if (k == null) {
                    continue;
                }
                RandomSource stream = root.fork("hazards").fork(id).fork(ym);
                for (Club club : clubs) {
                    if (club.getId() == null) {
                        continue;
                    }
                    double cause = CROWD.equals(id) ? crowdCause(club, today, k) : clubCause(club, k);
                    RandomSource draw = stream.fork("club" + club.getId());
                    if (cause > 0 && draw.nextDouble() < chance(k, cause)) {
                        fired.add(strike(game, club, k, cause, today, draw, messages));
                    }
                }
            }
        }
        followUps(game, today, messages, data);
        return fired;
    }

    private static String strike(SaveGame game, Club club, Kind k, double cause, LocalDate today, RandomSource rng,
            MessageManager messages) {
        StringBuilder v = new StringBuilder("cause=").append(String.format(Locale.ROOT, "%.2f", cause));
        if (CROWD.equals(k.id())) {
            int dead = 1 + rng.nextInt((int) Math.max(1, k.num("deadMax", 6)));
            int injured = dead * (2 + rng.nextInt((int) Math.max(1, k.num("injuredPerDead", 8))));
            Stadium s = club.getStadium();
            s.setCapacity((int) Math.round(s.getCapacity() * (1 - k.num("lossShare", 0.2))));
            club.setClubBalance(balance(club).subtract(BigDecimal.valueOf(k.num("fine", 50))));
            v.append(";dead=").append(dead).append(";injured=").append(injured);
        } else {
            club.setClubBalance(BigDecimal.ZERO);
        }
        LocalDate follow = today.plusDays((long) k.num("followUpDays", 30));
        v.append(";follow=").append(follow);
        String key = today + " " + k.id() + " " + club.getId();
        game.getHazardLog().put(key, v.toString());
        if (messages != null && game.getCurrentClub() != null) {
            messages.deliverMessage(message(MSG_NEWS, k, club, today, fields(v.toString()), false));
        }
        return key;
    }

    private static BigDecimal balance(Club club) {
        return club.getClubBalance() == null ? BigDecimal.ZERO : club.getClubBalance();
    }

    private static void followUps(SaveGame game, LocalDate today, MessageManager messages, Map<String, Kind> data) {
        for (Map.Entry<String, String> e : new ArrayList<>(game.getHazardLog().entrySet())) {
            Map<String, String> f = fields(e.getValue());
            if (!today.toString().equals(f.get("follow"))) {
                continue;
            }
            String[] key = e.getKey().split(" ");
            Kind k = data.get(key[1]);
            Club club = game.getClubById(Long.valueOf(key[2]));
            game.getHazardLog().put(e.getKey(), e.getValue().replace("follow=" + today, "follow=done"));
            if (k != null && club != null && messages != null && game.getCurrentClub() != null) {
                messages.deliverMessage(message(MSG_FOLLOW_UP, k, club, LocalDate.parse(key[0]), f, true));
            }
        }
    }

    private static Message message(String type, Kind k, Club club, LocalDate when, Map<String, String> f,
            boolean followUp) {
        String what = followUp ? "followup" : "news";
        String stem = "hazard_" + k.id().replace('-', '_') + "_" + what;
        Object[] args = { club.getName(), f.getOrDefault("dead", "0"), f.getOrDefault("injured", "0"),
                GameFormat.mediumDate(when) };
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format(stem + TITLE, args));
        m.setPlainTextMessage(LanguageModLoader.format(stem + TEXT, args));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    static Map<String, String> fields(String value) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String p : value.split(";")) {
            int i = p.indexOf('=');
            if (i > 0) {
                out.put(p.substring(0, i), p.substring(i + 1));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ pressure

    /**
     * The rise a pressure word has from hazards that fired in {@code [from, to]} and within the kind's
     * {@code windowMonths} of {@code to} (0 for a word no hazard feeds; Historical has no log).
     */
    public static double bump(SaveGame game, String word, LocalDate from, LocalDate to) {
        return bump(game, word, from, to, data());
    }

    static double bump(SaveGame game, String word, LocalDate from, LocalDate to, Map<String, Kind> data) {
        if (game == null || word == null || game.getHazardLog().isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (String key : game.getHazardLog().keySet()) {
            String[] p = key.split(" ");
            Kind k = p.length < 3 ? null : data.get(p[1]);
            if (k == null || !word.equals(k.pressure())) {
                continue;
            }
            LocalDate d = LocalDate.parse(p[0]);
            if (!d.isBefore(from) && !d.isAfter(to) && !d.isBefore(to.minusMonths((long) k.num("windowMonths", 12)))) {
                sum += k.num("bump", 0.15);
            }
        }
        return sum;
    }
}
