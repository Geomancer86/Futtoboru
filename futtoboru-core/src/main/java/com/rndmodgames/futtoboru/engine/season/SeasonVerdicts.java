package com.rndmodgames.futtoboru.engine.season;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.SeasonVerdict;
import com.rndmodgames.futtoboru.data.SeasonVerdict.Aim;
import com.rndmodgames.futtoboru.data.SeasonVerdict.Man;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Line;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WK-04: the board's verdict on a season, built where the committee's review judges it (every club, D31): the aims
 * against the outcome with a word and 1-5 stars each (D46), the year's money from the club's own book, three men of
 * the year each with a why, and the board's word on the man in the post. The aims, the confidence move and the
 * accounts are the review's and {@link AnnualMeeting#accounts}' own: this class only gathers them and words them.
 * Pure data in ({@link SeasonVerdict}), words made when shown; no draw.
 */
public final class SeasonVerdicts {

    public static final String AIM_LEAGUE = "league";
    public static final String AIM_BALANCE = "balance";
    public static final String AIM_CUP = "cup";
    public static final String AIM_TROPHY = "trophy";

    public static final String AWARD_PLAYER = "player";
    public static final String AWARD_YOUNG = "young";
    public static final String AWARD_SIGNING = "signing";
    public static final String AWARD_IMPROVED = "improved";

    /** placeholders (D30): games a man needs to be named, the age a "young man" is at most, games per half to be "improved" */
    static final int MIN_GAMES = 5;
    static final int MIN_YOUNG_GAMES = 3;
    static final int YOUNG_AGE = 21;
    static final int MIN_HALF_GAMES = 3;
    static final double MIN_IMPROVEMENT = 0.3;

    private static final String[] AIM_WORDS = { "wk04_aim_word_1", "wk04_aim_word_2", "wk04_aim_word_3",
            "wk04_aim_word_4", "wk04_aim_word_5" };

    private SeasonVerdicts() {
    }

    // ------------------------------------------------------------------------------------------------ aim stars

    /** 1-5 stars of a League aim: met by a margin of places 4-5, missed 2 or (three places or more short) 1; "play it through" 3 */
    public static int leagueStars(int place, int target, int zoneSize) {
        if (target >= zoneSize) {
            return 3;
        }
        if (place <= target) {
            return place == 1 || target - place >= 3 ? 5 : 4;
        }
        return place - target >= 3 ? 1 : 2;
    }

    /** 1-5 stars of an aim that is met or missed (the accounts, the cup ties) */
    public static int metStars(boolean met) {
        return met ? 4 : 2;
    }

    /** 1-5 stars of a trophy won (5) or a final reached (4) */
    public static int trophyStars(boolean won) {
        return won ? 5 : 4;
    }

    /** @return the review line of an aim with its verdict word and stars in front, when the verdict is shown */
    public static String aimRow(int stars, String line) {
        return LanguageModLoader.format("wk04_aim_row", aimWord(stars), line);
    }

    /** @return the verdict word of 1-5 stars with the stars of a letter after it ("Well done (4 stars)") */
    public static String aimWord(int stars) {
        int s = Math.max(1, Math.min(5, stars));
        return PerceptionStars.withText(LanguageModLoader.getValue(AIM_WORDS[s - 1]), PerceptionStars.whole(s));
    }

    // ------------------------------------------------------------------------------------------------ the build

    /**
     * @param aims the aims the review judged, with the move each made in the confidence
     * @param balanceEnd the club's balance at the review
     * @param notJudged the man came to the post too late in the year: the review moved nothing
     */
    public static SeasonVerdict build(Club club, ClubCommittee c, int seasonYear, List<Aim> aims, LocalDateTime from,
            LocalDateTime to, BigDecimal balanceEnd, int confidenceBefore, int confidenceAfter, boolean notJudged) {
        SeasonVerdict v = new SeasonVerdict();
        v.setSeasonYear(seasonYear);
        v.getAims().addAll(aims);
        money(v, club, c, from, to, balanceEnd);
        v.getMen().addAll(men(club, from, to));
        v.setConfidence(confidenceBefore, confidenceAfter);
        v.setNotJudged(notJudged);
        if (notJudged) {
            v.setWhy("wk04_why_new", null);
        } else {
            Aim top = null;
            for (Aim a : aims) {
                if (a.getDelta() != 0 && (top == null || Math.abs(a.getDelta()) > Math.abs(top.getDelta()))) {
                    top = a;
                }
            }
            v.setWhy(top == null ? "wk04_why_steady" : "wk04_why_aim", top == null ? null : top.getKind());
        }
        v.setTermsLikely(AnnualMeeting.reengages(c != null ? c.getSecretaryId() : null, confidenceAfter, false));
        return v;
    }

