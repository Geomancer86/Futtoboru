package com.rndmodgames.futtoboru.engine.jobs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * STARS-03 (D46): a club's standing by hearsay, what a secretary of 1888 knows of another club, as a range on a 0-100
 * scale read as words and stars ({@link #CUTS}). There is no hidden true value behind it: the standing is made of the
 * facts he can know and nothing else.
 * <ul>
 * <li>its place in its league and its recent results (public, in the paper);</li>
 * <li>its age (the founding year) and its ground's size (known);</li>
 * <li>the gates the paper reported at its home matches, where stored;</li>
 * <li>how often his club has played it: more contact, a narrower spread.</li>
 * </ul>
 * Each source he lacks widens the spread; with no source at all he has no opinion. {@link #of(Facts)} is pure;
 * {@link #factsOf} gathers the facts from the game and reads no player attribute, no balance, no hidden rating.
 * Weights and scales are placeholders (D30).
 *
 * <p>D31: no AI system needs another club's standing yet (AI clubs appoint candidates from their pools, AI men do not
 * choose posts; the committee's own standing is {@code CommitteeManager.standingOf}). An AI that weighs another club
 * later reads this function.
 */
public final class ClubHearsay {

    /** the four cuts between the five standing words (bundle {@code club_standing_1..5}) */
    public static final double[] CUTS = { 20, 40, 60, 80 };

    /** the weight of each source in the estimate (placeholders, D30) */
    static final double W_LEAGUE = 3;
    static final double W_FORM = 2;
    static final double W_AGE = 1;
    static final double W_GROUND = 2;
    static final double W_GATES = 2;

    /** a club this many years old is as old as standing goes */
    static final double FULL_AGE_YEARS = 25;
    /** ground capacity: from nothing at {@code GROUND_SMALL} to full at {@code GROUND_LARGE} */
    static final double GROUND_SMALL = 2000;
    static final double GROUND_LARGE = 20000;
    /** a reported gate this large is as large as standing goes */
    static final double GATE_FULL = 10000;
    /** the recent results that count for form */
    static final int FORM_MATCHES = 6;

    /** the spread with every source and no contact (half its width, standing points) */
    static final double BASE_HALF_WIDTH = 18;
    /** each missing source (league place, form, gates, ground, age) widens it by this */
    static final double MISSING_WIDENS = 5;
    /** each match against them narrows it: half width / (1 + CONTACT_NARROWS * matches) */
    static final double CONTACT_NARROWS = 0.5;
    static final double MIN_HALF_WIDTH = 4;

    private ClubHearsay() {
    }

    /**
     * What he knows of a club; a null field is not known.
     *
     * @param leaguePosition its place in its league (1 = top), null if in no league or none played yet
     * @param leagueSize     the clubs in that league
     * @param leagueLevel    the league's level (1 = top)
     * @param recentPoints   its recent results, newest last: 2 a win, 1 a draw, 0 a defeat (the period's points)
     * @param founded        its founding year
     * @param year           this year
     * @param ground         its ground's capacity
     * @param reportedGate   the average gate the paper reported at its home matches
     * @param contact        how many matches his club has played against it
     */
    public record Facts(Integer leaguePosition, int leagueSize, int leagueLevel, List<Integer> recentPoints,
            Integer founded, int year, Integer ground, Integer reportedGate, int contact) {
        public Facts {
            recentPoints = recentPoints == null ? List.of() : List.copyOf(recentPoints);
        }
    }

    /** @return the standing by hearsay (0-100), unseen when he knows nothing of the club */
    public static Perception.Range of(Facts f) {
        if (f == null) {
            return Perception.UNSEEN;
        }
        double sum = 0;
        double weight = 0;
        int missing = 0;
        Double league = leagueScore(f);
        if (league != null) {
            sum += W_LEAGUE * league;
            weight += W_LEAGUE;
        } else {
            missing++;
        }
        if (!f.recentPoints().isEmpty()) {
            double pts = 0;
            for (Integer p : f.recentPoints()) {
                pts += p == null ? 0 : Math.max(0, Math.min(2, p));
            }
            sum += W_FORM * 100 * pts / (2.0 * f.recentPoints().size());
            weight += W_FORM;
        } else {
            missing++;
        }
        if (f.founded() != null && f.founded() > 0 && f.founded() <= f.year()) {
            sum += W_AGE * clamp(100 * (f.year() - f.founded()) / FULL_AGE_YEARS);
            weight += W_AGE;
        } else {
            missing++;
        }
        if (f.ground() != null && f.ground() > 0) {
            sum += W_GROUND * clamp(100 * (f.ground() - GROUND_SMALL) / (GROUND_LARGE - GROUND_SMALL));
            weight += W_GROUND;
        } else {
            missing++;
        }
        if (f.reportedGate() != null && f.reportedGate() > 0) {
            sum += W_GATES * clamp(100 * f.reportedGate() / GATE_FULL);
            weight += W_GATES;
        } else {
            missing++;
        }
        if (weight == 0) {
            return Perception.UNSEEN;
        }
        double centre = sum / weight;
        double half = (BASE_HALF_WIDTH + MISSING_WIDENS * missing) / (1 + CONTACT_NARROWS * Math.max(0, f.contact()));
        half = Math.max(MIN_HALF_WIDTH, half);
        return Perception.seen((float) clamp(centre - half), (float) clamp(centre + half), (float) centre);
    }

    /** @return the league place as standing (a top-division club starts higher), null when not known */
    static Double leagueScore(Facts f) {
        if (f.leaguePosition() == null || f.leagueSize() < 1) {
            return null;
        }
        double frac = f.leagueSize() == 1 ? 1
                : (double) (f.leagueSize() - f.leaguePosition()) / (f.leagueSize() - 1);
        frac = Math.max(0, Math.min(1, frac));
        return f.leagueLevel() <= 1 ? 40 + 60 * frac : 10 + 50 * frac;
    }

    /** @return the bundle key of a standing's word ({@code club_standing_1} minor .. {@code _5} great) */
    public static String wordKey(Perception.Range r) {
        if (r == null || !r.seen()) {
            return "perceive_no_opinion";
        }
        int band = 1;
        for (double c : CUTS) {
            if (r.centre() >= c) {
                band++;
            }
        }
        return "club_standing_" + band;
    }

    /** @return the standing of {@code club} as the secretary of {@code observer} hears it (observer null: no contact) */
    public static Perception.Range of(SaveGame game, Club observer, Club club) {
        return withStature(of(factsOf(game, observer, club)), club);
    }

    /**
     * D60 P6: a club with a stature has a true standing behind the hearsay: the range is centred on it and keeps the
     * observer's spread (the facts he lacks still widen it; contact narrows it). A club with none, or one he knows
     * nothing of, keeps the facts' own reading.
     */
    static Perception.Range withStature(Perception.Range r, Club club) {
        Double stature = com.rndmodgames.futtoboru.engine.club.ClubStature.pointsOrNull(club);
        if (r == null || !r.seen() || stature == null) {
            return r;
        }
        double half = (r.hi() - r.lo()) / 2.0;
        return Perception.seen((float) clamp(stature - half), (float) clamp(stature + half), stature.floatValue());
    }

    /**
     * The facts the secretary of {@code observer} knows of {@code club}: public results, the founding year, the
     * ground, the reported gates and the matches between them. No player, no balance, no hidden rating.
     */
    public static Facts factsOf(SaveGame game, Club observer, Club club) {
        if (club == null) {
            return null;
        }
        Integer position = null;
        int size = 0;
        int level = 1;
        League league = CommitteeManager.leagueOf(game, club);
        if (league != null && league.getLeagueClubs() != null && club.getMatchesPlayed() != null
                && club.getMatchesPlayed() > 0) {
            List<Club> table = new LeagueStandingsManager().calculateStandings(league);
            int i = table.indexOf(club);
            if (i < 0) {
                for (int k = 0; k < table.size(); k++) {
                    if (club.getId() != null && club.getId().equals(table.get(k).getId())) {
                        i = k;
                    }
                }
            }
            if (i >= 0) {
                position = i + 1;
                size = table.size();
                level = com.rndmodgames.futtoboru.engine.season.Leagues.levelOf(game, league); // C2-05b: per pyramid
            }
        }
        List<Match> played = played(club);
        List<Integer> form = new ArrayList<>();
        long gates = 0;
        int gated = 0;
        for (Match m : played) {
            boolean home = club.getId().equals(m.getHomeClubId());
            int ours = nz(home ? m.getHomeGoals() : m.getAwayGoals());
            int theirs = nz(home ? m.getAwayGoals() : m.getHomeGoals());
            form.add(ours > theirs ? 2 : ours == theirs ? 1 : 0);
            if (home && m.getAttendance() != null && m.getAttendance() > 0) {
                gates += m.getAttendance();
                gated++;
            }
        }
        List<Integer> recent = form.subList(Math.max(0, form.size() - FORM_MATCHES), form.size());
        int contact = 0;
        if (observer != null && observer.getId() != null && !observer.getId().equals(club.getId())) {
            for (Match m : played) {
                if (observer.getId().equals(m.getHomeClubId()) || observer.getId().equals(m.getAwayClubId())) {
                    contact++;
                }
            }
        }
        Integer ground = club.getStadium() != null ? club.getStadium().getCapacity() : null;
        int year = game != null && game.getGameDate() != null ? game.getGameDate().getYear() : 0;
        return new Facts(position, size, level, recent, club.getYear(), year, ground,
                gated == 0 ? null : (int) (gates / gated), contact);
    }

    /** the club's played matches with a result, oldest first */
    private static List<Match> played(Club club) {
        List<Match> out = new ArrayList<>();
        if (club.getId() == null || club.getPlayedMatches() == null) {
            return out;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && Boolean.TRUE.equals(m.getIsPlayed())
                    && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))) {
                out.add(m);
            }
        }
        out.sort(Comparator.comparing(m -> m.getMatchDateTime() == null ? java.time.LocalDateTime.MIN
                : m.getMatchDateTime()));
        return out;
    }

    private static int nz(Integer v) {
        return v == null ? 0 : v;
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(100, v));
    }
}
