package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.BundleFragments;

/**
 * TAC-04 / TAC-09: the tactic sheet's view (steps, era gates, Fit, Complexity, the captain's comment), the library's
 * Save / Rename / follow-the-sheet, the {@code *.tactic.json} round trip with its checks, and the sourced presets.
 */
class TacticSheetTests {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();
    private static final LocalDateTime DAY = LocalDateTime.of(1888, 9, 8, 15, 0);

    // ------------------------------------------------------------------------------------------------- view

    @Test
    void choosingADefaultStepKeepsTheTacticSparse() {
        Tactic t = new Tactic("t1", null, TeamShape.TWO_THREE_FIVE, DAY);
        TacticSheetView.choose(t, CAT.step("passing", "longShort"), CAT);
        assertEquals("longShort", t.getStep("passing"));
        assertEquals("longShort", TacticSheetView.stepOf(t, CAT.setting("passing"), CAT).id());
        TacticSheetView.choose(t, CAT.step("passing", "combination"), CAT);
        assertNull(t.getStep("passing"), "the default is not stored");
        assertTrue(t.isPlain());
        TacticSheetView.choose(t, CAT.step("shape", "twoTwoSix"), CAT);
        assertEquals(TeamShape.TWO_TWO_SIX, t.getShape(), "the shape step sets the shape");
        assertEquals("twoTwoSix", TacticSheetView.stepOf(t, CAT.setting("shape"), CAT).id());
        t.setStep("wings", "noSuchStep");
        assertEquals("asItComes", TacticSheetView.stepOf(t, CAT.setting("wings"), CAT).id(), "unknown plays default");
    }

    @Test
    void complexityCountsChangedSettingsAndNotes() {
        Tactic t = new Tactic("t1", null, TeamShape.TWO_THREE_FIVE, DAY);
        assertEquals(0, TacticSheetView.complexity(t, CAT));
        assertEquals("tac_complexity_1", TacticSheetView.complexityRating(t, CAT).wordKey());
        TacticSheetView.choose(t, CAT.step("shape", "twoTwoSix"), CAT);
        TacticSheetView.choose(t, CAT.step("passing", "longRushes"), CAT);
        t.setNote(Position.RIGHT_WING, "middleEarly");
        assertEquals(3, TacticSheetView.complexity(t, CAT));
        for (String[] s : new String[][] { { "wings", "toWings" }, { "height", "lofted" }, { "forwards", "hustle" },
                { "defence", "combined" }, { "backs", "playUp" }, { "closing", "goToMan" } }) {
            TacticSheetView.choose(t, CAT.step(s[0], s[1]), CAT);
        }
        assertEquals(9, TacticSheetView.complexity(t, CAT));
        TacticSheetView.Rated r = TacticSheetView.complexityRating(t, CAT);
        assertEquals("tac_complexity_5", r.wordKey());
        assertTrue(r.stars().seen());
    }

    @Test
    void anEraGatedStepCarriesItsReason() {
        Step always = CAT.step("rushKeeper", "always");
        Step corners = CAT.step("rushKeeper", "atCorners");
        assertTrue(always.fromSeason() != null || always.untilSeason() != null, "the catalogue gates one step");
        int outside = always.fromSeason() != null ? always.fromSeason() - 1 : always.untilSeason() + 1;
        Tactic t = new Tactic("t1", null, TeamShape.TWO_THREE_FIVE, DAY);
        TacticSheetView.choose(t, always, CAT);
        List<TacticEra.Check> denied = TacticSheetView.denied(t, outside, null);
        assertEquals(1, denied.size());
        assertFalse(denied.get(0).reasonText().isBlank(), "the reason in words");
        TacticSheetView.choose(t, corners, CAT);
        assertTrue(TacticSheetView.denied(t, outside, null).isEmpty(), "an ungated step is always allowed");
    }

