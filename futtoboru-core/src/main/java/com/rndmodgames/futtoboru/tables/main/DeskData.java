package com.rndmodgames.futtoboru.tables.main;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.inbox.InboxData;

/**
 * QOL-01: Home's "Today's business": what awaits the secretary and by when, the item due first on top. Read only
 * and without UI code (tested headless); {@link HomeScreenTable} lays it out, one button each.
 * <ul>
 * <li>letters to answer: the Inbox's "To answer" letters (BUG-01 reply marks, {@link InboxData#toAnswer});</li>
 * <li>the team sheet's problems before the next match: a man who cannot play, places left empty;</li>
 * <li>the retained list while it is open (its closing day given by the caller, the contracts calendar);</li>
 * <li>the club's offers to men still awaiting their answer.</li>
 * </ul>
 * Items without a date come last.
 */
public final class DeskData {

    /** What an item is about (the screen its button opens follows from it). */
    public enum Kind {
        LETTER, SHEET_UNAVAILABLE, SHEET_EMPTY, RETAINED_LIST, OFFER
    }

    /**
     * One line of business.
     *
     * @param subject the letter's title, the man's name, the number of empty places or of men still to decide on the
     *                retained list (as text)
     * @param reason  the label key of why a man cannot play (sheet items), else null
     * @param letter  the letter to open (letters only)
     */
    public record Item(Kind kind, LocalDate due, String subject, String reason, Message letter) {
    }

    private DeskData() {
    }

    /**
     * @param retainedCloses the last day of the retained list while it is open today, else null
     * @param nextMatch      the day of the club's next match (the sheet's problems are due then), or null
     */
    public static List<Item> of(SaveGame game, LocalDate today, LocalDate retainedCloses, LocalDate nextMatch) {
        List<Item> out = new ArrayList<>();
        if (game == null || today == null) {
            return out;
        }
        for (Message m : InboxData.toAnswer(game, game.getAllMessages(), today)) {
            out.add(new Item(Kind.LETTER, m.getReplyBy() != null ? m.getReplyBy().toLocalDate() : null, m.getTitle(),
                    null, m));
        }
        Club club = game.getCurrentClub();
        if (club != null) {
            if (nextMatch != null) {
                sheetProblems(club, nextMatch, out);
            }
            if (retainedCloses != null && !today.isAfter(retainedCloses)) {
                // RET-02e: the men still to decide (undecided, or declined and waiting on new terms), as the header
                out.add(new Item(Kind.RETAINED_LIST, retainedCloses, String.valueOf(retainedToDecide(game, club)), null,
                        null));
            }
            for (Offer o : game.getOffers()) {
                if (o.isOpen() && club.getId() != null && club.getId().equals(o.getClub())) {
                    Player p = playerOf(club, game, o.getPlayer());
                    out.add(new Item(Kind.OFFER, o.getDue() != null ? o.getDue().toLocalDate() : null,
                            p != null ? TeamSheets.nameOf(p) : null, null, null));
                }
            }
        }
        out.sort(Comparator.comparing(Item::due, Comparator.nullsLast(Comparator.<LocalDate>naturalOrder())));
        return out;
    }

    /** RET-02e: the men of the club's open list still to decide, counted as the list's header counts them */
    static int retainedToDecide(SaveGame game, Club club) {
        Integer season = game.getContractsSeason();
        if (season == null) {
            return 0;
        }
        return com.rndmodgames.futtoboru.engine.contracts.RetainedTerms
                .counts(com.rndmodgames.futtoboru.engine.contracts.ContractManager.endingOf(club, season)).toDecide();
    }

    /** The day of {@code fixture}, or null. */
    public static LocalDate dayOf(HomeDashboard.Fixture fixture) {
        LocalDateTime date = fixture != null ? fixture.date() : null;
        return date != null ? date.toLocalDate() : null;
    }

    private static void sheetProblems(Club club, LocalDate due, List<Item> out) {
        TeamSheet sheet = TeamSheets.peek(club);
        if (sheet == null) {
            return;
        }
        java.util.Map<Long, Player> squad = TeamSheets.squadById(club);
        int empty = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p == null) {
                empty++;
                continue;
            }
            Availability.Reason why = TeamSheets.reasonOut(p);
            if (why != Availability.Reason.AVAILABLE) {
                out.add(new Item(Kind.SHEET_UNAVAILABLE, due, TeamSheets.nameOf(p), why.labelKey(), null));
            }
        }
        if (empty > 0) {
            out.add(new Item(Kind.SHEET_EMPTY, due, String.valueOf(empty), null, null));
        }
    }

    private static Player playerOf(Club club, SaveGame game, Long id) {
        if (id == null) {
            return null;
        }
        Player p = TeamSheets.squadById(club).get(id);
        if (p != null) {
            return p;
        }
        for (Club other : game.getAllClubs()) {
            if (other != null && other != club && (p = TeamSheets.squadById(other).get(id)) != null) {
                return p;
            }
        }
        for (Player any : game.getFreeAgents()) {
            if (any != null && id.equals(any.getId())) {
                return any;
            }
        }
        return null;
    }
}
