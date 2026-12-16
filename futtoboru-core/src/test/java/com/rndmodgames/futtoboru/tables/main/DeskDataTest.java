package com.rndmodgames.futtoboru.tables.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/** QOL-01: "Today's business": a letter due, a hurt man in the eleven, the retained list open, an offer awaiting. */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class DeskDataTest extends BaseTest {

    private static final LocalDate TODAY = LocalDate.of(1889, 4, 20);

    @Test
    void listsEveryKindOfBusinessByTheDateDue() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(TODAY.atTime(9, 0));
        Club club = game.getCurrentClub();

        Message letter = new Message();
        letter.setId(9100L);
        letter.setTitle("An invitation");
        letter.setMessageType("TEST_REPLY");
        letter.setIsRead(false);
        letter.setIsDeleted(false);
        letter.setMessageTime(TODAY.atTime(8, 0));
        ReplyMarks.mark(letter, TODAY.plusDays(5));
        game.getAllMessages().add(letter);

        TeamSheet sheet = TeamSheets.standing(club);
        Player hurt = null;
        for (Player p : club.getPlayers()) {
            if (p.getId() != null && p.getId().equals(sheet.getPlayerId(0))) {
                hurt = p;
            }
        }
        assertTrue(hurt != null, "the eleven's first man is in the squad");
        hurt.setInjury(new PlayerInjury(InjuryKind.PASSENGER, TODAY.minusDays(1).atStartOfDay(), 10, null));

        Player man = game.getAllClubs().stream().filter(c -> c != club && c.getPlayers() != null)
                .flatMap(c -> c.getPlayers().stream()).filter(p -> p.getId() != null).findFirst().orElseThrow();        Offer offer = new Offer(club.getId(), man.getId(), Offer.PROFESSIONAL);
        offer.setDue(LocalDateTime.of(1889, 4, 22, 12, 0));
        game.getOffers().add(offer);

        LocalDate closes = LocalDate.of(1889, 4, 30);
        List<DeskData.Item> items = DeskData.of(game, TODAY, closes, LocalDate.of(1889, 4, 21));

        assertEquals(List.of(DeskData.Kind.SHEET_UNAVAILABLE, DeskData.Kind.OFFER, DeskData.Kind.LETTER,
                DeskData.Kind.RETAINED_LIST), items.stream().map(DeskData.Item::kind).toList());
        assertEquals(TeamSheets.nameOf(hurt), items.get(0).subject());
        assertEquals("availability_injured", items.get(0).reason());
        assertEquals(TeamSheets.nameOf(man), items.get(1).subject());
        assertEquals(letter, items.get(2).letter());
        assertEquals(closes, items.get(3).due());
    }

    /** RET-02e: the retained list's line counts the men still to decide, as the list's header counts them */
    @Test
    void theRetainedListCountsTheMenStillToDecide() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(TODAY.atTime(9, 0));
        Club club = game.getCurrentClub();
        int season = club.getPlayerContracts().stream().filter(c -> c.getSeason() != null)
                .mapToInt(c -> c.getSeason()).min().orElseThrow();
        game.setContractsSeason(season);
        List<com.rndmodgames.futtoboru.data.PlayerContract> ending =
                com.rndmodgames.futtoboru.engine.contracts.ContractManager.endingOf(club, season);
        assertTrue(ending.size() > 1, "men whose engagements end");
        LocalDate closes = LocalDate.of(1889, 4, 30);
        assertEquals(String.valueOf(ending.size()), retained(DeskData.of(game, TODAY, closes, null)).subject(),
                "every man undecided");
        ending.get(0).setRetain(com.rndmodgames.futtoboru.data.PlayerContract.Retain.NOT_RETAINED);
        assertEquals(String.valueOf(ending.size() - 1), retained(DeskData.of(game, TODAY, closes, null)).subject(),
                "one fewer to decide");
        assertTrue(DeskData.of(game, TODAY, null, null).stream().noneMatch(i -> i.kind() == DeskData.Kind.RETAINED_LIST),
                "no line while the list is closed");
    }

    private static DeskData.Item retained(List<DeskData.Item> items) {
        return items.stream().filter(i -> i.kind() == DeskData.Kind.RETAINED_LIST).findFirst().orElseThrow();
    }

    @Test
    void nothingAwaitsAQuietDesk() {
        SaveGame game = NewGameFixture.newGame(application);
        LocalDate today = game.getGameDate().toLocalDate();
        game.getAllMessages().forEach(m -> m.setNeedsReply(false));
        assertTrue(DeskData.of(game, today, null, null).isEmpty());
    }
}
