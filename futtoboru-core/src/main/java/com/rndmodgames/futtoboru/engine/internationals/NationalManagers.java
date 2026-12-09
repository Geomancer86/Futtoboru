package com.rndmodgames.futtoboru.engine.internationals;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticPresets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;

/**
 * NAT-13 (D88): the manager of every national side. Where the dated selection row ({@code national_selection}) names
 * a {@code person} the manager is that man and stays for his sourced term; where the row's mode is a manager's but
 * names no one, or no row covers the day, the game makes a generated manager (a made-up name, never a real person,
 * D89). A {@code committee} (or commission) row has no manager: the committee picks.
 *
 * <p>The manager's {@link Trait} nudges the squad he picks ({@link #nudge}) and gives the side's tactic its style
 * ({@link #tactic}). A generated manager's confidence moves with each result against what the side's strength
 * expects; when it falls under {@link #DISMISS_BELOW} after {@link #MIN_MATCHES} matches he is dismissed, and the
 * next call appoints another. A sourced manager is never dismissed inside his term. All numbers are placeholders
 * (D30). Nothing here names a country or a year (D80).
 */
public final class NationalManagers {

    /** What he looks for in a man (placeholder, D30). */
    public enum Trait {
        /** favours standing and experience */
        VETERANS,
        /** favours men in good spirits */
        FORM,
        /** favours men of clubs in his own country */
        HOME_BASED
    }

    /** Placeholder (D30): a manager's confidence on appointment (0..100). */
    public static final int START_CONFIDENCE = 60;
    /** Placeholder (D30): confidence moved by a result beyond what the strengths expect (full swing). */
    public static final double SWING = 30;
    /** Placeholder (D30): a generated manager under this confidence is dismissed. */
    public static final int DISMISS_BELOW = 25;
    /** Placeholder (D30): matches in post before he can be dismissed. */
    public static final int MIN_MATCHES = 3;
    /** Placeholder (D30): trait weights added to the selectors' score. */
    static final double VETERAN_WEIGHT = 0.20;
    static final double FORM_WEIGHT = 0.20;
    static final double HOME_WEIGHT = 0.10;

    /** A manager in post: his Person, sourced or generated, trait and the run of results. */
    public static final class Post implements Serializable {

        private static final long serialVersionUID = 1L;

        private String country;
        private Person person;
        private boolean generated;
        private String trait;
        private String since;
        private int confidence = START_CONFIDENCE;
        private int played;
        /** NAT-14a: true when the player holds the post (his own man, never dismissed by this rule) */
        private boolean player;
        /** NAT-20: the edition the body asked him to meet (competition id) and the level asked (1 qualify .. 3 win); none = 0 */
        private String aimCompetition;
        private int aimLevel;

        /** For the save codec. */
        public Post() {
        }

        /** NAT-14a: the player's post (no trait: he picks for himself) */
        Post(String country, Person person, LocalDate since) {
            this.country = country;
            this.person = person;
            this.since = since.toString();
            this.player = true;
        }

        Post(String country, Person person, boolean generated, Trait trait, LocalDate since) {
            this.country = country;
            this.person = person;
            this.generated = generated;
            this.trait = trait.name();
            this.since = since.toString();
        }

        public String country() {
            return country;
        }

        public Person person() {
            return person;
        }

        /** @return true for a made-up manager (dismissible); false for a sourced man */
        public boolean generated() {
            return generated;
        }

        /** @return his trait, or null for the player's post */
        public Trait trait() {
            return trait == null ? null : Trait.valueOf(trait);
        }

        /** @return true when the player holds this post (NAT-14a) */
        public boolean player() {
            return player;
        }

        public LocalDate since() {
            return LocalDate.parse(since);
        }

        public int confidence() {
            return confidence;
        }

        public int played() {
            return played;
        }

        /** @return the competition id of the edition he has an aim for, or null */
        public String aimCompetition() {
            return aimCompetition;
        }

        /** @return the level asked (1 qualify, 2 reach a knock-out round, 3 win), 0 when none */
        public int aimLevel() {
            return aimLevel;
        }

        public void aim(String competition, int level) {
            this.aimCompetition = competition;
            this.aimLevel = level;
        }

        /** NAT-20: moves the body's confidence by {@code delta} (kept 0..100) */
        void moveConfidence(int delta) {
            confidence = Math.max(0, Math.min(100, confidence + delta));
        }

        public String fullName() {
            return ((person.getName() == null ? "" : person.getName()) + " "
                    + (person.getLastname() == null ? "" : person.getLastname())).trim();
        }
    }

    /** One line of the paper: {@code kind} is {@code appointed} or {@code dismissed}; {@code date} is yyyy-mm-dd. */
    public static final class News implements Serializable {

        private static final long serialVersionUID = 1L;

        private String date;
        private String kind;
        private String country;
        private String name;

        /** For the save codec. */
        public News() {
        }

        News(LocalDate date, String kind, String country, String name) {
            this.date = date.toString();
            this.kind = kind;
            this.country = country;
            this.name = name;
        }

        public LocalDate day() {
            return LocalDate.parse(date);
        }

