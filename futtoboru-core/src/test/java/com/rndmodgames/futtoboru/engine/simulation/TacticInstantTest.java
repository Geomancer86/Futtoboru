package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.function.Consumer;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;

/**
 * TAC-02: the tactic on the instant result. The default tactic (and the plain tactic of any old shape and style) plays
 * bit for bit as before TAC-02 (a hash pinned on the pre-TAC-02 code); a chosen step shows its stated effect over many
 * paired matches (same seeds, so the only difference is the tactic).
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class TacticInstantTest {

    /** The pre-TAC-02 instant engine's results over {@link #pinned}'s matches (pinned on origin/develop 31c513f01;
     * re-pinned after b3/VH-4b, which deliberately moves form on the instant result: drink and illness dips;
     * and after NAT66C-05, a goalkeeper almost never scores: KEEPER_SCORING at 1 gives the old 5853981247844969932). */
    static final long PINNED = -5446695911296739714L;

    private static final LocalDateTime KICK_OFF = LocalDateTime.of(1888, 9, 8, 15, 30);

    private static MatchWeather weather(int i) {
        switch (i % 4) {
        case 1:
            return new MatchWeather(Surface.MUDDY, PitchConditions.WATERLOGGED);
        case 2:
            return new MatchWeather(Surface.FROZEN, PitchConditions.DRY);
        case 3:
            return MatchWeather.DRY.withWind(MatchWeather.Wind.STRONG, false);
        default:
            return MatchWeather.DRY;
        }
    }

    /** A sheet for {@code club}, with the match's shape and style as an old sheet had them. */
    private static TeamSheet oldSheet(Club club, int i, boolean home) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        // the shapes an old sheet could have (TAC-03's one-back 1-3-6 came later)
        TeamShape[] shapes = {TeamShape.TWO_THREE_FIVE, TeamShape.TWO_TWO_SIX, TeamShape.ONE_TWO_SEVEN};
        s.reshape(shapes[(i / 4 + (home ? 0 : 1)) % shapes.length]);
        s.setStyle((i / 3 + (home ? 1 : 0)) % 2 == 0 ? ClubStyle.DRIBBLING : ClubStyle.COMBINATION);
        return s;
    }

    /** FNV-1a over every match's score, half-time and scorers. */
    private static long hash(int matches, Consumer<TeamSheet[]> tactics) {
        InstantMatchEngine engine = new InstantMatchEngine();
        long h = 0xcbf29ce484222325L;
        for (int i = 0; i < matches; i++) {
            Club home = MatchEngineContractTests.club(1, 100, 11 + i % 5);
            Club away = MatchEngineContractTests.club(2, 200, 11 + (i / 5) % 5);
            TeamSheet[] sheets = { oldSheet(home, i, true), oldSheet(away, i, false) };
            tactics.accept(sheets);
            MatchFixture f = new MatchFixture("pin" + i, home, away, KICK_OFF, weather(i), false, sheets[0],
                    sheets[1], java.util.List.of(), java.util.List.of(), InjuryRules.current());
            MatchOutcome o = engine.play(f, RandomSource.seeded(1888 + i).fork("match:pin" + i));
            String line = o.homeGoals() + "-" + o.awayGoals() + " " + o.halfTime() + " " + o.homeScorerIds() + " "
                    + o.awayScorerIds() + ";";
            for (int k = 0; k < line.length(); k++) {
                h ^= line.charAt(k);
                h *= 0x100000001b3L;
            }
        }
        return h;
    }

    static long pinned() {
        return hash(400, s -> {
        });
    }

    @Test
    void theDefaultTacticIsBitIdenticalToThePreTacticEngine() {
        long legacy = pinned();
        assertEquals(PINNED, legacy, "old sheets (no tactic) play as before TAC-02");
        long explicit = hash(400, s -> {
            for (TeamSheet sheet : s) {
                sheet.applyTactic(Tactic.fromLegacy(Tactic.DEFAULT_ID, sheet.getShape(), sheet.getStyle(), KICK_OFF));
            }
        });
        assertEquals(PINNED, explicit, "the plain tactic of an old shape and style plays as before TAC-02");
    }

    /** Goals for and against the home side over paired matches, with {@code setting:step} on the home sheet. */
    private static int[] goals(String setting, String step, int matches, MatchWeather weather) {
        InstantMatchEngine engine = new InstantMatchEngine();
        int gf = 0;
        int ga = 0;
        long sq = 0;
        for (int i = 0; i < matches; i++) {
            Club home = MatchEngineContractTests.club(1, 100, 13);
            Club away = MatchEngineContractTests.club(2, 200, 13);
            TeamSheet hs = MatchEngineContractTests.sheet(home);
            if (setting != null) {
                Tactic t = Tactic.fromLegacy("t1", TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION, KICK_OFF);
                t.setStep(setting, step);
                hs.applyTactic(t);
            }
            MatchFixture f = new MatchFixture("eff" + i, home, away, KICK_OFF, weather, false, hs,
                    MatchEngineContractTests.sheet(away), java.util.List.of(), java.util.List.of(),
                    InjuryRules.current());
            MatchOutcome o = engine.play(f, RandomSource.seeded(7000 + i).fork("match:eff" + i));
            gf += o.homeGoals();
            ga += o.awayGoals();
            int diff = o.homeGoals() - o.awayGoals();
            sq += (long) diff * diff;
        }
        return new int[] { gf, ga, (int) sq };
    }

    @Test
    void stayHomeLowersGoalsAgainst() {
        int[] base = goals(null, null, 2000, MatchWeather.DRY);
        int[] home = goals("backs", "stayHome", 2000, MatchWeather.DRY);
        assertTrue(home[1] < base[1], "stay home lets in fewer: " + home[1] + " vs " + base[1]);
        assertTrue(home[0] < base[0], "and scores fewer: " + home[0] + " vs " + base[0]);
    }

    @Test
    void loftedPassingRaisesVariance() {
        int[] base = goals(null, null, 3000, MatchWeather.DRY);
        int[] lofted = goals("height", "lofted", 3000, MatchWeather.DRY);
        assertTrue(lofted[2] > base[2], "a less predictable side: " + lofted[2] + " vs " + base[2]);
    }

    @Test
    void loftedPassingFailsInAHighWind() {
        MatchWeather gale = MatchWeather.DRY.withWind(MatchWeather.Wind.STRONG, true);
        int[] calm = goals("height", "lofted", 2000, MatchWeather.DRY);
        int[] windy = goals("height", "lofted", 2000, gale);
        int[] baseWindy = goals(null, null, 2000, gale);
        int[] baseCalm = goals(null, null, 2000, MatchWeather.DRY);
        // across the ground the wind favours no end, so the plain side scores the same; lofted loses its edge
        assertEquals(baseCalm[0], baseWindy[0]);
        assertTrue(windy[0] < calm[0], "lofted scores fewer in the wind: " + windy[0] + " vs " + calm[0]);
    }

    @Test
    void longPassingCountersBacksPlayingUp() {
        InstantMatchEngine engine = new InstantMatchEngine();
        int plain = 0;
        int countered = 0;
        for (int i = 0; i < 1500; i++) {
            Club home = MatchEngineContractTests.club(1, 100, 13);
            Club away = MatchEngineContractTests.club(2, 200, 13);
            Tactic rushes = Tactic.fromLegacy("t1", TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION, KICK_OFF);
            rushes.setStep("passing", "longRushes");
            Tactic up = Tactic.fromLegacy("t1", TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION, KICK_OFF);
            up.setStep("backs", "playUp");
            for (int pass = 0; pass < 2; pass++) {
                TeamSheet hs = MatchEngineContractTests.sheet(home);
                hs.applyTactic(rushes);
                TeamSheet as = MatchEngineContractTests.sheet(away);
                if (pass == 1) {
                    as.applyTactic(up);
                }
                MatchFixture f = new MatchFixture("ctr" + i, home, away, KICK_OFF, MatchWeather.DRY, false, hs, as,
                        java.util.List.of(), java.util.List.of(), InjuryRules.current());
                int g = engine.play(f, RandomSource.seeded(9000 + i).fork("match:ctr" + i)).homeGoals();
                if (pass == 0) {
                    plain += g;
                } else {
                    countered += g;
                }
            }
        }
        assertTrue(countered > plain, "the ball over the top beats backs playing up: " + countered + " vs " + plain);
    }
}
