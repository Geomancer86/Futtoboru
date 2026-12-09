package com.rndmodgames.futtoboru.engine.finances;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Rules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * E-05 (MATCH_ERA_ATMOSPHERE.md 3.3): what a night under the lamps does to the gate. The crowd the friendly draws is
 * multiplied by the curiosity ({@code gateMultiplier}), less when the ground has already shown the lamps within
 * {@code noveltySeasons} seasons ({@code noveltyDecay}), its bonus halved in rain; the admission is multiplied by
 * {@code admissionMultiplier}. Everything else (capacity cap, visitors' take) is the ordinary friendly path. All numbers
 * are placeholders from {@code era/exhibitions.json}.
 */
public final class ExhibitionGate {

    private ExhibitionGate() {
    }

    /** The crowd factor for a night after {@code priorAtGround} earlier exhibitions at the ground in the novelty span. */
    public static double crowdFactor(Rules rules, int priorAtGround, boolean wet) {
        double mult = rules.gateMultiplier();
        if (wet && rules.rainHalvesBonus()) {
            mult = 1 + (mult - 1) / 2;
        }
        return priorAtGround > 0 ? mult * rules.noveltyDecay() : mult;
    }

    /** Exhibitions at {@code home}'s ground (as host) in the {@code noveltySeasons} seasons before {@code match}'s. */
    public static int priorAtGround(SaveGame game, Rules rules, Match match) {
        if (match.getMatchDateTime() == null || match.getHomeClubId() == null) {
            return 0;
        }
        int season = ContractCalendar.seasonOf(match.getMatchDateTime().toLocalDate());
        Set<Long> seen = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c == null) {
                continue;
            }
            for (List<Match> list : java.util.Arrays.asList(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list == null ? List.<Match>of() : list) {
                    if (m != null && m != match && m.getExhibition() != null && m.getMatchDateTime() != null
                            && match.getHomeClubId().equals(m.getHomeClubId())
                            && !java.util.Objects.equals(m.getId(), match.getId())) {
                        int s = ContractCalendar.seasonOf(m.getMatchDateTime().toLocalDate());
                        if (s <= season && s > season - rules.noveltySeasons()
                                && m.getMatchDateTime().isBefore(match.getMatchDateTime())) {
                            seen.add(m.getId());
                        }
                    }
                }
            }
        }
        return seen.size();
    }

    /** The crowd factor of {@code match} (1.0 for an ordinary match or without rules). */
    public static double crowdFactorOf(SaveGame game, Match match, boolean wet) {
        Rules rules = rulesOf(match);
        double lamps = rules == null ? 1.0 : crowdFactor(rules, priorAtGround(game, rules, match), wet);
        return lamps * com.rndmodgames.futtoboru.engine.temporal.GalaArranger.crowdFactor(match); // GALA-01
    }

    /** The admission multiplier of {@code match} (1.0 for an ordinary match or without rules). */
    public static double admissionFactorOf(Match match) {
        Rules rules = rulesOf(match);
        return rules == null ? 1.0 : rules.admissionMultiplier();
    }

    private static Rules rulesOf(Match match) {
        if (match == null || match.getExhibition() == null) {
            return null;
        }
        var data = DatabaseLoader.getInstance().getGameData();
        return data == null ? null : data.exhibitions().rules();
    }
}
