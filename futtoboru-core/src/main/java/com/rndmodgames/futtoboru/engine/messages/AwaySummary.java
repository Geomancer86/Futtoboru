package com.rndmodgames.futtoboru.engine.messages;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DESK-01c: "While you were away", the note after a "Continue to next event" run: days passed, the club's results,
 * new letters, the change of balance and why the run stopped. Pure: {@link #start} is taken when the run starts,
 * {@link #of} when it stops; nothing in the game changes.
 */
public final class AwaySummary {

    /** At most this many letter titles are named; the rest are only counted. */
    public static final int TITLES_SHOWN = 3;

    /** The game when the run started. */
    public record Start(LocalDate date, Long club, BigDecimal balance, Set<Long> letters, Set<Long> played) {
    }

    public final int days;
    public final LocalDate to;
    /** "Preston North End 3 - 0 Wolverhampton Wanderers", in the order played */
    public final List<String> results = new ArrayList<>();
    /** titles of the new letters, oldest first */
    public final List<String> letters = new ArrayList<>();
    /** null when the club changed (or there is none): no balance line */
    public final BigDecimal balanceChange;
    public final BigDecimal balance;
    /** why the run stopped (AutoAdvanceStop text), or null */
    public final String stop;

    private AwaySummary(int days, LocalDate to, BigDecimal balanceChange, BigDecimal balance, String stop) {
        this.days = days;
        this.to = to;
        this.balanceChange = balanceChange;
        this.balance = balance;
        this.stop = stop;
    }

    public static Start start(SaveGame game) {
        Club club = game.getCurrentClub();
        Set<Long> letters = new HashSet<>();
        if (game.getAllMessages() != null) {
            for (Message m : game.getAllMessages()) {
                if (m != null && m.getId() != null) {
                    letters.add(m.getId());
                }
            }
        }
        Set<Long> played = new HashSet<>();
        if (club != null && club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m != null && m.getId() != null) {
                    played.add(m.getId());
                }
            }
        }
        return new Start(game.getGameDate().toLocalDate(), club != null ? club.getId() : null,
                club != null ? club.getClubBalance() : null, letters, played);
    }

    /** The note of the run from {@code start} to now; {@code stop} is why it stopped (may be null). */
    public static AwaySummary of(SaveGame game, Start start, String stop) {
        LocalDate now = game.getGameDate().toLocalDate();
        Club club = game.getCurrentClub();
        boolean sameClub = club != null && club.getId() != null && club.getId().equals(start.club());
        BigDecimal balance = sameClub ? club.getClubBalance() : null;
        BigDecimal change = sameClub && balance != null && start.balance() != null ? balance.subtract(start.balance())
                : null;
        AwaySummary s = new AwaySummary((int) (now.toEpochDay() - start.date().toEpochDay()), now, change, balance,
                stop);
        if (sameClub && club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m != null && m.getId() != null && !start.played().contains(m.getId())) {
                    s.results.add(result(game, m));
                }
            }
        }
        if (game.getAllMessages() != null) {
            for (Message m : game.getAllMessages()) {
                if (m != null && m.getId() != null && !start.letters().contains(m.getId())
                        && !Boolean.TRUE.equals(m.getIsDeleted())) {
                    s.letters.add(m.getTitle() != null ? m.getTitle() : "");
                }
            }
        }
        return s;
    }

    private static String result(SaveGame game, Match m) {
        Club home = game.getClubById(m.getHomeClubId());
        Club away = game.getClubById(m.getAwayClubId());
        return LanguageModLoader.format("away_summary_result", home != null ? home.getName() : "?",
                m.getHomeGoals() != null ? m.getHomeGoals() : 0, m.getAwayGoals() != null ? m.getAwayGoals() : 0,
                away != null ? away.getName() : "?");
    }

    public static String title() {
        return LanguageModLoader.getValue("away_summary_title");
    }

    /** The lines of the note, in the language. */
    public List<String> lines() {
        List<String> out = new ArrayList<>();
        out.add(LanguageModLoader.format("away_summary_days", days, GameFormat.mediumDate(to)));
        if (results.isEmpty()) {
            out.add(LanguageModLoader.getValue("away_summary_no_results"));
        } else {
            out.addAll(results);
        }
        if (!letters.isEmpty()) {
            List<String> named = letters.subList(Math.max(0, letters.size() - TITLES_SHOWN), letters.size());
            out.add(LanguageModLoader.format("away_summary_letters", letters.size(), String.join("; ", named)));
        }
        if (balanceChange != null) {
            int sign = balanceChange.signum();
            String key = sign > 0 ? "away_summary_balance_up" : sign < 0 ? "away_summary_balance_down"
                    : "away_summary_balance_same";
            out.add(LanguageModLoader.format(key, com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(balanceChange.abs()), com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(balance)));
        }
        if (stop != null) {
            out.add(stop);
        }
        return out;
    }
}
