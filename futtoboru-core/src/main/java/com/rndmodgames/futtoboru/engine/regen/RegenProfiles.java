package com.rndmodgames.futtoboru.engine.regen;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.discipline.Temperament;
import com.rndmodgames.futtoboru.engine.injuries.Constitution;
import com.rndmodgames.futtoboru.engine.season.Ceiling;
import com.rndmodgames.futtoboru.engine.training.TrainingDrift;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * RG-4 (D75, REGENS.md §3, P2): the profile pool regens are drawn from (RG-5 reads it). Two doors fill it, every club
 * alike (D31):
 * <ul>
 * <li><b>Source A, the record</b> ({@link #ensure}): when a career starts, and when a save from before RG-4 loads, one
 * profile of every sourced man in the world (a person with a data id), in data id order.</li>
 * <li><b>Source B, this career</b> ({@link #capture}): a man who retires at the rollover, or is lost for good, from the
 * player's club, an AI club, the free agents or the pools, sourced or invented.</li>
 * </ul>
 * No dice anywhere: a profile is read off the man as he stands (attributes, position, hidden traits, reputation) plus
 * his squad's sourced role notes, so the same world gives the same pool. Reading never changes the man (hidden traits
 * a man has not been given yet are read as the value his id would give, not set).
 *
 * <p>The pool is saved whole ({@code SaveGame.regenProfiles}, save v12), so a career that is saved and loaded keeps
 * exactly the pool it had. Every number here is a placeholder (D30).
 */
public final class RegenProfiles {

    /** placeholder (D30): source B keeps at most this many retirees; the oldest goes first */
    public static final int MAX_CAREER_PROFILES = 2000; // placeholder (D30)
    /** placeholder (D30): a peak at this age or before reads "early", after {@link #PRIME_UNTIL} "late" */
    static final int EARLY_UNTIL = 24; // placeholder (D30)
    static final int PRIME_UNTIL = 29; // placeholder (D30)

    public static final String ARC_EARLY = "early";
    public static final String ARC_PRIME = "prime";
    public static final String ARC_LATE = "late";

    /** the attributes a shape is read on (every rated attribute of a man; the hidden traits are kept apart) */
    public static final String[] SHAPE_ATTRIBUTES = { "acceleration", "speed", "stamina", "strength", "endurance", "jumping",
            "dexterity", "concentration", "courage", "determination", "leadership", "perception", "positioning",
            "teamwork", "footballIq", "dribbling", "passing", "kicking", "longShots", "trickShots", "heading",
            "oneTwos", "freeKicks", "cornerKicks", "penaltyKicks", "throwIns", "marking", "tackling", "shotStopping",
            "areaControl", "punching", "handToHand", "rushingOut", "areaPositioning" };

    private RegenProfiles() {
    }

    // -------------------------------------------------------------------------------------------- source A

    /**
     * Gives the game its pool when it has none (a new career, a save from before RG-4): the source A profiles of the
     * world as it stands. A game that has a pool (even an empty one) is left alone, so a load stays idempotent.
     *
     * @param data the game data for role notes (null: no roles)
     * @return true when the pool was built
     */
    public static boolean ensure(SaveGame g, GameData data) {
        if (g == null || g.getRegenProfiles() != null) {
            return false;
        }
        g.setRegenProfiles(new ArrayList<>(record(g, data)));
        return true;
    }

    /**
     * @return the source A profiles of every sourced man of the game (players of every club, free agents, pools), one
     *         per person data id, in data id order; nothing is changed
     */
    public static List<RegenProfile> record(SaveGame g, GameData data) {
        List<RegenProfile> out = new ArrayList<>();
        if (g == null) {
            return out;
        }
        LocalDate day = g.getGameDate() != null ? g.getGameDate().toLocalDate() : null;
        int season = g.getGameDate() != null ? CommitteeManager.seasonOf(g, g.getGameDate()) : 0;
        Map<Long, Club> clubs = clubsById(g);
        Map<String, Map<String, GameData.SquadRating>> ratings = new HashMap<>();
        Map<String, Player> byDataId = new TreeMap<>(); // read in data id order
        for (Player p : allMen(g)) {
            Person person = p.getPerson();
            if (person != null && person.getDataId() != null) {
                byDataId.putIfAbsent(person.getDataId(), p);
            }
        }
        for (Player p : byDataId.values()) {
            RegenProfile profile = read(p, clubs.get(p.getPerson().getCurrentClubId()), data, ratings, day, season);
            profile.setSource(RegenProfile.RECORD);
            profile.setId(RegenProfile.RECORD + ":" + p.getPerson().getDataId());
            out.add(profile);
        }
        return out;
    }

    // -------------------------------------------------------------------------------------------- source B

    /**
     * Source B: the profile of a man who retires (or is lost for good) in {@code season}, added to the pool once. His
     * peak is the better of what he is now and what his source A profile read (a sourced man's record), so a veteran's
     * decline does not hide his best. Every club alike: the player's club, AI clubs, free agents and pools.
     *
     * @param club his last club (null for a free agent or a candidate)
     * @return the profile added, or null (no man, or already captured)
     */
    public static RegenProfile capture(SaveGame g, Player p, Club club, int season, LocalDate day, GameData data) {
        if (g == null || p == null || p.getPerson() == null) {
            return null;
        }
        Person person = p.getPerson();
        String key = person.getDataId() != null ? person.getDataId()
                : person.getId() != null ? "p" + person.getId() : null;
        if (key == null) {
            return null;
        }
        String id = RegenProfile.CAREER + ":" + key;
        List<RegenProfile> pool = pool(g, data);
        RegenProfile record = null;
        for (RegenProfile x : pool) {
            if (id.equals(x.getId())) {
                return null;
            }
            if (person.getDataId() != null && RegenProfile.RECORD.equals(x.getSource())
                    && person.getDataId().equals(x.getPersonDataId())) {
                record = x;
            }
        }
        RegenProfile profile = read(p, club, data, new HashMap<>(), day, season);
        profile.setSource(RegenProfile.CAREER);
        profile.setId(id);
        profile.setRetiredSeason(season);
        if (record != null && record.getPeakR() != null
                && (profile.getPeakR() == null || record.getPeakR() > profile.getPeakR())) {
            profile.setPeakR(record.getPeakR());
            profile.setPeakAge(record.getPeakAge());
            profile.setEra(record.getEra());
            profile.setArc(arcOf(record.getPeakAge()));
        }
        pool.add(profile);
        int career = 0;
        for (RegenProfile x : pool) {
            career += RegenProfile.CAREER.equals(x.getSource()) ? 1 : 0;
        }
        for (int i = 0; career > MAX_CAREER_PROFILES && i < pool.size();) {
            if (RegenProfile.CAREER.equals(pool.get(i).getSource())) {
                pool.remove(i);
                career--;
            } else {
                i++;
            }
        }
        return profile;
    }

    /** @return the game's pool, built from source A first if it has none */
    public static List<RegenProfile> pool(SaveGame g, GameData data) {
        ensure(g, data);
        return g.getRegenProfiles();
    }

    // ------------------------------------------------------------------------------------------- reading

    /** One man read into a profile (no id, no source yet). */
    static RegenProfile read(Player p, Club club, GameData data, Map<String, Map<String, GameData.SquadRating>> cache,
            LocalDate day, int season) {
        Person person = p.getPerson();
        RegenProfile r = new RegenProfile();
        r.setLabel(label(person));
        r.setEra(season);
        r.setCountry(person.getCountry() != null ? person.getCountry().getDataId() : null);
        r.setBirthArea(person.getBirthArea());
        r.setPosition(p.getPosition() != null ? p.getPosition().name() : null);
        r.setRoles(roles(person, club, data, cache));
        r.setShape(shape(p));
        double current = Ceiling.currentR(p);
        Double sourced = p.getRatingBasis() != null && p.getRatingBasis().kind() != com.rndmodgames.futtoboru.data.RatingBasis.Kind.BAND
                ? p.getRatingBasis().r() : null; // SEEN-M1: a club band is no sourced peak
        double peak = sourced != null ? Math.max(current, sourced) : current;
        r.setPeakR(Math.round(peak * 1000) / 1000.0);
        Integer age = person.getBirthDate() != null && day != null ? ContractTerms.age(p, day) : null;
        r.setPeakAge(age);
        r.setArc(arcOf(age));
        r.setTemperament(p.getTemperament() != null ? p.getTemperament()
                : p.getId() != null ? Temperament.generate(p.getId()) : 50.0);
        r.setConstitution(p.getConstitution() != null ? p.getConstitution()
                : p.getId() != null ? Constitution.generate(p.getId()) : 50.0);
        r.setFame(person.getReputation());
        r.setPersonDataId(person.getDataId());
        r.setPersonId(person.getId());
        return r;
    }

    /** @return early, prime or late from the age of the peak (null when unknown) */
    public static String arcOf(Integer peakAge) {
        if (peakAge == null) {
            return null;
        }
        return peakAge <= EARLY_UNTIL ? ARC_EARLY : peakAge <= PRIME_UNTIL ? ARC_PRIME : ARC_LATE;
    }

    /** @return attribute -> value less the mean of his attributes, one decimal; attributes he lacks are left out */
    public static TreeMap<String, Double> shape(Player p) {
        TreeMap<String, Double> out = new TreeMap<>();
        double sum = 0;
        int n = 0;
        Map<String, Float> values = new HashMap<>();
        for (String a : SHAPE_ATTRIBUTES) {
            Float v = attribute(p, a);
            if (v != null) {
                values.put(a, v);
                sum += v;
                n++;
            }
        }
        if (n == 0) {
            return out;
        }
        double mean = sum / n;
        for (String a : SHAPE_ATTRIBUTES) {
            Float v = values.get(a);
            if (v != null) {
                out.put(a, Math.round((v - mean) * 10) / 10.0);
            }
        }
        return out;
    }

    static Float attribute(Player p, String a) {
        switch (a) {
        case "concentration":
            return p.getConcentration();
        case "courage":
            return p.getCourage();
        case "determination":
            return p.getDetermination();
        case "leadership":
            return p.getLeadership();
        case "perception":
            return p.getPerception();
        case "positioning":
            return p.getPositioning();
        case "teamwork":
            return p.getTeamwork();
        case "areaControl":
            return p.getAreaControl();
        case "areaPositioning":
            return p.getAreaPositioning();
        default:
            return TrainingDrift.get(p, a);
        }
    }

    private static String label(Person person) {
        String first = person.getName();
        String last = person.getLastname();
        if (first == null || first.isBlank()) {
            return last;
        }
        return last == null || last.isBlank() ? first : first + " " + last;
    }

    /** the role notes of his club's sourced squad rating, else none */
    private static List<String> roles(Person person, Club club, GameData data,
            Map<String, Map<String, GameData.SquadRating>> cache) {
        if (data == null || club == null || club.getDataId() == null || person.getDataId() == null) {
            return new ArrayList<>();
        }
        Map<String, GameData.SquadRating> squad = cache.computeIfAbsent(club.getDataId(), id -> {
            DataRecord rec = data.squadOf(id);
            return rec == null ? Map.of() : data.squadRatings(rec);
        });
        String canonical = data.resolve(GameData.PERSON, person.getDataId());
        GameData.SquadRating rating = squad.get(canonical != null ? canonical : person.getDataId());
        return rating == null || rating.roles() == null ? new ArrayList<>() : new ArrayList<>(rating.roles());
    }

    private static Map<Long, Club> clubsById(SaveGame g) {
        Map<Long, Club> out = new HashMap<>();
        for (Club c : g.getAllClubs()) {
            if (c != null && c.getId() != null) {
                out.putIfAbsent(c.getId(), c);
            }
        }
        return out;
    }

    /**
     * the men of the game, each once: the clubs' men first (clubs and men in id order), then the free agents, the
     * pools' men and any other player of the game, so a man known twice is read where he plays
     */
    private static List<Player> allMen(SaveGame g) {
        Set<Player> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        List<Player> out = new ArrayList<>();
        List<Club> clubs = new ArrayList<>(g.getAllClubs());
        clubs.removeIf(c -> c == null);
        clubs.sort(Comparator.comparing((Club c) -> c.getId() == null ? Long.MAX_VALUE : c.getId()));
        for (Club c : clubs) {
            if (c.getPlayers() != null) {
                addAll(out, seen, sortedById(c.getPlayers()));
            }
        }
        addAll(out, seen, sortedById(g.getFreeAgents()));
        List<Player> pools = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.recruitment.Candidate c : g.getCandidates()) {
            if (c != null) {
                pools.add(c.getPlayer());
            }
        }
        addAll(out, seen, sortedById(pools));
        addAll(out, seen, sortedById(g.getAllPlayers()));
        return out;
    }

    private static void addAll(List<Player> out, Set<Player> seen, List<Player> men) {
        for (Player p : men) {
            if (seen.add(p)) {
                out.add(p);
            }
        }
    }

    private static List<Player> sortedById(List<Player> men) {
        List<Player> out = new ArrayList<>(men);
        out.removeIf(p -> p == null);
        out.sort(Comparator.comparing((Player p) -> p.getId() == null ? Long.MAX_VALUE : p.getId()));
        return out;
    }
}
