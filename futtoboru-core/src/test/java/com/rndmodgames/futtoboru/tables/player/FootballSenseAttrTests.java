package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.season.Ageing;
import com.rndmodgames.futtoboru.engine.training.TrainingDrift;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FUT-03 IQ-04 / IQ-05: Football sense on the player page (word and stars, headless layout), the recruitment
 * {@code Perception} attribute appended last (old saves still load, earlier attributes keep their draws), the judges,
 * growth by appearances, ageing, and the change line.
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class FootballSenseAttrTests extends ScreenHarness {

    @Test
    void perceptionGainsTheAttributeLastAndEarlierOnesKeepTheirPlace() {
        List<Attr> all = Perception.ATTRIBUTES;
        Attr last = all.get(all.size() - 1);
        assertEquals("footballIq", last.id());
        assertEquals(Perception.Group.MENTAL, last.group());
        assertEquals("acceleration", all.get(0).id());
        assertEquals("area_positioning", all.get(all.size() - 2).id());
        assertEquals(last, Perception.byName("Football IQ"));
        assertTrue(Perception.allWordKeys().contains("perceive_footballIq_high"));
        assertFalse(LanguageModLoader.getValue("perceive_footballIq_low").startsWith("perceive_"));
    }

    @Test
    void anOldSaveStillLoadsAndItsViewsKeepEveryEarlierDraw() throws Exception {
        String text;
        try (InputStream in = new GZIPInputStream(getClass().getClassLoader()
                .getResourceAsStream("saves/v0.6.1_1888-89_autumn.json.gz"))) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        LoadResult old = SaveCodec.decode(text);
        assertTrue(old.isLoaded(), old.toString());
        SaveGame game = old.getGame();
        Player other = null;
        for (Club c : game.getAllClubs()) {
            if (c != game.getCurrentClub() && !c.getPlayers().isEmpty()) {
                other = c.getPlayers().get(0);
                break;
            }
        }
        assertNotNull(other);
        Perception.Report report = Perception.report(game, other, application.random());
        assertEquals(Perception.ATTRIBUTES.size(), report.consensus().size());
        // the save holds exposure only: the views are drawn again from the named forks, so a repeat is the same
        Perception.Report again = Perception.report(game, other, application.random());
        for (Attr a : Perception.ATTRIBUTES) {
            assertEquals(report.consensus().get(a).centre(), again.consensus().get(a).centre(), 0f, a.id());
        }
        // our own man: the truth, Football sense included
        Player mine = game.getCurrentClub().getPlayers().get(0);
        Perception.Range own = Perception.report(game, mine, application.random()).consensus()
                .get(Perception.byName("Football IQ"));
        assertEquals(mine.getFootballIq(), own.centre(), 0f);
    }

    @Test
    void theJudgesWeighFootballSenseForHalvesAndForwardsOnly() {
        Player half = new Player();
        half.setPosition(Position.HALF_BACK);
        Player forward = new Player();
        forward.setPosition(Position.CENTRE_FORWARD);
        Player back = new Player();
        back.setPosition(Position.FULL_BACK);
        Player keeper = new Player();
        keeper.setPosition(Position.GOALKEEPER);
        assertTrue(ClubJudges.idsFor(half).contains("footballIq"));
        assertTrue(ClubJudges.idsFor(forward).contains("footballIq"));
        assertFalse(ClubJudges.idsFor(back).contains("footballIq"));
        assertFalse(ClubJudges.idsFor(keeper).contains("footballIq"));
        // the real ability moves with it for a half (and not for a back)
        half.setFootballIq(23f);
        double high = ContractTerms.ability(half);
        half.setFootballIq(3f);
        assertTrue(high > ContractTerms.ability(half));
        back.setFootballIq(23f);
        double b = ContractTerms.ability(back);
        back.setFootballIq(3f);
        assertEquals(b, ContractTerms.ability(back), 0.0);
    }

    @Test
    void footballSenseGrowsByAppearancesAndFallsOnlyFromThirtyThree() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        Player p = club.getPlayers().get(0);
        p.setFootballIq(14f);
        LocalDate day = LocalDate.of(1889, 5, 1);
        for (int i = 0; i < 85; i++) {
            PlayerCareerTest.play(club, p, LocalDateTime.of(1888, 9, 8, 15, 0).plusDays(i), i % 2 == 0, 60, 0);
        }
        Ageing.learn(club, p, day);
        assertEquals(16f, p.getFootballIq(), 0f, "85 games: two points, no dice");
        p.setFootballIq(22.5f);
        Ageing.learn(club, p, day);
        assertEquals(23f, p.getFootballIq(), 0f, "capped");
        p.setFootballIq(15f);
        Ageing.ageSense(p, 32);
        assertEquals(15f, p.getFootballIq(), 0f, "left alone until 33");
        Ageing.ageSense(p, 33);
        assertTrue(p.getFootballIq() < 15f);
        assertFalse(java.util.Arrays.asList(Ageing.ATTRIBUTES).contains("footballIq"), "not drifted by the years");
        assertEquals(p.getFootballIq(), TrainingDrift.get(p, "footballIq"), 0f);
    }

    @Test
    void aRiseReadsLearningTheGame() {
        String word = LanguageModLoader.getValue("attr_change_learning");
        assertEquals(word, Cards.footballIqChange("Football IQ", "+"));
        assertEquals(word + " +1.0", Cards.footballIqChange("Football IQ", "+1.0"));
        assertEquals("-", Cards.footballIqChange("Football IQ", "-"));
        assertEquals("+", Cards.footballIqChange("Speed", "+"));
    }

    @Test
    void thePlayerPageShowsTheRowAsWordAndStarsAndFits() {
        SaveGame game = NewGameFixture.newGame(application);
        Player man = game.getCurrentClub().getPlayers().get(0);
        man.setFootballIq(21f);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                screen.updateDynamicComponents(man);
                place(stage, size, screen);
                String where = where("player page football sense", size);
                assertFits(stage, screen, where);
                String text = text(screen);
                assertTrue(text.contains(LanguageModLoader.getValue("attr_football_iq")), where + text);
                assertFalse(text.contains("attr_football_iq") || text.contains("attr_change_learning"), where);
            } finally {
                stage.dispose();
            }
        }
    }
}
