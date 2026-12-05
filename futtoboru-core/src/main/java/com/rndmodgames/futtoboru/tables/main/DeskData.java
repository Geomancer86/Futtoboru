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
        out.sort(Comparator.comparing((Item i) -> urgencyOf(i, today))
                .thenComparing(Item::due, Comparator.nullsLast(Comparator.<LocalDate>naturalOrder())));
        return out;
    }

    /** QOL2-U7: how pressing an item is: RED (a team sheet that cannot be played), AMBER (due today or tomorrow, or late), else NORMAL. */
    public enum Urgency {
        RED, AMBER, NORMAL
    }

    /** QOL2-U7: the urgency of {@code item} on {@code today}. */
    public static Urgency urgencyOf(Item item, LocalDate today) {
        if (item.kind() == Kind.SHEET_UNAVAILABLE || item.kind() == Kind.SHEET_EMPTY) {
            return Urgency.RED;
        }
        if (item.due() != null && today != null && !item.due().isAfter(today.plusDays(1))) {
            return Urgency.AMBER;
        }
        return Urgency.NORMAL;
    }

    /**
     * QOL2-U7: one line of the desk card: a single item, or a group of the calm letters to answer (then
     * {@code kinds} counts them by kind, in the order of first due, and {@code due} is the earliest day).
     */
    public record Line(Item item, int count, java.util.Map<String, Integer> kinds, LocalDate due, Urgency urgency) {
        public boolean isGroup() {
            return item == null;
        }
    }

    /** the lines of the desk card with the number of items left out when the cap is reached */
    public record Plan(List<Line> lines, int hidden) {
    }

    /** QOL2-U7: the kind a letter is grouped under, from a closed set (each has a "desk_kind_*" label). */
    public static String kindOf(Message letter) {
        String t = letter != null && letter.getMessageType() != null
                ? letter.getMessageType().toUpperCase(java.util.Locale.ROOT) : "";
        if (t.startsWith("RECRUIT_TRIAL")) {
            return "trial";
        }
        if (t.equals("RECRUIT_NOT_RETAINED")) {
            return "release";
        }
        if (t.startsWith("RECRUIT_APPROACH")) {
            return "approach";
        }
        if (t.startsWith("RECRUIT_OFFER") || t.equals("RECRUIT_COMMITTEE_VOTE")) {
            return "offer";
        }
        if (t.startsWith("RECRUIT_")) {
            return "candidates";
        }
        if (t.endsWith("INVITATION")) {
            return "invitation";
        }
        if (t.startsWith("DISCIPLINE") || t.startsWith("DRINK") || t.startsWith("FA_") || t.startsWith("INFLUENZA")
                || t.startsWith("ALLIANCE_FINE")) {
            return "discipline";
        }
        if (t.startsWith("INJURY")) {
            return "injury";
        }
        if (t.startsWith("COMMITTEE") || t.startsWith("REELECTION") || t.startsWith("AGM") || t.startsWith("MEETING")
                || t.startsWith("TRAINER") || t.startsWith("DELEGATE") || t.startsWith("PRESEASON")) {
            return "committee";
        }
        if (t.startsWith("SUPPORTERS") || t.startsWith("UNREST") || t.startsWith("GROUND")) {
            return "club";
        }
        return "other";
    }

    /**
     * QOL2-U7: the desk's lines within {@code maxLines}: every urgent or due-soon item alone and first (red before
     * amber, then by day), then every other letter folded into one "N letters to answer" line, then the quiet items;
     * a letter that does not fit alone is folded into the group; items still beyond the cap are only counted.
     *
     * @param items the items as {@link #of} returns them (urgent first)
     */
    public static Plan plan(List<Item> items, LocalDate today, int maxLines) {
        List<Line> singles = new ArrayList<>();
        List<Item> calm = new ArrayList<>();
        List<Line> quiet = new ArrayList<>();
        for (Item i : items) {
            Urgency u = urgencyOf(i, today);
            if (u != Urgency.NORMAL) {
                singles.add(new Line(i, 1, null, i.due(), u));
            } else if (i.kind() == Kind.LETTER) {
                calm.add(i);
            } else {
                quiet.add(new Line(i, 1, null, i.due(), u));
            }
        }
        int cap = Math.max(1, maxLines);
        // letters that are urgent but do not fit alone join the group (the group line itself needs a place)
        while (singles.size() + quiet.size() + (calm.isEmpty() ? 0 : 1) > cap) {
            int last = -1;
            for (int k = singles.size() - 1; k >= 0; k--) {
                if (singles.get(k).item().kind() == Kind.LETTER) {
                    last = k;
                    break;
                }
            }
            if (last < 0) {
                break;
            }
            calm.add(singles.remove(last).item());
        }
        List<Line> lines = new ArrayList<>(singles);
        if (!calm.isEmpty()) {
            calm.sort(Comparator.comparing(Item::due, Comparator.nullsLast(Comparator.<LocalDate>naturalOrder())));
            java.util.Map<String, Integer> kinds = new java.util.LinkedHashMap<>();
            for (Item i : calm) {
                kinds.merge(kindOf(i.letter()), 1, Integer::sum);
            }
            LocalDate first = calm.get(0).due();
            lines.add(new Line(null, calm.size(), kinds, first, first != null && today != null
                    && !first.isAfter(today.plusDays(1)) ? Urgency.AMBER : Urgency.NORMAL));
        }
        lines.addAll(quiet);
        int hidden = 0;
        while (lines.size() > cap) {
            Line cut = lines.remove(lines.size() - 1);
            hidden += cut.count();
        }
        return new Plan(lines, hidden);
    }

    /**
     * QOL2-U7: how many desk lines fit above the fold, for a window {@code height} px high: three at the 1280x720
     * minimum (D18) so the five widgets stay in view, more as the window grows, never over eight.
     */
    public static int maxLinesFor(int height) {
        int extra = Math.max(0, height - 720) / 60;
        return Math.min(8, 3 + extra);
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
