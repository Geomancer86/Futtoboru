package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.AiClubEvent;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * PAR-LINE (D31): what a rival AI club does with its books or its board (a wage trim, a chairman's ask answered) is
 * said in the paper and on that club's finances view, with a why. A club writes at most one such line a
 * {@link #MIN_GAP_DAYS} days; the player's own club never does. Money goes through {@link PerceivedMoney}: the
 * reader sees an estimate with his own doubt, never the exact book. Draw-free.
 */
public final class AiClubEvents {

    /** placeholder (D30): days before the same club may write another line */
    public static final int MIN_GAP_DAYS = 30;
    /** events older than this are dropped from the save (days) */
    static final int KEEP_DAYS = 120;

    private AiClubEvents() {
    }

    /** @return true when a line was written (not the player's club, and none from this club in the last month) */
    public static boolean noteTrim(SaveGame game, Club club, LocalDate day, int men, BigDecimal saved) {
        AiClubEvent e = open(game, club, day, AiClubEvent.TRIM);
        if (e == null) {
            return false;
        }
        e.setMen(men);
        e.setAmount(saved);
        game.getAiClubEvents().add(e);
        return true;
    }

    /** @return true when a line was written (same limits as {@link #noteTrim}) */
    public static boolean noteAsk(SaveGame game, Club club, LocalDate day, String ask, String answer) {
        AiClubEvent e = open(game, club, day, AiClubEvent.ASK);
        if (e == null) {
            return false;
        }
        e.setAsk(ask);
        e.setAnswer(answer);
        game.getAiClubEvents().add(e);
        return true;
    }

    private static AiClubEvent open(SaveGame game, Club club, LocalDate day, String kind) {
        if (game == null || club == null || club.getId() == null || day == null) {
            return null;
        }
        Club own = game.getCurrentClub();
        if (own != null && club.getId().equals(own.getId())) {
            return null;
        }
        List<AiClubEvent> all = game.getAiClubEvents();
        all.removeIf(x -> x.getDay() != null && x.getDay().isBefore(day.minusDays(KEEP_DAYS)));
        for (AiClubEvent x : all) {
            if (club.getId().equals(x.getClubId()) && x.getDay() != null && x.getDay().isAfter(day.minusDays(MIN_GAP_DAYS))) {
                return null;
            }
        }
        AiClubEvent e = new AiClubEvent();
        e.setClubId(club.getId());
        e.setDay(day);
        e.setKind(kind);
        return e;
    }

    /** the root the estimate's offsets come from: one per save, so the paper and the finances view agree */
    static RandomSource root(SaveGame game) {
        return new SplittableRandomSource(game.getSeed() == null ? 0L : game.getSeed());
    }

    /** @return the club's events in [from, to), newest first */
    public static List<AiClubEvent> of(SaveGame game, Long clubId, LocalDate from, LocalDate to) {
        List<AiClubEvent> out = new ArrayList<>();
        if (game == null || clubId == null) {
            return out;
        }
        for (AiClubEvent e : game.getAiClubEvents()) {
            if (clubId.equals(e.getClubId()) && e.getDay() != null && (from == null || !e.getDay().isBefore(from))
                    && (to == null || e.getDay().isBefore(to))) {
                out.add(e);
            }
        }
        out.sort((a, b) -> b.getDay().compareTo(a.getDay()));
        return out;
    }

    /** @return every club's events in [from, to), oldest first (the paper's) */
    public static List<AiClubEvent> week(SaveGame game, LocalDate from, LocalDate to) {
        List<AiClubEvent> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        for (AiClubEvent e : game.getAiClubEvents()) {
            if (e.getDay() != null && !e.getDay().isBefore(from) && e.getDay().isBefore(to)) {
                out.add(e);
            }
        }
        out.sort((a, b) -> {
            int c = a.getDay().compareTo(b.getDay());
            return c != 0 ? c : Long.compare(a.getClubId(), b.getClubId());
        });
        return out;
    }

    /**
     * The line, with its why, as the player's club sees it.
     *
     * @param text bundle lookup (key to pattern); {0}.. are replaced here
     */
    public static String line(SaveGame game, AiClubEvent e, Function<String, String> text) {
        Club club = clubOf(game, e.getClubId());
        if (club == null) {
            return null;
        }
        if (AiClubEvent.TRIM.equals(e.getKind())) {
            String money = PerceivedMoney.figure(game, root(game), game.getCurrentClub(), club, "trim", e.getAmount());
            String men = e.getMen() == 1 ? text.apply("par_men_one") : fill(text.apply("par_men_many"), e.getMen());
            return fill(text.apply("par_trim_line"), club.getName(), money, men) + " " + text.apply("par_trim_why");
        }
        String ask = text.apply("par_ask_" + e.getAsk());
        String answer = text.apply("par_answer_" + e.getAnswer());
        return fill(text.apply("par_ask_line"), club.getName(), ask, answer) + " " + text.apply("par_ask_why");
    }

    private static Club clubOf(SaveGame game, Long id) {
        if (id == null) {
            return null;
        }
        for (Club c : game.getAllClubs()) {
            if (c != null && id.equals(c.getId())) {
                return c;
            }
        }
        return null;
    }

    private static String fill(String pattern, Object... args) {
        String out = pattern;
        for (int i = 0; i < args.length; i++) {
            out = out.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return out;
    }
}
