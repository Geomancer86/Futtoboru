package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.recruitment.UnderTheTable;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * MGR-12 (D73, MANAGER_CAREER §7, D71 Q4): under a strictly amateur body (the AAFL to 1931, {@link Amateurism}) no club
 * may pay a coach; through the under-the-table lever ({@link AmateurismoMarron}) a club may still engage an
 * <i>entrenador</i> paid quietly to the season's end ({@link #COST_PENCE}, booked at once). He sits in the club's coach
 * post (so {@code StaffPosts}' coach effect works for him) and the case carries the body's inquiry risk drawn once
 * (stream {@code marron:inquiry:<id>}, as a sum of money): a verdict sends him away with a fine or points off. Without
 * the lever (the club never engages one) there is no hidden coach; English clubs never see it. AI clubs engage one on
 * a Monday {@link #AI_A_WEEK} of the time (D31). Numbers are placeholders (D30).
 */
public final class HiddenCoach {

    /** a season's pay slipped to the coach: £20 (placeholder, D30) */
    public static final int COST_PENCE = 4800;
    /** an AI club under an amateur body, without a coach, engages one on a Monday this often */
    static final double AI_A_WEEK = 0.02;
    /** the inquiry's chance in words and stars: cut at these percents (unlikely .. very likely) */
    public static final double[] RISK_CUTS = { 10, 20, 35, 50 };

    // results of engage()
    public static final String ENGAGED = "engaged";
    public static final String CLOSED = AmateurismoMarron.CLOSED;
    public static final String HAS_ONE = "has_one";
    public static final String NO_MONEY = AmateurismoMarron.NO_MONEY;

    private HiddenCoach() {
    }

    /** @return the club's running hidden-coach case, or null */
    public static UnderTheTable caseOf(SaveGame game, Club club) {
        if (game == null || club == null || club.getId() == null) {
            return null;
        }
        for (UnderTheTable c : game.getUnderTheTable()) {
            if (c.isCoach() && UnderTheTable.GIVEN.equals(c.getStatus()) && club.getId().equals(c.getClub())) {
                return c;
            }
        }
        return null;
    }

    /** @return the club's hidden coach, or null when it keeps none */
    public static Person coachOf(SaveGame game, Club club) {
        UnderTheTable c = caseOf(game, club);
        return c != null ? personById(game, c.getPerson()) : null;
    }

    /** @return the chance of the body's inquiry into a hidden coach (0..1) */
    public static double risk() {
        return AmateurismoMarron.RISK_MONEY;
    }

    /** @return the inquiry's chance as a word key and exact stars */
    public static String riskKey() {
        return "mgr12_coach_risk_" + PerceptionStars.band(risk() * 100, RISK_CUTS);
    }

    public static PerceptionStars.Rating riskStars() {
        return PerceptionStars.onScale(risk() * 100, RISK_CUTS);
    }

    /** @return why the club cannot engage a hidden coach today (a result id), or null when it can */
    public static String whyNot(SaveGame game, Club club, LocalDate day) {
        if (!AmateurismoMarron.openTo(game, club, day)) {
            return CLOSED;
        }
        Profession post = coachPost();
        if (post == null || caseOf(game, club) != null || club.getStaffId(post.getId()) != null) {
            return HAS_ONE;
        }
        if (!CandidateSources.canAfford(club, COST_PENCE)) {
            return NO_MONEY;
        }
        return null;
    }

    /** @return the bundle key of a {@link #whyNot} result */
    public static String whyNotKey(String result) {
        if (HAS_ONE.equals(result)) {
            return "mgr12_coach_why_not_has_one";
        }
        return AmateurismoMarron.whyNotKey(result);
    }

    /**
     * The lever: the club engages an entrenador under the table.
     *
     * @return {@link #ENGAGED} or a {@link #whyNot} result
     */
    public static String engage(SaveGame game, Club club, LocalDateTime now, RandomSource root) {
        String why = whyNot(game, club, now.toLocalDate());
        if (why != null) {
            return why;
        }
        make(game, club, now, root);
        return ENGAGED;
    }

    static UnderTheTable make(SaveGame game, Club club, LocalDateTime now, RandomSource root) {
        Profession post = coachPost();
        Person man = StaffRoles.generate(game, club, post, now, root,
                "marron:coach:" + CandidateSources.clubKey(club) + ":" + now.toLocalDate());
        man.setCurrentClubId(club.getId());
        club.setStaffId(post.getId(), man.getId());
        UnderTheTable c = new UnderTheTable(club.getId(), null, null, UnderTheTable.COACH, UnderTheTable.MONEY,
                COST_PENCE, now);
        c.setId(game.getIdAllocator().nextId());
        c.setPerson(man.getId());
        c.setStatus(UnderTheTable.GIVEN);
        c.setDue(ContractCalendar.seasonEnd(club, ContractCalendar.seasonOf(club, now.toLocalDate())));
        AmateurismoMarron.risk(c, now, root);
        game.getUnderTheTable().add(c);
        Shortlists.book(club, COST_PENCE, now);
        return c;
    }

    /** The day: a coach whose season is over leaves; on Mondays AI clubs may engage one. */
    static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate today = now.toLocalDate();
        for (UnderTheTable c : game.getUnderTheTable()) {
            if (c.isCoach() && UnderTheTable.GIVEN.equals(c.getStatus()) && c.getDue() != null
                    && !c.getDue().toLocalDate().isAfter(today)) {
                sendAway(game, c, UnderTheTable.LAPSED);
            }
        }
        if (now.getDayOfWeek() != DayOfWeek.MONDAY) {
            return;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || Shortlists.isHuman(game, club) || whyNot(game, club, today) != null) {
                continue;
            }
            if (root.fork("marron:coach:ai:" + CandidateSources.clubKey(club) + ":" + today).nextDouble() < AI_A_WEEK) {
                make(game, club, now, root);
            }
        }
    }

    /** The coach leaves the club's post (his season over, or the body's verdict); the case closes with {@code status}. */
    static void sendAway(SaveGame game, UnderTheTable c, String status) {
        c.setStatus(status);
        Club club = game.getClubById(c.getClub());
        Profession post = coachPost();
        Person man = personById(game, c.getPerson());
        if (club != null && post != null && c.getPerson() != null && c.getPerson().equals(club.getStaffId(post.getId()))) {
            club.setStaffId(post.getId(), null);
        }
        if (man != null && club != null && club.getId().equals(man.getCurrentClubId())) {
            man.setCurrentClubId(null);
        }
    }

    /** @return the man's name for a letter ("?" when gone) */
    static String name(SaveGame game, UnderTheTable c) {
        Person p = personById(game, c.getPerson());
        return p != null ? CandidateSources.name(p) : "?";
    }

    private static Profession coachPost() {
        return DatabaseLoader.getInstance().getProfessionByDataId(Profession.COACH);
    }

    static Person personById(SaveGame game, Long id) {
        if (id == null || game == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }
}