        public String kind() {
            return kind;
        }

        public String country() {
            return country;
        }

        public String name() {
            return name;
        }
    }

    private NationalManagers() {
    }

    /** @return the manager in post for {@code country}, or null (a committee side, or none made yet) */
    public static Post post(SaveGame game, String country) {
        for (Post p : game.getNationalManagers()) {
            if (p.country().equals(country)) {
                return p;
            }
        }
        return null;
    }

    /** @return true when a row with no named man still gives the side a manager (alone or beside the committee) */
    static boolean managerMode(NationalData.Selection row) {
        return row != null && ("manager".equals(row.mode()) || "committee-manager".equals(row.mode()));
    }

    /**
     * The manager of {@code country} on {@code day}, appointed now if need be: the row's sourced man (any mode; replacing
     * whoever was in post when the dated row names another), else a generated one when the row's mode is a manager's
     * (alone or beside the committee) or no row covers the day. Null when a committee picks. The first post of a side is silent; a change is news.
     */
    public static Post ensure(SaveGame game, NationalData data, String country, LocalDate day) {
        if (game == null || country == null || day == null) {
            return null;
        }
        NationalData.Side side = data == null ? null : data.side(country);
        if (side != null && !side.existsOn(day)) {
            return null; // NAT-24b: the side has not played its first international: no man is made
        }
        NationalData.Selection row = data == null ? null : data.selection(country, day);
        Post cur = post(game, country);
        if (NationalJob.holds(game, country)) {
            return playerPost(game, country, cur, day); // NAT-14a: the player's side is his, whatever the row says
        }
        if (cur != null && cur.player()) {
            game.getNationalManagers().remove(cur); // NAT-14a: he has left the post: the side gets a man of its own
            cur = null;
        }
        boolean silent = cur == null && !dismissedBefore(game, country);
        String sourced = row == null || row.person() == null || row.person().isBlank() ? null : row.person();
        if (row != null && sourced == null && !managerMode(row)) {
            game.getNationalManagers().remove(cur); // a committee (or commission) picks: no man is judged
            return null;
        }
        if (sourced != null) {
            if (cur != null && !cur.generated() && cur.fullName().equals(sourced)) {
                return cur;
            }
            return appoint(game, country, sourcedPerson(country, sourced), false, day, silent, cur);
        }
        if (cur != null && cur.generated()) {
            return cur;
        }
        if (cur != null && !cur.player()) {
            game.getNationalManagers().remove(cur); // NAT-14b: his sourced term ended and no one is named
            NationalOffers.open(game, country, day, "ended");
            cur = null;
        }
        if (NationalOffers.blocks(game, country, day)) {
            return null; // NAT-14b: the post is open on the job board: no man is made until the body picks
        }
        return appoint(game, country, null, true, day, silent, cur);
    }

    /** The manager's trait nudge for the selectors, or null when a committee picks. */
    public static ToDoubleFunction<NationalSelection.Chosen> nudge(Post post, String country) {
        if (post == null || post.trait() == null) { // NAT-14a: the player's side is picked on the selectors' score
            return null;
        }
        Trait t = post.trait();
        return c -> switch (t) {
            case VETERANS -> VETERAN_WEIGHT * (reputation(c.player().getPerson()) - 50) / 50.0;
            case FORM -> FORM_WEIGHT * ((c.player().getSpirits() == null ? 50 : c.player().getSpirits()) - 50) / 50.0;
            case HOME_BASED -> homeClub(c.club(), country) ? HOME_WEIGHT : 0;
        };
    }

    /**
     * The side's tactic from its manager's style, or null (the era's committee pick) when a committee alone picks.
     * The shape stays the era's; the steps are the style's.
     */
    public static Tactic tactic(Post post, LocalDateTime when) {
        if (post == null || post.trait() == null) { // NAT-14a: the player's side plays the era's pick until NAT-19
            return null;
        }
        Map<String, String> steps = switch (post.trait()) {
            case VETERANS -> Map.of("passing", "combination", "height", "ground");
            case FORM -> Map.of("forwards", "hustle");
            case HOME_BASED -> Map.of("passing", "longRushes", "height", "lofted");
        };
        String key = "nat_manager_style_" + post.trait().name().toLowerCase(java.util.Locale.ROOT);
        TacticPresets.Preset preset = new TacticPresets.Preset("manager-" + post.trait(), key, key, null, steps,
                Map.of(), List.of());
        return TacticPresets.toTactic(preset, TacticCatalogue.loadDefault(), when);
    }

    /**
     * Keeps the result in both sides' managers: confidence moves by (what happened - what the strengths expected) x
     * {@link #SWING}; a generated manager under the line is dismissed (news). A sourced man in term is not.
     */
    public static void result(SaveGame game, NationalData data, NationalRecord.Entry e) {
        LocalDate day = e.day();
        double sh = strength(data, e.home());
        double sa = strength(data, e.away());
        double expectedHome = sh > 0 && sa > 0 ? sh / (sh + sa) : 0.5; // a side with no strength row: level
        double actualHome = e.homeGoals() > e.awayGoals() ? 1 : e.homeGoals() == e.awayGoals() ? 0.5 : 0;
        moved(game, e.home(), actualHome - expectedHome, day);
        moved(game, e.away(), (1 - actualHome) - (1 - expectedHome), day);
    }

