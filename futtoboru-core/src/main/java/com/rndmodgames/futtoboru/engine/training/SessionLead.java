package com.rndmodgames.futtoboru.engine.training;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-5a: who leads a day's session and who watches it.
 *
 * <p><b>The captain.</b> On any training day (a plain session, not a week away) the secretary may hand the session to
 * the captain ({@link ClubTraining#setCaptainDay}); it falls to him too when the club has no trainer or the trainer
 * is away that day ({@link #TRAINER_AWAY}, a daily chance). It costs nothing, but gains less than the trainer's:
 * {@link #CAPTAIN_SCALE_MIN} to {@link #CAPTAIN_SCALE_MAX} by his leadership (the trainer's is 0.75 to 1.25). If the
 * men respect him (leadership of {@link #RESPECT_AT} or more) it lifts their spirits a little, else it sours them.
 *
 * <p><b>The committee on the walks.</b> The secretary may ask one committee man to the week's sessions
 * ({@link ClubTraining#setGuest}); the others come of their own accord, more often the less patient (the keen ones).
 * A visit makes the men try harder ({@link #VISIT_EFFORT} on the day's gain and trained share) and the man sees them
 * ({@link #VISIT_MINUTES} on the exposure of R-04, the judge's key, so his estimate of them firms up); but a meddler
 * (patience under {@link #MEDDLER_BELOW}) half the time spoils the day: he sours the men (no lift, spirits down) or
 * overrules the trainer (the day's work worth less). AI clubs have the same rule (D31): their captains take the
 * sessions without a trainer, their committee men visit by character.
 *
 * <p>No draw touches another stream: the day's chances come from a fork named for club and day, so the engine's
 * training step and its attribute step see the same day. Every number is a placeholder (D30).
 */
public final class SessionLead {

    /** placeholder (D30): the captain's session scale at the lowest and at the highest leadership */
    public static final double CAPTAIN_SCALE_MIN = 0.45;
    public static final double CAPTAIN_SCALE_MAX = 0.75;
    /** placeholder (D30): leadership (3..23) at which the men respect their captain */
    public static final double RESPECT_AT = 12;
    /** placeholder (D30): a leadership the captain is taken to have when none is recorded */
    public static final double LEADERSHIP_DEFAULT = 10;
    /** placeholder (D30): spirits a captain's session gives (or takes) each fit man */
    public static final double CAPTAIN_SPIRITS = 0.5;
    /** placeholder (D30): the chance the trainer is away or ill on a training day */
    public static final double TRAINER_AWAY = 0.04;
    /** placeholder (D30): the chance a committee man comes to a session of his own accord (x 0.5 + his restlessness) */
    public static final double OWN_VISIT = 0.04;
    /** placeholder (D30): a visit makes the men try this much harder (the day's gain and trained share) */
    public static final double VISIT_EFFORT = 0.06;
    /** placeholder (D30): minutes of each fit man the visitor sees (exposure, R-04) */
    public static final float VISIT_MINUTES = 30f;
    /** placeholder (D30): a committee man with less patience than this meddles */
    public static final double MEDDLER_BELOW = 0.35;
    /** placeholder (D30): the chance a meddler's visit goes wrong */
    public static final double MEDDLE_CHANCE = 0.5;
    /** placeholder (D30): of the visits that go wrong, the share that overrule the trainer (the rest sour the men) */
    public static final double OVERRULE_SHARE = 0.5;
    /** placeholder (D30): the day's work is worth this much when the trainer is overruled */
    public static final double OVERRULED_EFFORT = 0.88;
    /** placeholder (D30): spirits a meddler's souring takes from each fit man */
    public static final double SOUR_SPIRITS = 0.8;

    private static final String G = "session-lead";

    /** TR-1: captain-scale-min (data, else {@link #CAPTAIN_SCALE_MIN}) */
    public static double captainScaleMin() {
        return TrainingTuning.num(G, "captain-scale-min", CAPTAIN_SCALE_MIN);
    }

    /** TR-1: captain-scale-max (data, else {@link #CAPTAIN_SCALE_MAX}) */
    public static double captainScaleMax() {
        return TrainingTuning.num(G, "captain-scale-max", CAPTAIN_SCALE_MAX);
    }

    /** TR-1: respect-at (data, else {@link #RESPECT_AT}) */
    public static double respectAt() {
        return TrainingTuning.num(G, "respect-at", RESPECT_AT);
    }

    /** TR-1: leadership-default (data, else {@link #LEADERSHIP_DEFAULT}) */
    public static double leadershipDefault() {
        return TrainingTuning.num(G, "leadership-default", LEADERSHIP_DEFAULT);
    }

    /** TR-1: captain-spirits (data, else {@link #CAPTAIN_SPIRITS}) */
    public static double captainSpirits() {
        return TrainingTuning.num(G, "captain-spirits", CAPTAIN_SPIRITS);
    }

    /** TR-1: trainer-away (data, else {@link #TRAINER_AWAY}) */
    public static double trainerAway() {
        return TrainingTuning.num(G, "trainer-away", TRAINER_AWAY);
    }

    /** TR-1: own-visit (data, else {@link #OWN_VISIT}) */
    public static double ownVisit() {
        return TrainingTuning.num(G, "own-visit", OWN_VISIT);
    }

    /** TR-1: visit-effort (data, else {@link #VISIT_EFFORT}) */
    public static double visitEffort() {
        return TrainingTuning.num(G, "visit-effort", VISIT_EFFORT);
    }

    /** TR-1: visit-minutes (data, else {@link #VISIT_MINUTES}) */
    public static float visitMinutes() {
        return (float) TrainingTuning.num(G, "visit-minutes", VISIT_MINUTES);
    }

    /** TR-1: meddler-below (data, else {@link #MEDDLER_BELOW}) */
    public static double meddlerBelow() {
        return TrainingTuning.num(G, "meddler-below", MEDDLER_BELOW);
    }

    /** TR-1: meddle-chance (data, else {@link #MEDDLE_CHANCE}) */
    public static double meddleChance() {
        return TrainingTuning.num(G, "meddle-chance", MEDDLE_CHANCE);
    }

    /** TR-1: overrule-share (data, else {@link #OVERRULE_SHARE}) */
    public static double overruleShare() {
        return TrainingTuning.num(G, "overrule-share", OVERRULE_SHARE);
    }

    /** TR-1: overruled-effort (data, else {@link #OVERRULED_EFFORT}) */
    public static double overruledEffort() {
        return TrainingTuning.num(G, "overruled-effort", OVERRULED_EFFORT);
    }

    /** TR-1: sour-spirits (data, else {@link #SOUR_SPIRITS}) */
    public static double sourSpirits() {
        return TrainingTuning.num(G, "sour-spirits", SOUR_SPIRITS);
    }

    /** how a committee man's visit went */
    public enum Visit {
        NONE, WELCOME, SOURED, OVERRULED
    }

    /**
     * One day's lead.
     *
     * @param session   a plain session is trained today (false: rest, match day, week away)
     * @param captain   the captain who takes the session, or null (the trainer, or nobody, leads)
     * @param handed    the secretary handed it to the captain (else it fell to him)
     * @param away      the trainer is away or ill today
     * @param scale     the captain's scale in place of the trainer's (NaN when he does not lead)
     * @param respected the men respect the captain
     * @param member    the committee man who came, or null
     * @param invited   the secretary asked him
     * @param visit     how the visit went
     * @param effort    times the day's gain and trained share (visit)
     * @param spirits   spirits each fit man gains (or loses) today
     */
    public record Day(boolean session, Player captain, boolean handed, boolean away, double scale, boolean respected,
            CommitteeMember member, boolean invited, Visit visit, double effort, double spirits) {

        public static final Day NONE_DAY = new Day(false, null, false, false, Double.NaN, false, null, false, Visit.NONE, 1, 0);

        public boolean captainLed() {
            return captain != null;
        }
    }

    private SessionLead() {
    }

    // ------------------------------------------------------------------------------------------------- captain

    /** @return the club's captain: its standing sheet's if he is fit, else its fittest-minded fit man (most leadership), or null */
    public static Player captainOf(Club club) {
        if (club == null || club.getPlayers() == null) {
            return null;
        }
        Long id = club.getTeamSheet() != null ? club.getTeamSheet().getCaptainId() : null;
        Player best = null;
        for (Player p : club.getPlayers()) {
            if (p == null || !Availability.isAvailable(p)) {
                continue;
            }
            if (id != null && id.equals(p.getId())) {
                return p;
            }
            if (best == null || leadershipOf(p) > leadershipOf(best)) {
                best = p;
            }
        }
        return best;
    }

    /** @return the man's leadership (3..23; the default when none is recorded) */
    public static double leadershipOf(Player p) {
        return p != null && p.getLeadership() != null ? p.getLeadership() : leadershipDefault();
    }

    /** @return the captain's session scale by his leadership (always under the trainer's best) */
    public static double captainScale(Player captain) {
        double f = Math.max(0, Math.min(1, (leadershipOf(captain) - Training.SKILL_MIN) / (double) Training.SKILL_SPAN));
        return captainScaleMin() + (captainScaleMax() - captainScaleMin()) * f;
    }

    /** @return true when the men respect him */
    public static boolean respects(Player captain) {
        return leadershipOf(captain) >= respectAt();
    }

    // --------------------------------------------------------------------------------------------------- the day

    private static double unit(SaveGame game, Club club, LocalDate day, String what) {
        long seed = game != null && game.getSeed() != null ? game.getSeed() : 0L;
        return RandomSource.seeded(seed).fork("lead:" + what + ":" + club.getId() + ":" + day).nextDouble();
    }

    /** @return the weekday index of the date, 0 = Monday */
    static int weekday(LocalDate day) {
        return day.getDayOfWeek().getValue() - 1;
    }

    /**
     * @return who leads and who watches the club's session on that day ({@link Day#NONE_DAY}: no plain session today:
     *         a rest, a match day or a week away)
     */
    public static Day on(SaveGame game, Club club, LocalDate day, TrainingRules rules) {
        if (game == null || club == null || day == null || club.getPlayers() == null
                || Training.weekOn(club, day) != null) {
            return Day.NONE_DAY;
        }
        String session = Training.sessionOn(club, day, rules);
        if (session == null || TrainingRules.REST.equals(rules.activity(session).group())) {
            return Day.NONE_DAY;
        }
        ClubTraining t = Training.of(club);
        Person trainer = StaffRoles.trainerOf(game, club);
        boolean away = trainer != null && unit(game, club, day, "away") < trainerAway();
        boolean handed = t.isCaptainDay(weekday(day));
        Player captain = handed || trainer == null || away ? captainOf(club) : null;
        double scale = captain != null ? captainScale(captain) : Double.NaN;
        boolean respected = captain != null && respects(captain);
        double spirits = captain == null ? 0 : respected ? captainSpirits() : -captainSpirits();
        double effort = 1;
        Visit visit = Visit.NONE;
        boolean invited = false;
        CommitteeMember member = invitedMember(club, t, day);
        if (member != null) {
            invited = true;
        } else {
            member = ownAccord(game, club, day);
        }
        if (member != null) {
            visit = Visit.WELCOME;
            effort += visitEffort();
            if (member.getPatience() < meddlerBelow() && unit(game, club, day, "meddle") < meddleChance()) {
                if (captain == null && trainer != null && unit(game, club, day, "overrule") < overruleShare()) {
                    visit = Visit.OVERRULED;
                    effort = overruledEffort();
                } else {
                    visit = Visit.SOURED;
                    effort = 1;
                    spirits -= sourSpirits();
                }
            }
        }
        return new Day(true, captain, handed, away, scale, respected, member, invited, visit, effort, spirits);
    }

    /** @return the committee man asked to this day's week, or null */
    static CommitteeMember invitedMember(Club club, ClubTraining t, LocalDate day) {
        if (t.getGuest() == null || t.getGuestWeek() == null || club.getCommittee() == null) {
            return null;
        }
        LocalDateTime start = Training.weekStartOf(day.atStartOfDay());
        if (!start.equals(t.getGuestWeek())) {
            return null;
        }
        for (CommitteeMember m : club.getCommittee().getMembers()) {
            if (m != null && t.getGuest().equals(m.getFullName())) {
                return m;
            }
        }
        return null;
    }

    private static CommitteeMember ownAccord(SaveGame game, Club club, LocalDate day) {
        if (club.getCommittee() == null) {
            return null;
        }
        List<CommitteeMember> members = club.getCommittee().getMembers();
        for (int i = 0; i < members.size(); i++) {
            CommitteeMember m = members.get(i);
            if (m != null && unit(game, club, day, "visit" + i) < ownVisit() * (0.5 + (1 - m.getPatience()))) {
                return m;
            }
        }
        return null;
    }

    /** @return true when this man meddles (little patience) */
    public static boolean meddles(CommitteeMember m) {
        return m != null && m.getPatience() < meddlerBelow();
    }

    // ----------------------------------------------------------------------------------------------- the words

    /**
     * @return the day's line for the Training screen ("the captain takes it", "the trainer is away", who came to
     *         watch), or null when nothing out of the common happens
     */
    public static String line(SaveGame game, Club club, LocalDate day, TrainingRules rules) {
        Day d = on(game, club, day, rules);
        if (!d.session()) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        if (d.captainLed()) {
            String name = Training.nameOf(d.captain());
            String why = d.handed() ? "training_lead_handed" : d.away() ? "training_lead_away" : "training_lead_none";
            out.append(LanguageModLoader.format(why, name)).append(' ')
                    .append(LanguageModLoader.getValue(d.respected() ? "training_lead_respected" : "training_lead_resent"));
        }
        if (d.member() != null) {
            if (out.length() > 0) {
                out.append(' ');
            }
            String key = switch (d.visit()) {
            case SOURED -> "training_visit_soured";
            case OVERRULED -> "training_visit_overruled";
            default -> "training_visit_welcome";
            };
            out.append(LanguageModLoader.format(key, d.member().getFullName()));
        }
        return out.length() > 0 ? out.toString() : null;
    }
}
