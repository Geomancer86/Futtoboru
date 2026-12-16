package com.rndmodgames.futtoboru.engine.injuries;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.vices.VicesTuning;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FLU-01 (D-5 = A): the "Russian flu" waves of 1889-92 ({@code gamedata/core/health/influenza.json}). A wave reaches
 * each candidate-pool region on its own day and stays {@code weeks}; while it is in a club's region every man not
 * already out may go down each day, more likely when older or out of condition, and is abed {@code minDays..maxDays}
 * (a {@link PlayerInjury} of kind {@link InjuryKind#INFLUENZA}: off the sheet, healed by {@link InjuryManager#recoverDaily}).
 * Every club alike (D31): the AI clubs and the player's go through the same call. A club never falls below eleven fit
 * men from the influenza. Only the player's club gets letters: one when the wave reaches its region, one on each
 * later day men go down, each with a why line ("Influenza is going through Lancashire; three men are abed").
 * Fixtures stand (no postponement is sourced).
 */
public final class Influenza {

    public static final String MSG_ARRIVED = "INFLUENZA";
    public static final String MSG_CASES = "INFLUENZA_CASES";

    /** Placeholder (D30): each year past 25 adds this to a man's chance (a younger man takes this off), clamped. */
    static final double AGE_STEP = 0.04;
    static final double AGE_MIN = 0.7;
    static final double AGE_MAX = 1.6;
    /** Placeholder (D30): condition 0..100; at {@code CONDITION_MID} the chance is unchanged, each point below adds 1%. */
    static final double CONDITION_MID = 60;
    static final double CONDITION_MIN = 0.5;
    static final double CONDITION_MAX = 1.5;
    /** VH-4b placeholder (D30): the chance in a big town (crowded streets, works, tenements) over the country's. */
    static final double TOWN_FACTOR = 1.25;
    /** VH-4b placeholder (D30): the pool regions that are towns (the rest are country and small-town clubs). */
    public static final java.util.Set<String> TOWNS = java.util.Set.of("london", "birmingham", "liverpool", "lancashire",
            "sheffield", "derby-nottingham", "stoke", "north-east", "scotland-west");

    /** A club's region for the waves: the pool region's data id and its name (the why line says it). */
    public record Place(String id, String name) {
    }

    /** One wave: arrival day per region, how long it stays, the share of a squad laid low over it, days abed. */
    public record Wave(String id, String name, Map<String, LocalDate> arrivals, int weeks, double share, int minDays,
            int maxDays) {

        public Wave {
            arrivals = Collections.unmodifiableMap(new LinkedHashMap<>(arrivals));
        }

        /** @return the day the wave reaches the region, or null when it never does */
        public LocalDate arrivalIn(String region) {
            return region == null ? null : arrivals.get(region);
        }

        /** @return true while the wave is in the region on that day ({@code weeks} from its arrival) */
        public boolean inRegion(String region, LocalDate day) {
            LocalDate a = arrivalIn(region);
            return a != null && day != null && !day.isBefore(a) && day.isBefore(a.plusWeeks(weeks));
        }

        /** Chance per man per day for an average man (the share spread evenly over the wave's days). */
        public double dailyChance() {
            return share / (weeks * 7.0);
        }
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static List<Wave> cached = List.of();

    private Influenza() {
    }

    /** The waves of the loaded game data (none when nothing is loaded). */
    public static synchronized List<Wave> current() {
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

    /** @return the waves of {@code health/influenza.json}, in file order */
    public static List<Wave> from(GameData data) {
        List<Wave> out = new ArrayList<>();
        for (DataRecord r : data.records("influenza_wave", null)) {
            Map<String, LocalDate> arrivals = new LinkedHashMap<>();
            JsonValue list = r.raw("arrivals");
            for (JsonValue a = list != null ? list.child : null; a != null; a = a.next) {
                String region = a.getString("region", null);
                String date = a.getString("date", null);
                if (region != null && date != null && date.length() == 10) {
                    arrivals.put(region, LocalDate.parse(date));
                }
            }
            int min = r.integer("minDays") != null ? r.integer("minDays") : 1;
            int max = r.integer("maxDays") != null ? r.integer("maxDays") : min;
            out.add(new Wave(r.id(), r.str("name", r.id()), arrivals,
                    r.integer("weeks") != null ? Math.max(1, r.integer("weeks")) : 1,
                    r.decimal("share") != null ? r.decimal("share").doubleValue() : 0, min, Math.max(min, max)));
        }
        return out;
    }

    /** The club's pool region (CandidatePools), or null. */
    public static Place placeOf(Club club) {
        PoolRegion r = CandidatePools.regionOf(club);
        return r == null ? null : new Place(r.dataId(), r.name());
    }

    /** The day's step for every club, on the loaded data. */
    public static void daily(SaveGame game, LocalDateTime today, RandomSource root, MessageManager messages) {
        daily(game, today, root, messages, current(), Influenza::placeOf);
    }

    /**
     * Every wave in town today strikes every club in its region; the player's club gets its letters.
     *
     * @return the men struck today, every club
     */
    public static List<Player> daily(SaveGame game, LocalDateTime today, RandomSource root, MessageManager messages,
            List<Wave> waves, Function<Club, Place> placeOf) {
        List<Player> all = new ArrayList<>();
        if (game == null || today == null || root == null || waves == null || waves.isEmpty()) {
            return all;
        }
        LocalDate day = today.toLocalDate();
        VicesTuning.setDay(day);
        for (Wave wave : waves) {
            for (Club club : ContractManager.uniqueClubs(game)) {
                Place place = placeOf.apply(club);
                if (place == null || !wave.inRegion(place.id(), day) || club.getPlayers() == null) {
                    continue;
                }
                List<Player> struck = strike(club, wave, day, place,
                        root.fork("influenza:" + wave.id() + ":" + club.getId() + ":" + day));
                all.addAll(struck);
                if (messages != null && club == game.getCurrentClub()) {
                    boolean arrived = day.equals(wave.arrivalIn(place.id()));
                    if (arrived || !struck.isEmpty()) {
                        Message letter = letter(club, place, struck, day, arrived);
                        String notes = constitutionNotes(game, struck);
                        if (!notes.isEmpty()) {
                            LetterTokens.append(letter, "\n" + notes);
                        }
                        messages.deliverMessage(letter);
                    }
                }
            }
        }
        return all;
    }

    /** VH-3a: the trainer's note on each man struck whom the club's judges have seen enough of (a word, no number). */
    static String constitutionNotes(SaveGame game, List<Player> struck) {
        StringBuilder out = new StringBuilder();
        for (Player p : struck) {
            if (com.rndmodgames.futtoboru.engine.recruitment.MakeupKnown.known(game, p)) {
                if (out.length() > 0) {
                    out.append("\n");
                }
                out.append(LanguageModLoader.format("drink_note_line", InjuryManager.nameOf(p),
                        LanguageModLoader.getValue(Constitution.wordKey(p))));
            }
        }
        return out.toString();
    }

    /** One club's day under a wave: a draw per man in squad order; at least eleven stay fit. */
    static List<Player> strike(Club club, Wave wave, LocalDate day, RandomSource rng) {
        return strike(club, wave, day, null, rng);
    }

    /** VH-4b: as above, worse in a town than in the country. */
    static List<Player> strike(Club club, Wave wave, LocalDate day, Place place, RandomSource rng) {
        double town = place != null && TOWNS.contains(place.id())
                ? VicesTuning.num("influenza", "town-factor", TOWN_FACTOR) : 1.0;
        List<Player> struck = new ArrayList<>();
        int fit = 0;
        for (Player p : club.getPlayers()) {
            if (p != null && Availability.isAvailable(p)) {
                fit++;
            }
        }
        for (Player p : club.getPlayers()) {
            if (p == null || p.getInjury() != null) {
                continue;
            }
            double draw = rng.nextDouble();
            boolean available = Availability.isAvailable(p);
            if (draw >= chance(wave, p, day) * town || available && fit <= Availability.SIDE) {
                continue;
            }
            int days = Constitution.scaleDays(p, wave.minDays() + rng.nextInt(wave.maxDays() - wave.minDays() + 1));
            p.setInjury(new PlayerInjury(InjuryKind.INFLUENZA, day.atStartOfDay(), days, null));
            if (available) {
                fit--;
            }
            struck.add(p);
        }
        return struck;
    }

    /** VH-2a: the code defaults of the "influenza" tuning group (health/tuning.json overlays them per era). */
    public static Map<String, Double> codeDefaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("age-step", (double) AGE_STEP);
        m.put("age-min", (double) AGE_MIN);
        m.put("age-max", (double) AGE_MAX);
        m.put("condition-mid", (double) CONDITION_MID);
        m.put("condition-min", (double) CONDITION_MIN);
        m.put("condition-max", (double) CONDITION_MAX);
        m.put("town-factor", TOWN_FACTOR);
        return m;
    }

    /** A man's chance today: the wave's daily chance times his age and condition factors. */
    static double chance(Wave wave, Player p, LocalDate day) {
        return wave.dailyChance() * ageFactor(p, day) * conditionFactor(p) * Constitution.illnessFactor(p); // VH-3a
    }

    static double ageFactor(Player p, LocalDate day) {
        if (p.getPerson() == null || p.getPerson().getBirthDate() == null) {
            return 1;
        }
        long age = ChronoUnit.YEARS.between(p.getPerson().getBirthDate().toLocalDate(), day);
        return Math.max(VicesTuning.num("influenza", "age-min", AGE_MIN),
                Math.min(VicesTuning.num("influenza", "age-max", AGE_MAX),
                        1 + (age - 25) * VicesTuning.num("influenza", "age-step", AGE_STEP)));
    }

    static double conditionFactor(Player p) {
        if (p.getCondition() == null) {
            return 1;
        }
        return Math.max(VicesTuning.num("influenza", "condition-min", CONDITION_MIN),
                Math.min(VicesTuning.num("influenza", "condition-max", CONDITION_MAX),
                        1 + (VicesTuning.num("influenza", "condition-mid", CONDITION_MID) - p.getCondition()) / 100.0));
    }

    /** @return the club's men abed with influenza on that day */
    public static int abed(Club club, LocalDate day) {
        int n = 0;
        for (Player p : club.getPlayers()) {
            PlayerInjury i = p != null ? p.getInjury() : null;
            if (i != null && i.getKindEnum() == InjuryKind.INFLUENZA
                    && (i.getUntil() == null || i.getUntil().toLocalDate().isAfter(day))) {
                n++;
            }
        }
        return n;
    }

    /** The why line: where the influenza is and how many of the club's men it has abed. */
    public static String why(Club club, Place place, LocalDate day) {
        int n = abed(club, day);
        if (n == 0) {
            return LanguageModLoader.format("msg_flu_why_none", place.name());
        }
        if (n == 1) {
            return LanguageModLoader.format("msg_flu_why_one", place.name());
        }
        return LanguageModLoader.format("msg_flu_why_many", place.name(), n);
    }

    static Message letter(Club club, Place place, List<Player> struck, LocalDate day, boolean arrived) {
        StringBuilder text = new StringBuilder();
        String date = GameFormat.mediumDate(day);
        if (arrived) {
            text.append(LanguageModLoader.format("msg_flu_arrived_text", place.name()));
        } else {
            text.append(LanguageModLoader.getValue("msg_flu_cases_text"));
        }
        text.append("\n\n");
        for (Player p : struck) {
            PlayerInjury i = p.getInjury();
            text.append(LanguageModLoader.format("msg_flu_line", InjuryManager.nameOf(p), i.getDaysOut(),
                    GameFormat.mediumDate(i.getUntil().toLocalDate()))).append("\n");
        }
        if (!struck.isEmpty()) {
            text.append("\n");
        }
        text.append(why(club, place, day));
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(arrived ? MSG_ARRIVED : MSG_CASES);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(arrived ? LanguageModLoader.format("msg_flu_arrived_title", place.name(), date)
                : LanguageModLoader.format("msg_flu_cases_title", date));
        m.setPlainTextMessage(text.toString());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