    @Test
    void fitFollowsTheMenForThePassingGame() {
        Club club = squad(7, 18f, 6f); // fine passers, poor dribblers
        TeamSheet sheet = sheet(club);
        Tactic t = new Tactic("t1", null, TeamShape.TWO_THREE_FIVE, DAY);
        TacticSheetView.Rated combination = TacticSheetView.fit(club, sheet, t, CAT);
        TacticSheetView.choose(t, CAT.step("passing", "dribbling"), CAT);
        TacticSheetView.Rated dribbling = TacticSheetView.fit(club, sheet, t, CAT);
        assertTrue(combination.value() > dribbling.value());
        assertTrue(combination.stars().lo() > dribbling.stars().lo(), "more stars for the game they suit");
        assertEquals(ClubStyle.DRIBBLING, TacticSheetView.passingStyle(t, CAT));
        assertFalse(TacticSheetView.fit(club, null, t, CAT).stars().seen(), "no sheet, no opinion");
    }

    @Test
    void theCaptainNamesTheRisks() {
        SaveGame game = new SaveGame();
        game.setGameDate(DAY);
        Club club = squad(8, 12f, 12f);
        TeamSheet sheet = sheet(club);
        Tactic t = new Tactic("t1", null, TeamShape.TWO_THREE_FIVE, DAY);
        assertEquals("tac_capt_no_captain", TacticSheetView.captainSays(game, club, sheet, t, CAT).get(0).key());
        sheet.setCaptainId(sheet.getPlayerId(3));
        assertEquals("tac_capt_plain", TacticSheetView.captainSays(game, club, sheet, t, CAT).get(0).key());
        TacticSheetView.choose(t, CAT.step("defence", "combined"), CAT);
        List<TacticSheetView.Line> says = TacticSheetView.captainSays(game, club, sheet, t, CAT);
        assertEquals("tac_capt_combined_gamble", says.get(0).key(), "new men and combined marking: a gamble");
        TacticSheetView.choose(t, CAT.step("effort", "allOut"), CAT);
        TacticSheetView.choose(t, CAT.step("backs", "playUp"), CAT);
        assertTrue(TacticSheetView.captainSays(game, club, sheet, t, CAT).size() <= TacticSheetView.COMMENT_LINES);
        assertFalse(TacticSheetView.familiarity(null, club, t).stars().seen(), "no game, no opinion");
        TacticSheetView.Rated fam = TacticSheetView.familiarity(game, club, t);
        assertNotNull(fam.wordKey(), "TAC-06: a word for a tactic never played");
        assertTrue(fam.stars().seen());
    }

    // ---------------------------------------------------------------------------------------------- library

    @Test
    void saveRenameAndTheOldBoxesEditTheTacticInForce() {
        Club club = squad(9, 12f, 12f);
        TeamSheet sheet = sheet(club);
        club.setTeamSheet(sheet);
        Tactic active = TacticLibrary.reconcile(club, sheet, DAY);
        assertEquals(Tactic.DEFAULT_ID, active.getId());
        assertTrue(sheet.hasTactic(), "the sheet carries the tactic in force");

        Tactic edit = active.copy();
        TacticSheetView.choose(edit, CAT.step("wings", "toWings"), CAT);
        TacticSheetView.choose(edit, CAT.step("shape", "twoTwoSix"), CAT);
        assertTrue(TacticLibrary.save(club, edit));
        assertEquals("toWings", TacticLibrary.active(club).getStep("wings"));
        assertEquals("toWings", sheet.getTactic().getStep("wings"), "saving the tactic in force updates the sheet");
        assertEquals(TeamShape.TWO_TWO_SIX, sheet.getShape(), "and moves the men to its shape");

        assertTrue(TacticLibrary.rename(club, active.getId(), "  Cup tie  "));
        assertEquals("Cup tie", TacticLibrary.active(club).getName());
        TacticLibrary.rename(club, active.getId(), " ");
        assertNull(TacticLibrary.active(club).getName(), "blank: the default name");

        // the old shape and style boxes edit the sheet; the tactic in force follows, keeping its other settings
        sheet.reshape(TeamShape.TWO_THREE_FIVE);
        sheet.setStyle(ClubStyle.DRIBBLING);
        TacticLibrary.followSheet(club, sheet, DAY);
        assertEquals(TeamShape.TWO_THREE_FIVE, TacticLibrary.active(club).getShape());
        assertEquals("dribbling", TacticLibrary.active(club).getStep("passing"));
        assertEquals("toWings", TacticLibrary.active(club).getStep("wings"));

        // a fresh sheet without a tactic (the committee's pick): the tactic takes its shape and style
        TeamSheet fresh = sheet(club);
        fresh.reshape(TeamShape.ONE_TWO_SEVEN);
        club.setTeamSheet(fresh);
        TacticLibrary.reconcile(club, fresh, DAY);
        assertEquals(TeamShape.ONE_TWO_SEVEN, TacticLibrary.active(club).getShape());
        assertTrue(fresh.hasTactic());
        assertEquals("toWings", fresh.getTactic().getStep("wings"));
        assertFalse(TacticLibrary.save(club, new Tactic("nope", null, null, DAY)));
    }

