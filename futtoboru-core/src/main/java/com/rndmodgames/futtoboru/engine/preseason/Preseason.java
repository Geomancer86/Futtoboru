package com.rndmodgames.futtoboru.engine.preseason;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.PreseasonProgress;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FS-01 (D36-2): the first day and a presented August. The new game's committee writes a welcome to the new secretary
 * on day one (who they are, the ground, the money, the wage band; the expectations follow with the committee's
 * first meeting, the ordinary {@code COMMITTEE_EXPECTATIONS} letter); then the pre-season month (game
 * start to the first League match) is a dated sequence of inbox items, each with one button to the right screen.
 * An item is sent on its day unless the action is already done, is marked read once the action happens, never
 * repeats, and none is sent from the first League match on. Only the player's club is guided; AI clubs need nothing.
 * Progress is {@link PreseasonProgress} in the save.
 */
public final class Preseason {

    public static final String MSG_WELCOME = "PRESEASON_WELCOME";
    /** The inbox type of an item ({@code PRESEASON_<id>}). */
    public static final String MSG_PREFIX = "PRESEASON_";
    /** A reminder is sent this many days before the first match. */
    public static final int REMINDER_DAYS = 3;
    /** Friendlies the secretary is asked to arrange. */
    public static final int FRIENDLIES_ASKED = 2;

    /** One item: its id, the day it is sent (days after the plan began; negative: days before the first match), the screen its button opens, the done test. */
    record Item(String id, int dayOffset, GameScreenId screen, Predicate<Context> done) {
        String type() {
            return MSG_PREFIX + id.toUpperCase();
        }
    }

    /** What an item's test looks at. */
    record Context(SaveGame game, Club club, LocalDateTime firstMatch) {
        boolean visited(GameScreenId screen) {
            return game.getPreseason().hasVisited(screen.id());
        }
    }

    /** The dated sequence ({@code dayOffset} counts from the game's start date; the reminder has its own day). */
    static final List<Item> ITEMS = List.of(
            // RET-02a: the August job is to look over the men on the books, which is the Squad (the retained list
            // opens only on 16 April); a visit to the closed register counts as well
            new Item("register", 1, GameScreenId.MAIN_SQUAD,
                    c -> c.visited(GameScreenId.MAIN_SQUAD) || c.visited(GameScreenId.RETAINED_LIST)),
            new Item("training", 3, GameScreenId.TRAINING,
                    Preseason::trainingSettled),
            new Item("friendlies", 5, GameScreenId.SCHEDULE, c -> friendlies(c.club()) >= FRIENDLIES_ASKED),
            new Item("candidates", 8, GameScreenId.CANDIDATES,
                    c -> c.visited(GameScreenId.CANDIDATES) || c.visited(GameScreenId.SHORTLIST)),
            // RET-02a: done only when the team sheet itself was opened, not by a visit to the Squad
            new Item("teamsheet", -10, GameScreenId.MAIN_SQUAD, c -> c.game().getPreseason().isTeamSheetOpened()),
            new Item("reminder", -REMINDER_DAYS, GameScreenId.SCHEDULE, c -> false));


    /** Bundle keys by item id: title, text (first match date, club), button. */
    private static final Map<String, String[]> KEYS = Map.of(
            "register", new String[] { "msg_preseason_register_title", "msg_preseason_register_text",
                    "preseason_button_register" },
            "training", new String[] { "msg_preseason_training_title", "msg_preseason_training_text",
                    "preseason_button_training" },
            "friendlies", new String[] { "msg_preseason_friendlies_title", "msg_preseason_friendlies_text",
                    "preseason_button_friendlies" },
            "candidates", new String[] { "msg_preseason_candidates_title", "msg_preseason_candidates_text",
                    "preseason_button_candidates" },
            "teamsheet", new String[] { "msg_preseason_teamsheet_title", "msg_preseason_teamsheet_text",
                    "preseason_button_teamsheet" },
            "reminder", new String[] { "msg_preseason_reminder_title", "msg_preseason_reminder_text",
                    "preseason_button_reminder" });

    private Preseason() {
    }

    // ------------------------------------------------------------------------------------------ the first day

    /** A save older than the day-one letter is not welcomed late: only the game's first days send it. */
    static final int WELCOME_WINDOW_DAYS = 7;

    /**
     * FS-01b: the day-one welcome from the committee (who they are, the ground, the money, the wage the secretary may
     * agree alone; the expectations follow once the League is settled). Sent once, on the game's first day.
     */
    public static void firstDay(SaveGame game, LocalDateTime today, MessageManager messages) {
        Club club = game != null ? game.getCurrentClub() : null;
        if (club == null || messages == null || today == null || game.getGameStartDate() == null
                || game.getPreseason().isIntroduced() || club.getCommittee() == null
                || ChronoUnit.DAYS.between(game.getGameStartDate().toLocalDate(),
                        today.toLocalDate()) > WELCOME_WINDOW_DAYS) {
            return;
        }
        messages.deliverMessage(welcome(game, club, club.getCommittee(), today));
    }

