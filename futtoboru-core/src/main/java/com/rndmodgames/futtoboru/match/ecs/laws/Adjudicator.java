package com.rndmodgames.futtoboru.match.ecs.laws;

import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * How an appeal is decided (E-16; ECS §4.2, V2 §2.4). The truth of the claim is a signed {@code evidence} (> 0: the
 * claim is right). Each official sees it with Gaussian noise that grows with his distance from the incident (and, for
 * offside, with how far he stands from being level with the line) and adds his lean toward his club:
 * <pre>
 *   vote = evidence + sigma * N(0,1) + partisanship * lean * (his club appeals ? +1 : -1) > 0
 *   sigma = perception * (base + perM * distance + perLineM * |x - lineX|)
 * </pre>
 * Until 1891 the two club umpires vote; if they agree that is the decision, if not the referee (off the field,
 * neutral) decides from his own view. From 1891 ({@link RulesProfile#refereeOnField()}) the referee decides:
 * ENG-LINESMEN: the club men are linesmen; the one nearer the incident flags what he sees (his own noise, his club's
 * lean scaled down by {@link #setLinesmen linesmanLeanFactor}); the referee (neutral) weighs the flag against his own
 * view, trusting it by how much better the linesman stands ({@code w = sigmaRef / (sigmaRef + sigmaLinesman)}):
 * <pre>
 *   given = (1 - w) * (evidence + sigmaRef * N(0,1) + crowd lean) / sigmaRef + w * (flag ? +1 : -1) * flagTrust > 0
 * </pre>
 * With no linesman the referee decides alone as before.
 * With no officials on the ground the truth decides. Every judgement draws exactly three numbers from the
 * {@code officials:noise} fork, whoever votes, so the stream never depends on the outcome.
 *
 * <p>B-19 (MATCH_VOICES section 5): with the voice layer linked ({@link #setVoice}) an appeal is decided only if an
 * official heard it, the home umpire's lean grows with the home crowd's pressure, a neutral referee is swayed a little,
 * and each decision is judged again with the same three draws without the crowd and without any lean, so the report
 * can say when the lean decided it ({@link LawRecord#leanDecided}, {@link LawRecord#crowdSwayed}; from 1891
 * {@link LawRecord#flagLeanDecided}, judged so with or without the voice layer).
 */
public final class Adjudicator {

    /** Lean modes: none, the club umpires' own (no crowd), and with the crowd's pressure. */
    static final int LEAN_NONE = 0, LEAN_CLUB = 1, LEAN_FULL = 2;

    private final RandomSource noise;
    /** B-19: the voices (hearing and the crowd's pressure), null before B-19 or with the layer off. */
    private Voice voice;
    /** ERA-94: the referee's full control (1895): he judges what he sees, so no appeal need be heard. */
    private boolean fullControl;
    private double pressureGain, refereePressureGain, maxLeanFactor = 1;
    /** ENG-LINESMEN (1891+): share of a linesman's club lean in his flag, and how far the referee trusts a flag. */
    private double linesmanLeanFactor = LawsParams.DEFAULT_LINESMAN_LEAN_FACTOR,
            flagTrust = LawsParams.DEFAULT_FLAG_TRUST;

    /** Noise of one kind of appeal: base, per metre of distance, per metre off the line, lean at partisanship 1. */
    public record Noise(double base, double perM, double perLineM, double lean) {
    }

    /**
     * B-19 (MATCH_VOICES section 5): what the voice layer tells the officials. An appeal is decided only if an
     * official heard it; the crowd's pressure at the incident feeds the leans.
     */
    public interface Voice {

        /** True if an official on the ground heard "How's that?" from the appealing side at (x, y). */
        boolean heard(OfficialComponent[] officials, int count, double x, double y, int appealingTeam);

        /** The home crowd's pressure at (x, y), 0..1. */
        double homePressure(double x, double y);

        /** The decision just made: whether the lean changed it, and whether the crowd's part of it did. */
        void decided(boolean leanDecided, boolean crowdSwayed);
    }

    public Adjudicator(RandomSource noise) {
        if (noise == null) {
            throw new IllegalArgumentException("noise");
        }
        this.noise = noise;
    }

    /**
     * B-19: links the voice layer. The home umpire's lean grows by {@code 1 + pressure x pressureGain}; a neutral
     * referee leans toward the home side by {@code pressure x refereePressureGain} of the appeal's lean; no lean
     * exceeds {@code maxLeanFactor} of the appeal's full lean.
     */
    public void setVoice(Voice voice, double pressureGain, double refereePressureGain, double maxLeanFactor) {
        this.voice = voice;
        this.pressureGain = pressureGain;
        this.refereePressureGain = refereePressureGain;
        this.maxLeanFactor = maxLeanFactor;
    }

    /**
     * ENG-LINESMEN: from 1891 a linesman's club lean in his flag is {@code partisanship x lean x leanFactor}; the
     * referee counts a flag as a reading of {@code flagTrust} standard deviations, weighted by the linesman's view.
     */
    /** ERA-94: the referee's full control (IFAB 1895): an appeal no official heard is still decided. */
    public void setFullControl(boolean fullControl) {
        this.fullControl = fullControl;
    }

    public void setLinesmen(double leanFactor, double flagTrust) {
        if (!(leanFactor >= 0 && leanFactor <= 1) || !(flagTrust >= 0)) {
            throw new IllegalArgumentException("linesman lean 0..1, flag trust >= 0");
        }
        this.linesmanLeanFactor = leanFactor;
        this.flagTrust = flagTrust;
    }

    /**
     * Decides one appeal and writes the votes into {@code record}. B-19: with the voice layer on, an appeal no official
     * heard is not decided (false, {@link LawRecord#unheard}, not marked appealed: play goes on).
     *
     * @param officials      the officials on the ground ({@code [0..count)})
     * @param appealingTeam  {@code Team.ordinal()} of the side making the claim
     * @param lineX          offside only: x of the offside line (the umpire's angle on it), NaN otherwise
     * @return true if the claim is upheld
     */
    public boolean judge(OfficialComponent[] officials, int count, boolean refereeOnField, LawRecord record,
            int appealingTeam, double evidence, Noise n, double x, double y, double lineX) {
        return judge(officials, count, refereeOnField, record, appealingTeam, evidence, n, x, y, lineX, true);
    }

    /**
     * RULE-EFF1: as {@link #judge} for an infringement the referee took up himself (1889 dangerous play, 1891 his
     * acting without appeal): nobody shouted, so nothing need be heard. The same three draws.
     */
    public boolean judgeOwnCall(OfficialComponent[] officials, int count, boolean refereeOnField, LawRecord record,
            int appealingTeam, double evidence, Noise n, double x, double y, double lineX) {
        return judge(officials, count, refereeOnField, record, appealingTeam, evidence, n, x, y, lineX, false);
    }

    /** As {@link #judge} for a disputed goal: every official goes to the goal, so the appeal is always heard. */
    public boolean judgeAtGoal(OfficialComponent[] officials, int count, boolean refereeOnField, LawRecord record,
            int appealingTeam, double evidence, Noise n, double x, double y, double lineX) {
        return judge(officials, count, refereeOnField, record, appealingTeam, evidence, n, x, y, lineX, false);
    }

    private boolean judge(OfficialComponent[] officials, int count, boolean refereeOnField, LawRecord record,
            int appealingTeam, double evidence, Noise n, double x, double y, double lineX, boolean mustBeHeard) {
        double g0 = noise.nextGaussian();
        double g1 = noise.nextGaussian();
        double g2 = noise.nextGaussian();
        if (voice != null && mustBeHeard && !fullControl && count > 0 && !voice.heard(officials, count, x, y, appealingTeam)) {
            record.unheard = true;
            record.appealingTeam = appealingTeam;
            record.evidence = evidence;
            record.given = false;
            return false;
        }
        double pressure = voice != null ? voice.homePressure(x, y) : 0;
        boolean given = decide(officials, count, refereeOnField, record, appealingTeam, evidence, n, x, y, lineX,
                g0, g1, g2, voice != null ? LEAN_FULL : LEAN_CLUB, pressure);
        if (voice != null) {
            // section 5.1: the same judgement without the crowd, and without any lean (the draws are fixed already)
            boolean noCrowd = decide(officials, count, refereeOnField, null, appealingTeam, evidence, n, x, y, lineX,
                    g0, g1, g2, LEAN_CLUB, pressure);
            boolean neutral = decide(officials, count, refereeOnField, null, appealingTeam, evidence, n, x, y, lineX,
                    g0, g1, g2, LEAN_NONE, pressure);
            record.leanDecided = given != neutral;
            record.crowdSwayed = record.leanDecided && given != noCrowd; // the crowd turned it from the fair call
            // ENG-LINESMEN: from 1891 the only other lean is the linesman's, in his flag
            record.flagLeanDecided = refereeOnField && record.leanDecided && !record.crowdSwayed;
            voice.decided(record.leanDecided, record.crowdSwayed);
        } else if (refereeOnField) {
            // ENG-LINESMEN: a linesman's flag lean is told only when it decided the call (no draw: they are fixed)
            record.leanDecided = given != decide(officials, count, true, null, appealingTeam, evidence, n, x, y,
                    lineX, g0, g1, g2, LEAN_NONE, pressure);
            record.flagLeanDecided = record.leanDecided;
        }
        record.given = given;
        return given;
    }

    /** The decision with these draws; writes the votes into {@code record} unless it is null. */
    private boolean decide(OfficialComponent[] officials, int count, boolean refereeOnField, LawRecord record,
            int appealingTeam, double evidence, Noise n, double x, double y, double lineX, double g0, double g1,
            double g2, int mode, double pressure) {
        OfficialComponent referee = null;
        OfficialComponent home = null;
        OfficialComponent away = null;
        for (int i = 0; i < count; i++) {
            OfficialComponent o = officials[i];
            if (o.isReferee()) {
                referee = referee == null ? o : referee;
            } else if (o.club == 0) {
                home = home == null ? o : home;
            } else {
                away = away == null ? o : away;
            }
        }
        if (record != null) {
            record.appealed = true;
            record.appealingTeam = appealingTeam;
            record.evidence = evidence;
        }
        boolean given;
        if (referee == null && home == null && away == null) {
            given = evidence > 0;
        } else if (refereeOnField && referee != null && (home != null || away != null)) {
            given = refereeWithFlag(referee, home, away, record, g0, g1, g2, appealingTeam, evidence, n, x, y, lineX,
                    mode, pressure);
        } else if (refereeOnField || home == null || away == null) {
            OfficialComponent alone = referee != null ? referee : (home != null ? home : away);
            boolean v = vote(alone, g2, evidence, n, x, y, lineX, lean(alone, appealingTeam, n, mode, pressure));
            if (record != null) {
                setVote(record, alone, v);
            }
            given = v;
        } else {
            boolean vh = vote(home, g0, evidence, n, x, y, lineX, lean(home, appealingTeam, n, mode, pressure));
            boolean va = vote(away, g1, evidence, n, x, y, lineX, lean(away, appealingTeam, n, mode, pressure));
            if (record != null) {
                record.homeUmpireVote = vh ? LawRecord.VOTE_YES : LawRecord.VOTE_NO;
                record.awayUmpireVote = va ? LawRecord.VOTE_YES : LawRecord.VOTE_NO;
            }
            if (vh == va) {
                given = vh;
            } else {
                if (record != null) {
                    record.refereeCalled = true;
                }
                if (referee == null) {
                    given = evidence > 0;
                } else {
                    given = vote(referee, g2, evidence, n, x, y, lineX,
                            lean(referee, appealingTeam, n, mode, pressure));
                    if (record != null) {
                        record.refereeVote = given ? LawRecord.VOTE_YES : LawRecord.VOTE_NO;
                    }
                }
            }
        }
        return given;
    }

    /**
     * ENG-LINESMEN (1891+): the linesman nearer the incident (home on a tie; draw g0 home, g1 away) flags; the referee
     * (draw g2) accepts the flag or overrides it from his own view. The flag is written as that linesman's vote.
     */
    private boolean refereeWithFlag(OfficialComponent referee, OfficialComponent home, OfficialComponent away,
            LawRecord record, double g0, double g1, double g2, int appealingTeam, double evidence, Noise n, double x,
            double y, double lineX, int mode, double pressure) {
        OfficialComponent ls;
        if (home == null) {
            ls = away;
        } else if (away == null) {
            ls = home;
        } else {
            ls = dist2(away, x, y) < dist2(home, x, y) ? away : home;
        }
        double gl = ls == home ? g0 : g1;
        double flagLean = mode == LEAN_NONE ? 0
                : clamp(ls.partisanship * linesmanLeanFactor * n.lean() * (ls.club == appealingTeam ? 1 : -1), n);
        boolean flag = vote(ls, gl, evidence, n, x, y, lineX, flagLean);
        double sr = sigma(referee, n, x, y, lineX);
        double own = evidence + sr * g2 + lean(referee, appealingTeam, n, mode, pressure);
        boolean given;
        if (!(sr > 0)) {
            given = own > 0; // a perfect eye needs no flag
        } else {
            double w = sr / (sr + sigma(ls, n, x, y, lineX));
            given = (1 - w) * own / sr + w * (flag ? flagTrust : -flagTrust) > 0;
        }
        if (record != null) {
            if (ls == home) {
                record.homeUmpireVote = flag ? LawRecord.VOTE_YES : LawRecord.VOTE_NO;
            } else {
                record.awayUmpireVote = flag ? LawRecord.VOTE_YES : LawRecord.VOTE_NO;
            }
            record.refereeCalled = true;
            record.refereeVote = given ? LawRecord.VOTE_YES : LawRecord.VOTE_NO;
        }
        return given;
    }

    private static double dist2(OfficialComponent o, double x, double y) {
        double dx = o.x - x;
        double dy = o.y - y;
        return dx * dx + dy * dy;
    }

    /** With the voice layer linked no lean exceeds {@link #maxLeanFactor} of the kind's lean. */
    private double clamp(double lean, Noise n) {
        if (voice == null) {
            return lean;
        }
        double cap = maxLeanFactor * n.lean();
        return lean > cap ? cap : lean < -cap ? -cap : lean;
    }

    /**
     * One official's lean toward the appealing side (evidence units). A club umpire leans to his club
     * ({@code partisanship x lean}, as before B-19); with the crowd ({@link #LEAN_FULL}) the home umpire's lean grows
     * with the home pressure and a neutral referee is swayed toward the home side by a small share; with the voice layer
     * linked every lean is clamped to {@link #maxLeanFactor} of the kind's lean.
     */
    double lean(OfficialComponent o, int appealingTeam, Noise n, int mode, double pressure) {
        if (mode == LEAN_NONE) {
            return 0;
        }
        double lean;
        if (o.club < 0) {
            lean = mode == LEAN_FULL ? refereePressureGain * pressure * n.lean() * (appealingTeam == 0 ? 1 : -1) : 0;
        } else {
            lean = o.partisanship * n.lean() * (o.club == appealingTeam ? 1 : -1);
            if (mode == LEAN_FULL && o.club == 0) {
                lean *= 1 + pressure * pressureGain;
            }
        }
        return clamp(lean, n);
    }

    private static void setVote(LawRecord record, OfficialComponent o, boolean v) {
        int code = v ? LawRecord.VOTE_YES : LawRecord.VOTE_NO;
        if (o.isReferee()) {
            record.refereeCalled = true;
            record.refereeVote = code;
        } else if (o.club == 0) {
            record.homeUmpireVote = code;
        } else {
            record.awayUmpireVote = code;
        }
    }

    /** One official's vote with the standard normal draw {@code g} and his club lean (as before B-19). */
    static boolean vote(OfficialComponent o, double g, int appealingTeam, double evidence, Noise n, double x, double y,
            double lineX) {
        double lean = o.club < 0 ? 0 : o.partisanship * n.lean() * (o.club == appealingTeam ? 1 : -1);
        return vote(o, g, evidence, n, x, y, lineX, lean);
    }

    /** One official's vote with the standard normal draw {@code g} and the given lean. */
    static boolean vote(OfficialComponent o, double g, double evidence, Noise n, double x, double y, double lineX,
            double lean) {
        return evidence + sigma(o, n, x, y, lineX) * g + lean > 0;
    }

    /** One official's noise for an incident at (x, y): distance, for offside his angle on the line, his perception. */
    static double sigma(OfficialComponent o, Noise n, double x, double y, double lineX) {
        double dx = o.x - x;
        double dy = o.y - y;
        double sigma = n.base() + n.perM() * Math.sqrt(dx * dx + dy * dy);
        if (!Double.isNaN(lineX)) {
            sigma += n.perLineM() * Math.abs(o.x - lineX);
        }
        return sigma * o.perception;
    }
}
