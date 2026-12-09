package com.rndmodgames.futtoboru.engine.messages;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * PRESS-FIN (D46, STARS.md "the press"): how far a paper can be trusted, in a word and 1-5 stars with a one-line why.
 * A pure function of what {@code press/papers.json} already holds: the tone (sober, partisan, sensational), the
 * appetite for gossip and how many clubs it favours or needles. No new data, no draw.
 *
 * <p>The reader's judgement ({@link #judged}) is the same score seen through the club's own reading: a wide spread
 * when the club has taken few numbers of the paper, narrowing with every number it keeps, until the stars are exact.
 * Weights and spread are {@code placeholder} (D30).
 */
public final class PaperReliability {

    /** the cuts between the five words on the 1..5 score */
    public static final double[] CUTS = { 1.5, 2.5, 3.5, 4.5 };

    /** placeholder (D30): the score of each tone before the gossip and the sides it takes */
    static final double SOBER = 4.5;
    static final double PARTISAN = 3.5;
    static final double SENSATIONAL = 1.5;
    /** placeholder: what each point of rumour appetite (0..2) takes off */
    static final double PER_APPETITE = 0.5;
    /** placeholder: what each favoured or needled club takes off, and the most the sides can take */
    static final double PER_SIDE = 0.125;
    static final double MAX_SIDES = 0.5;

    /** placeholder: the reader's spread either side (score points) with no number read, and what each number takes off */
    static final double FIRST_SPREAD = 1.5;
    static final double SPREAD_PER_NUMBER = 0.1;

    private PaperReliability() {
    }

    /**
     * A paper's reliability.
     *
     * @param score   1..5, higher is more trustworthy
     * @param band    the word's index (1..5)
     * @param whyKeys the bundle keys of the reasons, in order (the tone, the gossip, the sides it takes)
     */
    public record Reading(double score, int band, List<String> whyKeys) {

        /** @return the bundle key of the word ({@code paper_reliability_1..5}) */
        public String wordKey() {
            return wordKey(band);
        }

        /** @return the bundle key of a band's word (literal keys, so the bundle guard sees them) */
        public static String wordKey(int band) {
            switch (band) {
            case 1:
                return "paper_reliability_1";
            case 2:
                return "paper_reliability_2";
            case 3:
                return "paper_reliability_3";
            case 4:
                return "paper_reliability_4";
            default:
                return "paper_reliability_5";
            }
        }
    }

    /** @return the reliability of a paper, from its tone, gossip appetite and the clubs it takes sides with */
    public static Reading of(Press.Paper paper) {
        List<String> why = new ArrayList<>();
        double score;
        switch (paper.tone() == null ? Press.SOBER : paper.tone()) {
        case "partisan":
            score = PARTISAN;
            why.add("paper_reliability_why_partisan");
            break;
        case "sensational":
            score = SENSATIONAL;
            why.add("paper_reliability_why_sensational");
            break;
        default:
            score = SOBER;
            why.add("paper_reliability_why_sober");
            break;
        }
        int appetite = Math.max(0, Math.min(2, paper.rumourAppetite()));
        score -= appetite * PER_APPETITE;
        if (appetite == 1) {
            why.add("paper_reliability_why_gossip");
        } else if (appetite >= 2) {
            why.add("paper_reliability_why_gossip_much");
        }
        int sides = paper.favours().size() + paper.needles().size();
        score -= Math.min(MAX_SIDES, sides * PER_SIDE);
        if (sides > 0) {
            why.add("paper_reliability_why_sides");
        }
        score = Math.max(1, Math.min(5, score));
        return new Reading(score, PerceptionStars.band(score, CUTS), List.copyOf(why));
    }

    /** @return the true stars of a paper (exact: what the game knows) */
    public static PerceptionStars.Rating stars(Press.Paper paper) {
        return PerceptionStars.onScale(of(paper).score(), CUTS);
    }

    /** @return the reader's spread either side after {@code numbers} numbers of the paper read (never below 0) */
    static double spread(int numbers) {
        return Math.max(0, FIRST_SPREAD - Math.max(0, numbers) * SPREAD_PER_NUMBER);
    }

    /**
     * The reader's own judgement of a paper: its score with a spread that narrows with every number the club has
     * kept of it (few numbers: "2 to 4 stars"; after a season: exact).
     */
    public static PerceptionStars.Rating judged(Press.Paper paper, int numbersRead) {
        double score = of(paper).score();
        double s = spread(numbersRead);
        return PerceptionStars.onScale(
                Perception.seen((float) (score - s), (float) (score + s), (float) score), CUTS);
    }

    /** @return how many numbers of this paper the club keeps (its own paper and the back numbers) */
    public static int numbersRead(SaveGame game, Press press, String paperId) {
        if (game == null || game.getAllMessages() == null || paperId == null) {
            return 0;
        }
        int n = 0;
        for (Message m : game.getAllMessages()) {
            if (BackNumbers.isNumber(m) && paperId.equals(BackNumbers.paperIdOf(m, press))) {
                n++;
            }
        }
        return n;
    }

    /** @return the reasons in words, joined ("keeps to the facts, prints the gossip it hears") */
    public static String why(Reading r, java.util.function.Function<String, String> text) {
        StringBuilder out = new StringBuilder();
        for (String key : r.whyKeys()) {
            String reason = text.apply(key);
            if (out.length() == 0) {
                out.append(reason);
            } else {
                String joined = text.apply("paper_reliability_why_join").replace("{0}", out.toString())
                        .replace("{1}", reason);
                out.setLength(0);
                out.append(joined);
            }
        }
        return out.toString();
    }
}
