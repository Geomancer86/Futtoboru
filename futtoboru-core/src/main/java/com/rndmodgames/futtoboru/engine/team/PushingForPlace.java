package com.rndmodgames.futtoboru.engine.team;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-10: the men outside the first eleven who are pushing for a place: the best recent mark in the second eleven
 * ({@link SecondEleven#lastMark}), condition and rating among the fit men not on the club's standing first-eleven
 * sheet (apprentices and youth are in the squad, so they count). The trainer names up to {@link #MAX_MEN} of them in
 * the week's digest; an AI committee gives them a small preference when it picks the eleven
 * ({@link #prefer}). All numbers are <b>placeholder</b> (D30).
 */
public final class PushingForPlace {

    /** placeholder (D30): men named a week */
    public static final int MAX_MEN = 3;
    /** placeholder (D30): the least score (0..100) that counts as pushing */
    public static final double MIN_SCORE = 45;
    /** placeholder (D30): the factor a committee adds to the form of a man pushing for a place */
    public static final double PREFERENCE = 0.02;
    /** D46: the cuts of the score's five words */
    public static final double[] CUTS = { 40, 55, 70, 85 };
    static final String[] WORDS = { "push_word_1", "push_word_2", "push_word_3", "push_word_4", "push_word_5" };
    /** placeholder (D30): weights of the score: mark, condition, rating */
    /** placeholder (D30): condition assumed for a man training has not counted yet */
    static final double UNKNOWN_CONDITION = 75;
    static final double W_MARK = 0.4;
    static final double W_CONDITION = 0.2;
    static final double W_RATING = 0.4;

    /** A man pushing for a place, his score (0..100) and the facts behind it. */
    public record Push(Player player, double score, Integer mark, double condition) {
        public PerceptionStars.Rating stars() {
            return PerceptionStars.onScale(score, CUTS);
        }

        public String word() {
            return LanguageModLoader.getValue(WORDS[PerceptionStars.band(score, CUTS) - 1]);
        }
    }

    private PushingForPlace() {
    }

    /** The men pushing, best first (ties to the lower id), at most {@link #MAX_MEN}. */
    public static List<Push> of(Club club, LocalDate day) {
        List<Push> out = new ArrayList<>();
        if (club == null || club.getPlayers() == null) {
            return out;
        }
        TeamSheet first = club.getTeamSheet();
        Set<Long> inFirst = first != null ? Set.copyOf(first.selectedIds()) : Set.of();
        for (Player p : TeamSheets.available(club)) {
            if (p.getId() == null || inFirst.contains(p.getId())) {
                continue;
            }
            Integer mark = SecondEleven.lastMark(club, p.getId());
            double condition = p.getCondition() != null ? p.getCondition() : UNKNOWN_CONDITION;
            double rating = p.getPosition() != null ? TeamRatings.inSlot(p, p.getPosition()) : 0;
            double score = W_MARK * (mark != null ? mark : 50) + W_CONDITION * condition
                    + W_RATING * Math.max(0, Math.min(100, rating * 5));
            if (score >= MIN_SCORE) {
                out.add(new Push(p, score, mark, condition));
            }
        }
        out.sort(Comparator.comparingDouble((Push x) -> -x.score()).thenComparing(x -> x.player().getId()));
        return out.size() > MAX_MEN ? new ArrayList<>(out.subList(0, MAX_MEN)) : out;
    }

    /** The one-line why of a man's push. */
    public static String why(Push push) {
        return push.mark() != null
                ? LanguageModLoader.format("push_why_mark", String.format("%.1f", push.mark() / 10.0),
                        Math.round(push.condition()))
                : LanguageModLoader.format("push_why_form", Math.round(push.condition()));
    }

    /** A digest line: "Name: word and stars - why". */
    public static String line(Push push) {
        return LetterTokens.strip(lineMarked(push));
    }

    /** LINK-ALL-03: the line with the man's name marked for the digest letter */
    public static String lineMarked(Push push) {
        Person per = push.player().getPerson();
        String name = per != null ? ((per.getName() != null ? per.getName() : "") + " "
                + (per.getLastname() != null ? per.getLastname() : "")).trim() : "";
        return LanguageModLoader.format("push_line", LetterTokens.player(push.player(), name),
                PerceptionStars.withText(push.word(), push.stars()), why(push));
    }

    /** AI clubs read the same list: the men pushing get a small preference in the committee's form. */
    public static void prefer(Club club, Map<Long, Double> form, LocalDate day) {
        if (form == null) {
            return;
        }
        for (Push push : of(club, day)) {
            form.merge(push.player().getId(), 1 + PREFERENCE, (a, b) -> a + PREFERENCE);
        }
    }
}
