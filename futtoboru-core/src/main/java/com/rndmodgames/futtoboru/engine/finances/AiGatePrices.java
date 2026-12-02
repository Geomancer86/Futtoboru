package com.rndmodgames.futtoboru.engine.finances;

import java.time.DayOfWeek;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * GATE-02: the AI clubs choose their admission (League, Cup, Friendlies) like the player (D31), through
 * {@link GatePrice#step}. The rule is a placeholder (D30): each Monday a club looks at the fair price of its next home
 * match of the kind ({@link GatePrice#fairPence}, from the two clubs' form) and moves one step toward the sourced step
 * nearest to it (the lower one on a tie). A club whose fair price is its data price never makes a choice.
 * Deterministic: no draw.
 */
public final class AiGatePrices {

    private static final int[] KINDS = { Match.LEAGUE_MATCH, Match.CUP_MATCH, Match.FRIENDLY_MATCH };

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

    /** Moves each of the club's prices one step toward the step nearest its fair price. */
    public static void review(SaveGame game, Club club, LocalDate today) {
        ClubEconomy economy = ClubEconomies.of(game, club, today);
        for (int kind : KINDS) {
            double target = target(game, club, economy, kind, today);
            double now = GatePrice.pence(club, economy, kind);
            if (target != now) {
                GatePrice.step(game, club, kind, target > now ? 1 : -1, today);
            }
        }
    }

    /** The step nearest the fair price of the club's next home match of {@code kind} (an average fixture without one). */
    public static double target(SaveGame game, Club club, ClubEconomy economy, int kind, LocalDate today) {
        Long away = null;
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() == kind && club.getId().equals(m.getHomeClubId())
                    && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isBefore(today)) {
                away = m.getAwayClubId();
                break;
            }
        }
        double fair = GatePrice.fairPence(economy, kind, GatePrice.pull(game, club, away, kind));
        double best = Double.NaN;
        for (double s : economy.getAdmissionSteps()) {
            if (Double.isNaN(best) || Math.abs(s - fair) < Math.abs(best - fair)) {
                best = s;
            }
        }
        return best;
    }
}