    private static void money(SeasonVerdict v, Club club, ClubCommittee c, LocalDateTime from, LocalDateTime to,
            BigDecimal end) {
        BigDecimal start = c != null && c.getStartBalance() != null ? c.getStartBalance() : end;
        BigDecimal gates = BigDecimal.ZERO;
        BigDecimal wages = BigDecimal.ZERO;
        BigDecimal in = BigDecimal.ZERO;
        BigDecimal out = BigDecimal.ZERO;
        for (Line l : AnnualMeeting.accounts(club, from, to)) {
            if (l.isIncome()) {
                in = in.add(l.getAmount());
            } else {
                out = out.add(l.getAmount());
            }
            if (AnnualMeeting.GATES.equals(l.getKey())) {
                gates = l.getAmount();
            } else if (AnnualMeeting.PLAYER_WAGES.equals(l.getKey()) || AnnualMeeting.STAFF_WAGES.equals(l.getKey())) {
                wages = wages.add(l.getAmount());
            }
        }
        // what the books explain is the accounts' lines; the rest of the year's move is fees paid and received (and the
        // odd grant), the club's own book has no other flow
        BigDecimal transfers = end.subtract(start).subtract(in.subtract(out));
        v.setMoney(start, end, gates, wages, transfers);
    }

    // ------------------------------------------------------------------------------------------------ men

    /** One man's season, the input of {@link #pick}. */
    public record Candidate(String name, int age, double average, int games, double firstHalf, int firstGames,
            double secondHalf, int secondGames, boolean signedThisSeason) {
    }

