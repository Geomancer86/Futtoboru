package com.rndmodgames.futtoboru.engine.regen;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.discipline.Temperament;
import com.rndmodgames.futtoboru.engine.injuries.Constitution;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Ceiling;
import com.rndmodgames.futtoboru.engine.training.TrainingDrift;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * RG-5 (D75, REGENS.md §4, §7, §11): a regen is a generated young man who takes after a profile of the pool
 * ({@link RegenProfiles}). The door ({@code CandidatePools}, the one pool every club recruits from, the player's club
 * and the AI clubs alike, D31) asks {@link Door#roll} for each generated man young enough (17-19, §4.3); a share of
 * them ({@link #SHARE}, "Some", §7) become regens:
 * <ol>
 * <li><b>Template</b> ({@link Door#pick}): same country (Sandbox: any, weighted down); Historical era window 40 seasons
 * back, Living History 80, Sandbox none; a country whose window holds fewer than {@link #THIN_WINDOW} profiles widens to
 * its whole record (§11). Weighted by same birth area, era distance and fame. Never a man still playing (in a squad,
 * free, in the pools, not retired) and at most one regen per original per {@link #COOLDOWN_SEASONS} seasons; a man with
 * a source B profile is drawn through it, not his A one.</li>
 * <li><b>Body</b> ({@link #body}): {@code attr = norm + w (target - norm) + noise}, target = his own mean plus the
 * template's shape, {@code w} around 0.6: he keeps his young level and takes the shape.</li>
 * <li><b>Ceiling</b> ({@link #ceiling}): {@code mean + k (peakR - mean) + gauss sigma}, k 0.5, the era's sigma.</li>
 * <li><b>Traits</b> lean halfway to the template's; birth area often the template's; position the template's.</li>
 * <li><b>Name</b>: the door's own country-and-decade name, re-drawn when it equals the template's full name
 * ({@link #sameName}); the name pools already bar every sourced man's full name.</li>
 * <li><b>Label</b>: {@code Person.regenOf} = the profile id (source letter first), the profile's
 * {@code lastRegenSeason} = the season. Both saved.</li>
 * </ol>
 * Every draw comes from the man's own {@code "regen"} fork (named sub-forks), so a man who is not a regen is drawn
 * exactly as before. Every number is a placeholder (D30).
 */
public final class Regens {

    /** placeholder (D30): the share of young generated men who are regens, REGENS.md §7 "Some" (~35%) */
    public static final double SHARE = 0.35; // placeholder (D30)
    /** REGENS.md §4.3 / Q5: a regen is 17-19 at the door */
    public static final int YOUNGEST = 17;
    public static final int OLDEST = 19;
    /** REGENS.md §4.2: a template spawns at most one regen per 10 seasons per career */
    public static final int COOLDOWN_SEASONS = 10;
    /** REGENS.md §7: Historical 40 seasons back; Living History wider */
    static final int HISTORICAL_WINDOW = 40;
    static final int LIVING_WINDOW = 80; // placeholder (D30)
    /** REGENS.md §11: a window with fewer profiles of the country than this widens to the country's whole record */
    static final int THIN_WINDOW = 50;
    /** placeholder (D30): weights of the template pick */
    static final double SAME_AREA_WEIGHT = 3.0; // placeholder (D30)
    static final double OTHER_COUNTRY_WEIGHT = 0.25; // placeholder (D30), Sandbox only
    static final double ERA_SCALE = 10.0; // placeholder (D30)
    static final double FAME_SCALE = 50.0; // placeholder (D30)
    /** placeholder (D30): RG-6, REGENS.md §4.2 "same position need": a template that fits the door's need weighs more */
    static final double NEED_WEIGHT = 3.0; // placeholder (D30)
    /** placeholder (D30): the blend weight w (REGENS.md §4.3: about 0.6) and the noise on each attribute */
    static final double W_MEAN = 0.6; // placeholder (D30)
    static final double W_SD = 0.1; // placeholder (D30)
    static final double W_MIN = 0.3; // placeholder (D30)
    static final double W_MAX = 0.9; // placeholder (D30)
    static final double NOISE_SD = 1.0; // placeholder (D30)
    /** placeholder (D30): the era mean R and the pull k of the ceiling (REGENS.md §4.4: k about 0.5) */
    static final double ERA_MEAN_R = 0.5; // placeholder (D30)
    static final double CEILING_K = 0.5; // placeholder (D30)
    /** placeholder (D30): how far hidden traits lean toward the template's, and their spread */
    static final double TRAIT_LEAN = 0.5; // placeholder (D30)
    static final double TRAIT_SD = 5.0; // placeholder (D30)
    /** placeholder (D30): the chance he is born in the template's area (when born in the country) */
    static final double AREA_CHANCE = 0.6; // placeholder (D30)
    /** re-draws of a name equal to the template's before giving up the regen's likeness name check */
    public static final int NAME_REDRAWS = 8;

    /** RG-14, REGENS.md §12 / Q-P5-1 default: the ages a boy is noted at */
    public static final int BOY_YOUNGEST = 14; // placeholder (D30)
    public static final int BOY_OLDEST = 16; // placeholder (D30)
    /** the age a boy reaches the pools (Q-P5-6: 17 stays the signing age) */
    public static final int BOY_PRO_AGE = 17;
    /** placeholder (D30): how much of the man's body a boy of 14 has, and what he gains each year */
    static final double BOY_SCALE_AT_14 = 0.6; // placeholder (D30)
    static final double BOY_SCALE_STEP = 0.1; // placeholder (D30)

    /** the derived attributes the door re-derives after the body (never blended) */
    static final Set<String> DERIVED = Set.of("dribbling", "footballIq");

    private Regens() {
    }

    // ------------------------------------------------------------------------------------------------ the door

    /**
     * One door's view of the pool for one build or one month: the men still playing and the pool's cooldowns. Null
     * ({@link #of}) when the game has no pool or an empty one: no regens.
     */
    public static final class Door {
        private final List<RegenProfile> pool;
        private final Set<String> playing;
        private final WorldMode mode;
        private final double share;

        Door(List<RegenProfile> pool, Set<String> playing, WorldMode mode) {
            this(pool, playing, mode, SHARE);
        }

        Door(List<RegenProfile> pool, Set<String> playing, WorldMode mode, double share) {
            this.pool = pool;
            this.playing = playing;
            this.mode = mode == null ? WorldMode.DEFAULT : mode;
            this.share = share;
        }

        /**
         * @return the game's door, or null when it has no profiles (a game from before RG-4 still loading, a test) or
         *         the world was made with regens off (RG-7)
         */
        public static Door of(SaveGame g) {
            if (g == null || g.getRegenProfiles() == null || g.getRegenProfiles().isEmpty()
                    || !WorldOptions.regens(g)) {
                return null;
            }
            return new Door(g.getRegenProfiles(), Regens.playing(g), WorldOptions.worldMode(g),
                    WorldOptions.regenShare(g).share());
        }

        /** A man who joins the world in this build (a real man of the pools) plays: his profile waits. */
        public void playing(Person person) {
            String key = key(person);
            if (key != null) {
                playing.add(key);
            }
        }

        /**
         * The regen roll for one generated man of a kind whose age band reaches 17-19.
         *
         * @param bandMin the youngest age of his kind
         * @param own     his own stream (only its {@code "regen"} fork is drawn)
         * @return the template and age, or null (not a regen: the man is drawn as before)
         */
        public Pick roll(String country, String area, int season, int bandMin, int bandMax, RandomSource own) {
            return roll(country, area, null, season, bandMin, bandMax, own);
        }

        /**
         * RG-6: the regen roll of a squad-fill door that knows the place it needs (an AI squad's slot, the line a club
         * lacks): a template whose position fits {@code need} weighs {@link #NEED_WEIGHT} times more (§4.2). A null
         * need weighs every template alike (the pools, RG-5). The draws are the same either way.
         */
        public Pick roll(String country, String area, Predicate<String> need, int season, int bandMin, int bandMax,
                RandomSource own) {
            int lo = Math.max(YOUNGEST, bandMin);
            int hi = Math.min(OLDEST, bandMax);
            if (lo > hi) {
                return null;
            }
            RandomSource fork = own.fork("regen");
            if (fork.fork("share").nextDouble() >= share) {
                return null;
            }
            RegenProfile t = pick(country, area, need, season, fork.fork("pick"));
            if (t == null) {
                return null;
            }
            int age = lo + fork.fork("age").nextInt(hi - lo + 1);
            return new Pick(t, age, fork);
        }

        /**
         * RG-14 (REGENS.md §12): makes a boy of {@link #BOY_YOUNGEST}-{@link #BOY_OLDEST} of {@code country}/{@code area}:
         * the template pick, body, traits, ceiling, area and label of any regen ({@link Regens#become}), his current
         * attributes then scaled to his age. No share roll (the intake, RG-15, decides who is noted). Every draw is on
         * the {@code "regen"} fork of {@code own}, so nothing else in the stream moves. The boy is not added to the game:
         * the caller stores him ({@code SaveGame.getBoys()}).
         *
         * @return the boy, or null when no template fits
         */
        public Boy boy(SaveGame game, String country, String area, int season, LocalDateTime now, RandomSource own) {
            RandomSource fork = own.fork("regen");
            RegenProfile t = pick(country, area, season, fork.fork("pick"));
            if (t == null) {
                return null;
            }
            int age = BOY_YOUNGEST + fork.fork("age").nextInt(BOY_OLDEST - BOY_YOUNGEST + 1);
            Pick regen = new Pick(t, age, fork);
            Country home = DatabaseLoader.getInstance().getCountryByDataId(country);
            String[] name = NameGenerator.generateName(home, now.getYear() - age, fork.fork("name"));
            for (int i = 0; i < NAME_REDRAWS && sameName(name[0], name[1], t); i++) {
                name = NameGenerator.generateName(home, now.getYear() - age, fork.fork("name:" + i));
            }
            Person person = new Person();
            person.setName(name[0]);
            person.setLastname(name[1]);
            person.setCountry(home);
            person.setCurrentCountry(home);
            person.setBirthDate(now.minusYears(age).minusDays(fork.fork("birth").nextInt(365)).toLocalDate()
                    .atStartOfDay());
            person.setBirthArea(area);
            person.setPrimaryProfession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.PLAYER));
            game.assignId(person);
            Player player = new Player();
            player.setId(person.getId()); // shares the person's id
            player.setPerson(person);
            new PlayerAttributeGenerator().generatePlayerAttributes(player, person, now, fork.fork("attributes"));
            rederive(player);
            player.setPosition(PositionAssigner.forGenerated(player, TacticEra.modernSheet(season, country)));
            become(player, regen, season, now.getYear());
            scaleToAge(player, age);
            Boy boy = new Boy();
            boy.setPlayer(player);
            boy.setAge(age);
            boy.setYearNoted(now.getYear());
            boy.setHomeCountry(country);
            boy.setHomeArea(person.getBirthArea() != null ? person.getBirthArea() : area);
            return boy;
        }

        /** @return a template for a man of {@code country}/{@code area} in {@code season}, or null when none fits */
        public RegenProfile pick(String country, String area, int season, RandomSource rng) {
            return pick(country, area, null, season, rng);
        }

        /** As {@link #pick(String, String, int, RandomSource)}, a template fitting {@code need} weighing more (RG-6). */
        public RegenProfile pick(String country, String area, Predicate<String> need, int season, RandomSource rng) {
            List<RegenProfile> fit = eligible(country, season);
            if (fit.isEmpty()) {
                return null;
            }
            double[] w = new double[fit.size()];
            double total = 0;
            for (int i = 0; i < fit.size(); i++) {
                w[i] = weight(fit.get(i), country, area, season);
                if (need != null && need.test(fit.get(i).getPosition())) {
                    w[i] *= NEED_WEIGHT;
                }
                total += w[i];
            }
            double u = rng.nextDouble() * total;
            for (int i = 0; i < fit.size(); i++) {
                u -= w[i];
                if (u < 0) {
                    return fit.get(i);
                }
            }
            return fit.get(fit.size() - 1);
        }

        /** @return the profiles a man of {@code country} may take after in {@code season}, in pool order */
        public List<RegenProfile> eligible(String country, int season) {
            boolean sandbox = mode == WorldMode.SANDBOX;
            int window = mode == WorldMode.LIVING_HISTORY ? LIVING_WINDOW : HISTORICAL_WINDOW;
            Set<String> withCareer = new HashSet<>();
            Set<String> known = new HashSet<>(); // RG-11: men with a record or career profile in this world
            Map<String, Integer> lastRegen = new HashMap<>();
            for (RegenProfile r : pool) {
                String k = original(r);
                if (k == null) {
                    continue;
                }
                if (RegenProfile.CAREER.equals(r.getSource())) {
                    withCareer.add(k);
                }
                if (!RegenProfile.ARCHIVE.equals(r.getSource())) {
                    known.add(k);
                }
                if (r.getLastRegenSeason() != null) {
                    lastRegen.merge(k, r.getLastRegenSeason(), Math::max);
                }
            }
            List<RegenProfile> sameCountry = new ArrayList<>();
            int inWindow = 0;
            for (RegenProfile r : pool) {
                if (r.getShape().isEmpty() || (!sandbox && (country == null || !country.equals(r.getCountry())))) {
                    continue;
                }
                sameCountry.add(r);
                inWindow += inWindow(r, season, window) ? 1 : 0;
            }
            boolean widen = sandbox || inWindow < THIN_WINDOW; // §11: a thin window takes the country's whole record
            List<RegenProfile> out = new ArrayList<>();
            for (RegenProfile r : sameCountry) {
                String k = original(r);
                if (k == null || playing.contains(k)) {
                    continue; // never while the original is still playing
                }
                if (RegenProfile.RECORD.equals(r.getSource()) && withCareer.contains(k)) {
                    continue; // drawn through his career profile
                }
                if (RegenProfile.ARCHIVE.equals(r.getSource()) && known.contains(k)) {
                    continue; // RG-11: an archived man this world knows is drawn through its own profile
                }
                Integer last = lastRegen.get(k);
                if (last != null && season - last < COOLDOWN_SEASONS) {
                    continue;
                }
                if (r.getEra() != null && r.getEra() > season) {
                    continue; // never a man of a later season
                }
                if (!widen && !inWindow(r, season, window)) {
                    continue;
                }
                out.add(r);
            }
            return out;
        }

        private double weight(RegenProfile r, String country, String area, int season) {
            double w = 1.0;
            if (area != null && area.equals(r.getBirthArea())) {
                w *= SAME_AREA_WEIGHT;
            }
            if (country != null && !country.equals(r.getCountry())) {
                w *= OTHER_COUNTRY_WEIGHT;
            }
            int dist = r.getEra() == null ? 0 : Math.abs(season - r.getEra());
            w *= 1.0 / (1.0 + dist / ERA_SCALE);
            int fame = r.getFame() == null ? 0 : Math.max(0, r.getFame());
            w *= 1.0 + fame / FAME_SCALE;
            return w;
        }
    }

    /** RG-7: how many years back templates reach in a world setting (0 = any era: Sandbox), for the New Game words */
    public static int windowYears(WorldMode mode) {
        return mode == WorldMode.SANDBOX ? 0 : mode == WorldMode.LIVING_HISTORY ? LIVING_WINDOW : HISTORICAL_WINDOW;
    }

    /**
     * RG-7: how alike a man is to his template, -1..1 (the correlation of the two shapes). Null when either has no
     * usable shape. Shown only as a word and stars (D46), never as this number.
     */
    public static Double likeness(Player man, RegenProfile t) {
        if (man == null || t == null || t.getShape() == null || t.getShape().isEmpty()) {
            return null;
        }
        Map<String, Double> mine = RegenProfiles.shape(man);
        List<double[]> pairs = new ArrayList<>();
        for (Map.Entry<String, Double> e : t.getShape().entrySet()) {
            Double a = mine.get(e.getKey());
            if (a != null && e.getValue() != null) {
                pairs.add(new double[] { a, e.getValue() });
            }
        }
        if (pairs.size() < 3) {
            return null;
        }
        double mx = pairs.stream().mapToDouble(p -> p[0]).average().orElse(0);
        double my = pairs.stream().mapToDouble(p -> p[1]).average().orElse(0);
        double sxy = 0;
        double sxx = 0;
        double syy = 0;
        for (double[] p : pairs) {
            sxy += (p[0] - mx) * (p[1] - my);
            sxx += (p[0] - mx) * (p[0] - mx);
            syy += (p[1] - my) * (p[1] - my);
        }
        return sxx <= 0 || syy <= 0 ? null : sxy / Math.sqrt(sxx * syy);
    }

    /** the four cuts between the five likeness words, on the -1..1 scale of {@link #likeness} */
    public static final double[] LIKE_CUTS = { 0.2, 0.4, 0.6, 0.8 }; // placeholder (D30)
    /** the doubt (attribute points) of an observer who does not know the man well; his own club's judges: none */
    static final double LIKE_SPREAD_OTHER = 3.0; // placeholder (D30)

    /** RG-7: the likeness word's band, 1 (hardly alike) to 5 (his very image) */
    public static int likenessBand(double likeness) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.band(likeness, LIKE_CUTS);
    }

    /** RG-7 (D46): the stars of the likeness, as sure as the observer: exact for the man's own club, doubtful abroad */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating likenessStars(double likeness,
            boolean own) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.around(likeness, LIKE_CUTS,
                own ? 0 : LIKE_SPREAD_OTHER);
    }

    /** A regen's template, his age at the door and his regen stream. */
    public record Pick(RegenProfile template, int age, RandomSource fork) {
    }

    private static boolean inWindow(RegenProfile r, int season, int window) {
        return r.getEra() == null || (r.getEra() <= season && season - r.getEra() <= window);
    }

    /**
     * @return the man a profile came from: {@code d:<data id>} or {@code p<person id>}; RG-11: an archive profile with
     *         neither is its own man ({@code c:<profile id>})
     */
    static String original(RegenProfile r) {
        if (r.getPersonDataId() != null) {
            return "d:" + r.getPersonDataId();
        }
        if (r.getPersonId() != null) {
            return "p" + r.getPersonId();
        }
        return RegenProfile.ARCHIVE.equals(r.getSource()) && r.getId() != null ? "c:" + r.getId() : null;
    }

    static String key(Person person) {
        if (person == null) {
            return null;
        }
        if (person.getDataId() != null) {
            return "d:" + person.getDataId();
        }
        return person.getId() != null ? "p" + person.getId() : null;
    }

    /** the men of the game who still play: in a squad, free, in the pools or listed, and not retired */
    static Set<String> playing(SaveGame g) {
        Set<String> out = new HashSet<>();
        List<Player> men = new ArrayList<>(g.getAllPlayers());
        for (Club c : g.getAllClubs()) {
            if (c != null && c.getPlayers() != null) {
                men.addAll(c.getPlayers());
            }
        }
        men.addAll(g.getFreeAgents());
        for (Candidate c : g.getCandidates()) {
            if (c != null) {
                men.add(c.getPlayer());
            }
        }
        for (Player p : men) {
            if (p != null && p.getPerson() != null && !p.getPerson().isRetired()) {
                String k = key(p.getPerson());
                if (k != null) {
                    out.add(k);
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the man

    /**
     * Blends a freshly generated man toward the template's shape: for every attribute of the shape (the derived ones
     * aside), {@code v = norm + w (mean + shape - norm) + noise}, whole numbers on 3-23; then his position is the
     * template's (when it has one).
     */
    public static void body(Player p, RegenProfile t, RandomSource fork) {
        double w = clamp(W_MEAN + W_SD * gauss(fork.fork("w")), W_MIN, W_MAX);
        double sum = 0;
        int n = 0;
        for (String a : RegenProfiles.SHAPE_ATTRIBUTES) {
            Float v = RegenProfiles.attribute(p, a);
            if (v != null) {
                sum += v;
                n++;
            }
        }
        if (n == 0) {
            return;
        }
        double mean = sum / n;
        RandomSource noise = fork.fork("noise");
        for (String a : RegenProfiles.SHAPE_ATTRIBUTES) { // fixed order: the same draws every time
            Double shape = t.getShape().get(a);
            Float norm = RegenProfiles.attribute(p, a);
            double e = NOISE_SD * gauss(noise);
            if (shape == null || norm == null || DERIVED.contains(a)) {
                continue;
            }
            double v = norm + w * (mean + shape - norm) + e;
            set(p, a, (float) Math.max(3, Math.min(23, Math.round(v))));
        }
        if (t.getPosition() != null) {
            try {
                p.setPosition(Position.valueOf(t.getPosition()));
            } catch (IllegalArgumentException unknown) {
                // a profile from a later model: his own position stands
            }
        }
    }

    /**
     * RG-6 (REGENS.md §4): makes a freshly generated man of a squad-fill door ({@code ContractManager}'s local man) a
     * regen, the steps of the pools (RG-5) in one place: the template's shape and position, the derived attributes
     * again, traits, ceiling, often the template's birth area, and the label. Every draw is on the regen fork.
     */
    public static void become(Player p, Pick regen, int season, int year) {
        RegenProfile t = regen.template();
        body(p, t, regen.fork().fork("body"));
        rederive(p);
        traits(p, t, regen.fork());
        p.setCeiling(ceiling(p, t, year, regen.fork()));
        if (p.getPerson() != null) {
            if (takesArea(t, regen.fork())) {
                p.getPerson().setBirthArea(t.getBirthArea());
            }
            label(p.getPerson(), t, season);
        }
    }

    /**
     * RG-14: scales a regen's attributes (the shape's, the derived ones aside, then re-derived) to a boy of {@code age}:
     * {@code 3 + (v - 3) * f}, f from {@link #BOY_SCALE_AT_14} rising {@link #BOY_SCALE_STEP} a year, whole numbers.
     * His ceiling is untouched (the man he may become).
     */
    public static void scaleToAge(Player p, int age) {
        double f = Math.min(1.0, BOY_SCALE_AT_14 + BOY_SCALE_STEP * (age - BOY_YOUNGEST));
        for (String a : RegenProfiles.SHAPE_ATTRIBUTES) {
            Float v = RegenProfiles.attribute(p, a);
            if (v != null && !DERIVED.contains(a)) {
                set(p, a, (float) Math.max(3, Math.round(3 + (v - 3) * f)));
            }
        }
        rederive(p);
    }

    /**
     * RG-15: a year older on 1 May. His age rises (17 at most here: RG-17 takes a boy of 17 to the pools) and his
     * attributes follow the age scale of {@link #scaleToAge}: each moves from the old factor to the new one.
     */
    public static void growBoy(Boy boy) {
        int old = boy.getAge();
        int age = Math.min(BOY_PRO_AGE, old + 1);
        if (age == old || boy.getPlayer() == null) {
            boy.setAge(age);
            return;
        }
        double from = Math.min(1.0, BOY_SCALE_AT_14 + BOY_SCALE_STEP * (old - BOY_YOUNGEST));
        double to = Math.min(1.0, BOY_SCALE_AT_14 + BOY_SCALE_STEP * (age - BOY_YOUNGEST));
        Player p = boy.getPlayer();
        for (String a : RegenProfiles.SHAPE_ATTRIBUTES) {
            Float v = RegenProfiles.attribute(p, a);
            if (v != null && !DERIVED.contains(a)) {
                set(p, a, (float) Math.max(3, Math.round(3 + (v - 3) * to / from)));
            }
        }
        rederive(p);
        boy.setAge(age);
    }

    /** the derived attributes again after a body (dribbling, football sense) */
    public static void rederive(Player p) {
        p.setDribbling(PlayerAttributeGenerator.deriveDribbling(p.getDexterity(), p.getAcceleration(),
                p.getTrickShots(), p.getSpeed()));
        p.setFootballIq(PlayerAttributeGenerator.deriveFootballIq(p.getPerception(), p.getPositioning(),
                p.getTeamwork(), p.getConcentration()));
    }

    /** @return true when a template position (an enum name) is on {@code line}; false for none or an unknown one */
    public static boolean onLine(String position, Position.Line line) {
        if (position == null || line == null) {
            return false;
        }
        try {
            return Position.valueOf(position).getLine() == line;
        } catch (IllegalArgumentException unknown) {
            return false;
        }
    }

    /** @return the pool's profile of {@code id}, or null */
    public static RegenProfile profile(SaveGame g, String id) {
        if (g == null || id == null || g.getRegenProfiles() == null) {
            return null;
        }
        for (RegenProfile r : g.getRegenProfiles()) {
            if (id.equals(r.getId())) {
                return r;
            }
        }
        return null;
    }

    /** Hidden traits lean toward the template's (temperament, constitution), from the man's id values. */
    public static void traits(Player p, RegenProfile t, RandomSource fork) {
        long id = p.getId() != null ? p.getId() : 0L;
        if (t.getTemperament() != null) {
            double base = Temperament.generate(id);
            p.setTemperament(round1(clamp(base + TRAIT_LEAN * (t.getTemperament() - base)
                    + TRAIT_SD * gauss(fork.fork("temperament")), 0, 100)));
        }
        if (t.getConstitution() != null) {
            double base = Constitution.generate(id);
            p.setConstitution(round1(clamp(base + TRAIT_LEAN * (t.getConstitution() - base)
                    + TRAIT_SD * gauss(fork.fork("constitution")), 0, 100)));
        }
    }

    /**
     * @return the regen's ceiling (REGENS.md §4.4): {@code mean + k (peakR - mean) + gauss sigma(year)}, never under
     *         his present R nor over 1, three decimals
     */
    public static double ceiling(Player p, RegenProfile t, int year, RandomSource fork) {
        return ceiling(Ceiling.currentR(p), t, year, fork);
    }

    /** RG-6: the ceiling of a man known by his R alone (an AI squad's man, {@code AiSquads}). */
    public static double ceiling(double now, RegenProfile t, int year, RandomSource fork) {
        double peak = t.getPeakR() != null ? t.getPeakR() : ERA_MEAN_R;
        double c = ERA_MEAN_R + CEILING_K * (peak - ERA_MEAN_R) + gauss(fork.fork("ceiling")) * Ceiling.sigma(year);
        double v = Math.max(now, Math.min(1, c));
        return Math.max(Math.min(1, now), Math.round(v * 1000) / 1000.0); // RG-6: rounding never takes him under now
    }

    /** @return true when the drawn name is the template's own full name (never used, REGENS.md §4.5) */
    public static boolean sameName(String first, String last, RegenProfile t) {
        if (t == null || t.getLabel() == null) {
            return false;
        }
        String drawn = ((first == null ? "" : first.trim()) + " " + (last == null ? "" : last.trim())).trim();
        return drawn.equalsIgnoreCase(t.getLabel().trim());
    }

    /** Marks the man and the template (both saved). */
    public static void label(Person person, RegenProfile t, int season) {
        person.setRegenOf(t.getId());
        t.setLastRegenSeason(season);
    }

    /** @return true (from the fork) when he is born in the template's area */
    public static boolean takesArea(RegenProfile t, RandomSource fork) {
        return t.getBirthArea() != null && fork.fork("area").nextDouble() < AREA_CHANCE;
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** a standard normal by Irwin-Hall (no nextGaussian), the same on every platform */
    static double gauss(RandomSource rng) {
        double g = -6;
        for (int i = 0; i < 12; i++) {
            g += rng.nextDouble();
        }
        return g;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    static void set(Player p, String a, float v) {
        switch (a) {
        case "concentration":
            p.setConcentration(v);
            break;
        case "courage":
            p.setCourage(v);
            break;
        case "determination":
            p.setDetermination(v);
            break;
        case "leadership":
            p.setLeadership(v);
            break;
        case "perception":
            p.setPerception(v);
            break;
        case "positioning":
            p.setPositioning(v);
            break;
        case "teamwork":
            p.setTeamwork(v);
            break;
        case "areaControl":
            p.setAreaControl(v);
            break;
        case "areaPositioning":
            p.setAreaPositioning(v);
            break;
        default:
            TrainingDrift.set(p, a, v);
        }
    }
}
