package com.rndmodgames.futtoboru.engine.grounds;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.GroundWork;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.club.BoardTraits;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-09c: ground works at the chairman's word. A chairman who says yes to "extend the ground" (GP-09b) starts works
 * at once, in any month and in any era: the cost from the club's money (pounds per place, dated data), the duration
 * in weeks, a letter saying what and when. The ground loses a little room while the men are in (placeholder) and gets
 * it back with the new places on the day ({@link GroundWorks#daily}). The capacity is the club's own career state
 * ({@code Stadium} of the saved club) and the work under way is saved with the committee, so a save keeps it.
 * AI clubs whose last home gates were near the ground's capacity, and who can afford it, start the same works.
 * All numbers are {@code ground-extension} rows of {@code club/board_traits.json} (placeholder, D30).
 */
public final class GroundExtension {

    /** the kind of work an extension is (not a committee motion) */
    public static final String KIND = "ground_extension";
    public static final String MSG_START = "GROUND_EXT_START";
    public static final String MSG_NEWS = "GROUND_EXT_NEWS";
    static final String GROUP = "request";

    private GroundExtension() {
    }

    private static double num(GameData data, String key, int season, double fallback) {
        return BoardTraits.number(data, GROUP, "ground-" + key, season, fallback);
    }

    /** @return the places an extension would add now: a share of the ground (at least the minimum), within the cap */
    public static int places(Club club, GameData data, int season) {
        Stadium ground = club != null ? club.getStadium() : null;
        if (ground == null || ground.getCapacity() == null) {
            return 0;
        }
        int want = (int) Math.max(num(data, "min-places", season, 500),
                Math.round(ground.getCapacity() * num(data, "share", season, 0.15)));
        want = (int) (Math.round(want / 100.0) * 100);
        int room = Math.min(GroundWorks.capacityCap(club), GroundWorks.MAX_CAPACITY) - ground.getCapacity();
        return Math.max(0, Math.min(want, room));
    }

    /** @return the cost in pence of the old money of {@code places} (data: pounds per place, dated) */
    public static int costPence(GameData data, int season, int places) {
        return (int) Math.round(places * num(data, "cost-per-place", season, 0.4) * 240);
    }

    /** @return the bundle key of why no extension can start at the club now, or null when one can */
    public static String whyNot(Club club, GameData data, LocalDateTime now) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || club.getStadium() == null || club.getStadium().getCapacity() == null) {
            return "motion_ground_none";
        }
        if (GroundWorks.underWay(club) != null) {
            return "motion_ground_building";
        }
        if (GroundMoves.underWay(club)) {
            return "ground_move_busy";
        }
        int season = CommitteeManager.footballYear(now);
        int places = places(club, data, season);
        if (places <= 0) {
            return "motion_ground_full";
        }
        if (BookMoney.balancePounds(club).compareTo(Shortlists.pounds(costPence(data, season, places))) < 0) {
            return "motion_no_money";
        }
        return null;
    }

    /**
     * Starts the works: pays, drops the room a little, keeps the work with the club.
     *
     * @return the work started, or null when {@link #whyNot} says no
     */
    public static GroundWork begin(Club club, GameData data, LocalDateTime now) {
        if (whyNot(club, data, now) != null) {
            return null;
        }
        int season = CommitteeManager.footballYear(now);
        int places = places(club, data, season);
        int cost = costPence(data, season, places);
        int weeks = (int) Math.max(1, num(data, "weeks", season, 12));
        Stadium ground = club.getStadium();
        int dip = (int) Math.round(ground.getCapacity() * num(data, "dip", season, 0.05));
        Shortlists.book(club, cost, now);
        ground.setCapacity(ground.getCapacity() - dip);
        GroundWork w = new GroundWork(KIND, now, now.plusWeeks(weeks), cost, places);
        w.setDipped(dip);
        club.getCommittee().getGroundWorks().add(w);
        return w;
    }

    /** the chairman's yes: works start, and the player's club gets the letter (an unaffordable work gets one too) */
    public static void answerYes(SaveGame game, Club club, GameData data, MessageManager messages) {
        if (game == null || game.getGameDate() == null) {
            return;
        }
        LocalDateTime now = game.getGameDate();
        GroundWork w = begin(club, data, now);
        if (messages != null && TeamSheets.isManaged(club, game)) {
            messages.deliverMessage(w != null ? startLetter(game, club, w, now) : refusedLetter(game, club, now));
        }
    }

    /**
     * Each Monday an AI club whose last {@code ai-games} home gates (since its last ground work) all reached
     * {@code ai-fill} of the capacity, and with {@code ai-purse-times} the cost in hand, starts the works.
     *
     * @return the works started
     */
    public static int aiWeekly(SaveGame game, GameData data, LocalDateTime now, MessageManager messages) {
        if (game == null || now == null || now.getDayOfWeek() != DayOfWeek.MONDAY) {
            return 0;
        }
        int season = CommitteeManager.footballYear(now);
        int games = (int) num(data, "ai-games", season, 5);
        double fill = num(data, "ai-fill", season, 0.9);
        double times = num(data, "ai-purse-times", season, 3);
        int started = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getCommittee() == null || TeamSheets.isManaged(club, game) || !nearCapacity(club, games, fill, now)
                    || whyNot(club, data, now) != null) {
                continue;
            }
            int cost = costPence(data, season, places(club, data, season));
            if (BookMoney.balancePounds(club).compareTo(Shortlists.pounds(cost).multiply(BigDecimal.valueOf(times))) < 0) {
                continue;
            }
            if (begin(club, data, now) != null) {
                started++;
            }
        }
        return started;
    }

    /** @return true when each of the club's last {@code games} home gates since its last finished work was {@code fill} of the ground */
    static boolean nearCapacity(Club club, int games, double fill, LocalDateTime now) {
        Stadium ground = club.getStadium();
        if (ground == null || ground.getCapacity() == null || ground.getCapacity() <= 0 || club.getCommittee() == null) {
            return false;
        }
        LocalDateTime since = null;
        for (GroundWork w : club.getCommittee().getGroundBuilt()) {
            if (w.getReadyOn() != null && (since == null || w.getReadyOn().isAfter(since))) {
                since = w.getReadyOn();
            }
        }
        List<MatchIncome> recent = new ArrayList<>();
        for (MatchIncome i : club.getMatchIncomes()) {
            if (i != null && i.getAttendance() != null && i.getMatchDate() != null && !i.getMatchDate().isAfter(now)
                    && (since == null || i.getMatchDate().isAfter(since))) {
                recent.add(i);
            }
        }
        if (recent.size() < games) {
            return false;
        }
        recent.sort(Comparator.comparing(MatchIncome::getMatchDate).reversed());
        for (int k = 0; k < games; k++) {
            if (recent.get(k).getAttendance() < fill * ground.getCapacity()) {
                return false;
            }
        }
        return true;
    }

    private static Message letter(String type, MessageCategory cat, LocalDateTime now) {
        Message m = new Message();
        m.setCategory(cat);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setMessageTime(now);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    private static String where(Club club) {
        Stadium g = club.getStadium();
        return g != null && g.getName() != null ? g.getName() : club.getName();
    }

    /** the letters' body keys (a constant: the bundle guard reads literals inside setPlainTextMessage as text) */
    static final String START_BODY = "gp09c_start_body", NOWORK_BODY = "gp09c_nowork_body";

    static Message startLetter(SaveGame game, Club club, GroundWork w, LocalDateTime now) {
        Message m = letter(MSG_START, MessageCategory.AUTHORITY, now);
        m.setSender(GroundWorks.SENDER);
        m.setTitle(LanguageModLoader.format("gp09c_start_title", where(club)));
        m.setPlainTextMessage(LanguageModLoader.format(com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.wording(game, club, START_BODY), where(club), GameFormat.integer(w.getPlaces()),
                GameFormat.mediumDate(w.getReadyOn().toLocalDate()), GameFormat.integer(w.getDipped())));
        return m;
    }

    static Message refusedLetter(SaveGame game, Club club, LocalDateTime now) {
        Message m = letter(MSG_START, MessageCategory.AUTHORITY, now);
        m.setSender(GroundWorks.SENDER);
        m.setTitle(LanguageModLoader.format("gp09c_nowork_title", where(club)));
        m.setPlainTextMessage(LanguageModLoader.format(com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.wording(game, club, NOWORK_BODY), where(club)));
        return m;
    }

    /** the news line when another club's extension is ready */
    static Message news(Club club, Stadium ground, GroundWork w, LocalDateTime today) {
        Message m = letter(MSG_NEWS, MessageCategory.MATCH, today);
        m.setTitle(LanguageModLoader.format("gp09c_news_title", club.getName()));
        LetterTokens.set(m, LanguageModLoader.format("gp09c_news_body", LetterTokens.club(club), where(club),
                GameFormat.integer(w.getPlaces())));
        return m;
    }
}