    /** The committee's day-one welcome to the new secretary; marks it sent. */
    static Message welcome(SaveGame game, Club club, ClubCommittee c, LocalDateTime today) {
        game.getPreseason().setIntroduced(true);
        StringBuilder members = new StringBuilder();
        for (CommitteeMember m : c.getMembers()) {
            members.append("- ").append(m.getFullName()).append(", ")
                    .append(LanguageModLoader.getValue(Committee.roleKey(m.getRole()))).append(", ")
                    .append(LanguageModLoader.getValue(Committee.occupationKey(m.getOccupation()))).append('\n');
        }
        String ground = club.getStadium() != null && club.getStadium().getName() != null ? club.getStadium().getName()
                : club.getName();
        Message m = CommitteeManager.letter(game, club, c, MSG_WELCOME, today, "msg_preseason_welcome_title",
                "msg_preseason_welcome_text", owner(game), members.toString().strip(), ground,
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, club.getClubBalance() != null ? club.getClubBalance() : java.math.BigDecimal.ZERO),
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, Committee.bandWeekly(club))); // FIX-WAGEBAND65
        LetterTokens.append(m, practiceParagraph(game, club, today)); // LINK-ALL-03: keeps the letter's spans
        m.setActionScreen(GameScreenId.COMMITTEE);
        return m;
    }

    /**
     * FS-01c: fixes every club's practice matches before the first League match (the player's too, one arranger) and
     * names the player's, dated, for the welcome letter.
     */
    static String practiceParagraph(SaveGame game, Club club, LocalDateTime today) {
        LocalDateTime firstMatch = firstLeagueMatch(game, club);
        if (firstMatch == null) {
            return "";
        }
        FriendlyArranger.arrangePractice(game,
                RandomSource.seeded(game.getSeed() != null ? game.getSeed() : 0L).fork("preseason-practice"),
                today.toLocalDate(), firstMatch);
        List<Match> mine = new ArrayList<>();
        for (Match f : club.getScheduledMatches()) {
            if (FriendlyArranger.isFriendly(f) && f.getMatchDateTime() != null
                    && f.getMatchDateTime().isBefore(firstMatch)) {
                mine.add(f);
            }
        }
        if (mine.isEmpty()) {
            return "";
        }
        mine.sort(java.util.Comparator.comparing(Match::getMatchDateTime));
        StringBuilder lines = new StringBuilder();
        for (Match f : mine) {
            boolean home = club.getId().equals(f.getHomeClubId());
            Club other = game.getClubById(home ? f.getAwayClubId() : f.getHomeClubId());
            lines.append("\n- ").append(LanguageModLoader.format("preseason_practice_line",
                    GameFormat.mediumDate(f.getMatchDateTime().toLocalDate()), other != null ? other.getName() : "",
                    LanguageModLoader.getValue(home ? "friendly_letter_home" : "friendly_letter_away")));
        }
        return "\n\n" + LanguageModLoader.format("preseason_practice_intro", lines.toString());
    }

    private static String owner(SaveGame game) {
        var o = game.getOwner();
        return o == null ? "" : ((o.getName() != null ? o.getName() : "") + " "
                + (o.getLastname() != null ? o.getLastname() : "")).trim();
    }

    // ------------------------------------------------------------------------------------------ August

    /** One game day, after the committees': sends the day's items, clears the ones whose action happened. */
    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        firstDay(game, today, messages);
        Club club = game != null ? game.getCurrentClub() : null;
        if (club == null || game.getGameStartDate() == null || today == null || messages == null) {
            return;
        }
        LocalDateTime firstMatch = firstLeagueMatch(game, club);
        if (firstMatch == null || !today.isBefore(firstMatch)) {
            return; // the fixtures are not drawn yet, or the season is under way
        }
        PreseasonProgress p = game.getPreseason();
        if (p.getBegan() == null) {
            p.setBegan(today); // the plan starts the day the fixtures are known (the League forms some days in)
        }
        Context ctx = new Context(game, club, firstMatch);
        long since = ChronoUnit.DAYS.between(p.getBegan().toLocalDate(), today.toLocalDate());
        for (Item item : ITEMS) {
            if (p.getSent().contains(item.id())) {
                if (!p.getCleared().contains(item.id()) && item.done().test(ctx)) {
                    clear(game, item);
                }
                continue;
            }
            long due = item.dayOffset() >= 0 ? item.dayOffset()
                    : ChronoUnit.DAYS.between(p.getBegan().toLocalDate(), firstMatch.toLocalDate())
                            + item.dayOffset();
            if (since < due) {
                continue;
            }
            p.getSent().add(item.id());
            if (item.done().test(ctx)) {
                p.getCleared().add(item.id()); // done before its day: nothing to say
                continue;
            }
            messages.deliverMessage(item(game, club, item, today, firstMatch));
        }
    }

    /**
     * Playtest 4 Dec (sitting 3, bug 5): the week is settled when the secretary set it in any way (his plan, a template,
     * the week handed back to the trainer, the grid) or let the trainer run training from now on. Was: only a hand-made
     * plan, so handing it to the trainer left the letter waiting for ever.
     */
    static boolean trainingSettled(Context c) {
        ClubTraining t = c.club().getTraining();
        return (t != null && ((t.isChosen() && !t.isTrainerWeek()) || t.isSettled())) // SHEET-ECS: not the trainer's
                || com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate.isDelegated(c.game(), c.club());
    }

    /** True when the pre-season letter of {@code messageType} asks for something already done (live, not at the next clearing). */
    public static boolean doneNow(SaveGame game, String messageType) {
        Club club = game != null ? game.getCurrentClub() : null;
        if (club == null || messageType == null) {
            return false;
        }
        for (Item item : ITEMS) {
            if (item.type().equals(messageType)) {
                return item.done().test(new Context(game, club, null));
            }
        }
        return false;
    }

    private static void clear(SaveGame game, Item item) {
        game.getPreseason().getCleared().add(item.id());
        for (Message m : game.getAllMessages()) {
            if (item.type().equals(m.getMessageType())) {
                m.setIsRead(true);
            }
        }
    }

    private static Message item(SaveGame game, Club club, Item item, LocalDateTime today, LocalDateTime firstMatch) {
        String type = item.type();
        Message m = new Message();
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.getValue(KEYS.get(item.id())[0]));
        LetterTokens.set(m, LanguageModLoader.format(KEYS.get(item.id())[1],
                GameFormat.mediumDate(firstMatch.toLocalDate()), LetterTokens.club(club)));
        m.setActionScreen(item.screen());
        m.setActionData(club.getId());
        m.setIsRead(false);
        m.setIsDeleted(false);
        if (!"reminder".equals(item.id())) {
            // BUG-01: an item asks for its action before the first match; the reminder only reminds
            com.rndmodgames.futtoboru.engine.messages.ReplyMarks.mark(m, firstMatch.toLocalDate());
        }
        return m;
    }

    /** @return the bundle key of the action button of a pre-season letter, or null for any other message */
    public static String buttonKey(String messageType) {
        if (MSG_WELCOME.equals(messageType)) {
            return "preseason_button_welcome";
        }
        for (Item item : ITEMS) {
            if (item.type().equals(messageType)) {
                return KEYS.get(item.id())[2];
            }
        }
        return null;
    }

    /** RET-02a: the team-sheet item's button opens the Squad on its Team Sheet tab, not on the players list */
    public static boolean opensTeamSheet(String messageType) {
        return (MSG_PREFIX + "TEAMSHEET").equals(messageType);
    }

    /** RET-02a: the player opened his club's team sheet; the team-sheet item is done */
    public static void teamSheetOpened(SaveGame game) {
        if (game != null) {
            game.getPreseason().setTeamSheetOpened(true);
        }
    }

    // ------------------------------------------------------------------------------------------ what happened

    /** Friendlies the club has proposed, fixed or played. */
    static int friendlies(Club club) {
        int n = 0;
        for (List<Match> list : List.of(club.getProposedMatches(), club.getScheduledMatches(),
                club.getPlayedMatches())) {
            if (list != null) {
                for (Match m : list) {
                    if (m != null && m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    /** @return the club's first League match of the football year of the game's start (or its edition's start), or null */
    static LocalDateTime firstLeagueMatch(SaveGame game, Club club) {
        int year = CommitteeManager.footballYear(game.getGameStartDate());
        LocalDateTime first = null;
        for (List<Match> list : List.of(club.getScheduledMatches(), club.getProposedMatches(),
                club.getPlayedMatches())) {
            if (list == null) {
                continue;
            }
            for (Match m : list) {
                if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && m.getMatchDateTime() != null
                        // FIX-FYEAR: an April match is the closing season's (a carried save's last fixtures)
                        && com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.playedSeasonOf(m.getMatchDateTime().toLocalDate()) == year
                        && (first == null || m.getMatchDateTime().isBefore(first))) {
                    first = m.getMatchDateTime();
                }
            }
        }
        if (first == null) {
            League league = CommitteeManager.leagueOf(game, club);
            if (league != null && league.getEditions() != null) {
                for (var e : league.getEditions()) {
                    if (e != null && e.getStartDate() != null && CommitteeManager.footballYear(e.getStartDate()) == year
                            && (first == null || e.getStartDate().isBefore(first))) {
                        first = e.getStartDate();
                    }
                }
            }
        }
        return first;
    }
}
