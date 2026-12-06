package com.rndmodgames.futtoboru.engine.messages;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PressBook;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.career.CraftEffects;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * PRESS-01 (D60 P5): the club's standing with each regional paper ({@link Press}) and the lever that moves it: a
 * statement the secretary gives to a paper, once a week at most. Each statement moves the paper's relation, the
 * supporters' mood and the committee's confidence a little (placeholders, {@link PressRules}); a bigger club
 * ({@link ClubStature}) is watched more closely, so everything it says moves more. A paper that has been soured often
 * needles the club ({@link #stance}); a paper warm to it softens its lines after a defeat ({@link WeeklyPaper}).
 *
 * <p>AI clubs follow the same rules ({@link #aiWeekly}): the standing statement of the club's secretary is read off the
 * character of its president (patience), and the draw-free rule leaves every random stream as it was.
 */
public final class PressRelations {

    public static final String PRAISE_MEN = "praise_men";
    public static final String BLAME_REFEREE = "blame_referee";
    public static final String PROMISE_BETTER = "promise_better";
    public static final String NO_COMMENT = "no_comment";
    public static final String LEAK_RUMOUR = "leak_rumour";
    /** DEPTH-PRESS: a letter to the editor defending the club, only in the week after a defeat */
    public static final String LETTER_EDITOR = "letter_editor";

    public static final List<String> STATEMENTS = List.of(PRAISE_MEN, BLAME_REFEREE, PROMISE_BETTER, NO_COMMENT,
            LEAK_RUMOUR, LETTER_EDITOR);

    /** DEPTH-PRESS: a letter to the editor may follow a defeat within this many days */
    public static final int EDITOR_DAYS = 7;

    /** a relation is held within this, either way */
    public static final int LIMIT = 100;
    /** the bands of the relation (relation + 100) for its word and stars */
    static final double[] CUTS = { 40, 80, 120, 160 };

    /** the paper's stance towards a club */
    public enum Stance {
        SHARP, PLAIN, SOFT
    }

    private PressRelations() {
    }

    /** placeholder moves: {relation, supporters' mood, committee confidence} (D30) */
    static double[] defaultMove(String statement) {
        switch (statement) {
        case PRAISE_MEN:
            return new double[] { 4, 1, 0 };
        case BLAME_REFEREE:
            return new double[] { -6, 2, -1 };
        case PROMISE_BETTER:
            return new double[] { 2, 1, 1 };
        case LEAK_RUMOUR:
            return new double[] { 6, 0, -2 };
        case LETTER_EDITOR:
            return new double[] { -3, 3, 1 };
        default:
            return new double[] { -1, 0, 0 };
        }
    }

    /** @return the bundle key of a statement's label */
    public static String statementKey(String statement) {
        return "press_statement_" + statement;
    }

    /** @return the bundle key of what the statement reads like to the club's own people (a why line under the button) */
    public static String statementWhyKey(String statement) {
        return "press_statement_why_" + statement;
    }

    /** @return the bundle key of why the club cannot give a statement now, or null when it can */
    public static String whyNot(Club club, LocalDateTime now, PressRules rules) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || now == null) {
            return "press_no_committee";
        }
        PressBook book = c.getPress();
        if (book != null && book.getLastOn() != null
                && ChronoUnit.DAYS.between(book.getLastOn().toLocalDate(), now.toLocalDate()) < rules.getInt(
                        PressRules.WEEK_DAYS)) {
            return "press_this_week";
        }
        return null;
    }

    /**
     * DEPTH-PRESS: {@link #whyNot(Club, LocalDateTime, PressRules)} for one statement: a letter to the editor needs a
     * defeat in the last {@link #EDITOR_DAYS} days.
     */
    public static String whyNot(Club club, String statement, LocalDateTime now, PressRules rules) {
        String why = whyNot(club, now, rules);
        if (why == null && LETTER_EDITOR.equals(statement) && lastDefeat(club, now, EDITOR_DAYS) == null) {
            return "press_no_defeat";
        }
        return why;
    }

    /** @return the club's latest defeat played in the last {@code days} days up to {@code now}, or null */
    public static com.rndmodgames.futtoboru.data.Match lastDefeat(Club club, LocalDateTime now, int days) {
        if (club == null || club.getId() == null || now == null || club.getPlayedMatches() == null) {
            return null;
        }
        com.rndmodgames.futtoboru.data.Match best = null;
        for (com.rndmodgames.futtoboru.data.Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchDateTime() == null || m.getHomeGoals() == null || m.getAwayGoals() == null) {
                continue;
            }
            long ago = ChronoUnit.DAYS.between(m.getMatchDateTime().toLocalDate(), now.toLocalDate());
            boolean home = club.getId().equals(m.getHomeClubId());
            boolean away = club.getId().equals(m.getAwayClubId());
            boolean lost = (home && m.getHomeGoals() < m.getAwayGoals()) || (away && m.getAwayGoals() < m.getHomeGoals());
            if (lost && ago >= 0 && ago <= days
                    && (best == null || m.getMatchDateTime().isAfter(best.getMatchDateTime()))) {
                best = m;
            }
        }
        return best;
    }

    /** @return how closely a club is watched: 1 for a parish side, more for a great name (placeholder) */
    public static double attention(Club club, PressRules rules) {
        return 1 + (ClubStature.of(club) - 1) * rules.get(PressRules.ATTENTION_PER_BAND);
    }

    /** @return the club's relation with a paper, -100 to 100 (0 when it never dealt with it) */
    public static int relation(Club club, String paperId) {
        PressBook.Entry e = entryOf(club, paperId);
        if (e == null) {
            ClubCommittee c = club != null ? club.getCommittee() : null;
            return c != null && c.getPress() != null ? c.getPress().getBaseline() : 0; // DIFF-04: a pick's start
        }
        return e.getRelation();
    }

    /** @return how many statements have soured the paper against the club */
    public static int needled(Club club, String paperId) {
        PressBook.Entry e = entryOf(club, paperId);
        return e != null ? e.getNeedled() : 0;
    }

    private static PressBook.Entry entryOf(Club club, String paperId) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        return c == null || c.getPress() == null ? null : c.getPress().find(paperId);
    }

    /**
     * @return the paper's stance towards the club: sharp when it is sour (or needled often and not won round), soft
     *         when it is warm, plain otherwise
     */
    public static Stance stance(Club club, String paperId, PressRules rules) {
        int relation = relation(club, paperId);
        int needled = needled(club, paperId);
        if (relation <= -rules.getInt(PressRules.SHARP_AT)
                || (needled >= rules.getInt(PressRules.NEEDLES_SHARP) && relation < rules.getInt(PressRules.SOFT_AT))) {
            return Stance.SHARP;
        }
        return relation >= rules.getInt(PressRules.SOFT_AT) ? Stance.SOFT : Stance.PLAIN;
    }

    /** @return the bundle key of the line about a paper's stance ({@code press_stance_sharp|plain|soft}) */
    public static String stanceKey(Stance stance) {
        return "press_stance_" + stance.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** @return the bundle key of the word for a relation ({@code press_relation_1..5}) */
    public static String relationKey(int relation) {
        return "press_relation_" + PerceptionStars.band(relation + LIMIT, CUTS);
    }

    /** @return the exact stars of a relation (the club knows what its own papers say of it; D46) */
    public static PerceptionStars.Rating relationStars(int relation) {
        return PerceptionStars.onScale(relation + LIMIT, CUTS);
    }

    /**
     * The secretary gives {@code paper} a statement. The relation moves by the statement's move times the club's
     * {@link #attention}; a statement that sours it counts against the club; the supporters' mood and the committee's
     * confidence take their small moves. Nothing is drawn.
     *
     * @return true when given; false (nothing changed) when {@link #whyNot} refuses or the statement is unknown
     */
    public static boolean give(Club club, Press.Paper paper, String statement, LocalDateTime now, PressRules rules) {
        return give(null, club, paper, statement, now, rules);
    }

    /**
     * CAREER-04b: as {@link #give(Club, Press.Paper, String, LocalDateTime, PressRules)}, the club secretary's press
     * handling moving the relation (a practised hand: praise lands harder and a blow softer; a green one the reverse),
     * the same for the player's man and an AI secretary. The player's man is told why on his page.
     */
    public static boolean give(SaveGame game, Club club, Press.Paper paper, String statement, LocalDateTime now,
            PressRules rules) {
        if (paper == null || !STATEMENTS.contains(statement) || whyNot(club, statement, now, rules) != null) {
            return false;
        }
        ClubCommittee c = club.getCommittee();
        double[] move = rules.move(statement);
        PressBook book = c.press();
        PressBook.Entry e = book.entry(paper.id());
        Person secretary = StaffRoles.secretaryOf(game, club);
        double factor = CraftEffects.pressFactor(secretary, move[0]);
        int delta = (int) Math.round(move[0] * attention(club, rules) * factor);
        if (game != null && secretary == game.getOwner()) {
            CraftEffects.say(secretary, CraftEffects.pressWhy(factor));
        }
        e.setRelation(clamp(e.getRelation() + delta, -LIMIT, LIMIT));
        if (delta < 0) {
            e.setNeedled(e.getNeedled() + 1);
        }
        book.setLastOn(now);
        book.setLastPaperId(paper.id());
        book.setLastStatement(statement);
        SupportersMood s = Supporters.of(club);
        s.setMood(clamp(s.getMood() + (int) Math.round(move[1]), 0, 100));
        c.setConfidence(clamp(c.getConfidence() + (int) Math.round(move[2]), 0, 100));
        return true;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /**
     * An AI secretary's standing statement, read off his president's character: a short-tempered man blames the
     * referee, a patient one praises the men, the rest promise better.
     */
    public static String aiStatement(Club club, PressRules rules) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || c.getMembers().isEmpty()) {
            return NO_COMMENT;
        }
        CommitteeMember president = c.getMembers().get(0);
        for (CommitteeMember m : c.getMembers()) {
            if (CommitteeMember.PRESIDENT.equals(m.getRole())) {
                president = m;
                break;
            }
        }
        double patience = president.getPatience();
        return patience < rules.get(PressRules.AI_BLUNT_BELOW) ? BLAME_REFEREE
                : patience > rules.get(PressRules.AI_CIVIL_ABOVE) ? PRAISE_MEN : PROMISE_BETTER;
    }

    /**
     * DEPTH-PRESS: once a month the committee and the terraces read the club's own paper. A sharp paper costs the
     * committee's confidence and the supporters' mood {@link PressRules#STANCE_CONFIDENCE} /
     * {@link PressRules#STANCE_MOOD} points, a soft one adds them, a plain one leaves them (placeholders, D30).
     *
     * @return the stance read, or null when the club has no committee or no paper
     */
    public static Stance hearsOf(Club club, Press.Paper paper, PressRules rules) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || paper == null) {
            return null;
        }
        Stance stance = stance(club, paper.id(), rules);
        int sign = stance == Stance.SHARP ? -1 : stance == Stance.SOFT ? 1 : 0;
        if (sign != 0) {
            c.setConfidence(clamp(c.getConfidence() + sign * rules.getInt(PressRules.STANCE_CONFIDENCE), 0, 100));
            SupportersMood s = Supporters.of(club);
            s.setMood(clamp(s.getMood() + sign * rules.getInt(PressRules.STANCE_MOOD), 0, 100));
        }
        return stance;
    }

    /**
     * D31: on the first Monday of a month every AI secretary gives his club's paper his standing statement (the same
     * {@link #give}, once a week at most); every Monday every relation drifts one point towards nothing.
     *
     * @return the statements given
     */
    public static int aiWeekly(SaveGame game, Press press, LocalDateTime now, PressRules rules) {
        if (game == null || press == null || now == null || now.getDayOfWeek() != DayOfWeek.MONDAY) {
            return 0;
        }
        int given = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            ClubCommittee c = club.getCommittee();
            if (c == null) {
                continue;
            }
            if (c.getPress() != null) {
                for (PressBook.Entry e : c.getPress().getPapers()) {
                    e.setRelation(e.getRelation() - Integer.signum(e.getRelation()));
                }
            }
            if (now.getDayOfMonth() > 7) {
                continue;
            }
            PoolRegion r = CandidatePools.regionOf(club);
            Press.Paper own = press.forRegion(r == null ? null : r.dataId());
            hearsOf(club, own, rules); // DEPTH-PRESS: every club alike, the player's too
            if (TeamSheets.isManaged(club, game)) {
                continue;
            }
            if (give(game, club, own, aiStatement(club, rules), now, rules)) {
                given++;
            }
        }
        return given;
    }
}
