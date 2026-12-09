package com.rndmodgames.futtoboru.engine.jobs;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-09 (D73, docs/design/MANAGER_CAREER.md §8): the coaching staff posts, coach, physio, chief scout and assistant
 * manager, and (MGR-09b, D73 Q6) the youth coach. Each post opens in a country on its dated row of {@code gamedata/core/roles/ladder.json} {@code posts}
 * ({@link Ladder#postOpen}); before that date it is not offered (no line, no advert). A post is filled through
 * {@link TrainerHiring}'s path (advert, applicants, the committee's vote or, where the top post holds {@code staff}
 * (MGR-05 {@link ClubPowers}), his word alone). Every club alike (D31): an AI club advertises an open, empty post when
 * it can pay for the advert and takes the best applicant it will pay for.
 *
 * <p>One effect each, sized by the man's skill for the post ({@link #share}: half the effect at the lowest, all of it
 * at the highest), every size a {@code placeholder} (D30):
 * <ul>
 * <li><b>coach</b>: tactical familiarity grows faster ({@link #familiarityFactor}, up to {@link #COACH_GAIN}).</li>
 * <li><b>physio</b>: an injured man's days out are cut ({@link #physioDays}, up to {@link #PHYSIO_CUT}).</li>
 * <li><b>chief scout</b>: more letters come from beyond the club's own pool ({@link #reachFactor}, up to
 * {@link #SCOUT_REACH}).</li>
 * <li><b>assistant manager</b>: the second eleven's men take more from a game ({@link #reserveFactor}, up to
 * {@link #ASSISTANT_LIFT}).</li>
 * <li><b>youth coach</b> (MGR-09b): a young man's yearly growth at the rollover is larger ({@link #youthFactor}, up
 * to {@link #YOUTH_GAIN}, for men of {@link #YOUTH_AGE} or under; the years' dice are the same).</li>
 * </ul>
 * Draw-free: the effects read the man in the post only; a club without him plays exactly as before.
 */
public final class StaffPosts {

    /** the posts this card fills, in the order the Training page lists them */
    public static final List<String> POSTS = Collections.unmodifiableList(Arrays.asList(Profession.COACH,
            Profession.PHYSIO, Profession.CHIEF_SCOUT, Profession.ASSISTANT_MANAGER, Profession.YOUTH_COACH));
    public static final String MSG_APPLICANTS = "STAFF_POST_APPLICANTS";

    /** placeholder (D30): the most a coach speeds familiarity's growth (a share of each match's weight) */
    public static final double COACH_GAIN = 0.3;
    /** placeholder (D30): the most a physio takes off an injury's days */
    public static final double PHYSIO_CUT = 0.25;
    /** placeholder (D30): the most a chief scout widens the share of letters from beyond the club's pool */
    public static final double SCOUT_REACH = 0.6;
    /** placeholder (D30): the most an assistant adds to the second eleven's lift of spirits */
    public static final double ASSISTANT_LIFT = 0.5;
    /** placeholder (D30): the most a youth coach adds to a young man's yearly growth (a share of it) */
    public static final double YOUTH_GAIN = 0.4;
    /** placeholder (D30): the oldest a man is still one of the youth coach's young men */
    public static final int YOUTH_AGE = 20;
    /** the share of an effect the weakest man still gives */
    static final double FLOOR = 0.5;
    /** a man's skill for a post as words and stars: the trainer's cuts (a raw hand .. first-rate) */
    public static final double[] STAR_CUTS = { 6, 9, 14, 18 };
    /** how many points either side an applicant's letter leaves his skill in doubt, for a middling observer */
    public static final double HEARSAY_POINTS = 3;

    private StaffPosts() {
    }

    // ----------------------------------------------------------------------------------------------- the dates

    /** @return true when the post exists at the club's country on the date (ladder.json {@code posts}) */
    public static boolean offered(Club club, String post, LocalDate date) {
        if (club == null || post == null || date == null || club.getCountry() == null) {
            return false;
        }
        return ClubPowers.ladder().postOpen(club.getCountry().getDataId(), post, date);
    }

    /** @return true when the post exists at the club's country on the game's day */
    public static boolean offered(SaveGame game, Club club, String post) {
        return game != null && game.getGameDate() != null && offered(club, post, game.getGameDate().toLocalDate());
    }

    /** @return the posts of {@link #POSTS} open at the club on the game's day, in order */
    public static List<String> offeredPosts(SaveGame game, Club club) {
        List<String> out = new ArrayList<>();
        for (String post : POSTS) {
            if (offered(game, club, post)) {
                out.add(post);
            }
        }
        return out;
    }

    /** @return the post's on-screen name in the club's country on the game's day ("Coach", "Entrenador") */
    public static String label(SaveGame game, Club club, String post) {
        String country = club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
        LocalDate day = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        return day != null ? ClubPowers.ladder().label(country, post, day) : post;
    }

    // ------------------------------------------------------------------------------------------------ the men

    /** @return the man in the club's post, or null */
    public static Person holderOf(SaveGame game, Club club, String post) {
        return TrainerHiring.holderOf(game, club, post);
    }

    /** @return his skill for the post (3..23): coach technical, physio physical, assistant mental, scout all four,
     *  youth coach technical and mental (teaching the game) */
    public static int skillOf(Person man, String post) {
        StaffJudgement j = man != null ? man.getJudgement() : null;
        if (j == null) {
            return (StaffJudgement.MIN + StaffJudgement.MAX) / 2;
        }
        switch (post) {
        case Profession.COACH:
            return j.getTechnical();
        case Profession.PHYSIO:
            return j.getPhysical();
        case Profession.ASSISTANT_MANAGER:
            return j.getMental();
        case Profession.YOUTH_COACH:
            return Math.round((j.getTechnical() + j.getMental()) / 2f);
        case Profession.CHIEF_SCOUT:
            return Math.round((j.getPhysical() + j.getTechnical() + j.getMental() + j.getKeeper()) / 4f);
        default:
            return TrainerHiring.skillOf(man);
        }
    }

    /** @return his skill for the post as a share, 0 (the lowest) to 1 (the highest) */
    public static double share(Person man, String post) {
        double f = (skillOf(man, post) - StaffJudgement.MIN) / (double) (StaffJudgement.MAX - StaffJudgement.MIN);
        return Math.max(0, Math.min(1, f));
    }

    /** NAT-16: @return the share of a post's effect this man gives ({@link #FLOOR} to 1; 0 for no man) */
    public static double shareOfEffect(Person man, String post) {
        return man == null ? 0 : FLOOR + (1 - FLOOR) * share(man, post);
    }

    /** @return the share of the post's effect the club's man gives (0 with the post empty) */
    static double strength(SaveGame game, Club club, String post) {
        Person man = game != null && club != null ? holderOf(game, club, post) : null;
        return man == null ? 0 : FLOOR + (1 - FLOOR) * share(man, post);
    }

    // ---------------------------------------------------------------------------------------------- the effects

    /** coach: @return what each match's (or session's) learning weight is multiplied by (1 without a coach) */
    public static double familiarityFactor(SaveGame game, Club club) {
        return 1 + COACH_GAIN * strength(game, club, Profession.COACH);
    }

    /** physio: @return the days an injury keeps a man out after the physio's care (never below one day) */
    public static int physioDays(SaveGame game, Club club, int days) {
        double s = strength(game, club, Profession.PHYSIO);
        if (days <= 1 || s <= 0) {
            return days;
        }
        return Math.max(1, days - (int) Math.floor(days * PHYSIO_CUT * s));
    }

    /** chief scout: @return what the share of letters from beyond the club's pool is multiplied by (1 without one) */
    public static double reachFactor(SaveGame game, Club club) {
        return 1 + SCOUT_REACH * strength(game, club, Profession.CHIEF_SCOUT);
    }

    /** assistant: @return what the second eleven's lift of spirits is multiplied by (1 without an assistant) */
    public static double reserveFactor(SaveGame game, Club club) {
        return 1 + ASSISTANT_LIFT * strength(game, club, Profession.ASSISTANT_MANAGER);
    }

    /**
     * youth coach: @return what a man's yearly growth is multiplied by at the rollover (1 without a youth coach, for a
     * man over {@link #YOUTH_AGE}, or for no club)
     */
    public static double youthFactor(SaveGame game, Club club, int age) {
        if (age > YOUTH_AGE) {
            return 1;
        }
        return 1 + YOUTH_GAIN * strength(game, club, Profession.YOUTH_COACH);
    }

    // ------------------------------------------------------------------------------------------------ the words

    /** @return the bundle key of his skill for the post in words (one of five) */
    public static String skillKey(Person man, String post) {
        return "staff_post_skill_" + PerceptionStars.band(skillOf(man, post), STAR_CUTS);
    }

    /**
     * D46: his skill for the post as stars, as sure as the observer is: the club's own man in the post is seen at
     * work (exact); any other man is known by his letter, with a doubt that narrows with the observer's judging of
     * men (the club's top post: {@code StaffRoles.topPostOf}).
     */
    public static PerceptionStars.Rating stars(SaveGame game, Club observerClub, Person man, String post) {
        if (man == null) {
            return PerceptionStars.NONE;
        }
        boolean ours = observerClub != null && man == holderOf(game, observerClub, post);
        return PerceptionStars.around(skillOf(man, post), STAR_CUTS, ours ? 0 : spreadOf(game, observerClub));
    }

    /** @return the observer's doubt in attribute points: a sharp judge of men half the hearsay, a poor one half again */
    static double spreadOf(SaveGame game, Club observerClub) {
        Person observer = game != null && observerClub != null ? StaffRoles.topPostOf(game, observerClub) : null;
        StaffJudgement j = observer != null ? observer.getJudgement() : null;
        if (j == null) {
            return HEARSAY_POINTS;
        }
        double f = (j.getMental() - StaffJudgement.MIN) / (double) (StaffJudgement.MAX - StaffJudgement.MIN);
        return HEARSAY_POINTS * (1.5 - Math.max(0, Math.min(1, f)));
    }

    /** "Name, 41 years old: a capable man for the post. Asks 30s 5d a week." */
    public static String describe(SaveGame game, Person man, String post, int askPence) {
        LocalDateTime now = game.getGameDate();
        long age = man.getBirthDate() != null && now != null
                ? java.time.temporal.ChronoUnit.YEARS.between(man.getBirthDate(), now) : 0;
        return LanguageModLoader.format("staff_post_applicant_line", TrainerHiring.fullName(man), age,
                LanguageModLoader.getValue(skillKey(man, post)), Money.format(Shortlists.pounds(askPence)));
    }

    // ------------------------------------------------------------------------------------------------ the AI

    /**
     * D31: an AI club advertises an open post it has no man in, when no search is running and it can pay for the
     * advert (TrainerHiring then draws the applicants and its committee picks the best it will pay for).
     *
     * @return true when it advertised
     */
    static boolean aiAdvertise(SaveGame game, Club club, String post, LocalDateTime today) {
        if (game == null || club == null || today == null || !offered(club, post, today.toLocalDate())
                || TrainerHiring.postOf(post) == null || holderOf(game, club, post) != null
                || TrainerHiring.searchOf(game, club, post) != null
                || !CandidateSources.canAfford(club, TrainerHiring.advertPence(game, today.toLocalDate()))) {
            return false;
        }
        return TrainerHiring.advertise(game, club, post, today);
    }

    // ------------------------------------------------------------------------------------------------ the letter

    /** The player's applicants for a coaching post: one letter, the men in words; he engages from the Training page. */
    static void letter(SaveGame game, Club club, TrainerSearch s, LocalDateTime now) {
        StringBuilder lines = new StringBuilder();
        for (int i = 0; i < s.getApplicants().size(); i++) {
            Person p = TrainerHiring.personById(game, s.getApplicants().get(i));
            if (p != null) {
                lines.append("\n").append(describe(game, p, s.getPost(), s.getAsks().get(i)));
            }
        }
        String label = label(game, club, s.getPost());
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(MSG_APPLICANTS);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("staff_post_letter_title", label));
        m.setPlainTextMessage(LanguageModLoader.format("staff_post_letter_body", club.getName(), label,
                lines.toString()));
        m.setMessageTime(now);
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.TRAINING);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
        s.setLetter(m.getId());
    }
}
