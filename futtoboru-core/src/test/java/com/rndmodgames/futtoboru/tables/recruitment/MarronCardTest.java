package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.UnderTheTable;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG-PLAY-3, headless: the Candidates screen of a club under the AAFL (1893) shows the "amateurismo marron" block (a
 * why line, the men of the other AAFL clubs with word and stars, "Money" and "A clerkship" each) inside the viewport;
 * pressing one books the case and shows the answer and the case under way. The letter of a club whose man is lured
 * has Money / A clerkship / Let it ride. An English club never sees the block.
 */
@Tag("slow")
class MarronCardTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private Club english;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        english = save.getCurrentClub();
        save.setGameDate(LocalDateTime.of(1893, 5, 1, 4, 0));
        mine = argentine("Test Lomas", 200);
        Club rival = argentine("Test Flores", 100);
        List<Club> clubs = new ArrayList<>(save.getAllClubs());
        clubs.add(mine);
        clubs.add(rival);
        save.setAllClubs(clubs);
        save.getOwner().setCurrentClubId(mine.getId());
        MarronCard.reset();
    }

    private Club argentine(String name, int balance) {
        Country argentina = new Country();
        argentina.setDataId("argentina");
        Club c = new Club(name);
        c.setId(save.getIdAllocator().nextId());
        c.setCountry(argentina);
        c.setClubBalance(new BigDecimal(balance));
        for (int i = 0; i < 12; i++) {
            Person person = new Person();
            person.setId(save.getIdAllocator().nextId());
            person.setName("Juan");
            person.setLastname(name.substring(5) + i);
            person.setCountry(argentina);
            Player p = new Player();
            p.setId(save.getIdAllocator().nextId());
            p.setPerson(person);
            p.setPosition(i == 0 ? Position.GOALKEEPER : Position.HALF_BACK);
            c.getPlayers().add(p);
            PlayerContract pc = new PlayerContract(p.getId(), c.getId(), 12);
            pc.setSeason(1893);
            pc.setContractType(ContractType.AMATEUR);
            pc.setWeeklyWage(BigDecimal.ZERO);
            pc.setIsActive(true);
            c.addPlayerContract(pc);
        }
        return c;
    }

    private CandidatesScreenTable screen(Club club) {
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(club);
        screen.updateDynamicComponents();
        return screen;
    }

    @Test
    void theBlockFitsAndOneChoiceSlipsAManMoney() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = screen(mine);
                place(stage, size, screen);
                String where = where("amateurismo marron", size);
                Table card = screen.findActor("marron-card");
                assertNotNull(card, where + ": the block is shown under the AAFL");
                assertNotNull(card.findActor("marron-why"), where + ": the why line");
                assertEquals(AmateurismoMarron.LISTED, named(card, "marron-row").size(), where + ": the best men");
                assertFits(stage, screen, where);
                assertEveryButtonListens(card, where);
            } finally {
                stage.dispose();
            }
        }
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = screen(mine);
            place(stage, SIZES[0], screen);
            BigDecimal before = mine.getClubBalance();
            press((Button) screen.findActor("marron-money"));
            settle(stage);
            assertEquals(1, save.getUnderTheTable().size(), "a case opened");
            assertTrue(mine.getClubBalance().compareTo(before) < 0, "the money paid");
            String shown = text(screen);
            assertTrue(shown.contains(LanguageModLoader.getValue("marron_result_sent").split("\\{")[0].trim()),
                    "the answer of the button");
            assertTrue(shown.contains(LanguageModLoader.getValue("marron_case_pending").split("\\{1}")[1]
                    .split("\\{2}")[0].trim()), "the case under way");
            assertFits(stage, screen, "after the money");
        } finally {
            stage.dispose();
        }
    }

    /** MGR-12: the hidden coach's row (risk as word + stars, the lever's button) fits; pressing it engages him. */
    @Test
    void theHiddenCoachRowFitsAndEngagesHim() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = screen(mine);
                place(stage, size, screen);
                assertNotNull(screen.findActor("marron-coach"), where("hidden coach", size));
                assertFits(stage, screen, where("hidden coach", size));
            } finally {
                stage.dispose();
            }
        }
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = screen(mine);
            place(stage, SIZES[0], screen);
            press((Button) screen.findActor("marron-coach-engage"));
            settle(stage);
            assertNotNull(com.rndmodgames.futtoboru.engine.recruitment.HiddenCoach.coachOf(save, mine), "engaged");
            assertTrue(text(screen).contains(LanguageModLoader.getValue("mgr12_coach_engaged")), text(screen));
            assertTrue(((Button) screen.findActor("marron-coach-engage")).isDisabled(), "one coach at a time");
            assertFits(stage, screen, "after the coach");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void anEnglishClubNeverSeesTheBlock() {
        save.getOwner().setCurrentClubId(english.getId());
        assertNull(screen(english).findActor("marron-card"), "England allows professionals");
    }

    @Test
    void theLetterOffersMoneyAClerkshipOrLetItRide() {
        Club rival = save.getAllClubs().get(save.getAllClubs().size() - 1);
        UnderTheTable lure = new UnderTheTable(rival.getId(), mine.getId(), mine.getPlayers().get(1).getId(),
                UnderTheTable.LURE, UnderTheTable.MONEY, AmateurismoMarron.MONEY_PENCE, save.getGameDate());
        lure.setId(save.getIdAllocator().nextId());
        lure.setDue(save.getGameDate().plusDays(5));
        save.getUnderTheTable().add(lure);
        RandomSource root = RandomSource.seeded(1L);
        Stage stage = stage();
        try {
            VisTable actions = MarronCard.letterActions(save, lure, save.getGameDate(), root, () -> { });
            place(stage, SIZES[0], actions);
            assertFits(stage, actions, "letter");
            assertNotNull(actions.findActor("marron-keep-money"));
            assertNotNull(actions.findActor("marron-ride"));
            press((Button) actions.findActor("marron-keep-job"));
            assertNotNull(AmateurismoMarron.answered(save, lure), "a clerkship found");
            VisTable done = MarronCard.letterActions(save, lure, save.getGameDate(), root, () -> { });
            assertTrue(text(done).contains(LanguageModLoader.getValue("marron_keep_done_job")));
            assertFalse(text(done).contains(LanguageModLoader.getValue("marron_let_ride")));
        } finally {
            stage.dispose();
        }
    }

    private static List<Actor> named(Table root, String name) {
        List<Actor> out = new ArrayList<>();
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                out.add(a);
            }
        }
        return out;
    }
}
