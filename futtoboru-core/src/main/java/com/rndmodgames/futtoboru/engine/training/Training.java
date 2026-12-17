package com.rndmodgames.futtoboru.engine.training;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.SpecialTrainingWeek;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.discipline.Temperament;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.injuries.Constitution;
import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.morale.SpiritsWords;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.MakeupKnown;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.team.MatchFitness;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-09: every club's week of training (D31: AI clubs the same path, to their era's plan). Each day, for every club:
 * <ul>
 * <li>Mondays close last week's report (kept {@code history-weeks}) and open a new one;</li>
 * <li>an AI club may book a special week away before a cup tie it can afford (era plan {@code cupWeek});</li>
 * <li>every man loses {@code condition-decay}; a fit man gains from the day's session (its condition x the
 * intensity x the trainer's scale x what he lacks of 100 / 100), from a rest day (Sunday always; no session on a
 * match day), or from a week away (its boost spread over its days);</li>
 * <li>each fit man may be hurt at training (the session's injury chance x the intensity; a week away its own),
 * {@code fork("training-day:<club>:<day>")}, one draw per fit man in squad order.</li>
 * </ul>
 * The attribute drift is shifted by {@link #driftFor} in the engine's daily attribute step; a match costs every man
 * on the sheets {@code condition-match} ({@link #afterMatch}); the instant result reads {@link #sideFactor}; the
 * trainer shortens a man's days out a little ({@link #recoveryDays}, G-02).
 */
public final class Training {

    public static final String MSG_TRAINING_INJURY = "TRAINING_INJURY";
    public static final String MSG_TRAINER_NOTE = "TRAINER_NOTE";
    public static final String MSG_TRAINING_SPREE = "TRAINING_SPREE";
    public static final String MSG_TRAINING_FULL = "TRAINING_FULL";
    /** Bundle key prefix of the template ids (keys in all four bundles, checked by TrainingTemplateTests). */
    private static final String TEMPLATE_NAME = "training_template_";
    private static final String METHOD_KIND = "training_method_kind_";
    /** DEPTH-INDIV: bundle key prefix of a training note's work ("his dribbling") */
    private static final String NOTES_AT = "training_notes_at_";
    private static final String STALE = "stale";
    private static final String METHOD_NAME = "training_method_";
    private static final String METHOD_WHY = "training_method_why_";
    public static final String ERA_WEEK = "era-week";
    public static final String CUP_WEEK = "cup-week";
    public static final String RECOVERY = "recovery";
    public static final String PRE_SEASON = "pre-season";
    public static final int SKILL_MIN = StaffJudgement.MIN;
    public static final int SKILL_SPAN = StaffJudgement.MAX - StaffJudgement.MIN;

    /** What a booking of a special week came to. */
    public enum Booking {
        BOOKED, UNKNOWN, NO_TIE, ALREADY, TOO_LATE, NO_MONEY,
        /** TR-4b: the house is full; a letter says so */
        FULL,
        /** TR-4b: above the cost band the committee voted it down */
        LOST
    }

    private Training() {
    }

    // ---------------------------------------------------------------------------------------------------- plan

    /** @return the club's training, created on first use */
    public static ClubTraining of(Club club) {
        if (club.getTraining() == null) {
            club.setTraining(new ClubTraining());
        }
        return club.getTraining();
    }

    /** @return the week's activities Monday to Saturday: the player's own plan, else the era plan of that year */
    public static List<String> planDays(Club club, int year, TrainingRules rules) {
        ClubTraining t = club.getTraining();
        if (t != null && t.isChosen()) {
            return new ArrayList<>(t.getDays());
        }
        return new ArrayList<>(rules.planFor(year).days());
    }

    /** @return the week's intensity id: the player's own, else the era plan's */
    public static String intensityOf(Club club, int year, TrainingRules rules) {
        ClubTraining t = club.getTraining();
        if (t != null && t.isChosen() && t.getIntensity() != null) {
            return t.getIntensity();
        }
        return rules.planFor(year).intensity();
    }

    /** The player sets his club's week (six activity ids, Monday first) and intensity. */
    public static void setPlan(Club club, List<String> days, String intensity) {
        if (days == null || days.size() != ClubTraining.DAYS) {
            throw new IllegalArgumentException("a plan has " + ClubTraining.DAYS + " days");
        }
        ClubTraining t = of(club);
        t.setDays(days);
        t.setIntensity(intensity);
        t.setChosen(true);
        t.setSettled(true);
        t.setTrainerWeek(false); // SHEET-ECS: a week the secretary sets is his
        t.setTemplate(null);
        t.setGrid(null); // TR-2: a plan of single sessions; the grid adds its afternoons after (TrainingGrids.setGrid)
        t.setWeekGrid(null, null);
        if (t.getCurrent() != null) {
            t.getCurrent().setTemplate(null);
        }
    }

    /**
     * TR-2t: sets the week from a plan template in one press (the era week hands it back to the trainer). The
     * running week's report and the next Monday note carry the template.
     *
     * @return false when there is no such template
     */
    public static boolean applyTemplate(Club club, String id, TrainingRules rules) {
        TrainingRules.Template tpl = rules.template(id);
        if (tpl == null) {
            return false;
        }
        if (ERA_WEEK.equals(id)) {
            useEraPlan(club);
        } else {
            setPlan(club, tpl.days(), tpl.intensity());
        }
        ClubTraining t = of(club);
        t.setTemplate(id);
        if (t.getCurrent() != null) {
            t.getCurrent().setTemplate(id);
        }
        return true;
    }

    /**
     * TR-2t: the template an AI club trains to on that day: pre-season by date, a cup week when a cup tie is
     * near, recovery when the men are worn, else the era week.
     */
    public static String aiTemplate(Club club, LocalDate day, TrainingRules rules) {
        for (TrainingRules.Template tpl : rules.templates()) {
            if (tpl.aiMonth(day.getMonthValue()) && !inSeason(club, day)) { // ARG68-18: not in the middle of its own season
                return tpl.id();
            }
        }
        if (rules.template(CUP_WEEK) != null && nextCupTie(club, day, (int) rules.value("week-window-days")) != null) {
            return CUP_WEEK;
        }
        // TR-6a: the club's profile moves the line between work and rest (none drawn: the plain rule)
        String profile = TrainingProfiles.of(club);
        double condition = meanCondition(club, rules);
        double fatigue = Fatigue.mean(club);
        double pivot = rules.value("condition-pivot");
        boolean hasRecovery = rules.template(RECOVERY) != null;
        boolean plainRecover = hasRecovery && (condition < pivot || fatigue >= Fatigue.aiRecover()); // TR-3a: worn men are rested like jaded ones
        String base = plainRecover ? RECOVERY : ERA_WEEK;
        return TrainingProfiles.template(profile, base, condition, fatigue, pivot, day, hasRecovery,
                rules.template(CUP_WEEK) != null && nextCupTie(club, day, 7) != null); // R88-04: only with a tie in the week
    }

    /** ARG68-18 (placeholder, D30): days back in which a League match played means the club is in the middle of its season */
    static final int IN_SEASON_DAYS = 21;

    /**
     * ARG68-18: true when the club played a League match in the {@value #IN_SEASON_DAYS} days before {@code day}: its
     * season is running, whatever the northern calendar's months say (a southern club's July is mid-season).
     */
    static boolean inSeason(Club club, LocalDate day) {
        if (club == null || day == null || club.getPlayedMatches() == null) {
            return false;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchType() != null
                    && m.getMatchType() == Match.LEAGUE_MATCH && !m.isTestMatch() && m.getMatchDateTime() != null) {
                LocalDate d = m.getMatchDateTime().toLocalDate();
                if (!d.isAfter(day) && d.isAfter(day.minusDays(IN_SEASON_DAYS))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The player hands the week back to the trainer's era plan. */
    public static void useEraPlan(Club club) {
        ClubTraining t = of(club);
        t.setChosen(false);
        t.setSettled(true); // handing the week to the trainer settles it too (playtest 4 Dec, bug 5)
        t.setTrainerWeek(false); // SHEET-ECS: his choice
        t.setDays(null);
        t.setIntensity(null);
        t.setGrid(null);
        t.setWeekGrid(null, null);
    }

    /** @return the special week away covering that day, or null */
    public static SpecialTrainingWeek weekOn(Club club, LocalDate day) {
        ClubTraining t = club.getTraining();
        if (t == null) {
            return null;
        }
        for (SpecialTrainingWeek w : t.getWeeks()) {
            if (w.covers(day)) {
                return w;
            }
        }
        return null;
    }

    /** @return true when the club has a match that day (no session then) */
    public static boolean hasMatchOn(Club club, LocalDate day) {
        if (club.getScheduledMatches() == null) {
            return false;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                    && m.getMatchDateTime().toLocalDate().equals(day) && in(m, club)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the activity id of the club's session that day ({@link TrainingRules#REST_DAY} on Sundays), or null on a
     *         match day or a day of a week away
     */
    public static String sessionOn(Club club, LocalDate day, TrainingRules rules) {
        if (weekOn(club, day) != null || hasMatchOn(club, day)) {
            return null;
        }
        if (day.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return TrainingRules.REST_DAY;
        }
        return TrainingGrids.gridOn(club, day, rules).am(day.getDayOfWeek().getValue() - 1); // TR-2: the morning
    }

    // --------------------------------------------------------------------------------------- condition, trainer

    /** @return the man's condition 0..100 (the start value before training first counted it) */
    public static double conditionOf(Player p, TrainingRules rules) {
        return p.getCondition() != null ? p.getCondition() : rules.value("condition-start");
    }

    static void setCondition(Player p, double c) {
        double clamped = Math.max(0, Math.min(100, c));
        p.setCondition(Math.round(clamped * 100) / 100.0);
    }

    /** @return the club's squad mean condition (the start value for an empty squad) */
    public static double meanCondition(Club club, TrainingRules rules) {
        double sum = 0;
        int n = 0;
        for (Player p : club.getPlayers()) {
            if (p != null) {
                sum += conditionOf(p, rules);
                n++;
            }
        }
        return n > 0 ? sum / n : rules.value("condition-start");
    }

    /**
     * The instant result: a side's strength x (1 + weight x (mean condition of the men on the field - pivot) / 100),
     * only below the pivot (at or above it the side is unchanged); 1 with nobody on the field.
     */
    public static double sideFactor(List<Player> onField, TrainingRules rules) {
        if (onField == null || onField.isEmpty()) {
            return 1.0;
        }
        double sum = 0;
        for (Player p : onField) {
            sum += conditionOf(p, rules);
        }
        double mean = sum / onField.size();
        return 1.0 + rules.value("condition-result-weight") * Math.min(0, mean - rules.value("condition-pivot")) / 100.0;
    }

    /** @return true when the mean condition of these men is below {@code condition-pivot} (the Match Preview warns) */
    public static boolean isJaded(List<Player> men, TrainingRules rules) {
        if (men == null || men.isEmpty()) {
            return false;
        }
        double sum = 0;
        for (Player p : men) {
            sum += conditionOf(p, rules);
        }
        return sum / men.size() < rules.value("condition-pivot");
    }

    /** @return the trainer's judging skill for that kind of work (physical or technical), or -1 without a trainer */
    public static int trainerSkill(SaveGame game, Club club, String group) {
        Person trainer = StaffRoles.trainerOf(game, club);
        if (trainer == null) {
            return -1;
        }
        StaffJudgement j = trainer.getJudgement();
        if (j == null) {
            return (StaffJudgement.MIN + StaffJudgement.MAX) / 2;
        }
        return TrainingRules.TECHNICAL.equals(group) ? j.getTechnical() : j.getPhysical();
    }

    /** @return what the trainer makes of training: trainer-scale-min..max by his skill, no-trainer-scale without one */
    public static double trainerScale(SaveGame game, Club club, String group, TrainingRules rules) {
        int skill = trainerSkill(game, club, group);
        return scaleFor(skill, rules);
    }

    static double scaleFor(int skill, TrainingRules rules) {
        if (skill < 0) {
            return rules.value("no-trainer-scale");
        }
        double f = Math.max(0, Math.min(1, (skill - SKILL_MIN) / (double) SKILL_SPAN));
        double lo = rules.value("trainer-scale-min");
        return lo + (rules.value("trainer-scale-max") - lo) * f;
    }

    /**
     * G-02 hook: the man's days out with this club's trainer: up to {@code trainer-recovery-cut} fewer for the best
     * (nothing off at the lowest skill or without a trainer); a man out at least a day stays out at least a day.
     */
    public static int recoveryDays(SaveGame game, Club club, int days, TrainingRules rules) {
        if (days <= 1 || game == null || club == null) {
            return days;
        }
        int skill = trainerSkill(game, club, TrainingRules.PHYSICAL);
        if (skill < 0) {
            return days;
        }
        double f = Math.max(0, Math.min(1, (skill - SKILL_MIN) / (double) SKILL_SPAN));
        int off = (int) Math.floor(days * rules.value("trainer-recovery-cut") * f);
        return Math.max(1, days - off);
    }

    // ------------------------------------------------------------------------------------------------- drift

    /**
     * @return how today's training shifts the man's attribute drift, or null (no session, a rest or match day, he is
     *         out): the session's (or the week away's) attributes, the intensity's share x the trainer's scale
     */
    public static TrainingDrift driftFor(SaveGame game, Club club, Player p, LocalDate day, TrainingRules rules) {
        return driftFor(game, club, p, day, rules, Fatigue.Ground.FINE);
    }

    /**
     * TR-3a: as {@link #driftFor(SaveGame, Club, Player, LocalDate, TrainingRules)} on a ground: frost cancels ball work
     * (no drift) and softens a run's trained share ({@link Fatigue#FROST_RUN_GAIN}); not on a week away.
     */
    public static TrainingDrift driftFor(SaveGame game, Club club, Player p, LocalDate day, TrainingRules rules,
            Fatigue.Ground ground) {
        if (p == null || !Availability.isAvailable(p)) {
            return null;
        }
        SpecialTrainingWeek away = weekOn(club, day);
        // TR-IND: his own work (none for nearly every man: the team's drift exactly as before)
        IndividualTraining.Kind ind = away == null ? IndividualTraining.kindOn(club, p, day, ground, rules) : null;
        TrainingDrift team = teamDrift(game, club, day, rules, ground, away, ind);
        return ind == null ? team : IndividualTraining.drift(game, club, p, day, rules, ground, ind, team);
    }

    /** The team's drift that day, without the sessions the man skips for his own work ({@code ind}, or null). */
    private static TrainingDrift teamDrift(SaveGame game, Club club, LocalDate day, TrainingRules rules,
            Fatigue.Ground ground, SpecialTrainingWeek away, IndividualTraining.Kind ind) {
        List<TrainingRules.Activity> sessions = new ArrayList<>();
        TrainingRules.Intensity intensity;
        boolean twoADay = false;
        if (away != null && AwayVenues.week(rules, away.getWeek()) != null) {
            TrainingRules.Week w = AwayVenues.week(rules, away.getWeek());
            for (String a : w.activities()) {
                sessions.add(rules.activity(a));
            }
            intensity = rules.intensity(w.intensity());
        } else {
            String s = sessionOn(club, day, rules);
            if (s == null) {
                return null;
            }
            boolean amKept = ind == null || !ind.skips(rules.activity(s));
            if (amKept) {
                sessions.add(rules.activity(s));
            }
            com.rndmodgames.futtoboru.data.TrainingGrid grid = TrainingGrids.gridOn(club, day, rules);
            intensity = rules.intensity(TrainingGrids.amPace(grid, day.getDayOfWeek().getValue() - 1, club,
                    day.getYear(), rules));
            String pm = TrainingGrids.afternoonOn(club, day, rules); // TR-2: a second session trains more
            if (pm != null && (ind == null || (!ind.extra() && !ind.skips(rules.activity(pm))))) {
                sessions.add(rules.activity(pm));
                twoADay = amKept;
            }
        }
        Set<String> physical = new LinkedHashSet<>();
        Set<String> technical = new LinkedHashSet<>();
        for (TrainingRules.Activity a : sessions) {
            if (TrainingRules.PHYSICAL.equals(a.group())) {
                physical.addAll(a.attributes());
            } else if (TrainingRules.TECHNICAL.equals(a.group())) {
                technical.addAll(a.attributes());
            }
        }
        if (physical.isEmpty() && technical.isEmpty()) {
            return null;
        }
        String group = physical.isEmpty() ? TrainingRules.TECHNICAL : TrainingRules.PHYSICAL;
        boolean frost = away == null && ground == Fatigue.Ground.FROST;
        if (frost && TrainingRules.TECHNICAL.equals(group)) {
            return null; // TR-3a: the ball work is off on a frozen ground
        }
        TrainingMethods.Day fx = TrainingMethods.day(game, club, day.getYear(), rules);
        double methods = TrainingRules.TECHNICAL.equals(group) ? fx.technicalDrift() : fx.physicalDrift();
        SessionLead.Day lead = SessionLead.on(game, club, day, rules); // TR-5a: the captain's session, a visitor's effort
        double scale = lead.captainLed() ? lead.scale() : trainerScale(game, club, group, rules);
        double share = Math.min(1, intensity.trainedShare() * scale * lead.effort() * methods
                * (frost ? Fatigue.frostRunGain() : 1.0) * (twoADay ? 1 + TrainingGrids.pmGain() : 1.0));
        return new TrainingDrift(share, intensity.up(), intensity.down(), new ArrayList<>(physical),
                new ArrayList<>(technical));
    }

    /** The engine's attribute step reports a trained change (+1, -1 or 0) into this week's report. */
    public static void noteDrift(Club club, int change) {
        ClubTraining t = club.getTraining();
        if (t != null && t.getCurrent() != null) {
            t.getCurrent().addChange(change);
        }
    }

    // -------------------------------------------------------------------------------------------------- daily

    /**
     * The day's training for every club (engine day loop, after the recruitment steps). RF-02: the game, its data,
     * the root random source and the letters all come in {@code ctx}; nothing here is looked up statically.
     */
    public static void daily(TrainingContext ctx, LocalDateTime today) {
        SaveGame game = ctx != null ? ctx.game() : null;
        RandomSource root = ctx != null ? ctx.random() : null;
        if (game == null || today == null || root == null || game.getAllClubs() == null) {
            return;
        }
        MessageManager messages = ctx.messages();
        TrainingRules rules = ctx.rules();
        TrainingTuning.setDay(today.toLocalDate(), ctx.database()); // TR-1: the era of the tuning numbers follows the day
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club == null || club.getPlayers() == null) {
                continue;
            }
            ClubTraining t = of(club);
            boolean trainerSets = untouchedMine(game, club, t); // SHEET-ECS (D31)
            if ((club != game.getCurrentClub() || trainerSets) && (!t.isChosen() || t.getTemplate() != null)
                    && (today.getDayOfWeek() == DayOfWeek.MONDAY || t.getCurrent() == null)) {
                TrainingProfiles.refresh(game, club); // TR-6a: a profile from the trainer and the committee
                String tpl = aiTemplate(club, today.toLocalDate(), rules);
                applyTemplate(club, tpl, rules);
                TrainingGrids.aiGrid(club, tpl, today.toLocalDate(), rules); // TR-2: the profile's afternoons
                if (trainerSets) {
                    t.setTrainerWeek(true); // still the trainer's: the secretary has not set a week
                    t.setSettled(false); // the pre-season letter still waits for his word
                }
            }
            // TRAIN-AUTO: the player's club, when he has handed training to the trainer, follows the same weekly rule,
            // so a deep squad is not manual weekly clicking. No draw; nothing changes for AI clubs (handled above).
            if (club == game.getCurrentClub()
                    && (today.getDayOfWeek() == DayOfWeek.MONDAY || t.getCurrent() == null)) {
                com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate.applyWeekly(game, club, today.toLocalDate(),
                        rules);
            }
            if (club != game.getCurrentClub()
                    && (today.getDayOfWeek() == DayOfWeek.MONDAY || t.getCurrent() == null)) {
                TrainingMethods.aiSet(game, club, today.getYear()); // TRN-03a: the trainer's advice within the purse
            } else if (trainerSets && (today.getDayOfWeek() == DayOfWeek.MONDAY || t.getCurrent() == null)) {
                TrainingMethods.trainerSet(game, club, today.getYear()); // SHEET-METHODS
            }
            IndividualTraining.tidy(club, today.toLocalDate()); // TR-IND: ended work and men gone drop off
            // SHEET-INDIV (D31): an untouched club's trainer gives men their own work too, as at an AI club: without it the
            // player's worn and hurt men never had the rest and walking cures every rival's had, all season long
            if ((club != game.getCurrentClub() || trainerSets && !t.isOwnIndividual())
                    && today.getDayOfWeek() == DayOfWeek.MONDAY) {
                IndividualTraining.aiPick(game, club, today.toLocalDate(), rules); // TR-IND (D31): by the profile
            }
            rollWeek(game, club, t, today, rules, messages);
            if (club == game.getCurrentClub()) {
                MethodArrivals.deliver(ctx.database(), club, today, messages); // TR-7a: word of a method reaching us
            }
            if (club != game.getCurrentClub()) {
                aiWeekAway(game, club, today, root, rules);
            }
            train(game, club, t, today, root, rules, messages);
        }
        RivalTrainingNews.deliver(game, root, today, messages); // TR-7a: a line on a rival's training, rate-limited
    }

    /**
     * SHEET-ECS (D31): true when {@code club} is the player's and he never set its training (no plan, template, grid
     * or era week of his, not handed to the trainer by the inbox): its trainer then sets the week by the AI clubs' rule
     * (pre-season, cup week, recovery when the men are worn), so an untouched club trains like its AI self.
     */
    public static boolean untouchedMine(SaveGame game, Club club, ClubTraining t) {
        if (club != game.getCurrentClub() || com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate.isDelegated(game,
                club)) {
            return false;
        }
        return t.isTrainerWeek() || (!t.isChosen() && !t.isSettled());
    }

    public static LocalDateTime weekStartOf(LocalDateTime day) {
        return day.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay();
    }

    private static void rollWeek(SaveGame game, Club club, ClubTraining t, LocalDateTime today, TrainingRules rules,
            MessageManager messages) {
        LocalDateTime start = weekStartOf(today);
        TrainingWeekReport cur = t.getCurrent();
        if (cur != null && cur.getWeekStart() != null && cur.getWeekStart().equals(start)) {
            return;
        }
        if (cur != null) {
            IndividualTraining.weeklyLook(club, cur); // DEPTH-INDIV: who came on at his own work, who went stale
            cur.setCondition((float) meanCondition(club, rules));
            cur.setFatigue((float) Fatigue.mean(club));
            cur.setEdge((float) Fatigue.meanEdge(club, today.toLocalDate()));
            TrainingWeekReport before = t.getReports().isEmpty() ? null
                    : t.getReports().get(t.getReports().size() - 1);
            t.getReports().add(cur);
            if (messages != null && club == game.getCurrentClub()) {
                deliverNote(game, club, cur, before, rules, messages);
            }
            int keep = (int) rules.value("history-weeks");
            while (t.getReports().size() > Math.max(1, keep)) {
                t.getReports().remove(0);
            }
        }
        TrainingWeekReport next = new TrainingWeekReport(start, intensityOf(club, today.getYear(), rules));
        next.setTemplate(t.getTemplate());
        t.setCurrent(next);
        TrainingMethods.startWeek(game, club, t, today, rules);
    }

    private static void train(SaveGame game, Club club, ClubTraining t, LocalDateTime today, RandomSource root,
            TrainingRules rules, MessageManager messages) {
        LocalDate day = today.toLocalDate();
        TrainingWeekReport report = t.getCurrent();
        SpecialTrainingWeek away = weekOn(club, day);
        TrainingRules.Week week = away != null ? AwayVenues.week(rules, away.getWeek()) : null;
        String session = week == null ? sessionOn(club, day, rules) : null;
        TrainingRules.Activity activity = session != null ? rules.activity(session) : null;
        boolean matchDay = week == null && session == null;
        double decay = rules.value("condition-decay");
        TrainingMethods.Day fx = TrainingMethods.day(game, club, day.getYear(), rules);

        Fatigue.Ground ground = week == null ? Fatigue.groundOn(root, club, day) : Fatigue.Ground.FINE;
        boolean physicalWork = activity != null && TrainingRules.PHYSICAL.equals(activity.group());
        boolean cancelled = ground == Fatigue.Ground.FROST && activity != null
                && TrainingRules.TECHNICAL.equals(activity.group()); // TR-3a: no ball work on a frozen ground
        // TR-5a: no captain or visitor on a day the frost cancelled
        SessionLead.Day lead = week == null && !cancelled ? SessionLead.on(game, club, day, rules)
                : SessionLead.Day.NONE_DAY;
        double strain = 0; // TR-3a: the day's fatigue strain per man (intensity x work x ground); 0 = a day off
        double drain = 0; // points a session costs a man (condition-session-drain x the intensity's strain)
        double gain = 0; // per point lacking of 100 (session, rest), or flat (week away)
        double flat = 0;
        double chance = 0;
        // TR-2: the week's grid (the plan's single-session week unless the player or a profile set more)
        com.rndmodgames.futtoboru.data.TrainingGrid grid = week == null ? TrainingGrids.gridOn(club, day, rules) : null;
        int weekday = day.getDayOfWeek().getValue() - 1;
        if (week != null) {
            long span = Math.max(1, ChronoUnit.DAYS.between(away.getStart().toLocalDate(), away.getEnd().toLocalDate())
                    + 1);
            flat = decay + AwayVenues.conditionOf(week, (int) span) * trainerScale(game, club, TrainingRules.PHYSICAL, rules)
                    / span;
            chance = week.injury() / span;
            report.addSession();
            report.setSpecial(away.getWeek());
            strain = -rules.intensity(week.intensity()).injury(); // negative: a day away (TR-3a)
        } else if (cancelled) {
            report.addRest();
            report.addFrostDay();
        } else if (activity != null) {
            TrainingRules.Intensity in = rules.intensity(TrainingGrids.amPace(grid, weekday, club, day.getYear(), rules));
            boolean rest = TrainingRules.REST.equals(activity.group());
            boolean technical = TrainingRules.TECHNICAL.equals(activity.group());
            double scale = lead.captainLed() ? lead.scale() : trainerScale(game, club, activity.group(), rules);
            gain = activity.condition() / 100.0 * (rest ? 1.0 : in.condition() * scale * lead.effort()
                    * (technical ? fx.technicalGain() : fx.physicalGain()));
            chance = rest ? 0 : activity.injury() * in.injury() * (technical ? fx.technicalInjury()
                    : fx.physicalInjury());
            drain = rest ? 0 : rules.value("condition-session-drain") * in.drain(); // FIX-HARDWEEK
            if (!rest) {
                strain = in.injury() * ("sprints".equals(activity.id()) ? Fatigue.sprintLoad() : 1.0);
                if (physicalWork && ground == Fatigue.Ground.FROST) { // runs soften on hard ground
                    gain *= Fatigue.frostRunGain();
                    drain *= Fatigue.frostRunStrain();
                    strain *= Fatigue.frostRunStrain();
                    report.addFrostDay();
                } else if (physicalWork && ground == Fatigue.Ground.HEAVY) { // a heavy ground makes running harder
                    strain *= 1 + Fatigue.heavyExtra();
                    report.addHeavyDay();
                }
            }
            if (rest) {
                report.addRest();
            } else {
                report.addSession();
            }
            // TAC-06: practising the combination teaches the club the tactic in force (no draw)
            if (com.rndmodgames.futtoboru.engine.team.Familiarity.SESSION_ACTIVITY.equals(activity.id())) {
                com.rndmodgames.futtoboru.engine.team.Familiarity.practise(game, club,
                        com.rndmodgames.futtoboru.engine.team.Familiarity.SESSION_SHARE);
            }
        }

        // TR-2: a second session in the afternoon: more gain, more drain, more strain, its own knock chance
        String pmId = week == null && activity != null ? TrainingGrids.afternoonOn(club, day, rules) : null;
        TrainingRules.Activity pmAct = pmId != null ? rules.activity(pmId) : null;
        if (pmAct != null && ground == Fatigue.Ground.FROST && TrainingRules.TECHNICAL.equals(pmAct.group())) {
            pmAct = null; // none, or no ball work on a frozen ground
        }
        double pmGain = 0;
        double pmDrain = 0;
        double pmStrain = 0;
        double pmChance = 0;
        if (pmAct != null) {
            TrainingRules.Intensity pin = rules.intensity(TrainingGrids.pmPace(grid, weekday, club, day.getYear(), rules));
            boolean tech = TrainingRules.TECHNICAL.equals(pmAct.group());
            pmGain = pmAct.condition() / 100.0 * pin.condition() * trainerScale(game, club, pmAct.group(), rules)
                    * (tech ? fx.technicalGain() : fx.physicalGain()) * TrainingGrids.pmGain();
            pmDrain = rules.value("condition-session-drain") * pin.drain() * TrainingGrids.pmDrain();
            pmStrain = pin.injury() * ("sprints".equals(pmAct.id()) ? Fatigue.sprintLoad() : 1.0)
                    * TrainingGrids.pmStrain();
            pmChance = pmAct.injury() * pin.injury() * (tech ? fx.technicalInjury() : fx.physicalInjury())
                    * TrainingGrids.pmKnock();
            if (!tech && ground == Fatigue.Ground.FROST) {
                pmGain *= Fatigue.frostRunGain();
                pmDrain *= Fatigue.frostRunStrain();
                pmStrain *= Fatigue.frostRunStrain();
            } else if (!tech && ground == Fatigue.Ground.HEAVY) {
                pmStrain *= 1 + Fatigue.heavyExtra();
            }
            report.addSession();
            if (com.rndmodgames.futtoboru.engine.team.Familiarity.SESSION_ACTIVITY.equals(pmAct.id())) {
                com.rndmodgames.futtoboru.engine.team.Familiarity.practise(game, club,
                        com.rndmodgames.futtoboru.engine.team.Familiarity.SESSION_SHARE);
            }
        }
        RandomSource pmRng = pmChance > 0 ? root.fork("training-pm:" + club.getId() + ":" + day) : null;
        if (lead.captainLed()) {
            report.addCaptainSession(nameOf(lead.captain()), lead.respected());
        }
        if (lead.member() != null) {
            report.addVisit(lead.member().getFullName(), lead.visit() == SessionLead.Visit.SOURED,
                    lead.visit() == SessionLead.Visit.OVERRULED);
        }
        RandomSource rng = chance > 0 ? root.fork("training-day:" + club.getId() + ":" + day) : null;
        List<String> hurt = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p == null) {
                continue;
            }
            double c = conditionOf(p, rules) - decay;
            boolean fit = Availability.isAvailable(p);
            // TR-IND: his own work instead of (part of) the team's; null for a man without any (as before)
            IndividualTraining.Plan ip = fit && week == null
                    ? IndividualTraining.plan(game, club, p, day, activity, pmAct, ground, rules)
                    : null;
            boolean amOn = ip == null || !ip.skipAm();
            boolean pmOn = ip == null || !ip.skipPm();
            if (fit && drain > 0 && amOn) {
                c -= drain; // a session tires him; the day's gain below wins some back
            }
            if (fit && !matchDay) {
                c += flat + (amOn ? gain : ip.restGain()) * Math.max(0, 100 - c);
            }
            if (fit && pmAct != null && pmOn) { // TR-2: the afternoon's work on top
                c -= pmDrain;
                c += pmGain * Math.max(0, 100 - c);
            }
            if (ip != null && ip.kind().extra()) { // TR-IND: his own session in the afternoon
                c -= ip.drain();
                c += ip.gain() * Math.max(0, 100 - c);
            }
            if (fit) {
                c += fx.condition(); // TRN-03a: baths, the table and the drink rule work every day
            }
            if (fit && lead.spirits() != 0) {
                Spirits.shift(p, lead.spirits()); // TR-5a: the captain's session, a meddler's visit
            }
            if (fit && lead.member() != null) {
                com.rndmodgames.futtoboru.engine.recruitment.Perception.watch(game,
                        com.rndmodgames.futtoboru.engine.recruitment.Observers.committeeKey(club, lead.member()), p,
                        SessionLead.visitMinutes()); // R-04: he sees the men at their work
            }
            if (fit && week != null) {
                TrainingMethods.applyAway(game, club, p, day, rules, AwayVenues.spiritsMul(away.getWeek())); // sharpness and spirits of the change of air
            }
            setCondition(p, c);
            double own = ip != null ? (amOn ? strain : 0) + (pmOn ? pmStrain : 0) + ip.strain() : 0;
            if (ip != null && own > 0) { // TR-IND: the legs carry what he did, not what the team did
                Fatigue.trainingDay(p, day, own);
            } else if (ip != null) {
                Fatigue.restDay(p, day);
            } else if (fit && strain < 0) {
                Fatigue.awayDay(p, day, -strain);
            } else if (fit && strain > 0) {
                Fatigue.trainingDay(p, day, strain + pmStrain);
            } else if (fit && pmStrain > 0) {
                Fatigue.trainingDay(p, day, pmStrain);
            } else {
                Fatigue.restDay(p, day);
            }
            TrainingMethods.applyDay(fx, p, day);
            // the draw is made for every fit man as before (TR-IND: a man off the session is spared its knock)
            if (fit && rng != null && rng.nextDouble() < chance && amOn) {
                int lo = (int) rules.value("injury-min-days");
                int hi = Math.max(lo, (int) rules.value("injury-max-days"));
                int days = recoveryDays(game, club, lo + rng.nextInt(hi - lo + 1), rules);
                p.setInjury(new PlayerInjury(InjuryKind.KNOCK, day.atStartOfDay(), days, null));
                report.addInjury();
                hurt.add(LanguageModLoader.format("msg_training_injury_line", LetterTokens.player(p, nameOf(p)), days,
                        GameFormat.mediumDate(day.plusDays(days))));
            }
            if (fit && pmRng != null && Availability.isAvailable(p) && pmRng.nextDouble() < pmChance && pmOn) {
                int lo = (int) rules.value("injury-min-days");
                int hi = Math.max(lo, (int) rules.value("injury-max-days"));
                int days = recoveryDays(game, club, lo + pmRng.nextInt(hi - lo + 1), rules);
                p.setInjury(new PlayerInjury(InjuryKind.KNOCK, day.atStartOfDay(), days, null));
                report.addInjury();
                hurt.add(LanguageModLoader.format("msg_training_injury_line", LetterTokens.player(p, nameOf(p)), days,
                        GameFormat.mediumDate(day.plusDays(days))));
            }
            if (ip != null && ip.chance() > 0 && Availability.isAvailable(p)) { // TR-IND: his own session's knock
                RandomSource indRng = root.fork("training-ind:" + club.getId() + ":" + p.getId() + ":" + day);
                if (indRng.nextDouble() < ip.chance()) {
                    int lo = (int) rules.value("injury-min-days");
                    int hi = Math.max(lo, (int) rules.value("injury-max-days"));
                    int days = recoveryDays(game, club, lo + indRng.nextInt(hi - lo + 1), rules);
                    p.setInjury(new PlayerInjury(InjuryKind.KNOCK, day.atStartOfDay(), days, null));
                    report.addInjury();
                    hurt.add(LanguageModLoader.format("msg_training_injury_line", LetterTokens.player(p, nameOf(p)), days,
                            GameFormat.mediumDate(day.plusDays(days))));
                }
            }
        }
        if (week != null) {
            List<Player> spree = TrainingMethods.spree(game, club, away.getWeek(), day,
                    root.fork("training-spree:" + club.getId() + ":" + day), rules);
            for (int i = 0; i < spree.size(); i++) {
                away.addSpree();
            }
            if (messages != null && club == game.getCurrentClub() && !spree.isEmpty()) {
                StringBuilder names = new StringBuilder();
                for (Player p : spree) {
                    names.append(names.length() > 0 ? ", " : "").append(LetterTokens.player(p, nameOf(p)));
                }
                Message m = new Message();
                m.setCategory(MessageCategory.MATCH);
                m.setMessageType(MSG_TRAINING_SPREE);
                m.setPriority(MessagePriority.NORMAL);
                m.setTitle(LanguageModLoader.format("msg_training_spree_title", GameFormat.mediumDate(day)));
                LetterTokens.set(m, LanguageModLoader.format("msg_training_spree_text", names.toString(),
                        GameFormat.mediumDate(day)));
                m.setIsRead(false);
                m.setIsDeleted(false);
                messages.deliverMessage(m);
            }
        }
        if (messages != null && club == game.getCurrentClub() && !hurt.isEmpty()) {
            StringBuilder text = new StringBuilder(LanguageModLoader.format("msg_training_injury_text",
                    GameFormat.mediumDate(day)));
            text.append("\n\n");
            for (String line : hurt) {
                text.append(line).append("\n");
            }
            Message m = new Message();
            m.setCategory(MessageCategory.MATCH);
            m.setMessageType(MSG_TRAINING_INJURY);
            m.setPriority(MessagePriority.NORMAL);
            m.setTitle(LanguageModLoader.format("msg_training_injury_title", GameFormat.mediumDate(day)));
            LetterTokens.set(m, text.toString()); // LINK-ALL-03
            m.setIsRead(false);
            m.setIsDeleted(false);
            messages.deliverMessage(m);
        }
    }

    /** Every man on either sheet loses {@code condition-match} (recorder, once per match). */
    public static void afterMatch(SaveGame game, Match match, TrainingRules rules) {
        if (game == null || match == null) {
            return;
        }
        java.time.LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        side(game.getClubById(match.getHomeClubId()), match.getHomeSheet(), rules, day);
        side(game.getClubById(match.getAwayClubId()), match.getAwaySheet(), rules, day);
    }

    /** RES-01: a second-eleven match costs its men condition like any match ({@code condition-match}). */
    public static void afterSheet(Club club, TeamSheet sheet, TrainingRules rules) {
        side(club, sheet, rules, null);
    }

    /** RES-02: as {@link #afterSheet(Club, TeamSheet, TrainingRules)}, on {@code day}: match fitness counts. */
    public static void afterSheet(Club club, TeamSheet sheet, TrainingRules rules, java.time.LocalDate day) {
        side(club, sheet, rules, day);
    }

    /**
     * Every man on the sheet loses {@code condition-match}; RES-02: on a known day, a man short of match fitness loses
     * more ({@link MatchFitness#matchCostFactor}) and the game counts as his last.
     */
    private static void side(Club club, TeamSheet sheet, TrainingRules rules, java.time.LocalDate day) {
        if (club == null || sheet == null) {
            return;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = sheet.getPlayerId(s) != null ? squad.get(sheet.getPlayerId(s)) : null;
            if (p != null) {
                double factor = day != null ? MatchFitness.matchCostFactor(p, day) : 1.0;
                setCondition(p, conditionOf(p, rules) - rules.value("condition-match") * factor);
                Fatigue.afterMatch(club, p, day);
                MatchFitness.played(p, day);
            }
        }
    }

    // ------------------------------------------------------------------------------------------ special weeks

    /** @return the club's next cup tie with both sides known within {@code window} days after today, or null */
    public static Match nextCupTie(Club club, LocalDate today, int window) {
        Match best = null;
        if (club.getScheduledMatches() == null) {
            return null;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m == null || m.getMatchType() == null || m.getMatchType() != Match.CUP_MATCH
                    || m.isTestMatch() // LG-1892g: a test match is not a cup tie
                    || Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null || !in(m, club)
                    || m.getHomeClubId() == null || m.getAwayClubId() == null) {
                continue;
            }
            LocalDate d = m.getMatchDateTime().toLocalDate();
            if (d.isAfter(today) && !d.isAfter(today.plusDays(window))
                    && (best == null || d.isBefore(best.getMatchDateTime().toLocalDate()))) {
                best = m;
            }
        }
        return best;
    }

    /** @return the tie a week away may be booked for now, or null */
    public static Match bookableTie(Club club, LocalDate today, TrainingRules rules) {
        return nextCupTie(club, today, (int) rules.value("week-window-days"));
    }

    /** @return the special week booked for that tie, or null */
    public static SpecialTrainingWeek bookedFor(Club club, Match tie) {
        ClubTraining t = club.getTraining();
        if (t == null || tie == null || tie.getId() == null) {
            return null;
        }
        for (SpecialTrainingWeek w : t.getWeeks()) {
            if (tie.getId().equals(w.getMatchId())) {
                return w;
            }
        }
        return null;
    }

    /** TR-4b: what a week away would come to now: the days, the stay, the wages made good, the tie. */
    public record Quote(Match tie, int days, int stayPence, int wagesPence) {
        public int totalPence() {
            return stayPence + wagesPence;
        }

        /** @return true when the committee must vote it (above {@link AwayVenues#COMMITTEE_BAND_PENCE}) */
        public boolean needsVote() {
            return totalPence() > AwayVenues.committeeBandPence();
        }
    }

    /** @return the quote of that week from tomorrow to the eve of the tie, or null (no such week, no tie, too late) */
    public static Quote quote(Club club, String weekId, LocalDateTime today, TrainingRules rules) {
        TrainingRules.Week w = AwayVenues.week(rules, weekId);
        Match tie = w != null && club != null && today != null ? bookableTie(club, today.toLocalDate(), rules) : null;
        if (tie == null) {
            return null;
        }
        LocalDate start = today.toLocalDate().plusDays(1);
        LocalDate eve = tie.getMatchDateTime().toLocalDate().minusDays(1);
        LocalDate end = start.plusDays(w.days() - 1L).isBefore(eve) ? start.plusDays(w.days() - 1L) : eve;
        if (end.isBefore(start)) {
            return null;
        }
        int days = (int) ChronoUnit.DAYS.between(start, end) + 1;
        AwayVenues.Tier tier = AwayVenues.tier(weekId);
        int stay = tier != null ? AwayVenues.stayPence(club, tier, days) : w.costPence();
        return new Quote(tie, days, stay, awayWagesPence(club, days));
    }

    /**
     * UXP-18: why a week away cannot be booked now (the one check {@link #bookSpecialWeek} and the Training screen's
     * greyed offer both use), or null when it can: no such week, no tie in the window, one already booked for it, the
     * tie is tomorrow, or the club cannot pay.
     */
    public static Booking whyNotBook(Club club, String weekId, LocalDateTime today, TrainingRules rules) {
        TrainingRules.Week w = AwayVenues.week(rules, weekId);
        if (w == null || club == null || today == null) {
            return Booking.UNKNOWN;
        }
        Match tie = bookableTie(club, today.toLocalDate(), rules);
        if (tie == null) {
            return Booking.NO_TIE;
        }
        if (bookedFor(club, tie) != null) {
            return Booking.ALREADY;
        }
        Quote q = quote(club, weekId, today, rules);
        if (q == null) {
            return Booking.TOO_LATE;
        }
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
        return balance.compareTo(Shortlists.pounds(q.totalPence())) < 0 ? Booking.NO_MONEY : null;
    }

    /**
     * Books a week away of that kind before the club's next cup tie: the men go tomorrow and stay until the eve of the
     * tie (at most the week's days); its cost is booked once, today. Refused without a tie in the window, when one is
     * already booked for it, when the tie is tomorrow, or when the club cannot pay. TR-4b: no vote and no full house
     * here (those are {@link #requestWeek}); the committee's carried motion and the tests book through this.
     */
    public static Booking bookSpecialWeek(SaveGame game, Club club, String weekId, LocalDateTime today,
            TrainingRules rules) {
        Booking no = whyNotBook(club, weekId, today, rules);
        if (no != null) {
            return no;
        }
        TrainingRules.Week w = AwayVenues.week(rules, weekId);
        Quote q = quote(club, weekId, today, rules);
        Match tie = q.tie();
        LocalDate start = today.toLocalDate().plusDays(1);
        SpecialTrainingWeek booked = new SpecialTrainingWeek(w.id(), tie.getId(), today, start.atStartOfDay(),
                start.plusDays(q.days() - 1L).atStartOfDay(), q.stayPence());
        booked.setWagesPence(q.wagesPence());
        AwayVenues.Tier tier = AwayVenues.tier(weekId);
        if (tier != null) {
            booked.setResort(AwayVenues.resortOf(tier, club, tie));
        }
        of(club).getWeeks().add(booked);
        bookCost(club, q.totalPence(), today);
        return Booking.BOOKED;
    }

    /**
     * TR-4b: a booking as the secretary makes it. A full house turns it away (the same answer every time for that
     * tie and tier, and a letter to the player's club); above the cost band the committee votes it by name
     * ({@link Motions#putBooking}, carried = booked, voted down = {@link Booking#LOST}); below, it is booked.
     *
     * @param messages for the letter of a full house, or null
     */
    public static Booking requestWeek(SaveGame game, Club club, String weekId, LocalDateTime today,
            TrainingRules rules, MessageManager messages) {
        Quote q = quote(club, weekId, today, rules);
        AwayVenues.Tier tier = AwayVenues.tier(weekId);
        if (q == null || bookedFor(club, q.tie()) != null) {
            return bookSpecialWeek(game, club, weekId, today, rules);
        }
        if (tier != null && AwayVenues.isFull(club, q.tie(), tier)) {
            if (messages != null && game != null && club == game.getCurrentClub()) {
                Message m = new Message();
                m.setCategory(MessageCategory.MATCH);
                m.setMessageType(MSG_TRAINING_FULL);
                m.setPriority(MessagePriority.NORMAL);
                String place = AwayVenues.resortOf(tier, club, q.tie());
                m.setTitle(LanguageModLoader.format("msg_training_full_title", place));
                m.setPlainTextMessage(LanguageModLoader.format("msg_training_full_text", place,
                        GameFormat.mediumDate(q.tie().getMatchDateTime().toLocalDate())));
                m.setIsRead(false);
                m.setIsDeleted(false);
                messages.deliverMessage(m);
            }
            return Booking.FULL;
        }
        if (q.needsVote() && club.getCommittee() != null && !club.getCommittee().getMembers().isEmpty()) {
            BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
            if (balance.compareTo(Shortlists.pounds(q.totalPence())) < 0) {
                return Booking.NO_MONEY;
            }
            return Motions.putBooking(game, club, weekId, q.tie(), today, rules) ? Booking.BOOKED : Booking.LOST;
        }
        return bookSpecialWeek(game, club, weekId, today, rules);
    }

    /** TRN-03a: the working men's lost wages made good for {@code days} days away (pence, all the squad). */
    public static int awayWagesPence(Club club, int days) {
        return TrainingMethods.wagePencePerManDay() * days * TrainingMethods.squadSize(club);
    }

    /**
     * An AI club: decided once per tie ({@code fork("training-week:<club>:<match>")}), the tier by the tie's weight
     * and the purse ({@link AwayVenues#aiPick}), booked through {@link #requestWeek} (vote by name above the band, a
     * full house sends it a tier down); a tie the committee voted down is not asked again.
     */
    private static void aiWeekAway(SaveGame game, Club club, LocalDateTime today, RandomSource root,
            TrainingRules rules) {
        if (!rules.planFor(today.getYear()).cupWeek() || rules.weeks().isEmpty()) {
            return;
        }
        LocalDate day = today.toLocalDate();
        Match tie = nextCupTie(club, day, (int) rules.value("week-window-days"));
        if (tie == null || bookedFor(club, tie) != null || Motions.askedFor(club, tie)) {
            return;
        }
        RandomSource rng = root.fork("training-week:" + club.getId() + ":" + tie.getId());
        boolean wants = rng.nextDouble() < Math.min(1, rules.value("ai-week-chance")
                * TrainingProfiles.weekTimes(TrainingProfiles.of(club)));
        long until = ChronoUnit.DAYS.between(day, tie.getMatchDateTime().toLocalDate());
        if (!wants || until > 7L || until < 2L) {
            return;
        }
        String pick = AwayVenues.aiPick(club, tie, Math.min(6, (int) until - 1), rules.value("ai-week-balance"),
                TrainingProfiles.of(club));
        if (pick == null) {
            return;
        }
        List<AwayVenues.Tier> tiers = AwayVenues.tiers();
        for (int i = tiers.indexOf(AwayVenues.tier(pick)); i >= 0; i--) {
            if (requestWeek(game, club, tiers.get(i).weekId(), today, rules, null) != Booking.FULL) {
                return; // booked, voted down (not asked again) or not possible today
            }
        }
    }

    /**
     * Books a week away's cost once: off the balance, into the season's and month's expenditure, and as a one-off
     * record in the expense history (other expenses: training), marked {@link Shortlists#ONE_OFF}.
     */
    static void bookCost(Club club, int pence, LocalDateTime now) {
        bookCost(club, pence, now, now);
    }

    /** As {@link #bookCost(Club, int, LocalDateTime)}; TRN-03a: a week's regime is a record spanning its week. */
    static void bookCost(Club club, int pence, LocalDateTime now, LocalDateTime end) {
        BigDecimal cost = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, Shortlists.pounds(pence)); // ECO-06: in the club's own money
        of(club).addSpentPence(pence); // TR-6a: what the club has spent on training, for the balance report
        ClubExpenses e = new ClubExpenses(club.getId(), now, end, Shortlists.ONE_OFF);
        e.setOtherExpenses(cost);
        e.calculateTotal();
        club.addExpense(e);
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        club.setClubBalance(balance.subtract(cost));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(cost));
        club.setMonthExpenditure(club.getMonthExpenditure().add(cost));
    }

    // ---------------------------------------------------------------------------------------- trainer's note

    /** PT-C02a: the Monday letter (the report exists for every club; only the player's club gets the letter). */
    private static void deliverNote(SaveGame game, Club club, TrainingWeekReport report, TrainingWeekReport before,
            TrainingRules rules, MessageManager messages) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_TRAINER_NOTE);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("trainer_note_title",
                GameFormat.mediumDate(report.getWeekStart().toLocalDate())));
        m.setPlainTextMessage(trainerNote(game, club, report, before, rules));
        m.setIsRead(false);
        m.setIsDeleted(false);
        messages.deliverMessage(m);
    }

    /**
     * PT-C02a: the trainer's Monday note in period words: what the week's work did, whether the men's condition
     * fell or rose against the week before, the two most jaded men and who is sharp (D30 placeholder bands).
     *
     * @param before the week before this report, or null
     */
    public static String trainerNote(SaveGame game, Club club, TrainingWeekReport report, TrainingWeekReport before,
            TrainingRules rules) {
        Person trainer = game != null ? StaffRoles.trainerOf(game, club) : null;
        String who = trainer != null && trainer.getLastname() != null ? trainer.getLastname()
                : LanguageModLoader.getValue("trainer_note_the_trainer");
        StringBuilder out = new StringBuilder(LanguageModLoader.format("trainer_note_open", who,
                LanguageModLoader.getValue(effectKey(report))));
        if (report.getTemplate() != null && report.getSpecial() == null) { // ARG68-18: a week away was not the plan
            out.append(' ').append(LanguageModLoader.format("training_template_note",
                    LanguageModLoader.getValue(TEMPLATE_NAME + report.getTemplate().replace('-', '_'))));
        }
        if (report.getSpecial() != null) {
            out.append(' ').append(LanguageModLoader.getValue("trainer_note_away"));
        }
        if (report.getCaptainSessions() > 0) { // TR-5a
            out.append(' ').append(LanguageModLoader.format("trainer_note_captain", report.getCaptainName(),
                    report.getCaptainSessions(),
                    LanguageModLoader.getValue(report.isCaptainRespected() ? "trainer_note_captain_respected"
                            : "trainer_note_captain_resent")));
        }
        if (report.getVisits() > 0) {
            out.append(' ').append(LanguageModLoader.format("trainer_note_visit", report.getVisitor(),
                    report.getVisits()));
            if (report.getOverruledDays() > 0) {
                out.append(' ').append(LanguageModLoader.format("trainer_note_visit_overruled", report.getVisitor(),
                        who));
            }
            if (report.getSouredDays() > 0) {
                out.append(' ').append(LanguageModLoader.format("trainer_note_visit_soured", report.getVisitor()));
            }
        }
        if (before != null && before.getCondition() != null && report.getCondition() != null) {
            float d = report.getCondition() - before.getCondition();
            out.append(' ').append(LanguageModLoader.getValue(d <= -2 ? "trainer_note_fell"
                    : d >= 2 ? "trainer_note_rose" : "trainer_note_held"));
        }
        List<Player> men = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null) {
                men.add(p);
            }
        }
        men.sort((a, b) -> {
            int c = Double.compare(conditionOf(a, rules), conditionOf(b, rules));
            return c != 0 ? c : nameOf(a).compareTo(nameOf(b));
        });
        double pivot = rules.value("condition-pivot");
        List<String> jaded = new ArrayList<>();
        for (int i = 0; i < men.size() && jaded.size() < 2; i++) {
            if (conditionOf(men.get(i), rules) < pivot) {
                jaded.add(nameOf(men.get(i)));
            }
        }
        if (jaded.size() == 2) {
            out.append(' ').append(LanguageModLoader.format("trainer_note_jaded_two", jaded.get(0), jaded.get(1)));
        } else if (jaded.size() == 1) {
            out.append(' ').append(LanguageModLoader.format("trainer_note_jaded_one", jaded.get(0)));
        }
        if (!men.isEmpty() && conditionOf(men.get(men.size() - 1), rules) >= 85) {
            out.append(' ').append(LanguageModLoader.format("trainer_note_sharp", nameOf(men.get(men.size() - 1))));
        }
        String fatigueLine = fatigueLine(report);
        if (fatigueLine != null) {
            out.append(' ').append(fatigueLine);
        }
        if (report.getFrostDays() > 0) {
            out.append(' ').append(LanguageModLoader.getValue("trainer_note_frost"));
        }
        if (report.getHeavyDays() > 0) {
            out.append(' ').append(LanguageModLoader.getValue("trainer_note_heavy"));
        }
        Player lowSpirits = SpiritsWords.lowest(men);
        Player highSpirits = SpiritsWords.highest(men);
        if (lowSpirits != null && Spirits.of(lowSpirits) < Spirits.of(highSpirits)) {
            out.append(' ').append(LanguageModLoader.format("trainer_note_spirits_low", nameOf(lowSpirits)));
            out.append(' ').append(LanguageModLoader.format("trainer_note_spirits_high", nameOf(highSpirits)));
        }
        if (report.getInjuries() > 0) {
            out.append(' ').append(LanguageModLoader.format("trainer_note_hurt", report.getInjuries()));
        }
        if (of(club).isRegimeLapsed()) {
            out.append(' ').append(LanguageModLoader.getValue("trainer_note_regime_lapsed"));
        }
        int year = report.getWeekStart() != null ? report.getWeekStart().getYear() : 0;
        Map<String, String> advice = year > 0 && trainer != null ? TrainingMethods.adviceFor(game, club, year) : Map.of();
        int told = 0;
        for (String kind : TrainingMethods.changesHeWouldMake(game, club, year)) {
            if (told++ < 2) { // two changes at most: he does not nag
                String id = advice.get(kind);
                out.append(' ').append(LanguageModLoader.format("trainer_note_would",
                        LanguageModLoader.getValue(METHOD_KIND + kind).toLowerCase(java.util.Locale.ROOT),
                        LanguageModLoader.getValue(METHOD_NAME + id.replace('-', '_')),
                        LanguageModLoader.getValue(METHOD_WHY + id.replace('-', '_'))));
            }
        }
        String word = wordLine(game, club, report);
        if (word != null) {
            out.append(' ').append(word);
        }
        String notes = notesLine(club, report);
        if (notes != null) {
            out.append(' ').append(notes);
        }
        String makeup = makeupLine(game, club, report, p -> MakeupKnown.known(game, p));
        if (makeup != null) {
            out.append(' ').append(makeup);
        }
        return out.toString();
    }

    /**
     * TR-6b: one short line a week, in words only, on a man the trainer now knows (VH-3a {@link MakeupKnown}) whose
     * constitution or temper is worth a word (delicate, none too robust, hardy; warm or quick-tempered); the man
     * rotates with the week. Null when no known man is worth one, and for any club but the player's.
     */
    static String makeupLine(SaveGame game, Club club, TrainingWeekReport report,
            java.util.function.Predicate<Player> known) {
        if (game == null || club == null || club != game.getCurrentClub() || club.getPlayers() == null
                || StaffRoles.trainerOf(game, club) == null) {
            return null;
        }
        List<Player> worth = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getPerson() != null && p.getId() != null && known.test(p)) {
                int c = Constitution.band(Constitution.of(p));
                int t = Temperament.band(Temperament.of(p));
                if (c != 2 || t >= 3) {
                    worth.add(p);
                }
            }
        }
        if (worth.isEmpty()) {
            return null;
        }
        worth.sort(java.util.Comparator.comparing(Player::getId));
        LocalDateTime start = report != null ? report.getWeekStart() : null;
        int week = start != null ? (int) (start.toLocalDate().toEpochDay() / 7) : 0;
        Player p = worth.get(Math.floorMod(week, worth.size()));
        return LanguageModLoader.format("trainer_note_makeup", nameOf(p),
                LanguageModLoader.getValue(Constitution.wordKey(p)), LanguageModLoader.getValue(Temperament.wordKey(p)));
    }

    /**
     * DEPTH-INDIV: "Training notes:" on the men on work of their own who came on this week or went stale (three at
     * most, in the report's order); null when none. A man who has left is skipped.
     */
    public static String notesLine(Club club, TrainingWeekReport report) {
        if (report == null || report.getNotes().isEmpty() || club == null || club.getPlayers() == null) {
            return null;
        }
        List<String> lines = new ArrayList<>();
        for (String n : report.getNotes()) {
            String[] f = n.split("\\|");
            if (f.length != 3 || lines.size() >= 3) {
                continue;
            }
            Player man = null;
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null && f[0].equals(String.valueOf(p.getId()))) {
                    man = p;
                }
            }
            if (man != null && IndividualTraining.kind(f[1]) != null) {
                lines.add(LanguageModLoader.format(STALE.equals(f[2]) ? "training_notes_stale" : "training_notes_up",
                        nameOf(man), LanguageModLoader.getValue(NOTES_AT + IndividualTraining.keyOf(f[1]))));
            }
        }
        return lines.isEmpty() ? null
                : LanguageModLoader.format("training_notes_line", String.join("; ", lines));
    }

    /**
     * TR-3a: what the week's work leaves for Saturday, in words (never a number): a hard week the side will feel, men
     * fresh but rusty from too little work, or fresh and sharp; null when the report has no fatigue (an older save) or
     * the week was in between.
     */
    public static String fatigueLine(TrainingWeekReport report) {
        if (report == null || report.getFatigue() == null) {
            return null;
        }
        double f = report.getFatigue();
        if (f >= Fatigue.cut(2)) {
            return LanguageModLoader.getValue("trainer_note_fatigue_hard");
        }
        if (f < Fatigue.cut(0)) {
            return LanguageModLoader.getValue("trainer_note_fatigue_rusty");
        }
        if (f < Fatigue.cut(1) && (report.getEdge() == null || report.getEdge() >= 90)) {
            return LanguageModLoader.getValue("trainer_note_fatigue_fresh");
        }
        return null;
    }

    /**
     * MD-01d: the secretary's last word to the men in the week of this report, named with how they took it (a cause
     * of the week's spirits); null when he said none that week.
     */
    static String wordLine(SaveGame game, Club club, TrainingWeekReport report) {
        if (report.getWeekStart() == null || club.getPlayedMatches() == null) {
            return null;
        }
        LocalDateTime from = report.getWeekStart();
        LocalDateTime to = from.plusDays(7);
        Match last = null;
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchDateTime() != null && !m.getMatchDateTime().isBefore(from)
                    && m.getMatchDateTime().isBefore(to) && DressingRoomWord.wordOf(m, club) != null
                    && (last == null || m.getMatchDateTime().isAfter(last.getMatchDateTime()))) {
                last = m;
            }
        }
        DressingRoomWord.Taken taken = last != null ? DressingRoomWord.taken(club, last) : null;
        if (taken == null) {
            return null;
        }
        Long other = club.getId().equals(last.getHomeClubId()) ? last.getAwayClubId() : last.getHomeClubId();
        Club them = game != null && other != null ? game.getClubById(other) : null;
        String opponent = them != null && them.getName() != null ? them.getName()
                : LanguageModLoader.getValue("trainer_note_the_match");
        return LanguageModLoader.format("trainer_note_word", opponent,
                LanguageModLoader.getValue(DressingRoomWord.nameKey(taken.kind())),
                LanguageModLoader.getValue(taken.tookKey()));
    }

    /** @return the note for the latest closed week of this club, or null before a week has closed */
    public static String latestNote(SaveGame game, Club club, TrainingRules rules) {
        List<TrainingWeekReport> r = of(club).getReports();
        if (r.isEmpty()) {
            return null;
        }
        return trainerNote(game, club, r.get(r.size() - 1), r.size() > 1 ? r.get(r.size() - 2) : null, rules);
    }

    // -------------------------------------------------------------------------------------------------- words

    /** STARS-02 (D46): the cuts of the squad condition's stars, its five words' thresholds ({@link #conditionKey}) */
    public static final double[] CONDITION_STAR_CUTS = { 40, 58, 72, 85 };
    /**
     * STARS-02 (D46): the cuts of a trainer's stars: a raw hand one or two (two from 6), ordinary three, capable four,
     * first-rate five ({@link #trainerKey}'s thresholds; the 6 is a placeholder, D30)
     */
    public static final double[] TRAINER_STAR_CUTS = { 6, 9, 14, 18 };
    /** STARS-02: how many points either side an applicant's letter leaves his skill in doubt (placeholder, D30) */
    public static final int HEARSAY_POINTS = 3;

    /** @return the bundle key of a condition in period words */
    public static String conditionKey(double c) {
        return c >= 85 ? "training_condition_5" : c >= 72 ? "training_condition_4" : c >= 58 ? "training_condition_3"
                : c >= 40 ? "training_condition_2" : "training_condition_1";
    }

    /** @return the bundle key of a week's effect on the men in period words */
    public static String effectKey(TrainingWeekReport r) {
        int net = r.getGains() - r.getLosses();
        if (r.getSessions() == 0) {
            return "training_effect_idle";
        }
        return net >= 5 ? "training_effect_good" : net >= 1 ? "training_effect_some"
                : net >= -1 ? "training_effect_none" : "training_effect_poor";
    }

    /** @return the bundle key of a trainer's skill in period words */
    public static String trainerKey(int skill) {
        return skill < 0 ? "training_trainer_none" : skill >= 18 ? "training_trainer_4"
                : skill >= 14 ? "training_trainer_3" : skill >= 9 ? "training_trainer_2" : "training_trainer_1";
    }

    private static boolean in(Match m, Club club) {
        return club.getId() != null && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()));
    }

    public static String nameOf(Player p) {
        if (p.getPerson() == null) {
            return "?";
        }
        String first = p.getPerson().getName() != null ? p.getPerson().getName() : "";
        String last = p.getPerson().getLastname() != null ? p.getPerson().getLastname() : "";
        return (first + " " + last).trim();
    }
}
