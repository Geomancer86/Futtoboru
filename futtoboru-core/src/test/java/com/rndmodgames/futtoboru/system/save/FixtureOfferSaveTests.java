package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.FixtureOffer;
import com.rndmodgames.futtoboru.data.FriendlyTerms;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FC-01a and FC-01c saves: {@code Match.friendlyTerms}, {@code Match.expectedGate} and {@code SaveGame.fixtureOffers}
 * survive encode and decode; a save made before them (no such fields) still loads, with none.
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class FixtureOfferSaveTests {

    @BeforeAll
    static void preload() {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(SeasonMemo.SEED), config);
        BaseTest.awaitHeadlessCreate();
    }

    private static SaveGame fixtureGame() throws IOException {
        try (InputStream in = FixtureOfferSaveTests.class.getClassLoader().getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in, SaveGameTests.FIXTURE);
            LoadResult result = SaveCodec.decode(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            assertTrue(result.isLoaded(), result.toString());
            return result.getGame();
        }
    }

    private static Match friendly(SaveGame game, Club home, Club away) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 15, 15, 0));
        m.setIsPlayed(true);
        m.setHomeGoals(1);
        m.setAwayGoals(0);
        m.setAttendance(400);
        m.setMatchRevenue(new BigDecimal("40.00"));
        m.setGuarantee(new BigDecimal("12.50"));
        m.setFriendlyTerms(new FriendlyTerms(100, 30));
        m.setExpectedGate(new ExpectedGate(new BigDecimal("30.00"), new BigDecimal("45.00")));
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
        return m;
    }

    private static Match find(SaveGame game, Long id) {
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (m != null && id.equals(m.getId())) {
                    return m;
                }
            }
        }
        return null;
    }

    private static Club other(SaveGame game, Club than) {
        for (Club c : game.getAllClubs()) {
            if (c != than && !c.getPlayers().isEmpty()) {
                return c;
            }
        }
        return null;
    }

    @Test
    void termsExpectedGateAndOffersRoundTrip() throws IOException {
        SaveGame game = fixtureGame();
        Club home = game.getAllClubs().get(0);
        Club away = other(game, home);
        Match m = friendly(game, home, away);
        FixtureOffer offer = new FixtureOffer();
        offer.setMatchId(m.getId());
        offer.setFromClubId(home.getId());
        offer.setToClubId(away.getId());
        offer.setTerms(m.getFriendlyTerms());
        offer.setSent(LocalDateTime.of(1888, 9, 3, 0, 0));
        offer.setAnswerBy(LocalDateTime.of(1888, 9, 13, 23, 59, 59));
        offer.setStatus(FixtureOffer.ACCEPTED);
        game.getFixtureOffers().add(offer);

        String text = SaveCodec.encode(game, "FC-01c", LocalDateTime.of(2026, 12, 1, 12, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame again = loaded.getGame();

        Match back = find(again, m.getId());
        assertNotNull(back);
        assertEquals(100, back.getFriendlyTerms().getGuaranteeShillings());
        assertEquals(30, back.getFriendlyTerms().getSharePercent());
        assertEquals(0, new BigDecimal("30.00").compareTo(back.getExpectedGate().getLow()));
        assertEquals(0, new BigDecimal("45.00").compareTo(back.getExpectedGate().getHigh()));
        assertEquals(1, again.getFixtureOffers().size());
        FixtureOffer o = again.getFixtureOffers().get(0);
        assertEquals(m.getId(), o.getMatchId());
        assertEquals(home.getId(), o.getFromClubId());
        assertEquals(away.getId(), o.getToClubId());
        assertEquals(FixtureOffer.ACCEPTED, o.getStatus());
        assertEquals(offer.getAnswerBy(), o.getAnswerBy());
        assertEquals(offer.getSent(), o.getSent());
        assertEquals(100, o.getTerms().getGuaranteeShillings());
        assertEquals(30, o.getTerms().getSharePercent());
    }

    @Test
    void aSaveWithoutThemStillLoads() throws IOException {
        SaveGame game = fixtureGame();
        Club home = game.getAllClubs().get(0);
        Match m = friendly(game, home, other(game, home));
        String text = SaveCodec.encode(game, "FC-01c", LocalDateTime.of(2026, 12, 1, 12, 0));
        JsonValue root = new JsonReader().parse(text);
        for (JsonValue x = root.get("matches").child; x != null; x = x.next) {
            x.remove("friendlyTerms");
            x.remove("expectedGate");
        }
        root.get("game").remove("fixtureOffers");
        LoadResult loaded = SaveCodec.decode(root.toJson(OutputType.json));
        assertTrue(loaded.isLoaded(), loaded.toString());
        Match back = find(loaded.getGame(), m.getId());
        assertNotNull(back);
        assertNull(back.getFriendlyTerms());
        assertNull(back.getExpectedGate());
        assertTrue(loaded.getGame().getFixtureOffers().isEmpty());
    }

    @Test
    void counterFieldsRoundTripAndAnOldOfferLoads() throws IOException {
        SaveGame game = fixtureGame();
        Club home = game.getAllClubs().get(0);
        Club away = other(game, home);
        Match m = friendly(game, home, away);
        FixtureOffer offer = new FixtureOffer();
        offer.setMatchId(m.getId());
        offer.setFromClubId(home.getId());
        offer.setToClubId(away.getId());
        offer.setTerms(new FriendlyTerms(100, 30));
        offer.setCounterTerms(new FriendlyTerms(150, 40));
        offer.setCounterGround(true);
        offer.setCounterSent(LocalDateTime.of(1888, 9, 4, 0, 0));
        offer.setCounterState(FixtureOffer.COUNTER_REFUSED);
        offer.setCounterReason("fixture_counter_refused_travel");
        game.getFixtureOffers().add(offer);
        FixtureOffer plain = new FixtureOffer();
        plain.setMatchId(m.getId() + 1);
        plain.setFromClubId(away.getId());
        plain.setToClubId(home.getId());
        game.getFixtureOffers().add(plain);

        SaveGame again = SaveCodec.decode(SaveCodec.encode(game, "FC-01d", LocalDateTime.of(2026, 12, 1, 12, 0)))
                .getGame();
        FixtureOffer o = again.getFixtureOffers().get(0);
        assertEquals(150, o.getCounterTerms().getGuaranteeShillings());
        assertEquals(40, o.getCounterTerms().getSharePercent());
        assertTrue(o.isCounterGround());
        assertEquals(offer.getCounterSent(), o.getCounterSent());
        assertEquals(FixtureOffer.COUNTER_REFUSED, o.getCounterState());
        assertEquals("fixture_counter_refused_travel", o.getCounterReason());
        FixtureOffer p = again.getFixtureOffers().get(1);
        assertNull(p.getCounterTerms());
        assertNull(p.getCounterState());
        assertTrue(!p.isCounterGround() && !p.isCounterPending());
    }
}
