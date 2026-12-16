package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.person.ManagerDetailsData;
import com.rndmodgames.localization.LanguageModLoader;

/** CAREER-02: the fame log, its why lines, the idle drift, and the v6 -> v7 backfill. */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class FameLogTests extends BaseTest {

    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);

    @Test
    void whyLinesAreWordsOnlyAndNewestFirst() {
        Person p = new Person();
        FameLog.add(p, 1888, 5, List.of(FameLog.FINISH_MET, FameLog.TITLE));
        FameLog.add(p, 1889, -4, List.of(FameLog.FINISH_MISSED, FameLog.BOOKS_MISSED));
        List<FameLog.Entry> why = ManagerDetailsData.fameWhy(p, 3);
        assertEquals(1889, why.get(0).year());
        String up = ManagerDetailsData.fameWhyLine(why.get(1));
        String down = ManagerDetailsData.fameWhyLine(why.get(0));
        assertTrue(up.contains(LanguageModLoader.getValue("fame_why_title")), up);
        assertTrue(down.contains(LanguageModLoader.getValue("fame_why_books_missed")), down);
        assertTrue(up.contains(LanguageModLoader.getValue("fame_why_line_up").split("\\{")[0].isEmpty() ? "higher" : "higher"));
        assertTrue(down.contains("lower"));
        assertFalse(up.contains("+5") || down.contains("-4"), "no figure in the line");
    }

    @Test
    void theLogKeepsTheLastTwelveAndSurvivesGarbage() {
        Person p = new Person();
        for (int i = 0; i < 20; i++) {
            FameLog.add(p, 1888 + i, 1, List.of(FameLog.BOOKS_MET));
        }
        p.getFameLog().add("rubbish");
        assertEquals(FameLog.MAX, FameLog.entries(p).size());
        assertEquals(1888 + 8, FameLog.entries(p).get(0).year());
    }

    @Test
    void hearsayStarsWidenWithTheObserver() {
        var self = ManagerDetailsData.reputationStars(70, ManagerDetailsData.SELF_SPREAD);
        var other = ManagerDetailsData.reputationStars(70, ManagerDetailsData.OTHER_SPREAD);
        assertTrue(self.seen() && other.seen());
        assertTrue(other.hi() - other.lo() >= self.hi() - self.lo(), "a stranger is no surer than the man himself");
        assertTrue(ManagerDetailsData.reputationStars(70, 0).exact());
    }

    @Test
    void outOfWorkADriftsDownSlowlyMergedPerYearAndStopsAtTheFloor() {
        Person man = new Person();
        man.setReputation(40);
        for (int m = 0; m < 30; m++) {
            SecretaryFame.idleMonth(man, 1890);
        }
        assertEquals(SecretaryFame.IDLE_FLOOR, man.getReputation());
        assertEquals(1, FameLog.entries(man).size(), "one idle line per year");
        assertEquals(-10, FameLog.entries(man).get(0).change());
        Person employed = new Person();
        employed.setCurrentClubId(7L);
        SecretaryFame.idleMonth(employed, 1890);
        assertEquals(50, employed.getReputation());
    }

    @Test
    void reelectionAddsAStepAndSameInputsGiveTheSameLog() {
        Person a = new Person();
        Person b = new Person();
        for (Person p : new Person[] { a, b }) {
            SecretaryFame.reelected(p, 1889);
            SecretaryFame.applySeason(p, 1889, SecretaryFame.season(2, 6, 1, true, 3, 1));
        }
        assertEquals(a.getFameLog(), b.getFameLog(), "no dice");
        assertEquals(51 + SecretaryFame.seasonDelta(2, 6, 1, true, 3, 1), a.getReputation());
    }

    @Test
    void anOldSaveRebuildsTheFameFromTheCareerRecordAndAV7SaveIsLeftAlone() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        game.careerRecord().setSeasons(4);
        game.careerRecord().setCups(1);
        game.careerRecord().getDismissedBy().add(99L);
        String v7 = SaveCodec.encode(game, "CAREER-02", AT);
        String v6 = v7.replaceFirst("\"saveVersion\"\\s*:\\s*" + SaveCodec.SAVE_VERSION, "\"saveVersion\": 6");
        LoadResult old = SaveCodec.decode(v6);
        assertTrue(old.isLoaded(), old.toString());
        Person owner = old.getGame().getOwner();
        int expected = 50 + 4 * 2 + 3 - SecretaryFame.DISMISSED_DROP;
        assertEquals(expected, owner.getReputation(), "rebuilt from seasons, cups, dismissals");
        assertEquals(FameLog.HISTORY, FameLog.entries(owner).get(0).reasons().get(0));
        // a current save is not backfilled again: its second load is the same
        String again = SaveCodec.encode(old.getGame(), "CAREER-02", AT);
        LoadResult second = SaveCodec.decode(again);
        assertTrue(second.isLoaded(), second.toString());
        assertEquals(expected, second.getGame().getOwner().getReputation());
        assertEquals(1, second.getGame().getOwner().getFameLog().size());
        // and a v7 text of the untouched game loads with its own standing
        assertEquals(50, SaveCodec.decode(v7).getGame().getOwner().getReputation());
    }

    @Test
    void aV6SaveWithNoCareerRecordLoadsAtItsOwnStanding() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        String v6 = SaveCodec.encode(game, "CAREER-02", AT)
                .replaceFirst("\"saveVersion\"\\s*:\\s*" + SaveCodec.SAVE_VERSION, "\"saveVersion\": 6");
        LoadResult old = SaveCodec.decode(v6);
        assertTrue(old.isLoaded(), old.toString());
        assertEquals(50, old.getGame().getOwner().getReputation());
        assertTrue(old.getGame().getOwner().getFameLog().isEmpty());
    }
}
