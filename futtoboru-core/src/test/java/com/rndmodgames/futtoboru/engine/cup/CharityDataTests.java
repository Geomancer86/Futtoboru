package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.CharityRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData.Def;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData.Rules;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** CHARITY-01: the cups of the game data on a real new game: the data, the year's invitations and draw, the saved record. */
@Tag("slow")
class CharityDataTests extends BaseTest {

    private SaveGame game;
    private GameData data;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        data = DatabaseLoader.getInstance().getGameData();
        NewGameFixture.play(application, game, 1, true); // the League fixtures are made on the first day
    }

    /** FIX-SOAK (f7327ab1f): a later round is held by every entrant until its clubs are known; only a tie naming the club is its match. */
    private static boolean names(Match m, Club c) {
        return c.getId().equals(m.getHomeClubId()) || c.getId().equals(m.getAwayClubId());
    }

    private void goTo(int month, int day) {
        game.setGameDate(LocalDateTime.of(1889, month, day, 12, 0));
    }

    @Test
    void theDataListsTheCupsOfTheYearWithClubsThatExist() {
        List<Def> defs = CharityCupData.defs(data, 1888);
        assertEquals(3, defs.size());
        for (Def d : defs) {
            assertTrue(d.clubs().size() >= 2, d.id());
            for (String club : d.clubs()) {
                assertNotNull(DatabaseLoader.getInstance().getClubByDataId(club), d.id() + " lists a club that does not exist: " + club);
            }
            assertTrue(d.startMonth() >= 3 && d.startMonth() <= 6, "late in the season: " + d.id());
        }
        Rules rules = CharityCupData.rules(data, 1888);
        assertEquals(28, rules.inviteDays());
        assertTrue(rules.ticketsCup());
        assertFalse(rules.ticketsFriendly(), "1888: a friendly is paid for (placeholder flag)");
        assertTrue(CharityCupData.rules(data, 1914).ticketsFriendly(), "the flag changes by era");
    }

    @Test
    void theYearsInvitationsAndDrawMakeTheCupsOnFreeDaysForTheAiClubsAndTheManager() {
        goTo(3, 10);
        CharityCups.daily(game, data, application.getGameEngine().getMessageManager(), Futtoboru.randomOf(application));
        assertEquals(3, game.getCharityRecords().size(), "one record per cup");
        Message letter = null;
        for (Message m : game.getAllMessages()) {
            if (CharityCups.MSG_INVITATION.equals(m.getMessageType())) {
                letter = m;
            }
        }
        assertNotNull(letter, "Preston North End is in the Lancashire cup");
        assertTrue(CharityCups.answer(game, data, letter, true));
        CharityCups.daily(game, data, application.getGameEngine().getMessageManager(), Futtoboru.randomOf(application));
        assertEquals(3, game.getCharityRecords().size(), "invited once");
        goTo(4, 1);
        CharityCups.daily(game, data, application.getGameEngine().getMessageManager(), Futtoboru.randomOf(application));
        int drawn = 0;
        for (CharityRecord r : game.getCharityRecords()) {
            assertFalse(r.isOpen(), r.getCupDataId());
            if (CharityRecord.DRAWN.equals(r.getStage())) {
                drawn++;
            }
        }
        assertTrue(drawn >= 1);
        // AI clubs accepted by rule (the same rule as the manager's)
        for (CharityRecord r : game.getCharityRecords()) {
            for (Long id : r.getInvited()) {
                assertTrue(r.getAccepted().contains(id) || r.getDeclined().contains(id));
            }
        }
        // no charity tie on a day its clubs have another match: the cups do not clash with the League or each other
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m == null || m.getCharity() == null || m.getMatchDateTime() == null || !names(m, c)) {
                    continue;
                }
                for (Match other : c.getScheduledMatches()) {
                    assertTrue(other == m || !names(other, c) || other.getMatchDateTime() == null
                            || !other.getMatchDateTime().toLocalDate().equals(m.getMatchDateTime().toLocalDate()),
                            c.getName() + " has two matches on " + m.getMatchDateTime());
                }
            }
        }
        assertTrue(ReplyMarks.answered(game, letter));
    }

    @Test
    void theRecordsAndTheCharityTiesSurviveASaveAndLoad() {
        goTo(3, 10);
        CharityCups.daily(game, data, application.getGameEngine().getMessageManager(), Futtoboru.randomOf(application));
        goTo(4, 1);
        CharityCups.daily(game, data, application.getGameEngine().getMessageManager(), Futtoboru.randomOf(application));
        Match tie = null;
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getCharity() != null && tie == null) {
                    tie = m;
                }
            }
        }
        assertNotNull(tie, "a charity tie is scheduled");
        CharityRecord rec = CharityCups.ofEdition(game, tie.getCompetitionEditionId());
        rec.setRaised(new java.math.BigDecimal("12.50"));
        String text = SaveCodec.encode(game, "charity", LocalDateTime.of(1889, 4, 1, 0, 0));
        com.rndmodgames.futtoboru.system.save.LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame loaded = result.getGame();
        assertEquals(game.getCharityRecords().size(), loaded.getCharityRecords().size());
        CharityRecord back = CharityCups.ofEdition(loaded, tie.getCompetitionEditionId());
        assertNotNull(back);
        assertEquals(0, new java.math.BigDecimal("12.50").compareTo(back.getRaised()));
        assertEquals(rec.getAccepted(), back.getAccepted());
        assertEquals(rec.getFirstRound(), back.getFirstRound());
        Match tieBack = null;
        for (Club c : loaded.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getId().equals(tie.getId())) {
                    tieBack = m;
                }
            }
        }
        assertNotNull(tieBack);
        assertEquals(tie.getCharity(), tieBack.getCharity());
        assertTrue(CharityCups.isCharity(loaded.getAllCups().stream().filter(CharityCups::isCharity).findFirst().get()));
    }

    @Test
    void anOlderSaveWithoutRecordsLoadsWithAnEmptyList() {
        game.getCharityRecords().clear();
        SaveGame loaded = SaveCodec.decode(SaveCodec.encode(game, "old", LocalDateTime.of(1888, 9, 2, 0, 0))).getGame();
        assertTrue(loaded.getCharityRecords().isEmpty());
    }
}