    // ------------------------------------------------------------------------------------------------ files

    @Test
    void aTacticFileRoundTrips(@TempDir Path dir) throws Exception {
        Tactic t = new Tactic("t3", "Cup tie, heavy ground", TeamShape.TWO_TWO_SIX, DAY);
        TacticSheetView.choose(t, CAT.step("passing", "longShort"), CAT);
        TacticSheetView.choose(t, CAT.step("wings", "switchPlay"), CAT);
        t.setNote(Position.RIGHT_WING, "middleEarly");
        t.setNote(Position.LEFT_WING, "runToFlag");
        File f = TacticFiles.export(t, t.getName(), CAT, dir.toFile());
        assertEquals("cup-tie-heavy-ground.tactic.json", f.getName());
        assertEquals(List.of(f), TacticFiles.list(dir.toFile()));
        String text = Files.readString(f.toPath(), StandardCharsets.UTF_8);
        assertTrue(text.contains("\"catalogue\": 1") || text.contains("\"catalogue\":1"), text);

        TacticFiles.Imported in = TacticFiles.read(f, CAT, 1888, false, DAY);
        assertFalse(in.refused(), String.valueOf(in.refusedKey()));
        assertTrue(in.defaulted().isEmpty());
        Tactic back = in.tactic();
        assertEquals("Cup tie, heavy ground", back.getName());
        assertEquals(t.getShape(), back.getShape());
        assertEquals(t.getSettings(), back.getSettings());
        assertEquals(t.getNotes(), back.getNotes());
        assertEquals("tactic.tactic.json", TacticFiles.fileNameFor("  ***  "));
    }

    @Test
    void importRefusesTheUnknownAndDefaultsTheAnachronistic() {
        String head = "{\"format\":\"futtoboru-tactic\",\"version\":1,\"catalogue\":1,\"name\":\"X\",\"shape\":\"twoThreeFive\",";
        assertEquals(TacticFiles.REFUSE_STEP, TacticFiles.fromJson(head + "\"steps\":{\"passing\":\"tikiTaka\"}}",
                CAT, 1888, DAY).refusedKey());
        assertEquals(TacticFiles.REFUSE_SETTING, TacticFiles.fromJson(head + "\"steps\":{\"pressing\":\"high\"}}",
                CAT, 1888, DAY).refusedKey());
        assertEquals(TacticFiles.REFUSE_NOTE, TacticFiles.fromJson(head
                + "\"notes\":{\"GOALKEEPER\":\"middleEarly\"}}", CAT, 1888, DAY).refusedKey());
        assertEquals(TacticFiles.REFUSE_SHAPE, TacticFiles.fromJson(
                "{\"format\":\"futtoboru-tactic\",\"version\":1,\"shape\":\"diamond\"}", CAT, 1888, DAY).refusedKey());
        assertEquals(TacticFiles.REFUSE_FORMAT, TacticFiles.fromJson("{\"name\":\"x\"}", CAT, 1888, DAY).refusedKey());
        assertEquals(TacticFiles.REFUSE_CATALOGUE, TacticFiles.fromJson(
                "{\"format\":\"futtoboru-tactic\",\"version\":1,\"catalogue\":99}", CAT, 1888, DAY).refusedKey());
        assertEquals(TacticFiles.REFUSE_READ, TacticFiles.fromJson("{not json", CAT, 1888, DAY).refusedKey());

        Step gated = CAT.step("rushKeeper", "always");
        int outside = gated.fromSeason() != null ? gated.fromSeason() - 1 : gated.untilSeason() + 1;
        TacticFiles.Imported in = TacticFiles.fromJson(head + "\"steps\":{\"rushKeeper\":\"always\",\"passing\":"
                + "\"dribbling\"}}", CAT, outside, DAY);
        assertFalse(in.refused());
        assertEquals(1, in.defaulted().size(), "flagged");
        assertEquals("always", in.defaulted().get(0).step());
        assertFalse(in.defaulted().get(0).reasonText().isBlank());
        assertTrue(TacticFiles.fromJson(head + "\"steps\":{\"rushKeeper\":\"always\"}}", CAT, outside, true, DAY)
                .defaulted().isEmpty(), "the anachronism option lets it through");
        assertNull(in.tactic().getStep("rushKeeper"), "set back to the default");
        assertEquals("dribbling", in.tactic().getStep("passing"), "the rest is kept");
    }

