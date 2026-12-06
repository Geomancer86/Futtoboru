package com.rndmodgames.futtoboru.engine.jobs;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.CareerRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.Predecessor;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.LanguageGenerator;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.newgame.Backgrounds;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-12 (D66 Q8): succession. When the player's secretary retires (of his own choice from {@link #MAY_RETIRE_AT},
 * asked to from {@link #ASKED_AT}, the committee ending it at {@link #FORCED_AT}), dies, or has had no post for
 * {@link #JOBLESS_DAYS} after a dismissal, the career goes on in the same save as a new man the committee names (three
 * to choose from: background, fame from the club's standing, skills starting low). The old man stays in the world,
 * retired; his record goes in {@code SaveGame.predecessors}; a successful one leaves the new man a small name and
 * committee-trust bonus, shown as a why line. Skills are per man and do not pass. AI secretaries retire by the same
 * age rule and their clubs appoint a successor through the usual vacancy flow ({@code StaffRoles}, {@link SecretaryMoves}).
 * Every number is a placeholder (D30). Draw-free except the seeded streams named below.
 */
public final class Succession {

    /** he may retire of his own choice from this age */
    public static final int MAY_RETIRE_AT = 60;
    /** the committee asks him to go from this age */
    public static final int ASKED_AT = 70;
    /** the committee ends it at this age */
    public static final int FORCED_AT = 73;
    /** days without a post (after a dismissal) before the career passes to another man */
    public static final int JOBLESS_DAYS = 365;
    /** a forced offer left unanswered this long is answered by the committee (its first name) */
    public static final int AUTO_DAYS = 45;
    public static final int CANDIDATES = 3;
    /** a predecessor needs this much fame to leave a legacy; the bonus is a fifth of the excess, at most */
    public static final int LEGACY_MIN_FAME = 60;
    public static final int LEGACY_FAME_MAX = 6;
    /** an AI man's chance each month: retiring (per year of age over 59, percent) and dying (per year over 59, per mille) */
    static final double RETIRE_PER_YEAR = 0.01;
    static final double DEATH_PER_YEAR = 0.0005;
    /** candidates are this old: base plus a draw of the span */
    static final int CANDIDATE_MIN_AGE = 28;
    static final int CANDIDATE_AGE_SPAN = 18;
    /** fame a candidate gains per step of the club's standing (small 0, middling 1, leading 2) */
    static final int FAME_PER_RANK = 2;

    public static final String MSG_TYPE = "SUCCESSION";
    /** the why line of the legacy bonus ({@code fame_why_predecessor}) */
    public static final String FAME_PREDECESSOR = "predecessor";

    private Succession() {
    }

    /** @return his age in whole years on {@code day} (0 when his birth is unknown) */
    public static int age(Person p, LocalDateTime day) {
        return p == null || p.getBirthDate() == null || day == null ? 0
                : (int) ChronoUnit.YEARS.between(p.getBirthDate(), day);
    }

    /** @return true when the player's secretary may retire of his own choice and nothing is pending */
    public static boolean mayRetire(SaveGame game) {
        Person owner = game == null ? null : game.getOwner();
        return owner != null && !owner.isRetired() && game.getSuccession() == null
                && age(owner, game.getGameDate()) >= MAY_RETIRE_AT;
    }

    /** the legacy fame a man leaves his successor: 0 below {@link #LEGACY_MIN_FAME} */
    public static int legacyFame(Person old) {
        int excess = old == null ? 0 : old.getReputation() - 50;
        return old != null && old.getReputation() >= LEGACY_MIN_FAME ? Math.min(LEGACY_FAME_MAX, Math.max(1, excess / 5)) : 0;
    }

    /** the committee confidence that goes with it: half, at least one when there is a legacy */
    public static int legacyTrust(int fame) {
        return fame <= 0 ? 0 : Math.max(1, fame / 2);
    }

    // ------------------------------------------------------------------------------------------------ the offer

    /**
     * The committee names its men: the player's secretary is going. Does nothing when an offer is pending already.
     *
     * @param forced false: he may stay on (decline)
     * @return the offer
     */
    public static SuccessionOffer offer(SaveGame game, String reason, boolean forced) {
        Person owner = game == null ? null : game.getOwner();
        if (owner == null || owner.getId() == null) {
            return null;
        }
        if (game.getSuccession() != null) {
            return game.getSuccession();
        }
        Long club = owner.getCurrentClubId() != null ? owner.getCurrentClubId() : owner.getPreviousClubId();
        if (!SuccessionOffer.JOBLESS.equals(reason) && owner.getCurrentClubId() == null) {
            club = null; // jobless men have no post to hand over
        }
        SuccessionOffer offer = new SuccessionOffer(reason, game.getGameDate(), owner.getId(), club, forced);
        game.setSuccession(offer);
        boolean died = SuccessionOffer.DIED.equals(reason);
        boolean jobless = SuccessionOffer.JOBLESS.equals(reason);
        letter(game, died ? "succession_offer_title_died" : jobless ? "succession_offer_title_jobless"
                : "succession_offer_title_retired",
                LanguageModLoader.format(died ? "succession_offer_text_died" : jobless ? "succession_offer_text_jobless"
                        : "succession_offer_text_retired",
                        owner.getLastname() != null ? owner.getLastname() : owner.getName()),
                MessagePriority.URGENT);
        return offer;
    }

    /** the bundle key for a reason: {@code "why"} (the card's line) or {@code "reason"} (a word in the history) */
    public static String reasonKey(String kind, String reason) {
        boolean died = SuccessionOffer.DIED.equals(reason);
        boolean jobless = SuccessionOffer.JOBLESS.equals(reason);
        if ("why".equals(kind)) {
            return died ? "succession_offer_why_died" : jobless ? "succession_offer_why_jobless" : "succession_offer_why_retired";
        }
        return died ? "succession_reason_died" : jobless ? "succession_reason_jobless" : "succession_reason_retired";
    }

    /** He stays on (only an offer that is not forced). The letters of this age are not sent again. */
    public static boolean decline(SaveGame game) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        if (offer == null || offer.isForced()) {
            return false;
        }
        game.setSuccession(null);
        return true;
    }

    /**
     * The men the committee would name: the same three for the same offer (a seeded stream per offer and place).
     * They are not in the world until one is chosen. Backgrounds differ where the data allows.
     */
    public static List<Person> candidates(SaveGame game, RandomSource root) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        List<Person> out = new ArrayList<>();
        if (offer == null || root == null) {
            return out;
        }
        Club club = offer.getClub() != null ? game.getClubById(offer.getClub()) : null;
        Person old = game.getOwner();
        Country country = club != null && club.getCountry() != null ? club.getCountry()
                : old != null ? old.getCountry() : null;
        if (country == null || DatabaseLoader.getInstance().getFirstNames(country).size() < 2
                || DatabaseLoader.getInstance().getLastNames(country).size() < 2) {
            country = DatabaseLoader.getInstance().getCountryByDataId("england");
        }
        int rank = club != null ? SecretaryMoves.rank(game, club) : 0;
        List<String> used = new ArrayList<>();
        for (int i = 0; i < CANDIDATES; i++) {
            RandomSource rng = root.fork("succession:" + offer.getPerson() + ":" + offer.getDate().toLocalDate() + ":" + i);
            Person p = new Person();
            String[] name = NameGenerator.generateName(country, rng);
            p.setName(name[0]);
            p.setLastname(name[1]);
            p.setCountry(country);
            p.setCurrentCountry(country);
            String bg = Backgrounds.draw(rng.fork("background"));
            for (int tries = 0; used.contains(bg) && tries < 8; tries++) {
                bg = Backgrounds.draw(rng.fork("background" + tries));
            }
            used.add(bg);
            p.setBackgroundId(Backgrounds.idOrDefault(bg));
            p.setReputation(Math.max(0, Math.min(100,
                    Backgrounds.startFame(Backgrounds.of(p)) + FAME_PER_RANK * rank)));
            LocalDateTime day = offer.getDate();
            p.setBirthDate(day.minusYears(CANDIDATE_MIN_AGE + rng.nextInt(CANDIDATE_AGE_SPAN)).minusDays(rng.nextInt(365)));
            if (old != null) {
                p.setPrimaryProfession(old.getPrimaryProfession());
            }
            out.add(p);
        }
        return out;
    }

    /**
     * The player takes one of the committee's men: the career goes on as him, in the same save and the same club
     * (or out of work as the old man was). The old man is retired and stays in the world; his record is kept.
     *
     * @return the new man, now the game's owner, or null when nothing is pending or the index is wrong
     */
    public static Person choose(SaveGame game, RandomSource root, int index) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        Person old = game == null ? null : game.getOwner();
        List<Person> men = candidates(game, root);
        if (offer == null || old == null || index < 0 || index >= men.size()) {
            return null;
        }
        Person man = men.get(index);
        LocalDateTime today = game.getGameDate();
        int year = CommitteeManager.seasonOf(game, today);
        Club club = old.getCurrentClubId() != null ? game.getClubById(old.getCurrentClubId()) : null;
        boolean successful = !SuccessionOffer.JOBLESS.equals(offer.getReason());

        game.assignId(man);
        game.getAllPersons().add(man);
        man.setJudgement(StaffRoles.judgementOf(man, Profession.SECRETARY, new ArrayList<>(),
                root.fork("succession-judge:" + man.getId())));
        if (DatabaseLoader.getInstance().getLanguageData() != null) {
            LanguageGenerator.assign(man, DatabaseLoader.getInstance().getLanguageData(), null,
                    root.fork("succession-languages:" + man.getId()));
        }

        // the old man: retired, out of the post, his record kept as a predecessor
        CareerRecord rec = game.careerRecord();
        Predecessor gone = new Predecessor();
        gone.setPerson(old.getId());
        gone.setName(((old.getName() != null ? old.getName() : "") + " " + (old.getLastname() != null ? old.getLastname() : "")).trim());
        gone.setReason(offer.getReason());
        gone.setYear(year);
        gone.setSeasons(rec.getSeasons());
        gone.setCups(rec.getCups());
        gone.setMenSigned(rec.getMenSigned());
        gone.setDismissals(rec.getDismissedBy().size());
        gone.setFame(old.getReputation());
        gone.setClub(club != null ? club.getId() : offer.getClub());
        game.getPredecessors().add(gone);
        game.setCareerRecord(new CareerRecord());
        withdrawApplications(game, old);
        if (club != null) {
            for (Long post : new ArrayList<>(club.getStaff().keySet())) {
                if (old.getId().equals(club.getStaffId(post))) {
                    club.setStaffId(post, null);
                }
            }
        }
        old.setRetiredSeason(year);
        old.setPreviousClubId(club != null ? club.getId() : old.getPreviousClubId());
        old.setCurrentClubId(null);
        old.setSuccessorId(man.getId());

        // the new man: the same post, a name from the predecessor, his own skills (SecretaryCraft starts low)
        man.setPredecessorId(old.getId());
        man.setPreviousClubId(old.getPreviousClubId());
        man.setCurrentClubId(club != null ? club.getId() : null);
        if (club != null) {
            // MGR-03b: he takes the top post under the club's rung today
            man.setContractTitle(com.rndmodgames.futtoboru.engine.club.TopPost.rungToday(game, club));
        }
        int fame = successful ? legacyFame(old) : 0;
        if (fame > 0) {
            int made = SecretaryFame.move(man, fame);
            FameLog.add(man, year, made, List.of(FAME_PREDECESSOR));
            man.setLegacyTrust(legacyTrust(fame));
        }
        game.setOwner(man);
        game.setSuccession(null);
        letter(game, "succession_done_title", LanguageModLoader.format("succession_done_text",
                fullName(man), fullName(old), club != null ? club.getName() : "-"), MessagePriority.NORMAL);
        Log.info(Log.ENGINE_JOBS, "Succession", fullName(old) + " (" + offer.getReason() + ") is followed by " + fullName(man));
        return man;
    }

    private static void withdrawApplications(SaveGame game, Person old) {
        if (game.getAllApplications() == null) {
            return;
        }
        for (JobApplication app : game.getAllApplications()) {
            if (app != null && app.isActive() && old.getId().equals(app.getApplicantId())) {
                app.setStatus(ApplicationStatus.WITHDRAWN);
            }
        }
        old.getActiveApplicationIds().clear();
        old.getPendingOfferIds().clear();
    }

    // ------------------------------------------------------------------------------------------------ the month

    /**
     * On the 1st of a month: AI secretaries of 60 and over retire (or die) by the age rule and their posts fall vacant
     * for the usual vacancy flow; the player's secretary is written to by age, may die, and has a pending forced offer
     * answered by the committee after {@link #AUTO_DAYS}. Nothing on any other day.
     */
    public static void monthly(SaveGame game, RandomSource root, ClubStaffManager staff) {
        if (game == null || game.getGameDate() == null || game.getGameDate().getDayOfMonth() != 1 || root == null
                || game.getAllPersons() == null) {
            return;
        }
        LocalDateTime today = game.getGameDate();
        Person owner = game.getOwner();
        for (Person p : new ArrayList<>(game.getAllPersons())) {
            // MGR-03b: every top post's man (a secretary, a legacy secretary-manager) by the same age rule
            if (p != null && p != owner && p.getId() != null && !p.isRetired()
                    && com.rndmodgames.futtoboru.engine.club.RoleTitles.isTopPost(p.getPrimaryProfession())) {
                retireAi(game, p, today, root, staff);
            }
        }
        if (owner != null && owner.getId() != null && !owner.isRetired()) {
            player(game, owner, today, root);
        }
    }

    /** an AI secretary of 60 or more may retire or die this month; @return true when he left */
    static boolean retireAi(SaveGame game, Person p, LocalDateTime today, RandomSource root, ClubStaffManager staff) {
        int age = age(p, today);
        if (age < MAY_RETIRE_AT) {
            return false;
        }
        RandomSource rng = root.fork("succession-ai:" + p.getId() + ":" + today.getYear() + "-" + today.getMonthValue());
        double over = age - (MAY_RETIRE_AT - 1);
        boolean dies = rng.nextDouble() < DEATH_PER_YEAR * over;
        boolean retires = dies || age >= ASKED_AT && (age >= FORCED_AT || rng.nextDouble() < 0.5)
                || rng.nextDouble() < RETIRE_PER_YEAR * over;
        if (!retires) {
            return false;
        }
        Club club = p.getCurrentClubId() != null ? game.getClubById(p.getCurrentClubId()) : null;
        if (club != null) {
            staff.vacatePostsOf(club, p);
            p.setPreviousClubId(club.getId());
        }
        p.setCurrentClubId(null);
        p.setRetiredSeason(CommitteeManager.seasonOf(game, today));
        Log.info(Log.ENGINE_JOBS, "Succession", fullName(p) + " (" + age + ") " + (dies ? "died" : "retired")
                + (club != null ? ", the post at " + club.getName() + " falls vacant" : ""));
        return true;
    }

    private static void player(SaveGame game, Person owner, LocalDateTime today, RandomSource root) {
        SuccessionOffer pending = game.getSuccession();
        if (pending != null) {
            if (pending.isForced() && pending.getDate() != null
                    && ChronoUnit.DAYS.between(pending.getDate(), today) >= AUTO_DAYS) {
                choose(game, root, 0); // the committee names its first man
            }
            return;
        }
        // out of work: counted from when he was first seen so (a man dismissed; a new game's job seeker is not offered)
        if (owner.getCurrentClubId() == null && !game.isCommitteeInCharge()) {
            if (owner.getJoblessSince() == null) {
                owner.setJoblessSince(today);
            } else if (dismissedBefore(game, owner)
                    && ChronoUnit.DAYS.between(owner.getJoblessSince(), today) >= JOBLESS_DAYS) {
                offer(game, SuccessionOffer.JOBLESS, true);
                return;
            }
        } else {
            owner.setJoblessSince(null);
        }
        int age = age(owner, today);
        if (age < MAY_RETIRE_AT) {
            return;
        }
        RandomSource rng = root.fork("succession-death:" + owner.getId() + ":" + today.getYear() + "-" + today.getMonthValue());
        if (rng.nextDouble() < DEATH_PER_YEAR * (age - (MAY_RETIRE_AT - 1))) {
            offer(game, SuccessionOffer.DIED, true);
        } else if (age >= FORCED_AT) {
            offer(game, SuccessionOffer.RETIRED, true);
        } else if (age >= ASKED_AT && owner.getRetirementLetter() < 2) {
            owner.setRetirementLetter(2);
            letter(game, "succession_asked_title", LanguageModLoader.format("succession_asked_text", age), MessagePriority.URGENT);
        } else if (owner.getRetirementLetter() < 1) {
            owner.setRetirementLetter(1);
            letter(game, "succession_may_title", LanguageModLoader.format("succession_may_text", age), MessagePriority.NORMAL);
        }
    }

    private static boolean dismissedBefore(SaveGame game, Person owner) {
        return owner.getPreviousClubId() != null || !game.careerRecord().getDismissedBy().isEmpty();
    }

    // ------------------------------------------------------------------------------------------------ letters

    static String fullName(Person p) {
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : "")).trim();
    }

    private static void letter(SaveGame game, String titleKey, String text, MessagePriority priority) {
        Message message = new Message();
        message.setId(game.getIdAllocator().nextId());
        message.setMessageTime(game.getGameDate());
        message.setCategory(MessageCategory.JOB);
        message.setPriority(priority);
        message.setMessageType(MSG_TYPE);
        message.setTitle(LanguageModLoader.getValue(titleKey));
        message.setPlainTextMessage(text);
        message.setIsRead(false);
        message.setIsDeleted(false);
        if (game.getAllMessages() == null) {
            game.setAllMessages(new ArrayList<>());
        }
        game.getAllMessages().add(message);
    }
}
