package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.futtoboru.engine.training.Training;

/**
 * The instant result (v1.0 with G-01 team sheets; moved out of {@link MatchSimulator} by E-17a with the same draws in
 * the same order, so seeded results are unchanged):
 * - strength comes from the eleven on each side's frozen sheet ({@link TeamStrength}: attack and defence by place,
 *   out of position and playing short cost, small shape / style / captain modifiers)
 * - home side x 1.15 (not at a neutral ground, P2-14)
 * - each side x a random 0.7..1.3, x its hurt factor (G-02: men hurt in the match), x its condition factor (G-09:
 *   {@link Training#sideFactor}, a few per cent either way)
 * - goals Poisson-distributed (CAL-00), the mean from each side's attack against the other's defence, cap 9
 * - each goal's scorer is one of the eleven, weighted by place and finishing ({@link TeamStrength#pickScorer})
 *
 * @author Geomancer86
 */
public final class InstantMatchEngine implements MatchEngine {

    // CAL-00 (D36-3): calibrated against the E-20 bands of the real 1888-89 season (4.45 goals a game, home / draw /
    // away 59 / 17 / 24) by MatchEngineCalibrationContractTest; change them only with that test's numbers.
    private static final double HOME_ADVANTAGE_MULTIPLIER = 1.18;
    private static final double RANDOMNESS_MIN = 0.8;
    private static final double RANDOMNESS_MAX = 1.2;
    /** Goals a side scores against a level opponent away from home. */
    private static final double BASE_MEAN_GOALS = 2.1;
    /** How hard the attack-against-defence share moves the mean (higher: the stronger side wins more). */
    private static final double STRENGTH_EXPONENT = 3.0;
    private static final int MAX_GOALS = 9;

    @Override
    public String id() {
        return INSTANT;
    }

    @Override
    public MatchOutcome play(MatchFixture fixture, RandomSource random) {
        Club homeClub = fixture.home();
        Club awayClub = fixture.away();
        TeamStrength homeStrength = TeamStrength.of(fixture.homeSheet(), TeamSheets.squadById(homeClub));
        TeamStrength awayStrength = TeamStrength.of(fixture.awaySheet(), TeamSheets.squadById(awayClub));

        // G-02 (D19-3): a passenger is worth less from his minute on, a man carried off nothing while off
        double homeHurt = hurtFactor(onField(fixture.homeSheet(), homeClub).size(), fixture.homeInjuries(),
                fixture.injuryRules());
        double awayHurt = hurtFactor(onField(fixture.awaySheet(), awayClub).size(), fixture.awayInjuries(),
                fixture.injuryRules());

        // G-09: the eleven's condition (training, matches) moves the side a little; no draw, so the dice stay the same
        homeHurt *= Training.sideFactor(onField(fixture.homeSheet(), homeClub));
        awayHurt *= Training.sideFactor(onField(fixture.awaySheet(), awayClub));

        double homeAdvantage = fixture.neutral() ? 1.0 : HOME_ADVANTAGE_MULTIPLIER;

        double homeRandom = RANDOMNESS_MIN + (random.nextDouble() * (RANDOMNESS_MAX - RANDOMNESS_MIN));
        double awayRandom = RANDOMNESS_MIN + (random.nextDouble() * (RANDOMNESS_MAX - RANDOMNESS_MIN));

        double homeAttack = homeStrength.attack() * homeAdvantage * homeRandom * homeHurt;
        double homeDefence = homeStrength.defence() * homeAdvantage * homeRandom * homeHurt;
        double awayAttack = awayStrength.attack() * awayRandom * awayHurt;
        double awayDefence = awayStrength.defence() * awayRandom * awayHurt;

        int homeScore = generateScore(homeAttack, awayDefence, random);
        int awayScore = generateScore(awayAttack, homeDefence, random);

        List<Long> homeScorers = scorers(fixture.homeSheet(), homeClub, fixture.homeInjuries(), homeScore, random);
        List<Long> awayScorers = scorers(fixture.awaySheet(), awayClub, fixture.awayInjuries(), awayScore, random);
        return new MatchOutcome(homeScore, awayScore, homeScorers, awayScorers);
    }

    /**
     * One draw per goal: a man of the sheet ({@link TeamStrength#pickScorer}); G-02: a man carried off for good
     * scores no more (kept simple: not at all in this match).
     */
    private static List<Long> scorers(TeamSheet sheet, Club club, List<MatchInjury> injuries, int goals,
            RandomSource random) {
        List<Long> ids = new ArrayList<>();
        if (goals > 0 && club.getPlayers() != null && !club.getPlayers().isEmpty()) {
            for (int i = 0; i < goals; i++) {
                Map<Long, Player> squad = TeamSheets.squadById(club);
                if (injuries != null && !injuries.isEmpty()) {
                    squad.values().removeIf(p -> p.getPerson() != null && injuries.stream().anyMatch(
                            in -> MatchInjuries.leftForGood(in) && p.getPerson().getId().equals(in.getPersonId())));
                }
                Player scorer = TeamStrength.pickScorer(sheet, squad, random);
                if (scorer != null && scorer.getPerson() != null) {
                    ids.add(scorer.getPerson().getId());
                }
            }
        }
        return ids;
    }

    /** G-02: the men on the sheet's places, in slot order (empty places: the side plays short). */
    static List<Player> onField(TeamSheet sheet, Club club) {
        List<Player> out = new ArrayList<>();
        if (sheet == null) {
            return out;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = sheet.getPlayerId(s) != null ? squad.get(sheet.getPlayerId(s)) : null;
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    /**
     * G-02: what the side is worth over the match next to the same men unhurt (1 when nobody is hurt; playing short
     * from kick-off is already in {@link TeamStrength}).
     */
    static double hurtFactor(int menOnField, List<MatchInjury> injuries, InjuryRules rules) {
        if (menOnField == 0 || injuries == null || injuries.isEmpty()) {
            return 1.0;
        }
        return MatchInjuries.effectiveMen(menOnField, injuries, rules) / menOnField;
    }

    /**
     * Goals for one side (CAL-00): a Poisson draw (one dice roll, inversion) whose mean is the calibrated base mean
     * times the side's attack share of the two strengths (1 when level) to the strength exponent.
     */
    static int generateScore(double teamStrength, double opponentStrength, RandomSource random) {
        double totalStrength = teamStrength + opponentStrength;
        double share = totalStrength > 0 ? teamStrength / totalStrength : 0.5;
        double mean = BASE_MEAN_GOALS * Math.pow(2 * share, STRENGTH_EXPONENT);
        double r = random.nextDouble();
        double p = Math.exp(-mean);
        double cumulative = p;
        int goals = 0;
        while (r > cumulative && goals < MAX_GOALS) {
            goals++;
            p *= mean / goals;
            cumulative += p;
        }
        return goals;
    }
}
