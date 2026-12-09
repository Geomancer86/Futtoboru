package com.rndmodgames.futtoboru.engine.team;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticInstructions;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.match.ecs.TickProfile;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * TAC-06 (Tactics Core §5.3, producer C4/C7/C8/C15): tactical familiarity, "the club knows the system". Per club a
 * value 0..100 for each shape, each passing game and each defensive system it has played, and one shared "detail"
 * bar for the smaller settings (wings, height, backs, closing, forwards, centre half, wing halves, the goalmouth) and
 * the place notes. Alcock: combination is "the outcome of careful thought and constant practice".
 *
 * <p>TAC-08: {@link #reader} feeds the match engines (for any tactic, so a tactic changed mid-match plays at its own
 * value), through {@code engine.team.Understanding}; {@link #hook} fills the {@link TacticContext} familiarity slot; a
 * club that never played is {@link #seed}ed at its first match. No draws: every update is a pure function of what was
 * played.
 *
 * <p>Growth by the minutes each tactic was in force (the frozen sheet's tactic, then each order of the match's log at
 * its tick: shape, style, instruction), concave ({@code v += (100 - v)(1 - e^(-RATE w))}, w = share of a full match):
 * about 5 matches to "knows it well", 13 to "second nature". A win adds a little ({@link #WIN_BONUS}). The detail bar
 * learns slower the more non-default settings and place notes the tactic carries ({@link #COMPLEXITY}: the simple plan
 * learns fast), and new details cost part of it ({@link #DETAIL_KEEP} per setting changed). An unused entry decays
 * with a half-life of {@link #HALF_LIFE_MATCHES} club matches (about ten weeks of match days; the summer costs nothing).
 * The "practice the combination" session ({@link #SESSION_ACTIVITY}) and practice matches add a fraction of a match
 * for the tactic in force. Every number is a {@code placeholder} (D30).
 *
 * <p>Saved compactly in {@link SaveGame#getFamiliarity()}, one text per club id: {@code m;d;k,v,t;...}: {@code m}
 * the club's matches counted, {@code d} the details last learnt ({@code setting=step+...}), then each entry: its key
 * ({@code s.<shape>}, {@code p.<passing step>}, {@code d.<defence step>}, {@code x} the detail bar), its value in
 * tenths and the club match it was last updated at.
 */
public final class Familiarity {

    /** placeholder (D30): growth rate per full match */
    public static final double RATE = 0.12;
    /** placeholder (D30): extra weight of a win (times the share of the match the entry was in force) */
    public static final double WIN_BONUS = 0.1;
    /** placeholder (D30): the club matches over which an unused entry loses half its value (~10 weeks) */
    public static final double HALF_LIFE_MATCHES = 10;
    /** placeholder (D30): each non-default detail setting or place note slows the detail bar by this share */
    public static final double COMPLEXITY = 0.1;
    /** placeholder (D30): share of the detail bar kept per detail setting (or note) changed */
    public static final double DETAIL_KEEP = 0.8;
    /** placeholder (D30): a "practice the combination" session, as a share of a full match */
    public static final double SESSION_SHARE = 0.25;
    /** placeholder (D30): a practice match (trial day) counts this share of its minutes (half the men are not ours) */
    public static final double PRACTICE_MATCH_SHARE = 0.5;
    /** placeholder (D30): weights of the layers in the overall value (shape, passing, defence, detail) */
    public static final double[] LAYER_WEIGHTS = { 0.3, 0.3, 0.2, 0.2 };
    /** placeholder (D30): the four cuts of the five words and stars (new, learning, grips, knows well, second nature) */
    public static final double[] STAR_CUTS = { 15, 30, 45, 78 };
    /** an entry fading under this is dropped from the save */
    public static final double PRUNE_BELOW = 0.5;
    /** the training activity id of "practice the combination" ({@code gamedata/core/training/activities.json}) */
    public static final String SESSION_ACTIVITY = "practice-combination";

    /** the settings that are layers of their own (the shape is the tactic's {@link TeamShape}) */
    static final String PASSING = Tactic.PASSING, DEFENCE = "defence";
    /** the catalogue group of the match-day choices (toss, effort): not part of the system learnt */
    static final String DAY_GROUP = "day";
    /** a full match */
    static final int MINUTES = 90;
    static final String DETAIL_KEY = "x";

    /** The four layers, in {@link #LAYER_WEIGHTS} order. */
    public enum Layer {
        SHAPE("familiarity_layer_shape"),
        PASSING("familiarity_layer_passing"),
        DEFENCE("familiarity_layer_defence"),
        DETAIL("familiarity_layer_detail");

        private final String key;

        Layer(String key) {
            this.key = key;
        }

        /** the bundle key of the layer's name */
        public String key() {
            return key;
        }
    }

    /** The five words, worst first. */
    public enum Word {
        NEW("familiarity_word_new"),
        LEARNING("familiarity_word_learning"),
        GRIPS("familiarity_word_grips"),
        KNOWS("familiarity_word_knows"),
        SECOND_NATURE("familiarity_word_second_nature");

        private final String key;

        Word(String key) {
            this.key = key;
        }

        /** the bundle key of the word */
        public String key() {
            return key;
        }
    }

    /** A club's familiarity with one tactic: each layer 0..100 and the weighted overall. */
    public record Reading(double shape, double passing, double defence, double detail, double overall) {

        /** @return the value of one layer */
        public double of(Layer layer) {
            return switch (layer) {
                case SHAPE -> shape;
                case PASSING -> passing;
                case DEFENCE -> defence;
                case DETAIL -> detail;
            };
        }
    }

    /** A stretch of a match: the tactic in force and its minutes. */
    public record Segment(Tactic tactic, int minutes) {
    }

    /** One club's book: its matches counted, the details last learnt, and each entry's value and stamp. */
    static final class Book {
        int matches;
        String detail = "";
        final TreeMap<String, double[]> entries = new TreeMap<>();

        double value(String key) {
            double[] e = entries.get(key);
            return e == null ? 0 : decayed(e[0], matches - (int) e[1]);
        }
    }

    private Familiarity() {
    }

    // ------------------------------------------------------------------------------------------------- update

    /** After a played match (both engines, every club, friendlies and practice matches too): both sides learn. */
    public static void afterMatch(SaveGame game, Match match) {
        if (game == null || match == null || !Boolean.TRUE.equals(match.getIsPlayed())) {
            return;
        }
        side(game, match, true);
        side(game, match, false);
    }

    private static void side(SaveGame game, Match match, boolean home) {
        Club club = game.getClubById(home ? match.getHomeClubId() : match.getAwayClubId());
        TeamSheet sheet = home ? match.getHomeSheet() : match.getAwaySheet();
        if (club == null || club.getId() == null || sheet == null) {
            return;
        }
        int length = Cohesion.length(match);
        int goalsFor = nz(home ? match.getHomeGoals() : match.getAwayGoals());
        int goalsAgainst = nz(home ? match.getAwayGoals() : match.getHomeGoals());
        learn(game, club, segments(match, home, sheet, length, club), length, goalsFor > goalsAgainst);
    }

    /**
     * The learning of one side's match (package-visible for the tests): the club's match count goes up, each layer
     * of each tactic in force grows by its minutes (plus a win's bonus), the detail bar stretch by stretch.
     */
    static void learn(SaveGame game, Club club, List<Segment> segments, int length, boolean won) {
        Book book = load(game, club);
        int now = book.matches + 1; // values are read decayed to the last match, then stamped with this one
        int played = Math.max(1, length);
        Map<String, Double> weights = new TreeMap<>();
        double detail = book.value(DETAIL_KEY);
        boolean detailUsed = false;
        // MGR-09: a coach makes the side learn faster (1 without one: nothing moves)
        double coach = com.rndmodgames.futtoboru.engine.jobs.StaffPosts.familiarityFactor(game, club);
        for (Segment s : segments) {
            if (s == null || s.tactic() == null || s.minutes() <= 0) {
                continue;
            }
            double w = s.minutes() / (double) MINUTES;
            double bonus = won ? WIN_BONUS * s.minutes() / played : 0;
            for (String key : layerKeys(s.tactic())) {
                weights.merge(key, w + bonus, Double::sum);
            }
            detail = detailLearnt(book, detail, s.tactic(), (w + bonus) * coach);
            detailUsed = true;
        }
        for (Map.Entry<String, Double> e : weights.entrySet()) {
            put(book, e.getKey(), grow(book.value(e.getKey()), e.getValue() * coach), now);
        }
        if (detailUsed) {
            put(book, DETAIL_KEY, detail, now);
        }
        book.matches = now;
        store(game, club, book);
        StyleHabits.played(game, club, weights);
    }

    /** The detail bar after a stretch of weight {@code w} of {@code tactic}: new details cost first, then it grows. */
    private static double detailLearnt(Book book, double v, Tactic tactic, double w) {
        String sig = detailSignature(tactic);
        double out = v;
        if (!sig.equals(book.detail)) {
            out *= StrictMath.pow(DETAIL_KEEP, differences(sig, book.detail));
            book.detail = sig;
        }
        return grow(out, w * complexityFactor(sig));
    }

    /**
     * Training (the "practice the combination" session) or a practice match: the tactic in force gains {@code share}
     * of a full match in every layer (the detail bar slowed by its complexity). Not a match: the count stays.
     */
    public static void practise(SaveGame game, Club club, double share) {
        if (game == null || club == null || club.getId() == null || share <= 0) {
            return;
        }
        Tactic tactic = inForce(club);
        Book book = load(game, club);
        share *= com.rndmodgames.futtoboru.engine.jobs.StaffPosts.familiarityFactor(game, club); // MGR-09: a coach
        for (String key : layerKeys(tactic)) {
            put(book, key, grow(book.value(key), share), book.matches);
        }
        put(book, DETAIL_KEY, detailLearnt(book, book.value(DETAIL_KEY), tactic, share), book.matches);
        store(game, club, book);
    }

    /** A practice match (a trial day's match) of {@code minutes}: {@link #PRACTICE_MATCH_SHARE} of them count. */
    public static void practiceMatch(SaveGame game, Club club, double minutes) {
        practise(game, club, PRACTICE_MATCH_SHARE * minutes / MINUTES);
    }

    /** @return the tactic the club plays now: its sheet's, else its library's active one, else the default */
    public static Tactic inForce(Club club) {
        if (club.getTeamSheet() != null) {
            return club.getTeamSheet().getTactic();
        }
        Tactic t = TacticLibrary.active(club);
        return t != null ? t : new Tactic(Tactic.DEFAULT_ID, null, null, null);
    }

    /** @return {@code v} after a match of weight {@code w}: concave, never above 100 */
    public static double grow(double v, double w) {
        if (w <= 0) {
            return v;
        }
        return Math.min(100, v + (100 - v) * (1 - StrictMath.exp(-RATE * w)));
    }

    /** @return {@code v} after {@code matches} club matches unused (half-life {@link #HALF_LIFE_MATCHES}) */
    public static double decayed(double v, int matches) {
        if (matches <= 0) {
            return v;
        }
        return v * StrictMath.pow(0.5, matches / HALF_LIFE_MATCHES);
    }

    /** @return how fast the detail bar of a tactic learns: 1 for a plain one, less with each detail or note */
    public static double complexityFactor(Tactic tactic) {
        return complexityFactor(detailSignature(tactic));
    }

    private static double complexityFactor(String sig) {
        return 1.0 / (1.0 + COMPLEXITY * parse(sig).size());
    }

    // ------------------------------------------------------------------------------------------- the minutes

    /**
     * The tactics a side played and their minutes: the frozen sheet's tactic from kick-off, then each order of the
     * match's log for that side at its minute (a shape, a style, an instruction: one instruction holds at a time).
     */
    public static List<Segment> segments(Match match, boolean home, TeamSheet sheet, int length) {
        return segments(match, home, sheet, length, null);
    }

    /**
     * TAC-14: as above, and a switch to the captain's book's chasing or holding plan (a TACTIC order) counts for the
     * library tactic the book names (found in {@code club}'s library; null club: the switch is not followed).
     */
    public static List<Segment> segments(Match match, boolean home, TeamSheet sheet, int length, Club club) {
        List<Segment> out = new ArrayList<>();
        Tactic base = sheet.getTactic();
        List<MatchCommand> orders;
        int hz;
        try {
            orders = MatchCommand.decode(match.getOrders());
            hz = TickProfile.decode(match.getTickProfile()).tickHz();
        } catch (RuntimeException e) {
            orders = List.of();
            hz = TickProfile.FULL.tickHz();
        }
        Team side = home ? Team.HOME : Team.AWAY;
        Tactic plan = base.copy(); // shape and style as ordered, without the instruction
        TeamInstruction instruction = TeamInstruction.NONE;
        Tactic bookPlan = null; // TAC-14: the book plan in force, null on the plan of the sheet
        Tactic current = base;
        int from = 0;
        for (MatchCommand c : orders) {
            if (c.side() != side || c.kind() == MatchCommand.Kind.TALK
                    || c.kind() == MatchCommand.Kind.SUBSTITUTE) {
                continue;
            }
            int minute = (int) Math.max(0, Math.min(length, c.tick() / (60L * hz)));
            if (minute > from) {
                out.add(new Segment(current, minute - from));
                from = minute;
            }
            switch (c.kind()) {
                case SHAPE -> {
                    TeamShape shape = teamShape(Shape.values()[c.arg()]);
                    if (shape != null) {
                        plan.setShape(shape);
                    }
                }
                case STYLE -> plan.setLegacyStyle(
                        TeamStyle.values()[c.arg()] == TeamStyle.DRIBBLING ? ClubStyle.DRIBBLING : ClubStyle.COMBINATION);
                case INSTRUCTION -> instruction = TeamInstruction.values()[c.arg()];
                case TACTIC -> {
                    bookPlan = com.rndmodgames.futtoboru.engine.tactics.CaptainsBooks.planOfSlot(club, sheet, c.arg());
                    instruction = TeamInstruction.NONE;
                }
                case STEP -> { // TAC66-14: a step ordered in play changes the tactic in force
                    com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue cat =
                            com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.loadDefault();
                    plan = com.rndmodgames.futtoboru.engine.tactics.TacticSteps.withSteps(plan, cat, List.of(c.arg()));
                    if (bookPlan != null) {
                        bookPlan = com.rndmodgames.futtoboru.engine.tactics.TacticSteps.withSteps(bookPlan, cat,
                                List.of(c.arg()));
                    }
                }
                default -> {
                }
            }
            current = TacticInstructions.withInstruction(bookPlan != null ? bookPlan : plan, instruction);
        }
        if (length > from) {
            out.add(new Segment(current, length - from));
        }
        return out;
    }

    private static TeamShape teamShape(Shape s) {
        try {
            return TeamShape.valueOf(s.name());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------------ reading

    /**
     * The read-only accessor (for TAC-08, neutral to results now): the club's familiarity with {@code tactic}, any
     * tactic (a tactic changed mid-match plays at its own value): its shape, passing game, defensive system, the
     * detail bar (less for details other than those last learnt) and the weighted overall.
     */
    public static Reading reading(SaveGame game, Club club, Tactic tactic) {
        if (game == null || club == null || club.getId() == null) {
            return new Reading(0, 0, 0, 0, 0);
        }
        Tactic t = tactic != null ? tactic : new Tactic(Tactic.DEFAULT_ID, null, null, null);
        Book book = load(game, club);
        List<String> keys = layerKeys(t);
        double shape = book.value(keys.get(0));
        double passing = book.value(keys.get(1));
        double defence = book.value(keys.get(2));
        String sig = detailSignature(t);
        double detail = book.value(DETAIL_KEY) * StrictMath.pow(DETAIL_KEEP, differences(sig, book.detail));
        double overall = LAYER_WEIGHTS[0] * shape + LAYER_WEIGHTS[1] * passing + LAYER_WEIGHTS[2] * defence
                + LAYER_WEIGHTS[3] * detail;
        return new Reading(shape, passing, defence, detail, overall);
    }

    /**
     * CAREER-05: lifts the club's value for a layer key to at least {@code floor} (a secretary's old ways: the men
     * take to a style he knows faster than from nothing). A club with no book is seeded at the neutral point first.
     * @return true when the value rose
     */
    public static boolean lift(SaveGame game, Club club, String key, double floor) {
        if (game == null || club == null || club.getId() == null || key == null) {
            return false;
        }
        if (!hasBook(game, club)) {
            seed(game, club, inForce(club), TacticCatalogue.loadDefault().understanding().neutralFamiliarity() * 100);
        }
        Book book = load(game, club);
        double f = Math.max(0, Math.min(100, floor));
        if (f <= book.value(key)) {
            return false;
        }
        put(book, key, f, book.matches);
        store(game, club, book);
        return true;
    }

    /** CAREER-05: the club's value for one layer key now (0 when none) */
    public static double value(SaveGame game, Club club, String key) {
        return game == null || club == null || club.getId() == null ? 0 : load(game, club).value(key);
    }

    /** TAC-08: true when the club has a book in the save (it has played, or was seeded). */
    public static boolean hasBook(SaveGame game, Club club) {
        if (game == null || club == null || club.getId() == null) {
            return false;
        }
        String text = game.getFamiliarity().get(String.valueOf(club.getId()));
        return text != null && !text.isEmpty();
    }

    /**
     * TAC-08: the start of a club that has never played in this game: {@code tactic} (its identity tactic) known at
     * {@code value} in every layer and the detail bar (the 1888 clubs had played their system before the League).
     * Nothing happens when the club already has a book. No draws.
     */
    public static void seed(SaveGame game, Club club, Tactic tactic, double value) {
        if (game == null || club == null || club.getId() == null || hasBook(game, club)) {
            return;
        }
        Tactic t = tactic != null ? tactic : new Tactic(Tactic.DEFAULT_ID, null, null, null);
        double v = Math.max(0, Math.min(100, value));
        Book book = new Book();
        for (String key : layerKeys(t)) {
            put(book, key, v, 0);
        }
        book.detail = detailSignature(t);
        put(book, DETAIL_KEY, v, 0);
        store(game, club, book);
    }

    /**
     * TAC-08: the overall reading of any tactic (0..1) from the club's book as it is now, read once (the reader keeps
     * its own copy: later matches do not change it). For the match engines: a tactic changed mid-match plays at its
     * own value (C8).
     */
    public static java.util.function.ToDoubleFunction<Tactic> reader(SaveGame game, Club club) {
        if (game == null || club == null || club.getId() == null) {
            return t -> 0.0;
        }
        Book book = load(game, club);
        return tactic -> {
            Tactic t = tactic != null ? tactic : new Tactic(Tactic.DEFAULT_ID, null, null, null);
            List<String> keys = layerKeys(t);
            double detail = book.value(DETAIL_KEY)
                    * StrictMath.pow(DETAIL_KEEP, differences(detailSignature(t), book.detail));
            return (LAYER_WEIGHTS[0] * book.value(keys.get(0)) + LAYER_WEIGHTS[1] * book.value(keys.get(1))
                    + LAYER_WEIGHTS[2] * book.value(keys.get(2)) + LAYER_WEIGHTS[3] * detail) / 100.0;
        };
    }

    /** The TacticCompiler's familiarity hook for {@code club}: the overall reading of a tactic, 0..1. */
    public static TacticContext.Familiarity hook(SaveGame game, Club club) {
        return t -> reading(game, club, t).overall() / 100.0;
    }

    /** The compile context of {@code club}'s match kicking off at {@code kickOff}, the familiarity slot filled. */
    public static TacticContext context(SaveGame game, Club club, LocalDateTime kickOff) {
        return TacticContext.of(kickOff).withFamiliarity(hook(game, club))
                .withAnachronism(com.rndmodgames.futtoboru.system.newgame.WorldOptions.anachronism(game))
                .withCountryOf(club); // TAC65-04
    }

    /** @return the word for a familiarity 0..100 */
    public static Word word(double value) {
        return Word.values()[PerceptionStars.band(value, STAR_CUTS) - 1];
    }

    /** STARS (D46): a familiarity 0..100 as exact stars on its words' cuts (the club knows its own system) */
    public static PerceptionStars.Rating stars(double value) {
        return PerceptionStars.onScale(value, STAR_CUTS);
    }

    // ------------------------------------------------------------------------------------------------ the keys

    /** @return the three layer keys of a tactic: its shape, passing game and defensive system (steps played) */
    static List<String> layerKeys(Tactic t) {
        return List.of("s." + t.getShape().name(), "p." + step(t, PASSING), "d." + step(t, DEFENCE));
    }

    private static String step(Tactic t, String setting) {
        String s = t.getStep(setting);
        if (s != null) {
            return s;
        }
        TacticCatalogue.Setting def = TacticCatalogue.loadDefault().setting(setting);
        return def != null ? def.defaultId() : "default";
    }

    /**
     * The details of a tactic: each smaller setting not at its default ({@code setting=step}) and each place note
     * ({@code POSITION=note}), in key order, joined by {@code +}; empty for a plain tactic.
     */
    static String detailSignature(Tactic t) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        TreeMap<String, String> d = new TreeMap<>();
        for (Map.Entry<String, String> e : t.getSettings().entrySet()) {
            String id = e.getKey();
            if (id.equals(PASSING) || id.equals(DEFENCE) || id.equals(TacticCatalogue.SHAPE)) {
                continue;
            }
            TacticCatalogue.Setting s = catalogue.setting(id);
            if (s != null && (DAY_GROUP.equals(s.group()) || e.getValue().equals(s.defaultId()))) {
                continue;
            }
            d.put(id, e.getValue());
        }
        for (Map.Entry<String, String> n : t.getNotes().entrySet()) {
            d.put(n.getKey(), n.getValue());
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : d.entrySet()) {
            if (sb.length() > 0) {
                sb.append('+');
            }
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    private static Map<String, String> parse(String sig) {
        Map<String, String> m = new TreeMap<>();
        if (sig == null || sig.isEmpty()) {
            return m;
        }
        for (String part : sig.split("\\+")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                m.put(part.substring(0, eq), part.substring(eq + 1));
            }
        }
        return m;
    }

    /** @return how many details differ between two signatures (a setting or note added, dropped or changed) */
    static int differences(String a, String b) {
        Map<String, String> x = parse(a);
        Map<String, String> y = parse(b);
        TreeSet<String> keys = new TreeSet<>(x.keySet());
        keys.addAll(y.keySet());
        int n = 0;
        for (String k : keys) {
            if (!java.util.Objects.equals(x.get(k), y.get(k))) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ storage

    private static void put(Book book, String key, double v, int stamp) {
        book.entries.put(key, new double[] { Math.round(v * 10) / 10.0, stamp });
    }

    /** @return the club's book read from the save (empty when none) */
    static Book load(SaveGame game, Club club) {
        Book book = new Book();
        String text = game.getFamiliarity().get(String.valueOf(club.getId()));
        if (text == null || text.isEmpty()) {
            return book;
        }
        String[] parts = text.split(";", -1);
        try {
            book.matches = Integer.parseInt(parts[0]);
            book.detail = parts.length > 1 ? parts[1] : "";
            for (int k = 2; k < parts.length; k++) {
                String[] f = parts[k].split(",");
                if (f.length == 3) {
                    book.entries.put(f[0], new double[] { Integer.parseInt(f[1]) / 10.0, Integer.parseInt(f[2]) });
                }
            }
        } catch (NumberFormatException e) {
            return new Book(); // a damaged entry starts again
        }
        return book;
    }

    /** Writes the club's book back, entries faded under {@link #PRUNE_BELOW} dropped. */
    static void store(SaveGame game, Club club, Book book) {
        StringBuilder sb = new StringBuilder();
        sb.append(book.matches).append(';').append(book.detail);
        for (Map.Entry<String, double[]> e : book.entries.entrySet()) {
            if (book.value(e.getKey()) < PRUNE_BELOW) {
                continue;
            }
            sb.append(';').append(e.getKey()).append(',').append(Math.round(e.getValue()[0] * 10)).append(',')
                    .append((int) e.getValue()[1]);
        }
        game.getFamiliarity().put(String.valueOf(club.getId()), sb.toString());
    }

    private static int nz(Integer i) {
        return i != null ? i : 0;
    }
}
