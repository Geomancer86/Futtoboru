package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.training.TrainingDrift;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * AGE-01: the yearly ageing of every man at the 1 May rollover (called once from
 * {@link ContractManager#rollover}, every club alike, plus free agents and candidate pools). Young men grow, the late
 * twenties hold, from 30 the body falls, harder past 33; men retire with a chance that rises with age, is lower for
 * good men and higher for the long injured. All numbers are placeholders (D30). Each man draws from his own
 * {@link Random} derived from the game seed, the season and his id, never from the shared stream, so the result does
 * not depend on iteration order and existing seeded runs do not move.
 */
public final class Ageing {

    /** The trainable attributes ({@link TrainingDrift#get}) the years work on */
    public static final String[] ATTRIBUTES = { "acceleration", "speed", "stamina", "strength", "endurance", "jumping",
            "dexterity", "passing", "kicking", "longShots", "trickShots", "heading", "oneTwos", "freeKicks",
            "cornerKicks", "penaltyKicks", "throwIns", "marking", "tackling", "dribbling" };

    /** An injury of this many days or more counts as long (placeholder) */
    static final int LONG_INJURY_DAYS = 60;
    static final float MIN = 3f;
    static final float MAX = 23f;

    private Ageing() {
    }

    /** A man who retired this rollover and the club he played for (null for a free agent or a candidate). */
    public record Retirement(Player player, Club club, int age) {
    }

    /** @return the mean yearly change of an attribute at this age (placeholder): growth, hold, decline */
    public static double yearlyChange(int age) {
        if (age <= 20) {
            return 1.0;
        } else if (age <= 23) {
            return 0.6;
        } else if (age <= 26) {
            return 0.2;
        } else if (age <= 29) {
            return 0.0;
        } else if (age <= 32) {
            return -0.4;
        }
        return -0.9 - 0.2 * Math.min(8, age - 33);
    }

    /**
     * @return the chance he retires this year: none before 30 (and none before 33 unless long injured); then it rises
     *         with age, scaled down for a good man (ability 0-1) and doubled for a long-injured one
     */
    public static double retireChance(int age, double ability, boolean longInjured) {
        if (age < 30 || (age < 33 && !longInjured)) {
            return 0;
        }
        if (age >= 45) {
            return 1.0; // nobody plays on past 45 (placeholder)
        }
        double base = age < 33 ? 0.05 : Math.min(1.0, 0.06 + 0.13 * (age - 33));
        double skill = Math.max(0.4, Math.min(1.4, 1.4 - 1.2 * ability));
        double chance = base * skill * (longInjured ? 2.0 : 1.0);
        return Math.max(0, Math.min(1.0, chance));
    }

    static Random randomFor(SaveGame g, int season, Player p) {
        long seed = g.getSeed() != null ? g.getSeed() : 0L;
        long id = ContractManager.idOf(p) != null ? ContractManager.idOf(p) : 0L;
        long x = seed * 0x9E3779B97F4A7C15L + season * 0xBF58476D1CE4E5B9L + id * 0x94D049BB133111EBL;
        x ^= x >>> 31;
        x *= 0xBF58476D1CE4E5B9L;
        x ^= x >>> 29;
        return new Random(x);
    }

    private static boolean longInjured(Player p) {
        PlayerInjury i = p.getInjury();
        return i != null && i.getDaysOut() != null && i.getDaysOut() >= LONG_INJURY_DAYS;
    }

    /** Ages one man: his attributes move; @return true when he retires */
    static boolean age(SaveGame g, int season, LocalDate day, Player p) {
        return age(g, season, day, p, null);
    }

    /** RG-3b placeholder (D30): the most the distance to his ceiling multiplies a young man's yearly growth */
    static final double MAX_CEILING_SCALE = 2.0;
    /** RG-3b: steps of the search that pulls a year's rise back under the ceiling (no dice) */
    private static final int CAP_STEPS = 24;

    /**
     * RG-3b (D75, REGENS.md §4): how much of the age curve's growth a man gets this year. The curve says how much a
     * man of his age gains from here on ({@link Ceiling#headroom}); his ceiling says how much he has left to gain
     * ({@code gap}). The ratio scales this year's growth: a man whose gap equals his age's headroom grows exactly on
     * the curve, a high ceiling grows faster (up to {@link #MAX_CEILING_SCALE}), a low one slower, and a man at or
     * past his ceiling not at all. Placeholder shape (D30).
     *
     * @param age his age at the rollover
     * @param gap his ceiling less his present R (0-1 scale), may be negative
     * @return the multiplier of the curve's growth, 0 to {@link #MAX_CEILING_SCALE}
     */
    public static double ceilingScale(int age, double gap) {
        double head = Ceiling.headroom(age);
        if (gap <= 0) {
            return 0;
        }
        if (head <= 0) {
            return 1;
        }
        return Math.min(MAX_CEILING_SCALE, gap / head);
    }

    /**
     * Ages one man of the club (null: none). MGR-09b: its youth coach makes a young man grow more (same dice). RG-3b:
     * while the curve still grows or holds, growth is scaled by the distance to his ceiling ({@link #ceilingScale})
     * and the year never lifts his R past it (nor past where he already stands, if training put him above it); the
     * decline from 30 is untouched. A man with no ceiling ages on the plain curve. The dice are the same either way.
     */
    static boolean age(SaveGame g, int season, LocalDate day, Player p, Club club) {
        Random r = randomFor(g, season, p);
        int age = ContractTerms.age(p, day);
        double mean = yearlyChange(age);
        Double ceiling = p.getCeiling();
        boolean capped = ceiling != null && mean >= 0;
        double before = capped ? Ceiling.currentR(p) : 0;
        if (mean > 0 && club != null) {
            mean *= com.rndmodgames.futtoboru.engine.jobs.StaffPosts.youthFactor(g, club, age);
        }
        if (mean > 0 && capped) {
            mean *= ceilingScale(age, ceiling - before);
        }
        float[] olds = new float[ATTRIBUTES.length];
        double[] deltas = new double[ATTRIBUTES.length];
        boolean[] has = new boolean[ATTRIBUTES.length];
        for (int i = 0; i < ATTRIBUTES.length; i++) {
            Float v = TrainingDrift.get(p, ATTRIBUTES[i]);
            if (v == null) {
                continue;
            }
            has[i] = true;
            olds[i] = v;
            deltas[i] = mean + (r.nextDouble() - 0.5) * 0.4;
            TrainingDrift.set(p, ATTRIBUTES[i], clampAttr(v + deltas[i]));
        }
        if (capped) {
            holdUnder(p, Math.max(ceiling, before), olds, deltas, has);
        }
        ageSense(p, age);
        return r.nextDouble() < retireChance(age, ContractTerms.ability(p), longInjured(p));
    }

    /**
     * RG-3b: if the year's moves lifted his R past {@code cap}, the moves are shrunk by one shared share (searched,
     * no dice) until it is back under; a share of 0 is where he started, which is under the cap by construction.
     */
    private static void holdUnder(Player p, double cap, float[] olds, double[] deltas, boolean[] has) {
        if (Ceiling.currentR(p) <= cap) {
            return;
        }
        double lo = 0;
        double hi = 1;
        for (int step = 0; step < CAP_STEPS; step++) {
            double mid = (lo + hi) / 2;
            applyShare(p, mid, olds, deltas, has);
            if (Ceiling.currentR(p) <= cap) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        applyShare(p, lo, olds, deltas, has);
    }

    private static void applyShare(Player p, double share, float[] olds, double[] deltas, boolean[] has) {
        for (int i = 0; i < ATTRIBUTES.length; i++) {
            if (has[i]) {
                TrainingDrift.set(p, ATTRIBUTES[i], clampAttr(olds[i] + share * deltas[i]));
            }
        }
    }

    private static float clampAttr(double v) {
        return (float) Math.max(MIN, Math.min(MAX, v));
    }

    /** FUT-03 IQ-05: appearances that teach one point of Football sense (placeholder, D30) */
    static final int APPEARANCES_PER_POINT = 40;

    /**
     * FUT-03 IQ-05: he learns the game: +1 Football sense for every 40 first-team appearances in the club's match logs
     * (the points earned by the games of the year that ended, none for a free agent), capped at 23; no dice. Stateless:
     * the total before this year's games and after them give the same count whenever it runs.
     */
    public static void learn(Club club, Player p, LocalDate day) {
        Float v = p.getFootballIq();
        Long id = ContractManager.idOf(p);
        if (v == null || id == null || club == null || club.getId() == null || club.getPlayedMatches() == null) {
            return;
        }
        LocalDate from = day.minusYears(1);
        int total = 0;
        int thisYear = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchDateTime() == null || !Boolean.TRUE.equals(m.getIsPlayed())) {
                continue;
            }
            TeamSheet own = club.getId().equals(m.getHomeClubId()) ? m.getHomeSheet() : m.getAwaySheet();
            if (own == null || !own.selectedIds().contains(id)) {
                continue;
            }
            total++;
            LocalDate d = m.getMatchDateTime().toLocalDate();
            if (d.isAfter(from) && !d.isAfter(day)) {
                thisYear++;
            }
        }
        int gain = total / APPEARANCES_PER_POINT - (total - thisYear) / APPEARANCES_PER_POINT;
        if (gain > 0) {
            p.setFootballIq(Math.min(MAX, v + gain));
        }
    }

    /** FUT-03 IQ-05: Football sense is left alone until 33, then falls at half the mental rate (no dice) */
    public static void ageSense(Player p, int age) {
        Float v = p.getFootballIq();
        if (v != null && age >= 33) {
            p.setFootballIq(Math.max(MIN, v + (float) (yearlyChange(age) / 2)));
        }
    }

    /**
     * Ages every man in the game for the season that ended and retires some of them.
     *
     * @param season the season that ended (its first year, as the rollover's argument)
     * @return the men who retired, clubs in id order, then free agents, then candidates
     */
    public static List<Retirement> run(SaveGame g, int season, LocalDate day) {
        List<Retirement> out = new ArrayList<>();
        if (g == null) {
            return out;
        }
        java.util.Set<Player> done = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Club club : ContractManager.uniqueClubs(g)) {
            List<Player> men = new ArrayList<>(club.getPlayers());
            for (Player p : men) {
                boolean first = p != null && p.getPerson() != null && done.add(p);
                if (first) {
                    learn(club, p, day);
                }
                if (first && age(g, season, day, p, club)) {
                    retire(g, club, p, season);
                    profile(g, p, club, season, day);
                    out.add(new Retirement(p, club, ContractTerms.age(p, day)));
                }
            }
        }
        for (Player p : new ArrayList<>(g.getFreeAgents())) {
            if (p != null && p.getPerson() != null && done.add(p) && age(g, season, day, p)) {
                retire(g, null, p, season);
                profile(g, p, null, season, day);
                out.add(new Retirement(p, null, ContractTerms.age(p, day)));
            }
        }
        for (Iterator<Candidate> it = g.getCandidates().iterator(); it.hasNext();) {
            Player p = it.next().getPlayer();
            if (p != null && p.getPerson() != null && !p.getPerson().isRetired() && done.add(p) && age(g, season, day, p)) {
                p.getPerson().setRetiredSeason(season);
                it.remove();
                profile(g, p, null, season, day);
                out.add(new Retirement(p, null, ContractTerms.age(p, day)));
            }
        }
        return out;
    }

    /** W-10: a player lost for good (a fatal accident): the same exit as retiring, marked in {@code season}. */
    public static void leaveForGood(SaveGame g, Club club, Player p, int season) {
        retire(g, club, p, season);
        profile(g, p, club, season, g.getGameDate() != null ? g.getGameDate().toLocalDate() : null);
    }

    /** RG-4: a man who leaves the game for good leaves his profile to the regen pool (source B), every club alike */
    private static void profile(SaveGame g, Player p, Club club, int season, LocalDate day) {
        com.rndmodgames.futtoboru.engine.regen.RegenProfiles.capture(g, p, club, season, day,
                com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData());
    }

    /** He leaves his club, its books and the pools for good, marked retired in {@code season}. */
    private static void retire(SaveGame g, Club club, Player p, int season) {
        if (club != null) {
            Registrations.cancelPending(g, club, p);
            club.getPlayers().removeIf(x -> x == p);
            PlayerContract c = club.getContractForPlayer(ContractManager.idOf(p));
            while (c != null) {
                club.getPlayerContracts().remove(c);
                c = club.getContractForPlayer(ContractManager.idOf(p));
            }
            if (club.getId() != null) {
                p.getPerson().setPreviousClubId(club.getId());
            }
        }
        g.getFreeAgents().removeIf(x -> x == p);
        p.getPerson().setCurrentClubId(null);
        p.getPerson().setRetiredSeason(season);
    }
}
