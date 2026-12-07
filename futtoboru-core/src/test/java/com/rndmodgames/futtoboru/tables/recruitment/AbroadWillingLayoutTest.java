package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * POL-08, headless at 1280x720 and 2560x1440: the Abroad list says up front "Will not sell" with its why line for a
 * club that will not take a fee for an unlisted man, and "Will sell" for the others; the "Willing to sell only" filter (off by
 * default) leaves the refusal out; all inside the window.
 */
@Tag("slow")
class AbroadWillingLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 2560, 1440, 1 } };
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
        river.setDataId("trf11-river");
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
        // 1965: the retain-and-transfer fee is asked; his club will not take one for a man it has not listed
        save.setGameDate(LocalDateTime.of(1965, 10, 1, 4, 0));
        Country it = new Country();
        it.setDataId("italy");
        it.setCommonName("Italy");
        mine.setCountry(it);
        for (Player p : mine.getPlayers()) { // an Italian club of Italian men: no foreigners' quota to meet
            p.getPerson().setCountry(it);
        }
        for (Player p : river.getPlayers()) {
            p.getPerson().setBirthDate(LocalDateTime.of(1940, 1, 1, 0, 0));
        }
        for (Club c : save.getAllClubs()) { // the first man of every other club is listed: the rest are refused
            if (c != mine && !c.getPlayers().isEmpty()) {
                c.getContractForPlayer(c.getPlayers().get(0).getId()).setOpenToOffers(true);
            }
        }
        AbroadCard.reset();
    }

    @AfterEach
    void forget() {
        AbroadCard.reset();
    }

    private CandidatesScreenTable screen() {
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        return screen;
    }

    private static void inWindow(Stage stage, Label l, String where) {
        float[] b = bounds(l);
        assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window " + b[0] + ".." + b[2]);
    }

    private static java.util.List<Label> named(com.badlogic.gdx.scenes.scene2d.Actor g, String name) {
        java.util.List<Label> out = new java.util.ArrayList<>();
        collect(g, name, out);
        return out;
    }

    private static String all(com.badlogic.gdx.scenes.scene2d.Actor g) {
        StringBuilder b = new StringBuilder();
        walk(g, b);
        return b.toString();
    }

    private static void walk(com.badlogic.gdx.scenes.scene2d.Actor a, StringBuilder b) {
        if (a instanceof Label) {
            b.append(" | ").append(((Label) a).getText());
        }
        if (a instanceof com.badlogic.gdx.scenes.scene2d.Group) {
            for (com.badlogic.gdx.scenes.scene2d.Actor c : ((com.badlogic.gdx.scenes.scene2d.Group) a).getChildren()) {
                walk(c, b);
            }
        }
    }

    private static void collect(com.badlogic.gdx.scenes.scene2d.Actor a, String name, java.util.List<Label> out) {
        if (a instanceof Label && name.equals(a.getName())) {
            out.add((Label) a);
        }
        if (a instanceof com.badlogic.gdx.scenes.scene2d.Group) {
            for (com.badlogic.gdx.scenes.scene2d.Actor c : ((com.badlogic.gdx.scenes.scene2d.Group) a).getChildren()) {
                collect(c, name, out);
            }
        }
    }

    @Test
    void theListSaysWillNotSellUpFrontAndTheFilterLeavesItOut() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = screen();
                screen.showAbroad(true);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("willing", size);
                VisCheckBox only = screen.findActor("filter-" + CandidatesScreenTable.WILLING_ONLY_KEY);
                assertNotNull(only, where + ": the willing-only check box");
                assertFalse(only.isChecked(), where + ": off by default");
                java.util.List<String> words = new java.util.ArrayList<>();
                for (Label l : named(screen, AbroadCard.SALE)) {
                    words.add(l.getText().toString());
                    inWindow(stage, l, where);
                }
                assertTrue(words.contains("Will not sell"), where + ": " + words);
                Label why = named(screen, AbroadCard.SALE_WHY).get(0);
                assertTrue(why.getText().toString().contains("will not take a fee"), where + ": " + why.getText());
                inWindow(stage, why, where);
                assertFalse(text(screen).contains("pol08_"), where + ": no raw key");
                assertFits(stage, screen, where);

                only.setChecked(true);
                place(stage, size, screen);
                words.clear();
                for (Label l : named(screen, AbroadCard.SALE)) {
                    words.add(l.getText().toString());
                }
                assertFalse(words.isEmpty() || words.contains("Will not sell"), where + ": refusals left out " + words);
                assertTrue(words.stream().allMatch("Will sell"::equals), where + ": " + words);
                assertTrue(named(screen, AbroadCard.SALE_WHY).isEmpty(), where + ": no why line for willing men");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }
}
