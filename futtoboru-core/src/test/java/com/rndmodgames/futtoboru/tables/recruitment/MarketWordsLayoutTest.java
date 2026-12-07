package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.recruitment.MarketVerdict;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * TRF-18, headless at 1280x720 and 960x540: the market list (the Candidates screen's Abroad filter) shows for each
 * man the eligibility word, the willingness word with its stars and the fee, inside the window; the offer card (a
 * rival's approach to one of our men) shows the same words, our man's stars exact, with the fee in our money.
 */
@Tag("slow")
class MarketWordsLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final LocalDateTime OCT_1965 = LocalDateTime.of(1965, 10, 4, 12, 0);
    private static final Position[] LINE_UP = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING, Position.CENTRE_FORWARD };

    private SaveGame save;
    private Club mine;
    private Club river;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        river = new Club();
        river.setId(save.getIdAllocator().nextId());
        river.setDataId("trf18-river");
        river.setName("River Plate");
        Country ar = new Country();
        ar.setDataId("argentina");
        ar.setCommonName("Argentina");
        river.setCountry(ar);
        river.setClubBalance(new BigDecimal("1000"));
        for (int i = 0; i < LINE_UP.length; i++) {
            Player p = new Player();
            p.setId(save.getIdAllocator().nextId());
            Person person = new Person();
            person.setId(p.getId());
            person.setName("Juan");
            person.setLastname("Abroad" + i);
            person.setBirthDate(LocalDateTime.of(1865, 1, 1, 0, 0));
            person.setCountry(ar);
            p.setPerson(person);
            p.setPosition(LINE_UP[i]);
            river.getPlayers().add(p);
            PlayerContract c = new PlayerContract();
            c.setId(save.getIdAllocator().nextId());
            c.setPlayerId(p.getId());
            c.setClubId(river.getId());
            c.setContractType(ContractType.PROFESSIONAL);
            c.setWeeklyWage(BigDecimal.ONE);
            c.setSummerWage(BigDecimal.ZERO);
            c.setIsActive(true);
            river.addPlayerContract(c);
        }
        save.getAllClubs().add(river);
        // LD-12: Argentina's league holds men in this world (Squads); at its Historical Scores the list is empty
        com.rndmodgames.futtoboru.system.newgame.WorldOptions.recordLeagueDetail(save,
                com.rndmodgames.futtoboru.system.newgame.DetailPresets.TIERS,
                java.util.Map.of("argentina", com.rndmodgames.futtoboru.system.newgame.Detail.SQUADS));
        AbroadCard.reset();
    }

    @AfterEach
    void forget() {
        AbroadCard.reset();
    }

    private static void inWindow(Stage stage, Actor a, String where) {
        float[] b = bounds(a);
        assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window " + b[0] + ".." + b[2]);
    }

    private static void wordsShown(Stage stage, VisTable root, String where) {
        Label elig = root.findActor(MarketWords.ELIGIBILITY);
        Label will = root.findActor(MarketWords.WILLINGNESS);
        StarRating stars = root.findActor(MarketWords.STARS);
        assertNotNull(elig, where + ": the eligibility word");
        assertNotNull(will, where + ": the willingness word");
        assertNotNull(stars, where + ": the stars");
        assertFalse(elig.getText().toString().isBlank(), where);
        assertTrue(will.getText().toString().startsWith("Willing: "), where + ": " + will.getText());
        assertFalse(text(root).contains("trf18_"), where + ": no raw key");
        inWindow(stage, elig, where);
        inWindow(stage, will, where);
        inWindow(stage, stars, where);
    }

    @Test
    void theMarketListShowsEligibilityWillingnessAndFee() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.showAbroad(true);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("market list", size);
                assertNotNull(screen.findActor(AbroadCard.NAME), where + ": the Abroad list");
                wordsShown(stage, screen, where);
                Label elig = screen.findActor(MarketWords.ELIGIBILITY);
                assertEquals(MarketVerdict.eligibilityWord(MarketVerdict.Eligibility.MAY_COME),
                        elig.getText().toString(), where + ": only men the gates let come are listed");
                StarRating stars = screen.findActor(MarketWords.STARS);
                assertFalse(stars.rating().exact(), where + ": a man we never saw: doubtful stars");
                Label fee = screen.findActor(MarketWords.FEE);
                assertNotNull(fee, where + ": the fee");
                assertFalse(fee.getText().toString().isBlank(), where);
                inWindow(stage, fee, where);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theOfferCardShowsOurMansWordsAndExactStars() {
        Player own = null;
        for (Player p : mine.getPlayers()) {
            if (own == null && p != null && p.getId() != null && mine.getContractForPlayer(p.getId()) != null) {
                own = p;
            }
        }
        assertNotNull(own, "the club has a man under contract");
        Club boca = new Club();
        boca.setId(save.getIdAllocator().nextId());
        boca.setDataId("trf18-boca");
        boca.setName("Boca Juniors");
        Country ar = new Country();
        ar.setDataId("argentina");
        ar.setCurrency(new Currency("$", "m$n", new BigDecimal("11.45"), new BigDecimal("5.04")));
        boca.setCountry(ar);
        boca.setBookCurrency("ars-mn");
        boca.setClubBalance(new BigDecimal("1000000"));
        save.getAllClubs().add(boca);
        Approach a = new Approach(boca.getId(), mine.getId(), own.getId(), 40 * 12, OCT_1965, OCT_1965.plusDays(6));
        a.setId(save.getIdAllocator().nextId());
        a.setFeePence(20000 * 240);
        save.getApproaches().add(a);
        try {
            for (float[] size : WINDOWS) {
                Stage stage = stage();
                try {
                    VisTable row = SigningForm.approachActions(save, a, OCT_1965, () -> { });
                    place(stage, size, row);
                    String where = where("offer card", size);
                    wordsShown(stage, row, where);
                    StarRating stars = row.findActor(MarketWords.STARS);
                    assertTrue(stars.rating().exact(), where + ": our own man: exact stars");
                    assertNotNull(row.findActor("fee-line"), where + ": the fee in our money");
                    assertNotNull(row.findActor(SigningForm.FEE_ORIGINAL), where + ": the original under it");
                    assertFits(stage, row, where);
                    assertEveryButtonListens(row, where);
                } finally {
                    stage.dispose();
                }
            }
        } finally {
            save.getApproaches().remove(a);
            save.getAllClubs().remove(boca);
        }
    }
}
