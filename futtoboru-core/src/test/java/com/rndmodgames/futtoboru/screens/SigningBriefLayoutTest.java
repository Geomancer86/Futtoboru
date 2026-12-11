package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.SigningBrief;
import com.rndmodgames.futtoboru.engine.recruitment.SigningBriefs;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.recruitment.BriefForm;
import com.rndmodgames.futtoboru.tables.recruitment.BriefsPanel;
import com.rndmodgames.futtoboru.ui.UiDialogs;

/**
 * BRIEF-01: the signing brief on the autumn 1888 save (the committee holds the fee power): the form shows every filter
 * at once and fits at 1280x720 and 1920x1080, a brief filed from it lands in the Briefs panel with a confirming letter
 * to the holder of the fee power, the caps stay inside the budgets, a brief with no place says why, and briefs round-trip
 * through the save (a v19 save has none and loads).
 */
@Tag("slow")
class SigningBriefLayoutTest extends SaveScreenHarness {

    private static final String[] FILTERS = { BriefForm.ROLE, BriefForm.MIN_AGE, BriefForm.MAX_AGE, BriefForm.NATION,
            BriefForm.FEE, BriefForm.WAGE, BriefForm.DEADLINE, BriefForm.AUTO, BriefForm.FILE, BriefForm.CANCEL };

    @Test
    void theFormShowsEveryFilterAndFilesABrief() {
        for (int[] size : new int[][] { { 1280, 720 }, { 1920, 1080 } }) {
            String where = "briefs " + size[0] + "x" + size[1];
            loadTheSave();
            openScreen(size[0], size[1]);
            open(GameScreenId.TRANSFERS);
            String page = text(stage().getRoot());
            assertNotNull(find(BriefsPanel.NAME), where + ": the Briefs panel");
            assertTrue(page.contains("Briefs") && page.contains("No brief is open"), where + "\n" + page);
            assertFalse(page.contains("brief_"), where + ": a raw key\n" + page);

            pressAndFrame(find(BriefsPanel.NEW));
            assertTrue(dialogOpen(), where + ": the form opened");
            for (String name : FILTERS) {
                assertNotNull(find(name), where + ": " + name);
            }
            for (String a : SigningBriefs.ATTRIBUTES) {
                assertNotNull(find(BriefForm.ATTR_PREFIX + a), where + ": attribute " + a);
            }
            assertNotNull(find(BriefForm.POSITION_PREFIX + "GOALKEEPER"), where + ": the places");
            String form = text(stage().getRoot());
            assertFalse(form.contains("brief_"), where + ": a raw key\n" + form);
            assertTrue(form.contains("the committee"), where + ": says who gets it\n" + form);
            assertFits(where + " form");
            Actor dialog = find(BriefForm.NAME);
            assertTrue(dialog.getY() >= -EPS && dialog.getTop() <= stage().getHeight() + EPS,
                    where + ": the form is in the window");

            // no place picked: it says why and files nothing
            press(find(BriefForm.FILE));
            assertTrue(text(stage().getRoot()).contains("Pick at least one place"), where);
            assertTrue(game.getSigningBriefs().isEmpty());

            ((VisCheckBox) find(BriefForm.POSITION_PREFIX + "HALF_BACK")).setChecked(true);
            ((VisSelectBox<?>) find(BriefForm.ATTR_PREFIX + "speed")).setSelectedIndex(3);
            ((VisCheckBox) find(BriefForm.AUTO)).setChecked(true);
            press(find(BriefForm.FILE));
            screen.render(1f);
            frame();
            assertFalse(dialogOpen(), where + ": filed, the form closes");
            assertEquals(1, game.getSigningBriefs().size());
            SigningBrief b = game.getSigningBriefs().get(0);
            assertEquals("committee", b.getHolder(), where + ": the committee holds fees in 1888");
            assertEquals(3, b.starsOf("speed"));
            assertTrue(b.isAutoSign());
            assertEquals(1, SigningBriefs.open(game, game.getCurrentClub()).size());
            page = text(stage().getRoot());
            assertTrue(page.contains("Sign a Halfback") && page.contains("Filed with the committee"),
                    where + "\n" + page);
            assertNotNull(find(BriefsPanel.ROW_PREFIX + b.getId()));
            assertLetterFiled(where);
            assertSound(where);

            pressAndFrame(find(BriefsPanel.WITHDRAW_PREFIX + b.getId()));
            assertTrue(SigningBriefs.open(game, game.getCurrentClub()).isEmpty(), where + ": withdrawn");
            assertTrue(text(stage().getRoot()).contains("No brief is open"));
            UiDialogs.closeOpen();
        }
    }

    private void assertLetterFiled(String where) {
        boolean found = false;
        for (Message m : game.getAllMessages()) {
            if ("brief_filed".equals(m.getMessageType())) {
                found = true;
                assertEquals(GameScreenId.TRANSFERS, m.getActionScreen(), where);
                assertTrue(m.getPlainTextMessage().contains("the committee"), where + ": " + m.getPlainTextMessage());
            }
        }
        assertTrue(found, where + ": a letter says the brief is filed");
    }