    // ---------------------------------------------------------------------------------------------- presets

    @Test
    void presetsAreSourcedValidAndLoadAsCopies() {
        TacticPresets presets = TacticPresets.loadDefault();
        assertTrue(presets.presets().size() >= 4);
        for (TacticPresets.Preset p : presets.presets()) {
            assertFalse(p.sources().isEmpty(), p.id());
            assertNotNull(CAT.setting("shape").step(p.shape()), p.id());
            p.steps().forEach((s, step) -> assertNotNull(CAT.step(s, step), p.id() + " " + s + ":" + step));
        }
        TacticPresets.Preset preston = presets.preset("preston-passing");
        assertNotNull(preston);
        Club club = squad(10, 12f, 12f);
        Tactic copy = TacticPresets.addTo(club, preston, CAT, DAY);
        assertEquals(2, club.getTactics().size(), "the first tactic and the copy");
        assertEquals("ground", copy.getStep("height"));
        assertNull(copy.getStep("passing"), "combination is the default: not stored");
        assertNotNull(copy.getName());
        Tactic second = TacticPresets.addTo(club, preston, CAT, DAY);
        assertFalse(second.getId().equals(copy.getId()), "each load is its own copy");
        assertEquals("longRushes", TacticPresets.toTactic(presets.preset("olympic-long-passing"), CAT, DAY)
                .getStep("passing"));
    }

    @Test
    void everyNewKeyIsInAllFourLanguages() {
        List<String> keys = new java.util.ArrayList<>(List.of("tac_sheet_anachronism_step", "tac_fit_none", "tac_capt_no_captain", "tac_capt_combined_gamble", "tac_capt_playup_new",
                "tac_capt_poor_fit", "tac_capt_busy", "tac_capt_all_out", "tac_capt_not_allowed", "tac_capt_plain",
                "tac_capt_content", TacticFiles.REFUSE_FORMAT, TacticFiles.REFUSE_SETTING, TacticFiles.REFUSE_STEP,
                TacticFiles.REFUSE_SHAPE, TacticFiles.REFUSE_NOTE, TacticFiles.REFUSE_CATALOGUE,
                TacticFiles.REFUSE_READ));
        for (int i = 1; i <= 5; i++) {
            keys.add("tac_fit_" + i);
            keys.add("tac_complexity_" + i);
        }
        for (TacticPresets.Preset p : TacticPresets.loadDefault().presets()) {
            keys.add(p.nameKey());
            keys.add(p.descKey());
        }
        for (String lang : BundleFragments.BUILT_IN) {
            Properties p = BundleFragments.builtIn(lang);
            for (String k : keys) {
                assertNotNull(p.getProperty(k), lang + " " + k);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** eleven men in the 2-3-5 places with the given passing and dribbling marks */
    private static Club squad(long clubId, float passing, float dribbling) {
        Club club = new Club("Test " + clubId);
        club.setId(clubId);
        TeamShape shape = TeamShape.TWO_THREE_FIVE;
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            Person person = new Person();
            person.setId(clubId * 100 + i);
            person.setName("P" + i);
            person.setLastname("Test");
            Player p = new Player();
            p.setId(clubId * 100 + i);
            p.setPerson(person);
            p.setPosition(shape.slot(i));
            p.setPassing(passing);
            p.setTeamwork(passing);
            p.setOneTwos(passing);
            p.setDribbling(dribbling);
            p.setDexterity(dribbling);
            p.setTrickShots(dribbling);
            p.setLeadership(12f);
            club.getPlayers().add(p);
        }
        return club;
    }

    private static TeamSheet sheet(Club club) {
        TeamSheet s = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            s.setPlayerId(i, club.getPlayers().get(i).getId());
        }
        return s;
    }
}
