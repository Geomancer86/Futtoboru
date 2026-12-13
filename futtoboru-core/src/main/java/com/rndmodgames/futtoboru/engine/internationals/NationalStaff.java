package com.rndmodgames.futtoboru.engine.internationals;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Map;
import java.util.List;
import java.util.TreeSet;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-16 NAT-STAFF (D88, NATIONAL_SIDES 4.3): the staff of a national side. The posts that exist for a side's body on a
 * day, and how many of each, are the rows of {@code internationals/posts.json} ({@link NationalData#posts}); a day with
 * no row has no staff (no country or year in Java, D80). The roles are {@link #ROLES}; each is judged and paid as its club
 * post ({@link #postOf}: the doctor is a physio's trade) and the wage is the Association's: it is recorded on the
 * {@link Slot} (the side's state), never taken from a club's books; the ledger is NAT-17. The player's side is hired
 * through a short list ({@link #candidates}, {@link #hire}: the {@code StaffHire} shape without a club's committee); an AI
 * side hires its empty posts by the same short list, its best man whose ask the body's budget allows ({@link #daily}).
 * Effects reuse {@link StaffPosts}: a called-up man's injury is shortened by the side's physio and doctor
 * ({@link #sideDays}). The short lists fork a stream per side, role, slot and day.
 */
public final class NationalStaff {

    public static final String ASSISTANT = "assistant";
    public static final String TRAINER = "trainer";
    public static final String PHYSIO = "physio";
    public static final String DOCTOR = "doctor";
    public static final String SCOUT = "scout";
    /** the staff roles of a national side, in the order the page lists them */
    public static final List<String> ROLES = List.of(ASSISTANT, TRAINER, PHYSIO, DOCTOR, SCOUT);
    /** weeks in the year a wage runs (for the budget check) */
    static final int WEEKS = 52;
    /** men on a short list (placeholder, D30) */
    static final int COUNT = 3;
    /** placeholder (D30): the most the side's care cuts off a called-up man's injury */
    static final double MAX_CUT = 0.5;

    private NationalStaff() {
    }

    /** One staff post of one side: who holds it (null = vacant), at what wage, and the short list drawn for it. Saved. */
    public static final class Slot implements Serializable {

        private static final long serialVersionUID = 1L;

        private String country;
        private String role;
        private int index;
        private Long personId;
        private int weekPence;
        private String since;
        private List<Long> applicants = new ArrayList<>();
        private List<Integer> asks = new ArrayList<>();

        /** For the save codec. */
        public Slot() {
        }

        Slot(String country, String role, int index) {
            this.country = country;
            this.role = role;
            this.index = index;
        }

        public String country() {
            return country;
        }

        public String role() {
            return role;
        }

        public int index() {
            return index;
        }

        /** @return the man in the post, or null */
        public Long personId() {
            return personId;
        }

        /** @return his wage a week in engine pence, paid by the Association (0 when vacant) */
        public int weekPence() {
            return weekPence;
        }

        public LocalDate since() {
            return since == null ? null : LocalDate.parse(since);
        }

        public boolean vacant() {
            return personId == null;
        }
    }

    /** One man on a short list. */
    public record Candidate(Long id, String name, String why, PerceptionStars.Rating stars, int askPence) {
    }

    /** What hiring answered. */
    public enum Result {
        HIRED, NOT_OPEN, FILLED, GONE, OVER_BUDGET
    }

    // ----------------------------------------------------------------------------------------------- the data

    /** @return the club post a role is judged and paid as */
    public static String postOf(String role) {
        return switch (role) {
        case ASSISTANT -> Profession.ASSISTANT_MANAGER;
        case TRAINER -> Profession.TRAINER;
        case SCOUT -> Profession.CHIEF_SCOUT;
        default -> Profession.PHYSIO; // physio and doctor
        };
    }

    /** @return the posts row of the body of {@code country} on the day, or null (no body, no row, nothing loaded) */
    public static NationalData.Posts row(NationalData data, Map<String, String> bodyCountry, String country,
            LocalDate day) {
        if (data == null || bodyCountry == null || country == null || day == null) {
            return null;
        }
        for (Map.Entry<String, String> b : bodyCountry.entrySet()) {
            if (country.equals(b.getValue())) {
                NationalData.Posts posts = data.posts(b.getKey(), day);
                if (posts != null) {
                    return posts;
                }
            }
        }
        return null;
    }

    /** @return the posts row of the loaded data for {@code country} on the day, or null */
    public static NationalData.Posts rowToday(String country, LocalDate day) {
        AwayWindows w = AwayWindows.current();
        return row(w.national(), w.bodyCountry(), country, day);
    }

    /** @return how many men the side has in the role on the day: the row's count (0 when the row has none) */
    public static int count(NationalData.Posts row, String role) {
        if (row == null) {
            return 0;
        }
        for (NationalData.Post p : row.posts()) {
            if (role.equals(p.role())) {
                return Math.max(0, p.count());
            }
        }
        return 0;
    }

    /** @return the roles of {@link #ROLES} that exist for the side on the day, in order */
    public static List<String> openRoles(NationalData.Posts row) {
        List<String> out = new ArrayList<>();
        for (String role : ROLES) {
            if (count(row, role) > 0) {
                out.add(role);
            }
        }
        return out;
    }

    /** @return the side's slots for the posts open on the day (made when missing, in role then index order) */
    public static List<Slot> slots(SaveGame game, NationalData.Posts row, String country) {
        List<Slot> out = new ArrayList<>();
        for (String role : openRoles(row)) {
            for (int i = 0; i < count(row, role); i++) {
                out.add(slot(game, country, role, i));
            }
        }
        return out;
    }

    private static Slot slot(SaveGame game, String country, String role, int index) {
        for (Slot s : game.getNationalStaff()) {
            if (country.equals(s.country) && role.equals(s.role) && s.index == index) {
                return s;
            }
        }
        Slot s = new Slot(country, role, index);
        game.getNationalStaff().add(s);
        return s;
    }

    /** @return true when a national side's staff post is held by this man (the free market never offers him to a club) */
    public static boolean employs(SaveGame game, Long personId) {
        if (game == null || personId == null) {
            return false;
        }
        for (Slot s : game.getNationalStaff()) {
            if (personId.equals(s.personId)) {
                return true;
            }
        }
        return false;
    }

    /** @return the man in a slot, or null */
    public static Person holder(SaveGame game, Slot s) {
        return s == null || s.personId == null ? null : TrainerHiring.personById(game, s.personId);
    }

    /** @return the wages the side's staff cost a year in pounds (the Association's, from the slots) */
    public static double yearlyWages(SaveGame game, String country) {
        double total = 0;
        for (Slot s : game.getNationalStaff()) {
            if (country.equals(s.country) && s.personId != null) {
                total += Shortlists.pounds(s.weekPence).doubleValue() * WEEKS;
            }
        }
        return total;
    }

    /** @return true when the body's row lets it pay the wage: the role is covered and the year's ledger has room (NAT-17) */
    static boolean allowed(SaveGame game, NationalData.Posts row, String country, String role, int askPence,
            LocalDate day) {
        if (row == null) {
            return false;
        }
        if (!row.covers().isEmpty() && !row.covers().contains(role)) {
            return false;
        }
        return NationalBudget.canAfford(game, row, country, day, wageCost(row, askPence, day));
    }

    /** @return a wage from {@code day} to the year's end, in the row's money */
    static double wageCost(NationalData.Posts row, int weekPence, LocalDate day) {
        return NationalBudget.fromPounds(row, Shortlists.pounds(weekPence).doubleValue()
                * NationalBudget.weeksLeft(day), day);
    }

    // --------------------------------------------------------------------------------------------- the short list

    /** a transient stand-in for the side's country, so the club-shaped generators can draw a man of its own */
    private static Club standIn(String country) {
        Club c = new Club(country);
        c.setCountry(DatabaseLoader.getInstance().getCountryByDataId(country));
        return c;
    }

    /**
     * The short list of a vacant slot: drawn once and kept, so every look at the page shows the same men.
     *
     * @return the men, best first; none when the slot is held or its post is closed
     */
    public static List<Candidate> candidates(SaveGame game, NationalData.Posts row, String country, String role,
            int index, LocalDateTime today, RandomSource root) {
        List<Candidate> out = new ArrayList<>();
        if (game == null || row == null || today == null || index < 0 || index >= count(row, role)) {
            return out;
        }
        Slot s = slot(game, country, role, index);
        if (!s.vacant()) {
            return out;
        }
        if (s.applicants.isEmpty()) {
            draw(game, s, today, root);
        }
        String post = postOf(role);
        for (int i = 0; i < s.applicants.size(); i++) {
            Person man = TrainerHiring.personById(game, s.applicants.get(i));
            if (man == null) {
                continue;
            }
            int ask = s.asks.get(i);
            boolean pays = allowed(game, row, country, role, ask, today.toLocalDate());
            String why = LanguageModLoader.format("nat_staff_why", LanguageModLoader.getValue(skillKey(man, post)),
                    Money.format(Shortlists.pounds(ask)),
                    LanguageModLoader.getValue(pays ? "nat_staff_assoc_pays" : "nat_staff_assoc_over"));
            out.add(new Candidate(man.getId(), TrainerHiring.fullName(man), why, stars(man, post), ask));
        }
        out.sort((a, b) -> {
            int byStars = Integer.compare(b.stars().lo() + b.stars().hi(), a.stars().lo() + a.stars().hi());
            return byStars != 0 ? byStars : Long.compare(a.id(), b.id());
        });
        return out;
    }

    private static void draw(SaveGame game, Slot s, LocalDateTime today, RandomSource root) {
        Profession profession = DatabaseLoader.getInstance().getProfessionByDataId(postOf(s.role));
        if (profession == null || root == null) {
            return;
        }
        Club standIn = standIn(s.country);
        String stream = "nat:staff:" + s.country + ":" + s.role + ":" + s.index + ":" + today.toLocalDate();
        for (int i = 0; i < COUNT; i++) {
            Person man = StaffRoles.generate(game, standIn, profession, today, root, stream + ":" + i);
            s.applicants.add(man.getId());
            s.asks.add(TrainerHiring.askFor(man, postOf(s.role)));
        }
    }

    private static String skillKey(Person man, String post) {
        return Profession.TRAINER.equals(post) ? TrainerHiring.skillKey(man) : StaffPosts.skillKey(man, post);
    }

    /** @return his skill for the post as stars, known by hearsay (a middling observer's doubt) */
    public static PerceptionStars.Rating stars(Person man, String post) {
        return PerceptionStars.around(StaffPosts.skillOf(man, post), StaffPosts.STAR_CUTS, StaffPosts.HEARSAY_POINTS);
    }

    // ---------------------------------------------------------------------------------------------------- hiring

    /** One click: the Association takes the man on at his ask when its row allows the wage. */
    public static Result hire(SaveGame game, NationalData.Posts row, String country, String role, int index,
            Long personId, LocalDateTime today) {
        if (game == null || row == null || personId == null || index < 0 || index >= count(row, role)) {
            return Result.NOT_OPEN;
        }
        Slot s = slot(game, country, role, index);
        if (!s.vacant()) {
            return Result.FILLED;
        }
        int at = s.applicants.indexOf(personId);
        if (at < 0 || TrainerHiring.personById(game, personId) == null) {
            return Result.GONE;
        }
        int ask = s.asks.get(at);
        if (!allowed(game, row, country, role, ask, today.toLocalDate())) {
            return Result.OVER_BUDGET;
        }
        s.personId = personId;
        s.weekPence = ask;
        s.since = today.toLocalDate().toString();
        NationalBudget.charge(game, row, country, today.toLocalDate(), NationalBudget.WAGE, role,
                wageCost(row, ask, today.toLocalDate()));
        s.applicants.clear();
        s.asks.clear();
        return Result.HIRED;
    }

    /**
     * D31: every side the player does not run fills its empty posts: the short list is drawn once and its best man
     * (most stars, then the lowest id) whose ask the body's row allows is hired. A post with no row hires nobody.
     */
    public static void daily(SaveGame game, NationalData data, Map<String, String> bodyCountry, LocalDateTime today,
            RandomSource root) {
        if (game == null || data == null || bodyCountry == null || today == null || root == null) {
            return;
        }
        for (String country : new TreeSet<>(bodyCountry.values())) {
            NationalData.Posts row = row(data, bodyCountry, country, today.toLocalDate());
            renew(game, row, country, today.toLocalDate());
            NationalBudget.daily(game, country, today.toLocalDate(), NationalJob.holds(game, country)); // NAT-17
            if (NationalJob.holds(game, country)) {
                continue;
            }
            for (Slot s : slots(game, row, country)) {
                if (!s.vacant() || !s.applicants.isEmpty()) {
                    continue; // held, or looked at once and nobody fit the budget
                }
                for (Candidate c : candidates(game, row, country, s.role, s.index, today, root)) {
                    if (hire(game, row, country, s.role, s.index, c.id(), today) == Result.HIRED) {
                        break;
                    }
                }
            }
        }
    }

    /** NAT-17: on 1 January the Association books the whole year's wages of the men it keeps (every side, the player's too). */
    static void renew(SaveGame game, NationalData.Posts row, String country, LocalDate day) {
        if (row == null || day.getMonthValue() != 1 || day.getDayOfMonth() != 1) { // SEASON-WINDOW-OK: the 1 January staff roll
            return;
        }
        for (Slot s : game.getNationalStaff()) {
            if (country.equals(s.country) && s.personId != null) {
                NationalBudget.charge(game, row, country, day, NationalBudget.WAGE, s.role,
                        NationalBudget.fromPounds(row, Shortlists.pounds(s.weekPence).doubleValue() * WEEKS, day));
            }
        }
    }

    // --------------------------------------------------------------------------------------------------- effects

    /**
     * Physio and doctor: @return the days a called-up man's injury keeps him out after the care of his side's staff
     * (each man cuts as a club physio does, {@link StaffPosts#PHYSIO_CUT} by his skill, together at most
     * {@link #MAX_CUT}, never below a day; unchanged for a man not with a side)
     */
    public static int sideDays(SaveGame game, Player p, int days) {
        if (game == null || p == null || p.getCallUpMatch() == null || days <= 1) {
            return days;
        }
        String country = NationalSelection.nationality(p);
        double cut = 0;
        for (Slot s : game.getNationalStaff()) {
            if (country != null && country.equals(s.country) && s.personId != null
                    && (PHYSIO.equals(s.role) || DOCTOR.equals(s.role))) {
                cut += StaffPosts.PHYSIO_CUT * StaffPosts.shareOfEffect(holder(game, s), Profession.PHYSIO);
            }
        }
        cut = Math.min(cut, MAX_CUT);
        return cut <= 0 ? days : Math.max(1, days - (int) Math.floor(days * cut));
    }
}
