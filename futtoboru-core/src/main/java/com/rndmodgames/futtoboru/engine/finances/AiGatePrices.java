package com.rndmodgames.futtoboru.engine.finances;

import java.time.DayOfWeek;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GATE-02: the AI clubs choose their admission (League, Cup, Friendlies) like the player (D31), through
 * {@link GatePrice#step}. The rule is a placeholder (D30): each Monday a club looks at the fair price of its next home
 * match of the kind ({@link GatePrice#fairPence}, from the two clubs' form: where they stand in the table) and aims at
 * the sourced step nearest to it (the lower one on a tie); then its last gate of the kind moves the aim a step (a thin
 * gate cheaper, a full house dearer), and a club deep in debt a step dearer. It moves one step a week toward the aim and
 * keeps why ({@link AdmissionChoice#getWhy}, a {@code gate_why_*} key). Deterministic: no draw.
 */
public final class AiGatePrices {

    private static final int[] KINDS = { Match.LEAGUE_MATCH, Match.CUP_MATCH, Match.FRIENDLY_MATCH };

    /** A League or Cup gate under this share of the ground is thin (placeholder, D30). */
    static final double THIN_FILL = 0.2;
    /** A League or Cup gate at this share of the ground or more is a full house (placeholder, D30). */
    static final double FULL_FILL = 0.9;
    /** From this debt level ({@link BudgetManager#debtLevel}: half the facility) a club asks a step more (placeholder). */
    static final int DEBT_LEVEL = 2;

    public static final String WHY_FORM_UP = "gate_why_form_up";
    public static final String WHY_FORM_DOWN = "gate_why_form_down";
    public static final String WHY_FULL = "gate_why_full";
    public static final String WHY_THIN = "gate_why_thin";
    public static final String WHY_DEBT = "gate_why_debt";
    public static final String WHY_USUAL = "gate_why_usual";

    /** The price a club aims at for a kind of match, and why. */
    public record Aim(double pence, String why) {
    }

    private AiGatePrices() {
    }

    /** On a Monday, every club but the player's reviews its three prices. */
    public static void weekly(SaveGame game) {
        if (game == null || game.getGameDate() == null) {
            return;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        if (today.getDayOfWeek() != DayOfWeek.MONDAY) {
            return;
        }
        for (Club club : game.getAllClubs()) {
            if (club != null && club.getId() != null && club.getStadium() != null && !Shortlists.isHuman(game, club)) {
                review(game, club, today);
            }
        }
    }

    /** Moves each of the club's prices one step toward its aim, and keeps why. */
    public static void review(SaveGame game, Club club, LocalDate today) {
        ClubEconomy economy = ClubEconomies.of(game, club, today);
        for (int kind : KINDS) {
            Aim aim = aim(game, club, economy, kind, today);
            double now = GatePrice.pence(club, economy, kind);
            if (aim.pence() != now) {
                GatePrice.step(game, club, kind, aim.pence() > now ? 1 : -1, today);
                if (club.getAdmissionChoice() != null) {
                    club.getAdmissionChoice().setWhy(kind, aim.why() != null ? aim.why() : WHY_USUAL);
                }
            }
        }
    }

    /** The step the club aims at for its next home match of {@code kind} (an average fixture without one). */
    public static double target(SaveGame game, Club club, ClubEconomy economy, int kind, LocalDate today) {
        return aim(game, club, economy, kind, today).pence();
    }

    /**
     * The aim and its why: the step nearest the fair price (why: the form, when it is off the data price), a step
     * either way for the last gate (thin or full), a step dearer in debt. The last reason that moved the aim is the why.
     */
    public static Aim aim(SaveGame game, Club club, ClubEconomy economy, int kind, LocalDate today) {
        Long away = null;
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() == kind && club.getId().equals(m.getHomeClubId())
                    && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isBefore(today)) {
                away = m.getAwayClubId();
                break;
            }
        }
        double fair = GatePrice.fairPence(economy, kind, GatePrice.pull(game, club, away, kind));
        double[] steps = economy.getAdmissionSteps();
        int at = 0;
        for (int i = 1; i < steps.length; i++) {
            if (Math.abs(steps[i] - fair) < Math.abs(steps[at] - fair)) {
                at = i;
            }
        }
        double data = economy.admissionPence(kind);
        String why = steps[at] > data ? WHY_FORM_UP : steps[at] < data ? WHY_FORM_DOWN : null;
        int gate = lastGate(club, kind, today);
        if (gate != 0) {
            at += gate;
            why = gate > 0 ? WHY_FULL : WHY_THIN;
        }
        if (BudgetManager.debtLevel(club) >= DEBT_LEVEL) {
            at++;
            why = WHY_DEBT;
        }
        at = Math.max(0, Math.min(steps.length - 1, at));
        return new Aim(steps[at], steps[at] == data && why != null && !WHY_DEBT.equals(why) ? null : why);
    }

    /**
     * The club's last home gate of {@code kind} before {@code today}: -1 thin, +1 a full house, 0 ordinary or none. A
     * League or Cup gate by the share of the ground it filled; a friendly by its gate against the forecast fixed at
     * agreement (under the low end thin, at the high end full).
     */
    static int lastGate(Club club, int kind, LocalDate today) {
        Match last = null;
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() == kind && club.getId().equals(m.getHomeClubId())
                    && m.getVenue() == null && Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                    && m.getMatchDateTime().toLocalDate().isBefore(today)
                    && (last == null || m.getMatchDateTime().isAfter(last.getMatchDateTime()))) {
                last = m;
            }
        }
        if (last == null) {
            return 0;
        }
        if (kind == Match.FRIENDLY_MATCH) {
            if (last.getExpectedGate() == null || last.getMatchRevenue() == null
                    || last.getExpectedGate().getLow() == null || last.getExpectedGate().getHigh() == null) {
                return 0;
            }
            if (last.getMatchRevenue().compareTo(last.getExpectedGate().getLow()) < 0) {
                return -1;
            }
            return last.getMatchRevenue().compareTo(last.getExpectedGate().getHigh()) >= 0 ? 1 : 0;
        }
        Integer capacity = club.getStadium() != null ? club.getStadium().getCapacity() : null;
        if (capacity == null || capacity <= 0 || last.getAttendance() == null) {
            return 0;
        }
        double fill = (double) last.getAttendance() / capacity;
        return fill < THIN_FILL ? -1 : fill >= FULL_FILL ? 1 : 0;
    }

    /**
     * "League gate raised to 6d: the club is in debt." for the last move of the club's League price, or null when the
     * club never moved it (the player's club, or an AI club at its data price).
     */
    public static String whyLine(Club club) {
        AdmissionChoice choice = club != null ? club.getAdmissionChoice() : null;
        String why = choice != null ? choice.getWhy(Match.LEAGUE_MATCH) : null;
        Integer pence = choice != null ? choice.get(Match.LEAGUE_MATCH) : null;
        if (why == null || pence == null) {
            return null;
        }
        return LanguageModLoader.format(why, Money.format(ClubEconomy.pounds(pence)));
    }
}
