package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * G-09: a club's training: the week's plan (one activity a day Monday to Saturday; Sunday is rest), its intensity,
 * the special weeks away booked before cup ties, and the reports of the last weeks. Kept on its {@link Club} (saved
 * with it, optional: an older save reads it as null and the club trains to its era's default plan).
 *
 * <p>Until the player sets his own plan ({@link #isChosen()}), a club trains to the era plan of
 * {@code gamedata/core/training/plans.json}; every AI club does.
 */
public class ClubTraining implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Monday to Saturday. */
    public static final int DAYS = 6;

    /** Activity data ids, Monday first; empty until the player sets a plan. */
    private List<String> days = new ArrayList<>();
    /** Intensity data id; null = the era plan's. */
    private String intensity;
    /** True once the player set this club's plan (AI clubs never do). */
    private Boolean chosen;
    /** True once the secretary settled the week in any way ({@link #isSettled()}). */
    private Boolean settled;
    /**
     * SHEET-ECS (D31): true while the player's club trains to the week its trainer set by the AI clubs' rule, because
     * the secretary never set one (optional; null = no).
     */
    private Boolean trainerWeek;
    /** SHEET-INDIV: true once the player set or stopped a man's own work: the trainer then leaves them to him (null = no) */
    private Boolean ownIndividual;
    /** SHEET-METHODS: who set the club's methods last: true the trainer, false the player, null neither (an older save too) */
    private Boolean trainerRegime;
    /** TR-2t: the plan template id the week came from (null = set by hand or the era plan untouched). */
    private String template;
    private List<SpecialTrainingWeek> weeks = new ArrayList<>();
    /** TRN-03a: the trainer's methods the secretary set, kind to method id (optional: an older save has none). */
    private java.util.Map<String, String> regime;
    /** TRN-03a: true when the club could not pay its regime on a Monday and dropped back to the plain methods. */
    private Boolean regimeLapsed;
    /** TR-5a: the weekdays (0 = Monday .. 5 = Saturday) whose session the secretary handed to the captain (optional). */
    private List<Integer> captainDays;
    /** TR-5a: the committee man invited to the walks (his full name) and the Monday of the week he was asked for. */
    private String guest;
    private LocalDateTime guestWeek;
    /** TR-6a: an AI club's training profile id (hard, careful, thrifty) and the trainer it was drawn for (optional). */
    private String profile;
    private Long profileTrainer;
    /** TR-6a: pence the club has spent on training (regimes and weeks away) since the game began (optional). */
    private Long spentPence;
    /**
     * TR-2: the standing week grid when it holds more than {@link #days} (afternoons, paces of a cell's own); null =
     * the single-session week of {@link #days} (optional: an older save trains to its template's grid).
     */
    private TrainingGrid grid;
    /** TR-2: a grid for one week only (the Monday it is for); afterwards the standing week again (optional). */
    private TrainingGrid weekGrid;
    private LocalDateTime weekGridStart;
    /** The week being trained (closed every Monday into {@link #reports}). */
    private TrainingWeekReport current;
    /** The last weeks, oldest first. */
    private List<TrainingWeekReport> reports = new ArrayList<>();

    public ClubTraining() {
    }

    public List<String> getDays() {
        if (days == null) {
            days = new ArrayList<>();
        }
        return days;
    }

    public void setDays(List<String> days) {
        this.days = days != null ? new ArrayList<>(days) : new ArrayList<>();
    }

    public String getIntensity() {
        return intensity;
    }

    public void setIntensity(String intensity) {
        this.intensity = intensity;
    }

    public boolean isChosen() {
        return Boolean.TRUE.equals(chosen) && getDays().size() == DAYS;
    }

    public void setChosen(boolean chosen) {
        this.chosen = chosen;
    }

    /** SHEET-INDIV: see {@link #ownIndividual} */
    public boolean isOwnIndividual() {
        return Boolean.TRUE.equals(ownIndividual);
    }

    public void setOwnIndividual(boolean ownIndividual) {
        this.ownIndividual = ownIndividual ? Boolean.TRUE : null;
    }

    /** SHEET-METHODS: the methods are the trainer's to set: he set them last, or nobody ever did */
    public boolean isTrainerRegime() {
        return trainerRegime != null ? trainerRegime : getRegime().isEmpty();
    }

    public void setTrainerRegime(boolean trainerRegime) {
        this.trainerRegime = trainerRegime;
    }

    public boolean isTrainerWeek() {
        return Boolean.TRUE.equals(trainerWeek);
    }

    public void setTrainerWeek(boolean trainerWeek) {
        this.trainerWeek = trainerWeek ? Boolean.TRUE : null;
    }

    /**
     * Playtest 4 Dec (sitting 3, bug 5): true once the secretary settled the week in any way: his own plan, a template,
     * the week handed back to the trainer, the grid edited. The pre-season letter "The training of the men" is answered
     * by any of these, not only by a hand-made plan (optional: an older save reads null).
     */
    public boolean isSettled() {
        return Boolean.TRUE.equals(settled);
    }

    public void setSettled(boolean settled) {
        this.settled = settled;
    }

    public String getTemplate() {
        return template;
    }

    public void setTemplate(String template) {
        this.template = template;
    }

    public List<SpecialTrainingWeek> getWeeks() {
        if (weeks == null) {
            weeks = new ArrayList<>();
        }
        return weeks;
    }

    public TrainingWeekReport getCurrent() {
        return current;
    }

    public void setCurrent(TrainingWeekReport current) {
        this.current = current;
    }

    public List<TrainingWeekReport> getReports() {
        if (reports == null) {
            reports = new ArrayList<>();
        }
        return reports;
    }

    /** @return kind to method id of the regime (empty = the plain methods of the era) */
    public java.util.Map<String, String> getRegime() {
        if (regime == null) {
            regime = new java.util.LinkedHashMap<>();
        }
        return regime;
    }

    public boolean isRegimeLapsed() {
        return Boolean.TRUE.equals(regimeLapsed);
    }

    public void setRegimeLapsed(boolean regimeLapsed) {
        this.regimeLapsed = regimeLapsed ? Boolean.TRUE : null;
    }

    /** @return the weekdays (0 = Monday) handed to the captain (never null) */
    public List<Integer> getCaptainDays() {
        if (captainDays == null) {
            captainDays = new ArrayList<>();
        }
        return captainDays;
    }

    public boolean isCaptainDay(int weekday) {
        return captainDays != null && captainDays.contains(weekday);
    }

    /** Hands that weekday's session to the captain (or takes it back). */
    public void setCaptainDay(int weekday, boolean captain) {
        List<Integer> d = getCaptainDays();
        d.remove(Integer.valueOf(weekday));
        if (captain) {
            d.add(weekday);
        }
        if (d.isEmpty()) {
            captainDays = null;
        }
    }

    /** @return the committee man asked to this week's walks (his full name), or null */
    public String getGuest() {
        return guest;
    }

    public LocalDateTime getGuestWeek() {
        return guestWeek;
    }

    /** Asks that committee man to the walks of the week starting {@code weekStart} (null name: withdraws). */
    public void setGuest(String guest, LocalDateTime weekStart) {
        this.guest = guest;
        this.guestWeek = guest != null ? weekStart : null;
    }

    /** @return the AI club's training profile id, or null (none drawn: the player's club, an older save) */
    public String getProfile() {
        return profile;
    }

    public Long getProfileTrainer() {
        return profileTrainer;
    }

    public void setProfile(String profile, Long trainerId) {
        this.profile = profile;
        this.profileTrainer = trainerId;
    }

    // TR-7a: the player's club's rival-news memory (optional: an older save reads null)
    private LocalDateTime rivalNewsOn;
    private java.util.Map<String, String> rivalNewsSeen; // club id -> ISO date

    /** @return the day the last rival training line ran, or null */
    public java.time.LocalDate getRivalNewsOn() {
        return rivalNewsOn != null ? rivalNewsOn.toLocalDate() : null;
    }

    /** @return the day a rival club's training line last ran, or null */
    public java.time.LocalDate getRivalNewsOf(Long clubId) {
        String at = rivalNewsSeen != null ? rivalNewsSeen.get(String.valueOf(clubId)) : null;
        return at != null ? java.time.LocalDate.parse(at) : null;
    }

    public void setRivalNews(Long clubId, java.time.LocalDate day) {
        rivalNewsOn = day.atStartOfDay();
        if (rivalNewsSeen == null) {
            rivalNewsSeen = new java.util.HashMap<>();
        }
        rivalNewsSeen.put(String.valueOf(clubId), day.toString());
    }

    /** @return TR-2: the standing grid with afternoons or paces of its own, or null (the single-session week) */
    public TrainingGrid getGrid() {
        return grid;
    }

    public void setGrid(TrainingGrid grid) {
        this.grid = grid;
    }

    /** @return TR-2: the one-week grid, or null */
    public TrainingGrid getWeekGrid() {
        return weekGrid;
    }

    /** @return the Monday the one-week grid is for, or null */
    public LocalDateTime getWeekGridStart() {
        return weekGridStart;
    }

    /** TR-2: a grid for the week starting {@code weekStart} only (null grid: none). */
    public void setWeekGrid(TrainingGrid grid, LocalDateTime weekStart) {
        this.weekGrid = grid;
        this.weekGridStart = grid != null ? weekStart : null;
    }

    /** TR-IND: the men on individual work (optional: null when none, an older save reads none). */
    private List<IndividualWork> individual;

    /** @return TR-IND: the men on individual work (a live list; never null) */
    public List<IndividualWork> getIndividual() {
        return individual != null ? individual : java.util.Collections.emptyList();
    }

    /** @return TR-IND: the man's individual work, or null */
    public IndividualWork workOf(Long playerId) {
        if (individual != null && playerId != null) {
            for (IndividualWork w : individual) {
                if (playerId.equals(w.getPlayer())) {
                    return w;
                }
            }
        }
        return null;
    }

    /** TR-IND: sets (replaces) a man's individual work; null work stops his. */
    public void putWork(Long playerId, IndividualWork work) {
        if (individual != null) {
            individual.removeIf(w -> playerId != null && playerId.equals(w.getPlayer()));
        }
        if (work != null) {
            if (individual == null) {
                individual = new ArrayList<>();
            }
            individual.add(work);
        }
        if (individual != null && individual.isEmpty()) {
            individual = null;
        }
    }

    /** TR-IND: drops every work the test rejects. */
    public void dropWork(java.util.function.Predicate<IndividualWork> drop) {
        if (individual != null) {
            individual.removeIf(drop);
            if (individual.isEmpty()) {
                individual = null;
            }
        }
    }

    /** @return pence spent on training since the game began */
    public long getSpentPence() {
        return spentPence != null ? spentPence : 0L;
    }

    public void addSpentPence(long pence) {
        spentPence = getSpentPence() + pence;
    }
}