    private static void moved(SaveGame game, String country, double delta, LocalDate day) {
        Post p = post(game, country);
        if (p == null) {
            return;
        }
        p.played++;
        p.confidence = Math.max(0, Math.min(100, p.confidence + (int) Math.round(delta * SWING)));
        Person person = p.person();
        int rep = reputation(person);
        person.setReputation(Math.max(0, Math.min(100, rep + (delta > 0.15 ? 1 : delta < -0.15 ? -1 : 0))));
        if (p.generated() && p.played >= MIN_MATCHES && p.confidence < DISMISS_BELOW) {
            dismiss(game, p, day);
        }
    }

    /** Removes a generated manager: news, and the post goes on the job board (NAT-14b). */
    static void dismiss(SaveGame game, Post p, LocalDate day) {
        game.getNationalManagers().remove(p);
        game.getNationalManagerNews().add(new News(day, "dismissed", p.country(), p.fullName()));
        NationalOffers.open(game, p.country(), day, "dismissed");
    }

    /** @return the appointments and dismissals dated in [from, to) */
    public static List<News> newsBetween(SaveGame game, LocalDate from, LocalDate to) {
        List<News> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        for (News n : game.getNationalManagerNews()) {
            LocalDate d = n.day();
            if (!d.isBefore(from) && d.isBefore(to)) {
                out.add(n);
            }
        }
        return out;
    }

    /**
     * NAT-14a: the player's post of {@code country}: the one kept, else made now (the man in post before him leaves;
     * the paper reports the appointment).
     */
    private static Post playerPost(SaveGame game, String country, Post cur, LocalDate day) {
        if (cur != null && cur.player() && cur.person() == game.getOwner()) {
            return cur;
        }
        if (cur != null) {
            game.getNationalManagers().remove(cur);
        }
        NationalPost held = game.getNationalPost();
        LocalDate since = held != null && held.since() != null ? held.since() : day;
        Post post = new Post(country, game.getOwner(), since);
        game.getNationalManagers().add(post);
        game.getNationalManagerNews().add(new News(day, "appointed", country, post.fullName()));
        return post;
    }

    private static boolean dismissedBefore(SaveGame game, String country) {
        for (News n : game.getNationalManagerNews()) {
            if (n.country().equals(country) && "dismissed".equals(n.kind())) {
                return true;
            }
        }
        return false;
    }

    private static Post appoint(SaveGame game, String country, Person sourcedMan, boolean generated, LocalDate day,
            boolean silent, Post old) {
        if (old != null) {
            game.getNationalManagers().remove(old);
        }
        int n = game.getNationalManagerNews().size();
        RandomSource rng = new SplittableRandomSource(game.getSeed() == null ? 0L : game.getSeed())
                .fork("nat-manager:" + country + ":" + day + ":" + n);
        Person person = sourcedMan != null ? sourcedMan : generatedPerson(country, day, rng);
        Trait trait = sourcedMan == null ? Trait.values()[rng.nextInt(Trait.values().length)]
                : Trait.values()[Math.floorMod(sourcedName(person).hashCode(), Trait.values().length)];
        Post post = new Post(country, person, generated, trait, day);
        game.getNationalManagers().add(post);
        if (!silent) {
            game.getNationalManagerNews().add(new News(day, "appointed", country, post.fullName()));
        }
        return post;
    }

    private static String sourcedName(Person p) {
        return (p.getName() == null ? "" : p.getName()) + " " + (p.getLastname() == null ? "" : p.getLastname());
    }

    private static Person sourcedPerson(String country, String name) {
        int cut = name.lastIndexOf(' ');
        Person p = new Person();
        p.setName(cut < 0 ? "" : name.substring(0, cut));
        p.setLastname(cut < 0 ? name : name.substring(cut + 1));
        p.setCountry(countryOf(country));
        p.setReputation(70); // placeholder (D30)
        return p;
    }

    private static Person generatedPerson(String country, LocalDate day, RandomSource rng) {
        Person p = new Person();
        String[] name;
        try {
            name = NameGenerator.generateName(countryOf(country), day.getYear() - 45, rng);
        } catch (RuntimeException noNames) {
            name = new String[] { "Manager", country };
        }
        p.setName(name[0]);
        p.setLastname(name[1]);
        p.setCountry(countryOf(country));
        p.setReputation(55); // placeholder (D30)
        return p;
    }

    private static Country countryOf(String id) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        try {
            return db != null ? db.getCountryByDataId(id) : null;
        } catch (RuntimeException noCountries) {
            return null;
        }
    }

    private static int reputation(Person p) {
        return p != null && p.getReputation() != null ? p.getReputation() : 50;
    }

    private static boolean homeClub(Club club, String country) {
        return club != null && club.getCountry() != null && country.equals(club.getCountry().getDataId());
    }

    private static double strength(NationalData data, String country) {
        NationalData.Side s = data == null ? null : data.side(country);
        return s == null ? 0 : s.strength();
    }
}
