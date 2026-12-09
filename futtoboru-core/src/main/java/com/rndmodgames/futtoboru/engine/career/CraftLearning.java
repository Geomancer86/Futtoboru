package com.rndmodgames.futtoboru.engine.career;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.cup.CharityCups;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.discipline.DrinkRumours;
import com.rndmodgames.futtoboru.engine.era.Delegate;
import com.rndmodgames.futtoboru.engine.fans.SupportersPetitions;
import com.rndmodgames.futtoboru.engine.inbox.DelegateTrust;
import com.rndmodgames.futtoboru.engine.inbox.DelegateUndo;
import com.rndmodgames.futtoboru.engine.inbox.DelegationCatalog;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.injuries.Treatments;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.morale.UnrestRequests;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.AllianceFounding;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.temporal.GroundCalls;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * CAREER-04a (docs/design/DIFFICULTY.md sections 2.1, 2.2, 2.5; SECRETARY_CAREER.md section 3.3; D66 Q6, D67): the
 * secretary's skills grow only by doing. Five skills: <b>judging</b> (the four {@link StaffJudgement} groups),
 * <b>negotiating</b>, <b>administration</b>, <b>press handling</b> and <b>coaching and tactics</b>, on the 3..23 scale.
 *
 * <p>A <b>deed</b> is real work with a choice in it: a letter with two or more live answers (its kind decides the
 * skill: candidates and trainers teach judging, unrest and signings negotiating, invitations and the desk
 * administration, petitions press), contract talks answered, a statement to a paper, a match played by the side he
 * set out. Its practice is {@code weight x stakes}; a letter whose outcome comes later (a man held his place, the
 * offender kept clean...) teaches half at once and half when {@link DelegateTrust} judges how it turned out. On
 * Mondays the week's practice turns into growth: {@code K x practice x headroom x age x rate}.
 *
 * <p><b>Delegation (D67):</b> a letter he handed over himself teaches him 35%, one answered under a standing desk
 * policy 20% (Normal; the {@code difficulty.json} rows); the staff man who answered learns the rest (at Normal numbers),
 * and the secretary's why line says so. <b>Anti-exploit:</b> a single-answer letter teaches nothing; the k-th deed of a
 * kind in a week counts 1/k, at most {@value #WEEK_MAX}; the same correspondent or man within {@value #REPEAT_DAYS}
 * days counts nothing; a skill learns at most the season cap (+3 on Normal) from 1 July; a delegated answer is counted
 * only after its undo window closes, so an undo teaches nothing; nothing is drawn, so a reload changes nothing.
 *
 * <p><b>AI secretaries</b> (D31) grow by the same formula and caps in an aggregate form at their club's season review
 * ({@link #aiSeason}): the hands-on desk's season under the default preset, scaled by how busy his club is (CAL-CAREER2),
 * not tracked letter by letter. Nothing reads the skills
 * yet (CAREER-04b). All numbers are {@code placeholder} (D30) until CAL-CAREER.
 */
public final class CraftLearning {

    // skill ids
    public static final String PHYSICAL = "physical";
    public static final String TECHNICAL = "technical";
    public static final String MENTAL = "mental";
    public static final String KEEPER = "keeper";
    public static final String NEGOTIATING = "negotiating";
    public static final String ADMINISTRATION = "administration";
    public static final String PRESS = "press";
    public static final String TACTICS = "tactics";
    /** every skill id, in the order shown */
    public static final List<String> SKILLS = List.of(PHYSICAL, TECHNICAL, MENTAL, KEEPER, NEGOTIATING, ADMINISTRATION,
            PRESS, TACTICS);

    // placeholders (D30), DIFFICULTY.md 2.1 and 2.4
    /** growth per point of practice at full headroom (K): about 1.5 points a season for an honest desk */
    static final double K = 0.025;
    static final double W_TRIVIAL = 0.2;
    static final double W_LETTER = 0.5;
    static final double W_MEN = 0.6;
    static final double W_STATEMENT = 0.5;
    static final double W_TALKS = 1.0;
    static final double W_COUNTER = 1.3;
    static final double W_MATCH = 0.3;
    /** at most this many deeds of one kind count in a week */
    static final int WEEK_MAX = 6;
    /** the same matter within this many days counts nothing */
    static final int REPEAT_DAYS = 30;
    /** age at which learning starts to slow, and at which it is halved */
    static final int AGE_SLOW = 35;
    static final int AGE_HALF = 65;
    /** why lines kept per man */
    static final int WHY_KEPT = 6;
    /** an outcome not plain after this many days teaches nothing more */
    static final int OUTCOME_DAYS = 300;
    /**
     * CAL-CAREER2: a hands-on secretary's honest season at a middling club, practice per skill: what the game's desk
     * supply yields by the deed rules above (the CAL-CAREER bot (a): 42 working weeks of council, invitation, ground,
     * signing, unrest, candidates, trainer, discipline, rumour, injury and petition letters, statements, talks and
     * matches, the 1/k week rule applied). An AI secretary works this desk in the aggregate form (D31).
     */
    static final Map<String, Double> HANDS_ON_SEASON = Map.of(PHYSICAL, 17.7, TECHNICAL, 4.2, MENTAL, 14.7, KEEPER, 0.0,
            NEGOTIATING, 52.0, ADMINISTRATION, 52.5, PRESS, 10.5, TACTICS, 11.25);
    /**
     * CAL-CAREER2: the part of {@link #HANDS_ON_SEASON} from the desks the default {@code DeskPreset} hands to a
     * committee man (trial letters, friendly invitations, petitions). An AI secretary runs the default preset, so he
     * learns only the policy share of these (D67), as the player under that preset does.
     */
    static final Map<String, Double> PRESET_DESKS = Map.of(PHYSICAL, 4.2, TECHNICAL, 4.2, MENTAL, 4.2,
            ADMINISTRATION, 12.6, PRESS, 5.5);
    /** CAL-CAREER2 (placeholder, D30): how busy a club's desk is by its standing (letters, men, fixtures) */
    static final double DESK_LEADING = 1.2;
    static final double DESK_MIDDLING = 1.0;
    static final double DESK_SMALL = 0.7;

    static final String DONE = "done";
    static final String AWAIT = "await:";

    /** What a kind of letter teaches: its weight, the skills it trains (shares) and whether an outcome follows. */
    record Kind(String id, double weight, Map<String, Double> skills, boolean outcome) {
    }

    /** One deed: its kind, its matter (the correspondent or man, for the 30-day rule), weight, stakes, skills. */
    public record Deed(String kind, String matter, double weight, double stakes, Map<String, Double> skills) {
    }

    private static final Map<String, Double> JUDGING_OUTFIELD = shares(PHYSICAL, 1, TECHNICAL, 1, MENTAL, 1);
    private static final Map<String, Kind> BY_TYPE = new LinkedHashMap<>();

    static {
        kind(FriendlyArranger.MESSAGE_INVITATION, "invitation", W_TRIVIAL, shares(ADMINISTRATION, 1), false);
        kind(CharityCups.MSG_INVITATION, "invitation", W_TRIVIAL, shares(ADMINISTRATION, 1), false);
        kind(GroundCalls.MSG_CALL, "ground", W_TRIVIAL, shares(ADMINISTRATION, 1), false);
        kind(Delegate.MSG_BRIEF, "council", W_LETTER, shares(ADMINISTRATION, 1), false);
        kind(com.rndmodgames.futtoboru.engine.era.Committee.MSG_INVITE, "council", W_LETTER, shares(ADMINISTRATION, 1),
                false);
        kind(com.rndmodgames.futtoboru.engine.era.Committee.MSG_QUESTION, "council", W_LETTER,
                shares(ADMINISTRATION, 1), false);
        kind(com.rndmodgames.futtoboru.engine.era.Council.FA.msgInvite(), "council", W_LETTER,
                shares(ADMINISTRATION, 1), false);
        kind(com.rndmodgames.futtoboru.engine.era.Council.FA.msgQuestion(), "council", W_LETTER,
                shares(ADMINISTRATION, 1), false);
        kind(com.rndmodgames.futtoboru.engine.era.PenaltyVote.MSG_LETTER, "council", W_LETTER, shares(ADMINISTRATION, 1),
                false);
        kind(ReElectionManager.MSG_CANVASS, "council", W_LETTER, shares(ADMINISTRATION, 1), false);
        kind(ReElectionManager.MSG_APPLY, "council", W_LETTER, shares(ADMINISTRATION, 1), false);
        kind(ReElectionManager.MSG_BALLOT, "council", W_LETTER, shares(ADMINISTRATION, 1), false); // ER66-07
        kind(AllianceFounding.MSG_INVITATION, "council", W_LETTER, shares(ADMINISTRATION, 1), false);
        kind(Poaching.MSG_APPROACH, "approach", W_LETTER, shares(NEGOTIATING, 1), false);
        kind(ContractManager.MESSAGE_SIGNING_PROPOSAL, "signing", W_LETTER, shares(NEGOTIATING, 1), false);
        kind(UnrestRequests.MSG_REQUEST, "unrest", W_LETTER, shares(NEGOTIATING, 1), true);
        kind(DisciplineCases.MSG_CASE, "discipline", W_LETTER, shares(MENTAL, 1), true);
        kind(DrinkRumours.MSG_RUMOUR, "discipline", W_LETTER, shares(MENTAL, 1), false);
        kind(InjuryManager.MSG_INJURY, "injury", W_LETTER, shares(PHYSICAL, 1), false);
        kind(SupportersPetitions.MSG_PETITION, "petition", W_LETTER, shares(PRESS, 1), true);
        kind(TrainerHiring.MSG_APPLICANTS, "trainer", W_MEN, shares(PHYSICAL, 1), true);
        // QOL-DESK: the committee's tabled motion (where he stands) and the reporter's letter (a word to the paper)
        kind(com.rndmodgames.futtoboru.engine.committee.TabledMotions.MSG_TABLED, "council", W_LETTER,
                shares(ADMINISTRATION, 1), false);
        kind(com.rndmodgames.futtoboru.engine.messages.PressLetters.MSG_REPORTER, "press", W_STATEMENT,
                shares(PRESS, 1), false);
    }

    private static final Kind CANDIDATES = new Kind("candidates", W_MEN, JUDGING_OUTFIELD, true);

    private CraftLearning() {
    }

    private static void kind(String type, String id, double weight, Map<String, Double> skills, boolean outcome) {
        BY_TYPE.put(type, new Kind(id, weight, skills, outcome));
    }

    private static Map<String, Double> shares(Object... pairs) {
        Map<String, Double> out = new LinkedHashMap<>();
        double total = 0;
        for (int i = 1; i < pairs.length; i += 2) {
            total += ((Number) pairs[i]).doubleValue();
        }
        for (int i = 0; i < pairs.length; i += 2) {
            out.put((String) pairs[i], ((Number) pairs[i + 1]).doubleValue() / total);
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the skills

    /** @return a man's level in a skill (3..23), or -1 when he has no judgement for a judging skill */
    public static int level(Person man, String skill) {
        if (man == null) {
            return -1;
        }
        if (StaffJudgement.GROUPS.contains(skill)) {
            return man.getJudgement() != null ? man.getJudgement().get(skill) : -1;
        }
        SecretaryCraft c = man.getCraft() != null ? man.getCraft() : new SecretaryCraft();
        return switch (skill) {
        case NEGOTIATING -> c.getNegotiating();
        case ADMINISTRATION -> c.getAdministration();
        case PRESS -> c.getPress();
        case TACTICS -> c.getTactics();
        default -> -1;
        };
    }

    static void setLevel(Person man, String skill, int value) {
        int v = Math.max(StaffJudgement.MIN, Math.min(StaffJudgement.MAX, value));
        if (StaffJudgement.GROUPS.contains(skill)) {
            if (man.getJudgement() != null) {
                man.getJudgement().set(skill, v);
            }
            return;
        }
        SecretaryCraft c = man.craft();
        switch (skill) {
        case NEGOTIATING -> c.setNegotiating(v);
        case ADMINISTRATION -> c.setAdministration(v);
        case PRESS -> c.setPress(v);
        case TACTICS -> c.setTactics(v);
        default -> {
            // unknown skill
        }
        }
    }

    /** the last points come slowly: (23 - level) / 15, within 0..1 */
    static double headroom(int level) {
        return Math.max(0, Math.min(1, (StaffJudgement.MAX - level) / 15.0));
    }

    /** 1 to 35, falling evenly to 0.5 at 65 and after (a man of 60 learns slower) */
    static double ageFactor(Person man, LocalDate day) {
        if (man == null || man.getBirthDate() == null || day == null) {
            return 1;
        }
        long age = ChronoUnit.YEARS.between(man.getBirthDate().toLocalDate(), day);
        if (age <= AGE_SLOW) {
            return 1;
        }
        return Math.max(0.5, 1 - 0.5 * (age - AGE_SLOW) / (double) (AGE_HALF - AGE_SLOW));
    }

    /** the season a day counts in for the cap: from 1 July */
    static int seasonOf(LocalDate day) {
        return SeasonWindow.yearOf(day, java.time.Month.JULY); // ARG-PLAY-2
    }

    // ------------------------------------------------------------------------------------------------ deeds

    /**
     * Counts one deed for a man: nothing when it repeats a matter of the last {@value #REPEAT_DAYS} days or is past
     * {@value #WEEK_MAX} of its kind this week; else {@code weight x stakes / k} (the k-th of its kind this week), times
     * his {@code share} and half when its outcome is still to come, joins his practice of the week.
     *
     * @return the practice counted (0 when nothing)
     */
    public static double note(Person man, Deed deed, double share, boolean half, LocalDate day) {
        if (man == null || deed == null || day == null || deed.weight() <= 0 || share <= 0 || deed.skills() == null
                || deed.skills().isEmpty()) {
            return 0;
        }
        SecretaryCraft c = man.craft();
        prune(c, day);
        int sameKind = 0;
        LocalDate monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (String d : c.getDeeds()) {
            String[] f = d.split("\\|", -1);
            if (f.length < 3) {
                continue;
            }
            if (deed.matter() != null && deed.matter().equals(f[2])) {
                return 0; // the same correspondent or man within 30 days
            }
            if (deed.kind().equals(f[1]) && !LocalDate.parse(f[0]).isBefore(monday)) {
                sameKind++;
            }
        }
        int k = sameKind + 1;
        if (k > WEEK_MAX) {
            return 0;
        }
        c.getDeeds().add(day + "|" + deed.kind() + "|" + (deed.matter() != null ? deed.matter() : ""));
        double practice = deed.weight() * deed.stakes() / k * share * (half ? 0.5 : 1);
        add(c, deed.skills(), practice, deed.kind());
        return practice;
    }

    /** adds practice to the skills of a deed (shares), remembering the kind that taught them */
    static void add(SecretaryCraft c, Map<String, Double> skills, double practice, String kind) {
        if (practice <= 0) {
            return;
        }
        for (Map.Entry<String, Double> e : skills.entrySet()) {
            c.getPractice().merge(e.getKey(), practice * e.getValue(), Double::sum);
            if (kind != null) {
                c.getLastKind().put(e.getKey(), kind);
            }
        }
    }

    private static void prune(SecretaryCraft c, LocalDate day) {
        LocalDate oldest = day.minusDays(REPEAT_DAYS);
        for (Iterator<String> it = c.getDeeds().iterator(); it.hasNext();) {
            String d = it.next();
            int bar = d.indexOf('|');
            if (bar <= 0 || LocalDate.parse(d.substring(0, bar)).isBefore(oldest)) {
                it.remove();
            }
        }
    }

    static void why(Person man, String spec) {
        List<String> why = man.craft().getWhy();
        why.add(spec);
        while (why.size() > WHY_KEPT) {
            why.remove(0);
        }
    }

    /** @return the last why lines of a man, newest first (WhyLine specs) */
    public static List<String> whyLines(Person man, int max) {
        List<String> out = new ArrayList<>();
        if (man == null || man.getCraft() == null) {
            return out;
        }
        List<String> why = man.getCraft().getWhy();
        for (int i = why.size() - 1; i >= 0 && out.size() < max; i--) {
            out.add(why.get(i));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ growth

    /**
     * Turns a man's practice into growth: {@code K x practice x headroom x age x rate} joins the part of a point he
     * has; each whole point raises the skill, up to the season cap. The practice is spent.
     */
    public static void grow(Person man, CraftRates rates, LocalDate day) {
        grow(man, rates, day, null);
    }

    /**
     * As {@link #grow(Person, CraftRates, LocalDate)} with the staff school (CAREER-04c): a skill's growth is also
     * multiplied by its {@link StaffSchool.Effect}, and a point gained under it leaves a why line naming the mentor.
     */
    public static void grow(Person man, CraftRates rates, LocalDate day, Map<String, StaffSchool.Effect> school) {
        if (man == null || man.getCraft() == null || man.getCraft().getPractice().isEmpty() || day == null) {
            return;
        }
        SecretaryCraft c = man.getCraft();
        int season = seasonOf(day);
        if (c.getSeason() == null || c.getSeason() != season) {
            c.getSeasonGain().clear();
            c.setSeason(season);
        }
        double age = ageFactor(man, day);
        for (Map.Entry<String, Double> e : new ArrayList<>(c.getPractice().entrySet())) {
            String skill = e.getKey();
            int level = level(man, skill);
            if (level < 0) {
                continue;
            }
            double progress = c.getProgress().getOrDefault(skill, 0.0)
                    + K * e.getValue() * headroom(level) * age * rates.rate() * com.rndmodgames.futtoboru.system.newgame.RpgPicks.growthFactor(man, skill)
                    * StaffSchool.multiplier(school, skill)
                    * c.relearnFactor(skill); // SUCC-02: points lost at a succession come back faster
            int gained = c.getSeasonGain().getOrDefault(skill, 0);
            while (progress >= 1) {
                if (level >= StaffJudgement.MAX) {
                    progress = 0;
                    break;
                }
                if (gained >= rates.seasonCap()) {
                    if (c.getProgress().getOrDefault(skill, 0.0) < 1) {
                        why(man, WhyLine.of("craft_why_cap", WhyLine.word(skillKey(skill))));
                    }
                    progress = 1; // he has learned what a season can teach: one point waits for the next season, the rest is lost
                    break;
                }
                level++;
                gained++;
                progress -= 1;
                setLevel(man, skill, level);
                c.spendRelearn(skill);
                String kind = c.getLastKind().get(skill);
                why(man, WhyLine.of("craft_why_grew", WhyLine.word(skillKey(skill)), WhyLine.word(wordKey(level)),
                        WhyLine.word(kind != null ? "craft_kind_" + kind : "craft_kind_work")));
                StaffSchool.Effect taught = school != null ? school.get(skill) : null;
                if (taught != null && taught.percent() > 0) {
                    why(man, WhyLine.of("craft_why_school_" + taught.kind(), taught.name(), "" + taught.percent(),
                            WhyLine.word("craft_trait_" + skill)));
                }
                Log.info(Log.ENGINE_GAME, "CraftLearning", man.getName() + " " + man.getLastname() + ": " + skill
                        + " to " + level);
            }
            c.getProgress().put(skill, progress);
            c.getSeasonGain().put(skill, gained);
        }
        c.getPractice().clear();
    }

    // ------------------------------------------------------------------------------------------------ the day step

    /**
     * The day step (after the delegates answered and their answers were judged): the player's answered letters become
     * deeds, outcomes now plain pay their second half, the side's matches count, and on Mondays every man's practice
     * turns into growth.
     */
    public static void daily(SaveGame game, LocalDate today) {
        daily(game, today, null);
    }

    /** As {@link #daily(SaveGame, LocalDate)}; a level the player's man crosses on Monday gets an inbox line (SUCC-17). */
    public static void daily(SaveGame game, LocalDate today, MessageManager messages) {
        if (game == null || today == null) {
            return;
        }
        Club club = game.getCurrentClub();
        if (club != null && game.getOwner() != null && game.getAllMessages() != null) {
            for (Message m : new ArrayList<>(game.getAllMessages())) {
                letter(game, club, m, today);
            }
        }
        if (club != null && game.getOwner() != null) {
            matches(game, club, today);
        }
        StaffSchool.refresh(game, today); // CAREER-04c: who has been at the club long enough to teach
        CareerLanguages.monthly(game, today); // CAREER-11: living abroad teaches the language
        if (today.getDayOfWeek() == DayOfWeek.MONDAY) {
            weekly(game, today, messages);
            CareerLanguages.weekly(game, today); // CAREER-11: evening classes
        }
    }

    /** Mondays: every man with practice grows by it (the player's man by his level's numbers, all others Normal). */
    public static void weekly(SaveGame game, LocalDate today) {
        weekly(game, today, null);
    }

    /** As {@link #weekly(SaveGame, LocalDate)}, announcing the player's man's level-ups (SUCC-17; AI men silently). */
    public static void weekly(SaveGame game, LocalDate today, MessageManager messages) {
        if (game == null || game.getAllPersons() == null) {
            return;
        }
        CraftRates normal = CraftRates.normal();
        Map<String, StaffSchool.Effect> school = null; // CAREER-04c: the player's club's school, only for his own man
        for (Person p : game.getAllPersons()) {
            if (p != null && p.getCraft() != null && !p.getCraft().getPractice().isEmpty()) {
                boolean mine = p == game.getOwner();
                if (mine && school == null) {
                    school = StaffSchool.forPlayer(game, today);
                }
                Map<String, Integer> before = mine ? CareerLevels.snapshot(p) : null;
                grow(p, mine ? CraftRates.forMan(game, p) : normal, today, mine ? school : null);
                if (mine) {
                    CareerLevels.announce(game, p, CareerLevels.since(before, p), messages);
                }
            }
        }
    }

    /** one letter of the player's desk: a new deed, or the second half of one whose outcome is now plain */
    static void letter(SaveGame game, Club club, Message m, LocalDate today) {
        if (m == null || Boolean.TRUE.equals(m.getIsDeleted())) {
            return;
        }
        String note = m.getCraftNote();
        if (DONE.equals(note)) {
            return;
        }
        if (note != null && note.startsWith(AWAIT)) {
            outcome(game, club, m, today);
            return;
        }
        Long owner = InboxDelegate.ownerClubOf(game, m);
        if (owner != null && !owner.equals(club.getId())) {
            return; // another club's desk
        }
        if (m.wasDelegated()) {
            if (m.getHandledOn() == null
                    || !today.isAfter(m.getHandledOn().toLocalDate().plusDays(DelegateUndo.WINDOW_DAYS))) {
                return; // still inside the undo window: an answer taken back teaches nothing
            }
            if (ChronoUnit.DAYS.between(m.getHandledOn().toLocalDate(), today) > REPEAT_DAYS) {
                m.setCraftNote(DONE); // an older save's answers: not counted now
                return;
            }
            answered(game, club, m, today, true);
        } else if (Boolean.TRUE.equals(m.getNeedsReply()) && kindOf(game, m) != null && m.getMessageTime() != null
                && ChronoUnit.DAYS.between(m.getMessageTime().toLocalDate(), today) <= REPEAT_DAYS
                && ReplyMarks.answered(game, m)) {
            answered(game, club, m, today, false);
        }
    }

    /** @return what kind of deed a letter is, or null when it has no choice in it (a single answer, a notice) */
    static Kind kindOf(SaveGame game, Message m) {
        String type = m.getMessageType() != null ? m.getMessageType() : "";
        if (ReplyMarks.isCandidateLetter(type)) {
            return CANDIDATES;
        }
        Kind k = BY_TYPE.get(type);
        if (k != null && InjuryManager.MSG_INJURY.equals(type) && Treatments.ofLetter(game, m).isEmpty()) {
            return null; // an injury notice with no treatment to choose
        }
        if (k != null && lapsedUnanswered(game, m)) {
            return null; // QOL-DESK: a motion voted without him, a reporter left to print "declined": no deed
        }
        if (k == null && m.wasDelegated()) {
            DataRecord rule = DelegationCatalog.ruleFor(m);
            if (rule != null && "recruitment".equals(DelegationCatalog.idOf(rule))) {
                return CANDIDATES;
            }
        }
        return k;
    }

    /** QOL-DESK: true for a tabled motion voted in his absence or a reporter's letter that lapsed */
    static boolean lapsedUnanswered(SaveGame game, Message m) {
        String type = m.getMessageType();
        if (com.rndmodgames.futtoboru.engine.committee.TabledMotions.MSG_TABLED.equals(type)) {
            com.rndmodgames.futtoboru.data.CommitteeMotion minute =
                    com.rndmodgames.futtoboru.engine.committee.TabledMotions.minuteOf(game, m);
            return minute != null && com.rndmodgames.futtoboru.engine.committee.TabledMotions.Stance.ABSENT.name()
                    .equals(minute.getStance());
        }
        if (com.rndmodgames.futtoboru.engine.messages.PressLetters.MSG_REPORTER.equals(type)) {
            Club club = com.rndmodgames.futtoboru.engine.messages.PressLetters.ofLetter(game, m);
            com.rndmodgames.futtoboru.data.PressBook book = club != null && club.getCommittee() != null
                    ? club.getCommittee().getPress() : null;
            return book != null && m.getId() != null && m.getId().equals(book.getReporterLetter())
                    && com.rndmodgames.futtoboru.engine.messages.PressLetters.LAPSED.equals(book.getReporterAnswer());
        }
        return false;
    }

    /** a letter answered (by him, or by a delegate whose undo window has closed) becomes a deed */
    static void answered(SaveGame game, Club club, Message m, LocalDate today, boolean delegated) {
        Kind kind = kindOf(game, m);
        if (kind == null || (delegated && m.getHandledWeighed() != null && m.getHandledWeighed().size() < 2)) {
            m.setCraftNote(DONE); // no choice, no learning
            return;
        }
        Person secretary = game.getOwner();
        Deed deed = new Deed("letter_" + kind.id(), matterOf(m), kind.weight(), stakes(m.getPriority()), kind.skills());
        double share = 1;
        Person delegate = null;
        double delegateShare = 0;
        if (delegated) {
            CraftRates mine = CraftRates.forMan(game, secretary);
            CraftRates normal = CraftRates.normal();
            share = m.wasByPolicy() ? mine.policyShare() : mine.handShare();
            delegateShare = 1 - (m.wasByPolicy() ? normal.policyShare() : normal.handShare());
            delegate = personById(game, m.getHandledByPersonId());
        }
        double mineNow = note(secretary, deed, share, kind.outcome(), today);
        double theirsNow = delegate != null && delegate != secretary
                ? note(delegate, deed, delegateShare, kind.outcome(), today) : 0;
        if (delegated && mineNow > 0) {
            why(secretary, WhyLine.of(m.wasByPolicy() ? "craft_why_policy" : "craft_why_hand", delegateName(m, delegate),
                    m.getTitle() != null ? m.getTitle() : "", WhyLine.word(shareWord(share))));
            double normalShare = m.wasByPolicy() ? CraftRates.normal().policyShare() : CraftRates.normal().handShare();
            if (share != normalShare) { // DIFF-02: say so when the level moved the share
                why(secretary, WhyLine.of(share > normalShare ? "diff_why_learn_delegated_up"
                        : "diff_why_learn_delegated_down",
                        WhyLine.word(com.rndmodgames.futtoboru.system.newgame.DifficultyOptions.level(game).labelKey())));
            }
        }
        if (kind.outcome() && (mineNow > 0 || theirsNow > 0)) {
            m.setCraftNote(AWAIT + mineNow + ":" + theirsNow);
            if (!delegated) {
                // what DelegateTrust judges his own answer by: the day, and the men he took
                m.setHandledOn(today.atStartOfDay());
                m.setHandledMen(menTaken(game, m));
            }
        } else {
            m.setCraftNote(DONE);
        }
    }

    /** the second half of a deed, paid when its outcome is plain (good or poor alike: one learns from a mistake) */
    static void outcome(SaveGame game, Club club, Message m, LocalDate today) {
        String verdict = m.wasDelegated() ? m.getHandledVerdict() : DelegateTrust.judgeAnswer(game, club, m, today);
        boolean late = m.getHandledOn() == null
                || ChronoUnit.DAYS.between(m.getHandledOn().toLocalDate(), today) > OUTCOME_DAYS;
        if (verdict == null && !late) {
            return;
        }
        String[] f = m.getCraftNote().substring(AWAIT.length()).split(":");
        Kind kind = kindOf(game, m);
        if (DelegateTrust.telling(verdict) && kind != null && f.length == 2) {
            double mine = parse(f[0]);
            double theirs = parse(f[1]);
            String kindId = "letter_" + kind.id();
            if (game.getOwner() != null) {
                add(game.getOwner().craft(), kind.skills(), mine, kindId);
            }
            Person delegate = m.wasDelegated() ? personById(game, m.getHandledByPersonId()) : null;
            if (delegate != null && delegate != game.getOwner()) {
                add(delegate.craft(), kind.skills(), theirs, kindId);
            }
        }
        m.setCraftNote(DONE);
        if (!m.wasDelegated()) {
            m.setHandledOn(null); // his own answer: the delegation fields go back to empty
            m.setHandledMen(null);
        }
    }

    /** CAREER-04a: an answer taken back ({@link DelegateUndo}) teaches nothing: whatever was noted of it is dropped */
    public static void forget(Message letter) {
        if (letter != null) {
            letter.setCraftNote(null);
            letter.setHandledByPolicy(null);
        }
    }

    /** the side's matches of the last week, each a deed of coaching and tactics (he set the side out) */
    static void matches(SaveGame game, Club club, LocalDate today) {
        if (club.getPlayedMatches() == null) {
            return;
        }
        for (Match match : new ArrayList<>(club.getPlayedMatches())) {
            if (match == null || match.getId() == null || !Boolean.TRUE.equals(match.getIsPlayed())
                    || match.getMatchDateTime() == null) {
                continue;
            }
            LocalDate on = match.getMatchDateTime().toLocalDate();
            if (on.isAfter(today) || on.isBefore(today.minusDays(7))) {
                continue;
            }
            boolean friendly = Integer.valueOf(Match.FRIENDLY_MATCH).equals(match.getMatchType());
            note(game.getOwner(), new Deed("match", "match:" + match.getId(), W_MATCH, friendly ? 0.5 : 1.0,
                    Map.of(TACTICS, 1.0)), 1, false, on);
        }
    }

    /**
     * Contract talks answered (the terms he set, and the man's yes or no): a deed of negotiating, more for terms sent
     * again after a refusal and for a better man. Called for the player's own club only.
     */
    public static double talks(SaveGame game, Player man, int offers, LocalDate today) {
        if (game == null || game.getOwner() == null || man == null || man.getId() == null) {
            return 0;
        }
        double stakes = 0.5 + ContractTerms.ability(man);
        return note(game.getOwner(), new Deed("talks", "man:" + man.getId(), offers >= 2 ? W_COUNTER : W_TALKS,
                stakes, Map.of(NEGOTIATING, 1.0)), 1, false, today);
    }

    /** A statement to a paper (one of several he could give): a deed of press handling. The player's own man. */
    public static double statement(SaveGame game, String paperId, LocalDate today) {
        if (game == null || game.getOwner() == null) {
            return 0;
        }
        return note(game.getOwner(), new Deed("statement", "paper:" + paperId, W_STATEMENT, 1.0,
                Map.of(PRESS, 1.0)), 1, false, today);
    }

    /**
     * D31, the aggregate form: an AI secretary's season of work grows him by the same formula, Normal numbers and caps,
     * at his club's season review. Not the player's man.
     */
    public static void aiSeason(SaveGame game, Person secretary, LocalDate day) {
        aiSeason(game, secretary, null, day);
    }

    /**
     * As above, at his club (CAL-CAREER2): his season's practice is {@link #aiPractice} for the club's standing, and
     * the club's staff school (CAREER-04c, D31) teaches him at Normal numbers, all mentors settled.
     */
    public static void aiSeason(SaveGame game, Person secretary, Club club, LocalDate day) {
        if (secretary == null || day == null || (game != null && secretary == game.getOwner())) {
            return;
        }
        String standing = club != null ? com.rndmodgames.futtoboru.engine.committee.CommitteeManager.standingOf(game, club)
                : "middling";
        aiSeason(secretary, standing, StaffSchool.forAi(game, club, secretary), day);
    }

    /** the aggregate step itself: a standing's season of practice, then growth under the given school */
    static void aiSeason(Person secretary, String standing, Map<String, StaffSchool.Effect> school, LocalDate day) {
        if (secretary == null || day == null) {
            return;
        }
        CraftRates normal = CraftRates.normal();
        SecretaryCraft c = secretary.craft();
        String kind = "season_" + standingWord(standing);
        for (Map.Entry<String, Double> e : aiPractice(standing, normal).entrySet()) {
            if (level(secretary, e.getKey()) >= 0 && e.getValue() > 0) {
                c.getPractice().merge(e.getKey(), e.getValue(), Double::sum);
                c.getLastKind().put(e.getKey(), kind);
            }
        }
        grow(secretary, normal, day, school);
    }

    /**
     * CAL-CAREER2: an AI secretary's season of practice per skill, on the player's rules: the hands-on desk of
     * {@link #HANDS_ON_SEASON}, less what the default desk preset hands over (he keeps the policy share of it), times how
     * busy his club's desk is ({@link #DESK_LEADING}, {@link #DESK_MIDDLING}, {@link #DESK_SMALL}). A leading club's man
     * sees more letters, men and matches than a village club's; none sees more than a hands-on player at his club.
     *
     * @param standing the club's standing ({@code leading}, {@code middling}, {@code small}; anything else is small)
     */
    static Map<String, Double> aiPractice(String standing, CraftRates rates) {
        double busy = deskFactor(standing);
        double kept = rates != null ? rates.policyShare() : CraftRates.FALLBACK.policyShare();
        Map<String, Double> out = new LinkedHashMap<>();
        for (String skill : SKILLS) {
            double handed = PRESET_DESKS.getOrDefault(skill, 0.0);
            out.put(skill, busy * (HANDS_ON_SEASON.getOrDefault(skill, 0.0) - handed * (1 - kept)));
        }
        return out;
    }

    /** @return how busy a club's desk is by its standing (placeholder, D30) */
    static double deskFactor(String standing) {
        return switch (standingWord(standing)) {
        case "leading" -> DESK_LEADING;
        case "middling" -> DESK_MIDDLING;
        default -> DESK_SMALL;
        };
    }

    private static String standingWord(String standing) {
        return "leading".equals(standing) || "middling".equals(standing) ? standing : "small";
    }

    // ------------------------------------------------------------------------------------------------ words

    /** @return the language key of a skill's name */
    public static String skillKey(String skill) {
        return "craft_skill_" + skill;
    }

    /** @return the language key of a level's word: green, learning, able, practised, a master of it */
    public static String wordKey(int level) {
        return "craft_word_" + band(level);
    }

    /** the five words cut at 7, 11, 15, 19 (DIFFICULTY.md section 2) */
    static int band(int level) {
        return level >= 19 ? 5 : level >= 15 ? 4 : level >= 11 ? 3 : level >= 7 ? 2 : 1;
    }

    static String shareWord(double share) {
        return share >= 0.95 ? "craft_share_all" : share >= 0.3 ? "craft_share_third"
                : share >= 0.15 ? "craft_share_fifth" : "craft_share_tenth";
    }

    // ------------------------------------------------------------------------------------------------ lookups

    /** the correspondent or the man of a letter (the 30-day rule), else the letter itself */
    static String matterOf(Message m) {
        if (m.getRemitent() != null && m.getRemitent().getId() != null) {
            return "p" + m.getRemitent().getId();
        }
        if (m.getActionData() instanceof Number n) {
            return (m.getMessageType() != null ? m.getMessageType().toLowerCase(Locale.ROOT) : "letter") + ":" + n;
        }
        return "letter:" + m.getId();
    }

    /** a matter worth little teaches half, an urgent one half again as much */
    static double stakes(MessagePriority p) {
        if (p == MessagePriority.URGENT) {
            return 1.5;
        }
        return p == MessagePriority.LOW ? 0.5 : 1.0;
    }

    private static List<Long> menTaken(SaveGame game, Message m) {
        if (!ReplyMarks.isCandidateLetter(m.getMessageType() != null ? m.getMessageType() : "")) {
            return null;
        }
        List<Long> men = new ArrayList<>();
        for (ShortlistEntry e : Shortlists.ofLetter(game, m.getId())) {
            if (ShortlistEntry.LISTED.equals(e.getStatus()) && e.getPlayer() != null) {
                men.add(e.getPlayer());
            }
        }
        return men.isEmpty() ? null : men;
    }

    private static String delegateName(Message m, Person delegate) {
        if (delegate != null) {
            String name = ((delegate.getName() != null ? delegate.getName() : "") + " "
                    + (delegate.getLastname() != null ? delegate.getLastname() : "")).trim();
            if (!name.isEmpty()) {
                return name;
            }
        }
        return WhyLine.word("craft_role_" + (m.getHandledByRole() != null ? m.getHandledByRole() : "committee"));
    }

    private static Person personById(SaveGame game, Long id) {
        if (id == null || game.getAllPersons() == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    private static double parse(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