    /** BRIEF-02: a brief with the desk's shortlist shows each man, his why and one Approve, and fits both sizes */
    @Test
    void aShortlistShowsEachManWithHisWhyAndAnApproveButton() {
        for (int[] size : new int[][] { { 1280, 720 }, { 1920, 1080 } }) {
            String where = "shortlist " + size[0] + "x" + size[1];
            loadTheSave();
            Club club = game.getCurrentClub();
            LocalDateTime now = game.getGameDate();
            SigningBrief wish = SigningBriefs.draft(game, club, now.toLocalDate());
            wish.getPositions().add("CENTRE_FORWARD");
            SigningBrief brief = SigningBriefs.file(game, club, wish, now).brief();
            java.util.List<Long> men = new java.util.ArrayList<>();
            java.util.List<String> whys = new java.util.ArrayList<>();
            for (int i = 0; i < 3; i++) {
                men.add(club.getPlayers().get(i).getId());
                whys.add("Somebody Number" + i + " (4 stars), aged 24, a Centre Forward, at a rival club. Fee 100, wage a week 5.");
            }
            brief.setShortlistIds(men);
            brief.setShortlistWhy(whys);
            openScreen(size[0], size[1]);
            open(GameScreenId.TRANSFERS);
            String page = text(stage().getRoot());
            assertTrue(page.contains("Somebody Number0") && page.contains("Somebody Number2"), where + "\n" + page);
            assertFalse(page.contains("brief_"), where + ": a raw key\n" + page);
            for (Long man : men) {
                assertNotNull(find(BriefsPanel.APPROVE_PREFIX + brief.getId() + "-" + man), where + ": Approve for " + man);
                assertNotNull(find(BriefsPanel.MAN_PREFIX + brief.getId() + "-" + man), where + ": the why line");
            }
            assertFits(where);
            assertSound(where);
        }
    }

    @Test
    void capsStayInsideTheBudgetsAndAnOldDeadlineIsRefused() {
        Club club = game.getCurrentClub();
        LocalDateTime now = game.getGameDate();
        SigningBriefs.Caps caps = SigningBriefs.caps(game, club);
        SigningBrief wish = SigningBriefs.draft(game, club, now.toLocalDate());
        wish.getPositions().add("GOALKEEPER");
        wish.setFeeCap(Long.MAX_VALUE / 4);
        wish.setWageCap(Long.MAX_VALUE / 4);
        wish.setMinAge(40);
        wish.setMaxAge(20);
        SigningBriefs.Result r = SigningBriefs.file(game, club, wish, now);
        assertTrue(r.filed(), r.problemKey());
        if (caps.fee() != null) {
            assertTrue(wish.getFeeCap() <= caps.fee(), "the fee cap is inside the transfer budget");
        }
        if (caps.wage() != null) {
            assertTrue(wish.getWageCap() <= caps.wage(), "the wage cap is inside the wage budget");
        }
        assertEquals(20, wish.getMinAge(), "the age range is put the right way round");
        assertEquals(40, wish.getMaxAge());
        assertEquals(now.toLocalDate().toString(), wish.getFiledOn());

        SigningBrief late = SigningBriefs.draft(game, club, now.toLocalDate());
        late.getPositions().add("GOALKEEPER");
        late.setDeadline(LocalDate.parse(wish.getFiledOn()).minusDays(1).toString());
        assertEquals("brief_problem_deadline", SigningBriefs.file(game, club, late, now).problemKey());
        assertEquals(1, game.getSigningBriefs().size());
    }

    @Test
    void briefsRoundTripThroughTheSaveAndAV19SaveHasNone() {
        Club club = game.getCurrentClub();
        LocalDateTime now = game.getGameDate();
        SigningBrief wish = SigningBriefs.draft(game, club, now.toLocalDate());
        wish.getPositions().add("CENTRE_FORWARD");
        wish.setRole(SigningBrief.ROLE_PROSPECT);
        wish.setNation("country:england");
        wish.setStars("passing", 4);
        wish.setAutoSign(true);
        assertTrue(SigningBriefs.file(game, club, wish, now).filed());
        wish.setShortlistIds(java.util.List.of(11L, 12L)); // BRIEF-02: the desk's fields ride the save (optional, no bump)
        wish.setShortlistWhy(java.util.List.of("one", "two"));
        wish.pass(13L);
        wish.setChosen(14L);
        wish.setLastSearch("1888-10-20");
        String text = SaveCodec.encode(game, "BRIEF-01", now);
        JsonValue root = new JsonReader().parse(text);
        assertEquals(SaveCodec.SAVE_VERSION, root.getInt("saveVersion"));
        assertTrue(SaveCodec.SAVE_VERSION >= 20);
        LoadResult back = SaveCodec.decode(text);
        assertTrue(back.isLoaded(), back.toString());
        assertEquals(1, back.getGame().getSigningBriefs().size());
        SigningBrief b = back.getGame().getSigningBriefs().get(0);
        assertEquals(wish.getId(), b.getId());
        assertEquals(club.getId(), b.getClubId());
        assertEquals(java.util.List.of("CENTRE_FORWARD"), b.getPositions());
        assertEquals(SigningBrief.ROLE_PROSPECT, b.getRole());
        assertEquals("country:england", b.getNation());
        assertEquals(4, b.starsOf("passing"));
        assertEquals(wish.getFeeCap(), b.getFeeCap());
        assertEquals(wish.getDeadline(), b.getDeadline());
        assertEquals("committee", b.getHolder());
        assertTrue(b.isAutoSign() && b.isOpen());
        assertEquals(java.util.List.of(11L, 12L), b.shortlistIds());
        assertEquals(java.util.List.of("one", "two"), b.getShortlistWhy());
        assertEquals(java.util.List.of(13L), b.passedIds());
        assertEquals(Long.valueOf(14L), b.getChosen());
        assertEquals("1888-10-20", b.getLastSearch());

        // an older save: no briefs, and it climbs the v19 step
        game.getSigningBriefs().clear();
        String v19 = SaveCodec.encode(game, "BRIEF-01", now)
                .replaceFirst("\"saveVersion\"\\s*:\\s*" + SaveCodec.SAVE_VERSION, "\"saveVersion\": 19");
        LoadResult old = SaveCodec.decode(v19);
        assertTrue(old.isLoaded(), old.toString());
        assertTrue(old.getGame().getSigningBriefs().isEmpty());
    }
}
