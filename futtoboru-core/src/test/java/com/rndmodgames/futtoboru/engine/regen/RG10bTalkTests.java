package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.recruitment.RG10bTalkHint;

/** RG-10b: the player's Candidates ranking adds the same interest an AI club does; the hint hears only its own talk. */
class RG10bTalkTests {

    private static final RandomSource ROOT = RandomSource.seeded(17L);

    private static HypeClaim press(Player man) {
        HypeClaim c = new HypeClaim();
        c.setSubject(man.getId());
        c.setKind(HypeClaim.NEXT);
        c.setComparedTo("A:star-1860");
        c.setComparedLabel("Nick Star");
        c.setBy("paper:england");
        c.setByKind(HypeClaim.BY_PRESS);
        c.setSize(0.95);
        c.setLo(0.85);
        c.setHi(1.0);
        c.setConfidence(0.8);
        return c;
    }

    private static Player man(SaveGame g) {
        return g.getAllClubs().get(0).getPlayers().get(0);
    }

    @Test
    void thePlayersRankingAndAnAiClubsAddTheSameInterestForTheSameReading() {
        SaveGame g = HypeTests.world(false);
        g.getHypeClaims().add(press(man(g)));
        Club club = g.getAllClubs().get(1);
        double interest = HypeEffects.interest(g, club, man(g), ROOT);
        assertTrue(interest > 0);
        double ai = HypeEffects.withTalk(g, club, p -> 0.5, ROOT).applyAsDouble(man(g)) - 0.5;
        assertEquals(interest, ai, 1e-9, "the AI adds the interest");
        double player = CandidateOpinions.talk(g, club, man(g), ROOT);
        assertEquals(interest * 20.0, player, 1e-9, "the player's ranking adds the same interest, on its scale");
        var trainer = new CandidateOpinions.Opinion(3, "perceive_conf_sure", 12f);
        var favour = new CandidateOpinions.Favour(CandidateOpinions.Wage.WITHIN, false, 0);
        assertEquals(CandidateOpinions.score(trainer, favour, false) + player,
                CandidateOpinions.score(trainer, favour, false, player), 1e-9);
    }

    @Test
    void otherClubsStaffTalkIsNeitherRankedNorShown() {
        SaveGame g = HypeTests.world(false);
        HypeClaim c = press(man(g));
        c.setBy("staff");
        c.setByKind(HypeClaim.BY_RIVAL);
        c.setClubId(1L); // club 1's own staff, about its own man
        g.getHypeClaims().add(c);
        Club other = g.getAllClubs().get(1);
        assertEquals(0.0, CandidateOpinions.talk(g, other, man(g), ROOT));
        assertTrue(RG10bTalkHint.heard(g, other, man(g)).isEmpty());
        assertEquals(1, RG10bTalkHint.heard(g, g.getAllClubs().get(0), man(g)).size(), "its own staff are heard");
    }

    @Test
    void publicTalkShowsAndHypeOffShowsNothing() {
        SaveGame g = HypeTests.world(false);
        g.getHypeClaims().add(press(man(g)));
        Club club = g.getAllClubs().get(1);
        assertEquals(1, RG10bTalkHint.heard(g, club, man(g)).size());
        WorldOptions.recordHype(g, false);
        assertTrue(RG10bTalkHint.heard(g, club, man(g)).isEmpty());
        assertEquals(0.0, CandidateOpinions.talk(g, club, man(g), ROOT));
    }

    @Test
    void noClaimNoHint() {
        SaveGame g = HypeTests.world(false);
        assertTrue(RG10bTalkHint.heard(g, g.getAllClubs().get(1), man(g)).isEmpty());
    }
}
