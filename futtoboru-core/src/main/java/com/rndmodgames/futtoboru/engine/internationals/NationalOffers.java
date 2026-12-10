package com.rndmodgames.futtoboru.engine.internationals;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-14b JOB-OFFER (D88): national posts on the job board. A side's post falls vacant when a generated manager is
 * dismissed (NAT-13), when a sourced man's dated row ends with no sourced successor, or when a dated row's body appoints
 * a manager and none is in post. A sourced holder is never displaced in his term, so no vacancy opens then. While a
 * vacancy is open ({@link #APPLY_DAYS}) the side gets no new man; the man the player's name suits is written to
 * ("The Association invites you to manage ..." with a why line from his reputation and nationality), any man may
 * apply, and at the deadline the body picks the best-weighed of the applicants (AI managers apply by the same
 * weighing). Accepting calls {@link NationalJob#appoint}; whether it costs him his club is the body's {@code dualRole}
 * on that date ({@link #mayHoldBoth}; unsourced: not allowed, placeholder D30). All numbers are placeholders (D30);
 * nothing here names a country or a year (D80).
 */
public final class NationalOffers {

    public static final String MSG_INVITED = "NATIONAL_INVITATION";
    public static final String MSG_NOT_CHOSEN = "NATIONAL_NOT_CHOSEN";
    /** Placeholder (D30): days a vacancy takes applications before the body picks. */
    public static final int APPLY_DAYS = 7;
    /** Placeholder (D30): the weight a man needs to be written to. */
    public static final int INVITE_WEIGHT = 65;
    /** Placeholder (D30): a countryman's extra weight. */
    public static final int HOME_BONUS = 10;
    /** Placeholder (D30): rivals who apply beside the player. */
    static final int AI_APPLICANTS = 3;

    /** One open post: when it fell vacant, why, and where the player stands in it. */
    public static final class Vacancy implements Serializable {

        private static final long serialVersionUID = 1L;

        private String country;
        private String opened;
        private String deadline;
        private String reason;
        private boolean invited;
        private boolean applied;

        /** For the save codec. */
        public Vacancy() {
        }

        Vacancy(String country, LocalDate opened, String reason) {
            this.country = country;
            this.opened = opened.toString();
            this.deadline = opened.plusDays(APPLY_DAYS).toString();
            this.reason = reason;
        }

        public String country() {
            return country;
        }

        public LocalDate opened() {
            return LocalDate.parse(opened);
        }

        public LocalDate deadline() {
            return LocalDate.parse(deadline);
        }

        /** @return {@code dismissed}, {@code ended} or {@code body} */
        public String reason() {
            return reason;
        }

        /** @return the language key that says why the post is open */
        public String reasonKey() {
            return "dismissed".equals(reason) ? "jobs_national_reason_dismissed"
                    : "ended".equals(reason) ? "jobs_national_reason_ended" : "jobs_national_reason_body";
        }

        /** @return true when the Association has written to the player */
        public boolean invited() {
            return invited;
        }

        /** @return true when the player has applied */
        public boolean applied() {
            return applied;
        }
    }

    private NationalOffers() {
    }

    /** @return the open vacancies (never null, live list) */
    public static List<Vacancy> vacancies(SaveGame game) {
        return game.getNationalVacancies();
    }

    /** @return the vacancy of this side, or null */
    public static Vacancy vacancy(SaveGame game, String country) {
        for (Vacancy v : game.getNationalVacancies()) {
            if (v.country.equals(country)) {
                return v;
            }
        }
        return null;
    }

    /** Opens the side's post (no-op when one is open, or the player holds it). */
    public static void open(SaveGame game, String country, LocalDate day, String reason) {
        if (vacancy(game, country) == null && !NationalJob.holds(game, country)) {
            game.getNationalVacancies().add(new Vacancy(country, day, reason));
        }
    }

    /** @return true while the side's post is open for applications on {@code day}: no new man is made */
    static boolean blocks(SaveGame game, String country, LocalDate day) {
        Vacancy v = vacancy(game, country);
        return v != null && day.isBefore(v.deadline());
    }

    /** @return the weight the body gives a man for the side: his reputation, and a countryman's bonus */
    public static int weight(Person p, String country) {
        int rep = p != null && p.getReputation() != null ? p.getReputation() : 50;
        boolean home = p != null && p.getCountry() != null && country.equals(p.getCountry().getDataId());
        return rep + (home ? HOME_BONUS : 0);
    }

    /** @return true when the player may be written to, or may apply: he holds no national post */
    public static boolean mayTake(SaveGame game) {
        return game != null && game.getOwner() != null && !NationalJob.holds(game);
    }

    /** @return true when accepting a post of this side may leave him his club on {@code day} (body's dualRole) */
    public static boolean mayHoldBoth(NationalData data, Map<String, String> bodyCountry, String country,
            LocalDate day) {
        if (data == null || bodyCountry == null) {
            return false;
        }
        for (Map.Entry<String, String> b : bodyCountry.entrySet()) {
            if (country.equals(b.getValue())) {
                NationalData.Posts posts = data.posts(b.getKey(), day);
                if (posts != null && posts.dualRole() != null) {
                    return "allowed".equals(posts.dualRole()) || "part-time".equals(posts.dualRole());
                }
            }
        }
        return false; // unsourced: a national manager gives his club up (placeholder, D30)
    }

    /** @return the posts row of the body that runs {@code country}'s side on {@code day}, or null */
    public static NationalData.Posts postsOf(NationalData data, Map<String, String> bodyCountry, String country,
            LocalDate day) {
        if (data == null || bodyCountry == null) {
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

    /** The player applies; false when he may not or the post is closed. */
    public static boolean apply(SaveGame game, String country, LocalDate day) {
        Vacancy v = vacancy(game, country);
        if (v == null || !mayTake(game) || !day.isBefore(v.deadline())) {
            return false;
        }
        v.applied = true;
        return true;
    }

    /**
     * The player takes the post the Association wrote to him about: appointed today, leaving his club unless the
     * body's dualRole lets him keep it.
     *
     * @return true when he was appointed
     */
    public static boolean accept(SaveGame game, NationalData data, Map<String, String> bodyCountry, String country,
            LocalDate day, MessageManager messages) {
        Vacancy v = vacancy(game, country);
        if (v == null || !v.invited || !mayTake(game)) {
            return false;
        }
        if (conflict(game, data, bodyCountry, country, day, messages)) {
            return false; // ASM-11: the choice letter asks which office to leave; the vacancy stays open meanwhile
        }
        return appointNow(game, data, bodyCountry, country, day, messages);
    }

    /** ASM-11: true when he holds an office of the appointing body that bars the post (the choice letter is sent) */
    private static boolean conflict(SaveGame game, NationalData data, Map<String, String> bodyCountry, String country,
            LocalDate day, MessageManager messages) {
        com.rndmodgames.futtoboru.system.data.LivingHistoryData lh = com.rndmodgames.futtoboru.engine.era.Meetings.data();
        Vacancy v = vacancy(game, country);
        if (lh == null || com.rndmodgames.futtoboru.engine.era.OfficeConflict.kept(game, country,
                v == null ? null : v.opened())) {
            return v != null && lh != null; // he chose his office for this vacancy: the post is not his
        }
        return com.rndmodgames.futtoboru.engine.era.OfficeConflict.offer(game, lh,
                postsOf(data, bodyCountry, country, day), country, day, messages);
    }

    /** @return true when the player, having chosen his office, has the post closed to him on this vacancy */
    public static boolean keptOffice(SaveGame game, String country) {
        Vacancy v = vacancy(game, country);
        return v != null && com.rndmodgames.futtoboru.engine.era.OfficeConflict.kept(game, country, v.opened());
    }

    /** Appoints the player to the side's post now (the vacancy closes), leaving his club unless dualRole lets him keep it. */
    public static boolean appointNow(SaveGame game, NationalData data, Map<String, String> bodyCountry, String country,
            LocalDate day, MessageManager messages) {
        if (!mayTake(game)) {
            return false;
        }
        Vacancy v = vacancy(game, country);
        if (v != null) {
            game.getNationalVacancies().remove(v);
        }
        NationalJob.appoint(game, country, day, !mayHoldBoth(data, bodyCountry, country, day), messages);
        return true;
    }

    /** The why line of an invitation (or the board row): his name, and his own country when it is. */
    public static String why(Person p, String country) {
        int rep = p != null && p.getReputation() != null ? p.getReputation() : 50;
        String word = LanguageModLoader.getValue(rep >= 80 ? "nat_offer_rep_5" : rep >= 65 ? "nat_offer_rep_4"
                : rep >= 50 ? "nat_offer_rep_3" : "nat_offer_rep_2");
        boolean home = p != null && p.getCountry() != null && country.equals(p.getCountry().getDataId());
        return home ? LanguageModLoader.format("nat_offer_why_home", word, CallUps.countryName(country))
                : LanguageModLoader.format("nat_offer_why_name", word);
    }

    /** One day on the loaded game data. */
    public static void daily(SaveGame game, LocalDate day, MessageManager messages) {
        daily(game, CallUps.national(), AwayWindows.current().bodyCountryMap(), day, messages);
    }

    /** The loaded data's rows (null when nothing is loaded), for the job board. */
    public static NationalData loaded() {
        return CallUps.national();
    }

    /** The loaded data's body-to-country map, for the job board. */
    public static Map<String, String> loadedBodies() {
        return AwayWindows.current().bodyCountryMap();
    }

    /**
     * One day: a body that appoints a manager and has none opens the post (a sourced row with a named man never
     * does); the player is written to when his name suits; a vacancy past its deadline is decided.
     */
    public static void daily(SaveGame game, NationalData data, Map<String, String> bodyCountry, LocalDate day,
            MessageManager messages) {
        if (game == null || data == null || day == null) {
            return;
        }
        if (bodyCountry != null) {
            for (Map.Entry<String, String> b : bodyCountry.entrySet()) {
                String country = b.getValue();
                NationalData.Side side = data.side(country);
                if (side != null && !side.existsOn(day)) {
                    continue; // NAT-24b: the side does not exist yet
                }
                NationalData.Selection row = data.selection(country, day);
                NationalData.Posts posts = data.posts(b.getKey(), day);
                if (row == null || !"manager".equals(row.mode()) || (row.person() != null && !row.person().isBlank())
                        || posts == null || NationalManagers.post(game, country) != null || !appoints(posts)) {
                    continue;
                }
                open(game, country, day, "body");
            }
        }
        if (bodyCountry != null && game.getSeed() != null) { // NAT-16: the AI sides fill their staff posts
            NationalStaff.daily(game, data, bodyCountry, day.atTime(9, 0),
                    com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(game.getSeed()));
        }
        if (bodyCountry != null) { // ASM-11: an AI manager is never the office-holder of the body that appoints him
            com.rndmodgames.futtoboru.engine.era.OfficeConflict.daily(game, com.rndmodgames.futtoboru.engine.era.Meetings.data(),
                    data, bodyCountry, day);
        }
        for (Vacancy v : new ArrayList<>(game.getNationalVacancies())) {
            if (NationalJob.holds(game, v.country)) {
                game.getNationalVacancies().remove(v);
            } else if (day.isBefore(v.deadline())) {
                invite(game, v, messages);
            } else {
                decide(game, v, data, bodyCountry, day, messages);
            }
        }
    }

    private static boolean appoints(NationalData.Posts posts) {
        for (NationalData.Post p : posts.posts()) {
            if (("manager".equals(p.role()) || "coach".equals(p.role())) && p.appointedBy() != null
                    && !p.appointedBy().isBlank()) {
                return true;
            }
        }
        return false;
    }

    private static void invite(SaveGame game, Vacancy v, MessageManager messages) {
        if (v.invited || !mayTake(game) || weight(game.getOwner(), v.country) < INVITE_WEIGHT) {
            return;
        }
        v.invited = true;
        if (messages != null) {
            messages.deliverMessage(inviteLetter(game.getOwner(), v.country));
        }
    }

    /** The body picks: the heaviest of the applicants; AI managers weigh the same way. */
    private static void decide(SaveGame game, Vacancy v, NationalData data, Map<String, String> bodyCountry,
            LocalDate day, MessageManager messages) {
        game.getNationalVacancies().remove(v);
        if (!v.applied || !mayTake(game)) {
            return; // the side's next day gives it a man of its own
        }
        RandomSource rng = new SplittableRandomSource(game.getSeed() == null ? 0L : game.getSeed())
                .fork("nat-offer:" + v.country + ":" + v.opened);
        int best = 0;
        for (int i = 0; i < AI_APPLICANTS; i++) {
            best = Math.max(best, 40 + rng.nextInt(31));
        }
        int mine = weight(game.getOwner(), v.country);
        Log.info(Log.ENGINE_JOBS, "NationalOffers", v.country + ": the player weighs " + mine + " against " + best);
        if (mine >= best) {
            if (conflict(game, data, bodyCountry, v.country, day, messages)) {
                return; // ASM-11: an office he holds bars the post: the choice letter asks which to leave
            }
            NationalJob.appoint(game, v.country, day, !mayHoldBoth(data, bodyCountry, v.country, day), messages);
        } else if (messages != null) {
            messages.deliverMessage(letter(MSG_NOT_CHOSEN, "nat_offer_notchosen_title", "nat_offer_notchosen_text",
                    v.country, null));
        }
    }

    /** The Association's invitation to {@code p} for the side's post, with its why line. */
    static Message inviteLetter(Person p, String country) {
        return letter(MSG_INVITED, "nat_offer_letter_title", "nat_offer_letter_text", country, why(p, country));
    }

    private static Message letter(String type, String titleKey, String textKey, String country, String why) {
        String name = CallUps.countryName(country);
        Message m = new Message();
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format(titleKey, name));
        m.setPlainTextMessage(why == null ? LanguageModLoader.format(textKey, name)
                : LanguageModLoader.format(textKey, name, why));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
