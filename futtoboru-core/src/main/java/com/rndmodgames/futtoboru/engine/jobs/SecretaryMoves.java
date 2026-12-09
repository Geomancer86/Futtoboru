package com.rndmodgames.futtoboru.engine.jobs;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.jobs.SecretaryMove;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * JOB-02: AI secretaries change posts the way the player can. When an AI club's post falls vacant (a secretary
 * dismissed, or gone at an advert's deadline) the secretaries of clubs of a lower standing may apply; the club takes
 * the best of them when he weighs more than the man it would appoint otherwise (its pick), under the rules it already
 * keeps (never a man it dismissed, a man of its standing). His move leaves his old club's post vacant: it is
 * advertised (held open, so the player may apply too) and filled the same way at its deadline. At most
 * {@link #MOVES_PER_WEEK} moves a week, so a chain stops. Each move goes in {@code SaveGame.secretaryMoves} (the paper
 * prints it) and, when it touches a rival of the player's club or a club he served, in a letter to him.
 *
 * <p>How much a man weighs: his standing (reputation) plus {@link #SERVING_BONUS} for each step of his club's standing
 * (small 1, middling 2, leading 3): a man who keeps a bigger club's books is known. A pick is a stranger: his standing
 * alone. Every number here is a placeholder (D30).
 */
public final class SecretaryMoves {

    /** most moves between clubs in one week (Monday to Sunday), placeholder (D30) */
    public static final int MOVES_PER_WEEK = 3;
    /** the chance a secretary who could apply does, placeholder (D30) */
    static final double APPLY_CHANCE = 0.5;
    /** CAREER-03: the chance a serving man who did not apply is approached by the vacant club instead, placeholder (D30) */
    static final double APPROACH_CHANCE = 0.25;
    /** standing a serving man gains per step of his club's standing, placeholder (D30) */
    static final int SERVING_BONUS = 6;
    /** a man the club generates for a post has the default standing (Person's) */
    static final int STRANGER_STANDING = 50;
    /** moves older than this leave the record (the paper and the weekly limit read only recent ones) */
    static final int KEEP_DAYS = 56;

    /** the letter to the player about a move that touches him */
    public static final String MSG_TYPE = "SECRETARY_MOVE";

    private final SaveGame game;
    private final ClubStaffManager staff;
    private final JobManager jobs;
    private final RandomSource root;
    private int movesPerWeek = MOVES_PER_WEEK;
    /** the men of the last {@link #applicants} call whom the club approached (they did not apply) */
    private final java.util.Set<Long> approachedIds = new java.util.HashSet<>();

    public SecretaryMoves(SaveGame game, ClubStaffManager staff, JobManager jobs, RandomSource root) {
        this.game = game;
        this.staff = staff;
        this.jobs = jobs;
        this.root = root;
    }

    /** the weekly chain limit (tests set it) */
    public void setMovesPerWeek(int movesPerWeek) {
        this.movesPerWeek = movesPerWeek;
    }

    /** 0 small, 1 middling, 2 leading */
    static int rank(SaveGame game, Club club) {
        String standing = CommitteeManager.standingOf(game, club);
        return "leading".equals(standing) ? 2 : "middling".equals(standing) ? 1 : 0;
    }

    /** what a secretary serving {@code club} weighs with a committee */
    static int weighed(SaveGame game, Person person, Club club) {
        return person.getReputation() + SERVING_BONUS * (1 + rank(game, club));
    }

    /**
     * What a secretary serving {@code own} weighs with {@code club}'s committee: {@link #weighed}, less what distance
     * takes off his name (MGR-11) and what he lacks of its language (CAREER-11). The player and AI men alike (D31).
     */
    static int weighedAt(SaveGame game, Person person, Club own, Club club) {
        return weighed(game, person, own)
                - com.rndmodgames.futtoboru.engine.career.AbroadMoves.fameShort(game, person, club)
                + com.rndmodgames.futtoboru.engine.career.CareerLanguages.fit(club, person);
    }

    /** what a club's own pick weighs: a stranger's standing (a generated man), at least the club's minimum */
    static int pickWeight(SaveGame game, Club club, Person pick) {
        if (pick != null) {
            return pick.getReputation();
        }
        Integer min = JobManager.minStanding(game, club);
        return min != null ? Math.max(STRANGER_STANDING, min) : STRANGER_STANDING;
    }

    /** @return the moves in the week (Monday to Sunday) of {@code day} */
    public int movesInWeekOf(LocalDateTime day) {
        LocalDate monday = day.toLocalDate().with(DayOfWeek.MONDAY);
        int n = 0;
        for (SecretaryMove m : game.getSecretaryMoves()) {
            if (m != null && m.getSucceeded() == null && m.getDate() != null
                    && m.getDate().toLocalDate().with(DayOfWeek.MONDAY).equals(monday)) {
                n++;
            }
        }
        return n;
    }

    /**
     * The secretaries of other AI clubs who apply for {@code club}'s post: of a club of lower standing, weighing more
     * than {@code pickWeight}, not dismissed by this club, weighing at least its minimum standing; each applies with {@link #APPLY_CHANCE}
     * (a stream per post and man). Best first (weight, then lowest id).
     */
    List<Person> applicants(Club club, Profession post, int pickWeight, String key) {
        List<Person> out = new ArrayList<>();
        approachedIds.clear();
        Map<Person, Integer> weights = new LinkedHashMap<>();
        Person owner = game.getOwner();
        int rank = rank(game, club);
        Integer min = JobManager.minStanding(game, club);
        for (Club other : uniqueClubs()) {
            if (other == club || other.getId().equals(club.getId()) || staff.isPlayersClub(other)
                    || rank(game, other) >= rank) {
                continue;
            }
            // MGR-03b: for a top post, the other club's top post (its secretary, a legacy secretary-manager too)
            Person man = com.rndmodgames.futtoboru.engine.club.RoleTitles.isTopPost(post)
                    ? com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(game, other)
                    : staff.getPersonById(other.getStaffId(post.getId()));
            if (man == null || man == owner || man.getId() == null || !other.getId().equals(man.getCurrentClubId())
                    || Committee.hasDismissed(club, man.getId())) {
                continue;
            }
            // MGR-08 (D73): two rungs up wants a name, for AI men as for the player
            if (com.rndmodgames.futtoboru.engine.club.RoleTitles.isTopPost(post)
                    && !com.rndmodgames.futtoboru.engine.club.PostAdvert.mayApply(game, man, club)) {
                continue;
            }
            // BUG-10's minimum asks what the committee weighs him at; CAREER-11: a club abroad adds his fit in its language
            // MGR-11 (D73): a foreign man where the era bars one never applies; abroad his name is heard less
            if (!com.rndmodgames.futtoboru.engine.career.AbroadMoves.mayAppoint(game, man, club)) {
                continue;
            }
            int weight = weighedAt(game, man, other, club);
            if (weight <= pickWeight || (min != null && weight < min)) {
                continue;
            }
            if (root.fork("secretary-apply:" + key + ":" + man.getId()).nextDouble() < APPLY_CHANCE) {
                out.add(man);
                weights.put(man, weight);
            } else if (root.fork("secretary-approach:" + key + ":" + man.getId()).nextDouble() < APPROACH_CHANCE) {
                // CAREER-03: AI parity: a club writes to a man who holds a post and did not apply
                // CAREER-06: his own committee may match the wage and keep him (the same rule as the player's)
                JobOpening advert = jobs.getOpenOpening(club, post);
                if (advert != null && CommitteeReaction.aiCounters(game, other, man, advert.getSalary())) {
                    continue;
                }
                out.add(man);
                weights.put(man, weight);
                approachedIds.add(man.getId());
            }
        }
        out.sort(Comparator.comparing((Person p) -> -weights.get(p)).thenComparing(Person::getId));
        return out;
    }

    /**
     * {@code club} fills its vacant post from another club's secretary when one applies who weighs more than its pick
     * and the week's limit allows: he is hired, the move recorded, his old post advertised (held open), the player
     * told when it touches him.
     *
     * @param pickWeight what the club's own pick weighs ({@link #pickWeight})
     * @param key        a name for this vacancy (the random streams)
     * @return the man who moved, or null (the club appoints its pick as before)
     */
    public Person fill(Club club, Profession post, int pickWeight, String key) {
        if (club == null || post == null || game == null || game.getGameDate() == null || staff.isPlayersClub(club)
                || movesInWeekOf(game.getGameDate()) >= movesPerWeek) {
            return null;
        }
        List<Person> applicants = applicants(club, post, pickWeight, key);
        if (applicants.isEmpty()) {
            return null;
        }
        Person man = applicants.get(0);
        Club from = game.getClubById(man.getCurrentClubId());
        staff.hireStaff(club, post, man); // leaves his post at the old club vacant
        LocalDateTime today = game.getGameDate();
        game.getSecretaryMoves().removeIf(m -> m == null || m.getDate() == null
                || m.getDate().isBefore(today.minusDays(KEEP_DAYS)));
        SecretaryMove record = new SecretaryMove(today, man.getId(), from.getId(), club.getId());
        record.setApproached(approachedIds.contains(man.getId()));
        game.getSecretaryMoves().add(record);
        JobOpening advert = jobs.createJobOpening(from, post);
        if (advert != null) {
            advert.setHeldOpen(true); // filled the same way at its deadline; the player may apply meanwhile
        }
        Log.info(Log.ENGINE_JOBS, "SecretaryMoves", man.getName() + " " + man.getLastname() + " leaves "
                + from.getName() + " for " + club.getName() + " (" + applicants.size() + " applied)");
        letter(man, from, club);
        return man;
    }

    /** the paper's and the letter's line: "Mr Smith leaves Bolton for Everton; Bolton's committee seeks a secretary." */
    public static String line(String surname, String from, String to) {
        return LanguageModLoader.format("secretary_move_line", surname, from, to);
    }

    /** a letter when the move touches a club the player served (first) or a rival of his club; else nothing */
    private void letter(Person man, Club from, Club to) {
        Club former = isFormer(from) ? from : isFormer(to) ? to : null;
        Club rival = isRival(from) ? from : isRival(to) ? to : null;
        if (former == null && rival == null) {
            return;
        }
        String why = former != null ? "secretary_move_why_former" : "secretary_move_why_rival";
        Club about = former != null ? former : rival;
        Message message = new Message();
        message.setId(game.nextLetterId());
        message.setMessageTime(game.getGameDate());
        message.setCategory(MessageCategory.JOB);
        message.setPriority(MessagePriority.NORMAL);
        message.setMessageType(MSG_TYPE);
        message.setTitle(LanguageModLoader.format("secretary_move_title", from.getName(), to.getName()));
        message.setPlainTextMessage(line(surname(man), from.getName(), to.getName()) + "\n"
                + LanguageModLoader.format(why, about.getName()));
        message.setIsRead(false);
        message.setIsDeleted(false);
        if (game.getAllMessages() == null) {
            game.setAllMessages(new ArrayList<>());
        }
        game.getAllMessages().add(message);
    }

    /** a club the player served and serves no more (his previous club, or one whose committee dismissed him) */
    boolean isFormer(Club c) {
        Person owner = game.getOwner();
        return c != null && owner != null && owner.getId() != null && c != game.getCurrentClub()
                && (c.getId().equals(owner.getPreviousClubId()) || Committee.hasDismissed(c, owner.getId()));
    }

    boolean isRival(Club c) {
        Club own = game.getCurrentClub();
        return own != null && c != null && c != own && Derbies.isDerby(own, c);
    }

    static String surname(Person p) {
        return p.getLastname() != null ? p.getLastname() : p.getName();
    }

    private List<Club> uniqueClubs() {
        Map<Long, Club> clubs = new LinkedHashMap<>();
        if (game.getAllClubs() != null) {
            for (Club c : game.getAllClubs()) {
                if (c != null && c.getId() != null) {
                    clubs.putIfAbsent(c.getId(), c);
                }
            }
        }
        return new ArrayList<>(clubs.values());
    }
}