    /** @return the club's men with their marks between {@code from} and {@code to} (League and cup matches rated) */
    static List<Candidate> candidates(Club club, LocalDateTime from, LocalDateTime to) {
        List<Match> matches = new ArrayList<>();
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() != Match.FRIENDLY_MATCH
                    && m.getMatchDateTime() != null && !m.getMatchDateTime().isBefore(from)
                    && !m.getMatchDateTime().isAfter(to)) {
                matches.add(m);
            }
        }
        matches.sort((a, b) -> a.getMatchDateTime().compareTo(b.getMatchDateTime()));
        List<Candidate> out = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p == null || p.getId() == null || p.getPerson() == null) {
                continue;
            }
            List<Double> marks = new ArrayList<>();
            for (Match m : matches) {
                boolean home = club.getId().equals(m.getHomeClubId());
                double r = MatchRatings.ratingOf(m, home, p.getId());
                if (r > 0) {
                    marks.add(r);
                }
            }
            if (marks.isEmpty()) {
                continue;
            }
            int half = marks.size() / 2;
            Person person = p.getPerson();
            int age = person.getBirthDate() == null ? 99 : (int) ChronoUnit.YEARS.between(person.getBirthDate(), to);
            PlayerContract pc = club.getContractForPlayer(p.getId());
            boolean signed = pc != null && pc.getStartDate() != null && !pc.getStartDate().isBefore(from)
                    && !pc.getStartDate().isAfter(to);
            out.add(new Candidate(person.getName() + " " + person.getLastname(), age, mean(marks, 0, marks.size()),
                    marks.size(), mean(marks, 0, half), half, mean(marks, half, marks.size()), marks.size() - half,
                    signed));
        }
        return out;
    }

    private static double mean(List<Double> marks, int from, int to) {
        double sum = 0;
        for (int i = from; i < to; i++) {
            sum += marks.get(i);
        }
        return to > from ? sum / (to - from) : 0;
    }

    /** The three men: the best player, the best young man, then the best signing or else the most improved. */
    static List<Man> men(Club club, LocalDateTime from, LocalDateTime to) {
        return pick(candidates(club, from, to));
    }

    /** @return the men of the year from the candidates (ties go to more games, then the name: the same game, the same men) */
    public static List<Man> pick(List<Candidate> all) {
        List<Man> out = new ArrayList<>();
        java.util.Comparator<Candidate> byAverage = java.util.Comparator.comparingDouble(Candidate::average).reversed()
                .thenComparing(java.util.Comparator.comparingInt(Candidate::games).reversed())
                .thenComparing(Candidate::name);
        List<Candidate> taken = new ArrayList<>();
        Candidate best = all.stream().filter(c -> c.games() >= MIN_GAMES).min(byAverage).orElse(null);
        if (best == null) {
            return out;
        }
        taken.add(best);
        out.add(new Man(AWARD_PLAYER, best.name(), "wk04_why_player", List.of(markWords(best.average()),
                String.valueOf(best.games()))));
        Candidate young = all.stream().filter(c -> !taken.contains(c) && c.age() <= YOUNG_AGE
                && c.games() >= MIN_YOUNG_GAMES).min(byAverage).orElse(null);
        if (young != null) {
            taken.add(young);
            out.add(new Man(AWARD_YOUNG, young.name(), "wk04_why_young", List.of(String.valueOf(young.age()),
                    markWords(young.average()), String.valueOf(young.games()))));
        }
        Candidate signing = all.stream().filter(c -> !taken.contains(c) && c.signedThisSeason()
                && c.games() >= MIN_YOUNG_GAMES).min(byAverage).orElse(null);
        if (signing != null) {
            out.add(new Man(AWARD_SIGNING, signing.name(), "wk04_why_signing", List.of(markWords(signing.average()),
                    String.valueOf(signing.games()))));
            return out;
        }
        Candidate improved = all.stream().filter(c -> !taken.contains(c) && c.firstGames() >= MIN_HALF_GAMES
                && c.secondGames() >= MIN_HALF_GAMES && c.secondHalf() - c.firstHalf() >= MIN_IMPROVEMENT)
                .max(java.util.Comparator.comparingDouble((Candidate c) -> c.secondHalf() - c.firstHalf())
                        .thenComparing(Candidate::games).thenComparing(java.util.Comparator.comparing(Candidate::name).reversed()))
                .orElse(null);
        if (improved != null) {
            out.add(new Man(AWARD_IMPROVED, improved.name(), "wk04_why_improved",
                    List.of(markWords(improved.firstHalf()), markWords(improved.secondHalf()))));
        }
        return out;
    }

    /** a mark in the words and stars everyone reads it in (D46) */
    static String markWords(double mark) {
        return PerceptionStars.withText(LanguageModLoader.getValue(PlayerDetailData.markWord(mark).key()),
                PlayerDetailData.markStars(mark));
    }

    // ------------------------------------------------------------------------------------------------ words

    /** a section heading and its lines, as the letter reads them */
    public record Section(String head, List<String> lines) {
    }

    /** @return the card's and the letter's sections, in the game language, from the stored verdict */
    public static List<Section> sections(Club club, SeasonVerdict v) {
        List<Section> out = new ArrayList<>();
        List<String> aims = new ArrayList<>();
        for (Aim a : v.getAims()) {
            aims.add(aimRow(a.getStars(), a.getLine()));
        }
        out.add(new Section(LanguageModLoader.getValue("wk04_head_aims"), aims));

        List<String> money = new ArrayList<>();
        BigDecimal delta = v.getBalanceEnd().subtract(v.getBalanceStart());
        money.add(LanguageModLoader.format("wk04_money_balance", BookMoney.text(club, v.getBalanceStart()),
                BookMoney.text(club, v.getBalanceEnd()), BookMoney.text(club, delta)));
        money.add(LanguageModLoader.format("wk04_money_gates", BookMoney.text(club, v.getGates())));
        money.add(LanguageModLoader.format("wk04_money_wages", BookMoney.text(club, v.getWages())));
        money.add(LanguageModLoader.format("wk04_money_transfers", BookMoney.text(club, v.getTransfersNet())));
        out.add(new Section(LanguageModLoader.getValue("wk04_head_money"), money));

        List<String> men = new ArrayList<>();
        for (Man m : v.getMen()) {
            men.add(LanguageModLoader.format("wk04_men_row", LanguageModLoader.getValue(awardKey(m.getAward())),
                    m.getName(), LanguageModLoader.format(m.getWhyKey(), m.getArgs().toArray())));
        }
        if (men.isEmpty()) {
            men.add(LanguageModLoader.getValue("wk04_men_none"));
        }
        out.add(new Section(LanguageModLoader.getValue("wk04_head_men"), men));

        List<String> verdict = new ArrayList<>();
        String now = LanguageModLoader.getValue(Committee.confidenceKey(v.getConfidenceAfter()));
        String was = LanguageModLoader.getValue(Committee.confidenceKey(v.getConfidenceBefore()));
        int move = v.getConfidenceAfter() - v.getConfidenceBefore();
        verdict.add(LanguageModLoader.format(move > 0 ? "wk04_verdict_up" : move < 0 ? "wk04_verdict_down"
                : "wk04_verdict_same", now, was));
        verdict.add(v.getWhyAim() == null ? LanguageModLoader.getValue(v.getWhyKey())
                : LanguageModLoader.format(v.getWhyKey(), LanguageModLoader.getValue(labelKey(v.getWhyAim()))));
        verdict.add(LanguageModLoader.getValue(v.isTermsLikely() ? "wk04_terms_likely" : "wk04_terms_doubtful"));
        out.add(new Section(LanguageModLoader.getValue("wk04_head_verdict"), verdict));
        return out;
    }

    private static String awardKey(String award) {
        switch (award) {
        case AWARD_PLAYER:
            return "wk04_award_player";
        case AWARD_YOUNG:
            return "wk04_award_young";
        case AWARD_SIGNING:
            return "wk04_award_signing";
        default:
            return "wk04_award_improved";
        }
    }

    private static String labelKey(String aim) {
        switch (aim) {
        case AIM_LEAGUE:
            return "wk04_label_league";
        case AIM_BALANCE:
            return "wk04_label_balance";
        case AIM_CUP:
            return "wk04_label_cup";
        default:
            return "wk04_label_trophy";
        }
    }

    /** @return the sections as the lines a letter ends with */
    public static String letterBody(Club club, SeasonVerdict v) {
        StringBuilder sb = new StringBuilder();
        for (Section s : sections(club, v)) {
            sb.append('\n').append(s.head()).append('\n');
            for (String l : s.lines()) {
                sb.append("- ").append(l).append('\n');
            }
        }
        return sb.toString().strip();
    }
}
