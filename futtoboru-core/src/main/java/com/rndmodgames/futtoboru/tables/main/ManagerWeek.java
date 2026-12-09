package com.rndmodgames.futtoboru.tables.main;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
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
                hurt.add(TeamSheets.nameOf(p));
            }
        }
        if (!hurt.isEmpty()) {
            String more = hurt.size() > 3 ? LanguageModLoader.format(KEY + "and_more", String.valueOf(hurt.size() - 3)) : "";
            out.add(new Line("injury", LanguageModLoader.format(KEY + "injured", String.valueOf(hurt.size()),
                    String.join(", ", hurt.subList(0, Math.min(3, hurt.size()))), more), GameScreenId.MAIN_SQUAD,
                    false));
        }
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
            out.add(new Line("chairman", LanguageModLoader.format("gp09b_week_ask", club.getName(), by), GameScreenId.INBOX,
                    board.getAskReplyBy() != null && !board.getAskReplyBy().isAfter(today)));
        }
        return out;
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
