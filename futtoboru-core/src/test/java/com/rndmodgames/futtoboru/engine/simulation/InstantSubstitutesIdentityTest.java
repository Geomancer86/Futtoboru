package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;

/**
 * SUB-03 (D73): the instant result with the shipped eras is the same, draw for draw, whether or not a bench is named:
 * a seeded double round robin of twelve clubs (1888 and 1965 dates, men carried off and passengers on both sides) is
 * hashed and pinned to the hash the engine gave before substitutes existed (computed on the pre-SUB-03 code).
 */
class InstantSubstitutesIdentityTest {

    /**
     * The season's outcome hash on the code before SUB-03 (re-pin only with a change meant to move results).
     * CAL65-FIX (D78) re-pinned it: the post-war scoring level moves the 1965 half of the fixtures (was ac0f737b1d8ce9e4).
     * NAT66C-05 (a7d6ea665) re-pinned it: a goalkeeper almost never scores; with KEEPER_SCORING at 1 the old hash
     * 06fd3ffe3ae3dd6e comes back, so nothing else moved.
     */
    private static final String PINNED = "3101c7977bae907f";

    private static final LocalDateTime OLD = LocalDateTime.of(1888, 9, 8, 15, 30);
    private static final LocalDateTime POSTWAR = LocalDateTime.of(1965, 9, 4, 15, 0);

    @Test
    void anEmptyOrUnusableBenchLeavesEveryResultAsItWas() throws Exception {
        assertEquals(PINNED, seasonHash(false), "no bench");
        // ER65-03: the shipped League allows one from 1965-66, so the bench case reads an era that allows none
        EraTestOverride.load(EraTestOverride.withSubstitutes(0, "NONE"));
        try {
            assertEquals(PINNED, seasonHash(true), "a bench named under eras that allow no substitute");
        } finally {
            EraTestOverride.clear();
        }
    }

    static String seasonHash(boolean bench) throws Exception {
        List<Club> clubs = new ArrayList<>();
        for (int c = 0; c < 12; c++) {
            clubs.add(MatchEngineContractTests.club(c + 1, 1000L + 100L * c, 10 + (c * 7) % 8));
        }
        InstantMatchEngine engine = new InstantMatchEngine();
        RandomSource root = RandomSource.seeded(1965);
        StringBuilder all = new StringBuilder();
        int n = 0;
        for (int h = 0; h < clubs.size(); h++) {
            for (int a = 0; a < clubs.size(); a++) {
                if (h == a) {
                    continue;
                }
                n++;
                Club home = clubs.get(h);
                Club away = clubs.get(a);
                TeamSheet hs = sheet(home, bench);
                TeamSheet as = sheet(away, bench);
                List<MatchInjury> hi = n % 3 == 0 ? List.of(new MatchInjury(person(home, hs, n % 11),
                        InjuryKind.CARRIED_OFF, 5 + n % 80, n % 2 == 0 ? 60 + n % 20 : null, 7)) : List.of();
                List<MatchInjury> ai = n % 4 == 0 ? List.of(new MatchInjury(person(away, as, (n + 5) % 11),
                        InjuryKind.PASSENGER, 3 + n % 85, null, 3)) : List.of();
                String key = "s" + n;
                MatchFixture f = new MatchFixture(key, home, away, n % 2 == 0 ? OLD : POSTWAR, MatchWeather.DRY,
                        false, hs, as, hi, ai, InjuryRules.DEFAULTS);
                all.append(describe(engine.play(f, root.fork("match:" + key)))).append('\n');
            }
        }
        byte[] d = MessageDigest.getInstance("SHA-256").digest(all.toString().getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(d).substring(0, 16);
    }

    /** Every part of an outcome the engine drew before SUB-03 (not the record's text, which grows with new parts). */
    private static String describe(MatchOutcome o) {
        return o.homeGoals() + "-" + o.awayGoals() + " " + o.homeScorerIds() + " " + o.awayScorerIds() + " "
                + o.halfTime() + " " + o.toss() + " " + o.penalties() + " " + injuries(o.homeInjuries()) + " "
                + injuries(o.awayInjuries());
    }

    private static String injuries(List<MatchInjury> list) {
        if (list == null) {
            return "-";
        }
        StringBuilder b = new StringBuilder();
        for (MatchInjury i : list) {
            b.append(i.getPersonId()).append(':').append(i.getKind()).append(':').append(i.getMinute()).append(':')
                    .append(i.getCall()).append(':').append(i.getWorsenedMinute()).append(';');
        }
        return b.toString();
    }

    private static TeamSheet sheet(Club club, boolean bench) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        if (bench) {
            List<Long> reserves = new ArrayList<>();
            for (Player p : TeamSheets.available(club)) {
                if (!s.isSelected(p.getId())) {
                    reserves.add(p.getId());
                }
            }
            s.setBench(reserves);
        }
        return s;
    }

    private static Long person(Club club, TeamSheet sheet, int slot) {
        Player p = TeamSheets.squadById(club).get(sheet.getPlayerId(slot));
        return p.getPerson().getId();
    }
}
