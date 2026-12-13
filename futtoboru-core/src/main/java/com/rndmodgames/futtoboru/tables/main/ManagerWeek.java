package com.rndmodgames.futtoboru.tables.main;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.matchday.ScoutOrders;
import com.rndmodgames.futtoboru.engine.morale.UnrestRequests;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-06 (Council FUT-05): what needs the manager this week, for the manager rung's Home card: the open bids of AI
 * clubs for his men (with the days left), the next match with its scout link, the chief scout's latest report, the
 * injured and the men's requests. The chairman's open ask (GP-09a) joins as a line once that is merged. Each line names
 * the screen that has the detail. Pure data: the card only lays it out.
 */
public final class ManagerWeek {

    /** the language-key prefix of this card */
    static final String KEY = "gp06_";

    /** one line of the card; {@code urgent} marks a bid on its last day or a match today */
    public record Line(String kind, String text, GameScreenId screen, boolean urgent) {
    }

    private ManagerWeek() {
    }

    /**
     * @param nextOpponent the next match's opponent, or null when none is fixed
     * @param daysUntil    days to that match
     * @return the lines: bids, the next match, the scout, injuries, requests
     */
    public static List<Line> of(SaveGame game, Club club, LocalDate today, String nextOpponent, long daysUntil) {
        List<Line> out = new ArrayList<>();
        if (game == null || club == null || today == null) {
            return out;
        }
        for (Approach a : Poaching.open(game, club)) {
            if (!a.isOffer() || a.getDue() == null || a.getFeePence() == null) {
                continue;
            }
            long left = Math.max(0, ChronoUnit.DAYS.between(today, a.getDue().toLocalDate()));
            Player p = Registrations.findMan(game, a.getPlayer());
            Club rival = game.getClubById(a.getClub());
            String key = left == 0 ? KEY + "offer_today" : left == 1 ? KEY + "offer_day" : KEY + "offer_days";
            out.add(new Line("offer", LanguageModLoader.format(key, rival != null ? rival.getName() : "?",
                    p != null ? CandidateSources.name(p.getPerson()) : "?", String.valueOf(left)),
                    GameScreenId.SHORTLIST, left == 0));
        }
        if (nextOpponent != null) {
            out.add(new Line("match", LanguageModLoader.format(KEY + (daysUntil <= 0 ? "match_today" : "match_in"),
                    nextOpponent, String.valueOf(daysUntil)), GameScreenId.MATCH_PREVIEW, daysUntil <= 0));
        }
        Message report = latestScoutReport(game, club);
        if (report != null) {
            out.add(new Line("scout", LanguageModLoader.format(KEY + "scout", report.getTitle()),
                    GameScreenId.MATCH_PREVIEW, false));
        }
        List<String> hurt = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            PlayerInjury i = p != null ? p.getInjury() : null;
            if (i != null && i.getUntil() != null && i.getUntil().toLocalDate().isAfter(today)) {
                long back = ChronoUnit.DAYS.between(today, i.getUntil().toLocalDate());
                hurt.add(LanguageModLoader.format(KEY + "back", TeamSheets.nameOf(p), String.valueOf(back)));
            }
        }
        if (!hurt.isEmpty()) {
            String more = hurt.size() > 3 ? LanguageModLoader.format(KEY + "and_more", String.valueOf(hurt.size() - 3)) : "";
            out.add(new Line("injury", LanguageModLoader.format(KEY + "injured", String.valueOf(hurt.size()),
                    String.join(", ", hurt.subList(0, Math.min(3, hurt.size()))), more), GameScreenId.MAIN_SQUAD,
                    false));
        }
        addEngagements(out, game, club, today);
        addDeadline(out, game, club, today);
        addTable(out, game, club);
        int requests = UnrestRequests.open(game, club).size();
        if (requests > 0) {
            out.add(new Line("request", LanguageModLoader.format(KEY + (requests == 1 ? "request_one" : "request_many"),
                    String.valueOf(requests)), GameScreenId.INBOX, false));
        }
        java.util.List<String> empty = new ArrayList<>(); // STAFF-HIRE: an empty post, a short list one click away
        for (String post : com.rndmodgames.futtoboru.engine.jobs.StaffHire.emptyPosts(game, club)) {
            empty.add(com.rndmodgames.futtoboru.engine.jobs.StaffPosts.label(game, club, post));
        }
        if (!empty.isEmpty()) {
            out.add(new Line("staff", LanguageModLoader.format("staff_hire_week", String.valueOf(empty.size()),
                    String.join(", ", empty)), GameScreenId.STAFF, false));
        }
        com.rndmodgames.futtoboru.data.BoardBook board = club.getBoard(); // GP-09b: the chairman's open ask
        if (board != null && board.getOpenAsk() != null) {
            String by = board.getAskReplyBy() != null
                    ? com.rndmodgames.localization.GameFormat.mediumDate(board.getAskReplyBy()) : "?";
            out.add(new Line("chairman", LanguageModLoader.format(com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.wording(game, club, "gp09b_week_ask"), club.getName(), by), GameScreenId.INBOX,
                    board.getAskReplyBy() != null && !board.getAskReplyBy().isAfter(today)));
        }
        return out;
    }

    /** REV65-10: placeholder (D30) length of the notice window before the season's end, in days */
    static final int NOTICE_DAYS = 42;

    /** REV65-10: men whose engagement ends with this season, once the season's end is within the notice window */
    private static void addEngagements(List<Line> out, SaveGame game, Club club, LocalDate today) {
        int season = ContractCalendar.seasonOf(club, today);
        LocalDate end = ContractCalendar.seasonEnd(club, season).toLocalDate();
        long left = ChronoUnit.DAYS.between(today, end);
        if (left < 0 || left > NOTICE_DAYS) {
            return;
        }
        List<String> names = new ArrayList<>();
        for (PlayerContract c : ContractManager.endingOf(club, season)) {
            Player p = c.getPlayerId() != null ? Registrations.findMan(game, c.getPlayerId()) : null;
            if (p != null) {
                names.add(TeamSheets.nameOf(p));
            }
        }
        if (!names.isEmpty()) {
            String more = names.size() > 3 ? LanguageModLoader.format(KEY + "and_more", String.valueOf(names.size() - 3)) : "";
            out.add(new Line("engagements", LanguageModLoader.format(KEY + "engagements", String.valueOf(names.size()),
                    GameFormat.mediumDate(end), String.join(", ", names.subList(0, Math.min(3, names.size()))), more),
                    GameScreenId.RETAINED_LIST, left <= 7));
        }
    }

    /** REV65-10: the league's transfer deadline while it lies ahead (no line where the data has none) */
    private static void addDeadline(List<Line> out, SaveGame game, Club club, LocalDate today) {
        LocalDate d = TransferDeadline.deadlineFor(game, club, today);
        if (d == null || today.isAfter(d)) {
            return;
        }
        long days = ChronoUnit.DAYS.between(today, d);
        out.add(new Line("deadline", LanguageModLoader.format(KEY + (days == 0 ? "deadline_today" : "deadline"),
                GameFormat.mediumDate(d), String.valueOf(days)), GameScreenId.SHORTLIST, days <= 1));
    }

    /** REV65-10: the table place and the last five results as W/D/L */
    private static void addTable(List<Line> out, SaveGame game, Club club) {
        HomeDashboard.LeaguePosition pos = HomeDashboard.leaguePosition(game, club);
        if (pos == null || !tableStarted(game, club, pos)) { // ENGREV-19: no place, no form before the first match
            return;
        }
        String form = form(club, 5);
        out.add(new Line("table", LanguageModLoader.format(KEY + (form.isEmpty() ? "table" : "table_form"),
                String.valueOf(pos.position()), String.valueOf(pos.clubs()), pos.league(), form),
                GameScreenId.LEAGUE_DETAIL, false));
    }

    /** ENGREV-19: true once the league has played a match: the club's own, or any of the table's (a split zone) */
    public static boolean tableStarted(SaveGame game, Club club, HomeDashboard.LeaguePosition pos) {
        if (pos.played() > 0) {
            return true;
        }
        HomeDashboard.LeagueSlice slice = HomeDashboard.leagueSlice(game, club);
        if (slice != null) {
            for (HomeDashboard.TableRow r : slice.rows()) {
                if (r.played() > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /** the club's last {@code n} played results, oldest first, as "W D L" */
    static String form(Club club, int n) {
        List<Match> played = new ArrayList<>();
        for (List<Match> list : List.of(club.getPlayedMatches() != null ? club.getPlayedMatches() : List.<Match>of(),
                club.getScheduledMatches() != null ? club.getScheduledMatches() : List.<Match>of())) {
            for (Match m : list) {
                if (m != null && Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                        && m.getHomeGoals() != null && m.getAwayGoals() != null && !played.contains(m)) {
                    played.add(m);
                }
            }
        }
        played.sort(Comparator.comparing(Match::getMatchDateTime));
        StringBuilder sb = new StringBuilder();
        for (Match m : played.subList(Math.max(0, played.size() - n), played.size())) {
            boolean home = Objects.equals(club.getId(), m.getHomeClubId());
            int d = home ? m.getHomeGoals() - m.getAwayGoals() : m.getAwayGoals() - m.getHomeGoals();
            sb.append(sb.length() > 0 ? " " : "").append(d > 0 ? "W" : d == 0 ? "D" : "L");
        }
        return sb.toString();
    }

    /** the newest chief-scout report the club has not deleted, or null */
    static Message latestScoutReport(SaveGame game, Club club) {
        Message best = null;
        if (game.getAllMessages() == null) {
            return null;
        }
        for (Message m : game.getAllMessages()) {
            if (m != null && ScoutOrders.MSG_REPORT.equals(m.getMessageType()) && !Boolean.TRUE.equals(m.getIsDeleted())
                    && club.getId() != null && club.getId().equals(m.getActionData()) && m.getMessageTime() != null
                    && (best == null || m.getMessageTime().isAfter(best.getMessageTime()))) {
                best = m;
            }
        }
        return best;
    }
}
