package com.rndmodgames.futtoboru.tables.person;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Person;

/**
 * PT-D02: the numbers of the Personal details page, read from the save and null-safe (an old save may lack any
 * optional field). Pure: no widgets, no texts.
 */
public final class ManagerDetailsData {

    /** STARS-01 (D46, placeholder D30): the cuts of a reputation's five words (0..100) */
    static final double[] REPUTATION_CUTS = { 20, 40, 60, 80 };
    /**
     * STARS-01 (D46): the cuts of the committee's confidence as stars, at its words' thresholds
     * ({@code Committee.confidenceKey}); "at the end of its patience" and "displeased" both under 35, one star.
     */
    static final double[] CONFIDENCE_CUTS = { 35, 50, 65, 80 };

    /** @return the bundle key of a reputation's word ({@code pd_reputation_1} unknown .. {@code _5} famous) */
    public static String reputationKey(int reputation) {
        return "pd_reputation_" + com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.band(reputation,
                REPUTATION_CUTS);
    }

    /** SUCC-08 (D46): the tier word of the crowd's regard for the man at his club ({@code fan_tier_0..5}) */
    public static String fanStandingWord(int tier) {
        return com.rndmodgames.localization.LanguageModLoader.getValue(
                com.rndmodgames.futtoboru.history.HistoryFacts.tierKey(tier));
    }

    /** SUCC-08 (D46): the crowd's tier as whole stars everyone sees alike (0 = no opinion) */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating fanStandingStars(int tier) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(tier);
    }

    /**
     * SUCC-08: the why line of his standing at a club: his honours, derbies and years there, or null when he has no
     * record at that club.
     */
    public static String fanStandingWhy(Person p, Long clubId) {
        com.rndmodgames.futtoboru.data.ManagerFans f = p == null ? null : p.managerFansAt(clubId);
        if (f == null) {
            return null;
        }
        return com.rndmodgames.localization.LanguageModLoader.format("fans_why_manager", f.getHonours(),
                f.getDerbyWins(), f.getDerbyLosses(), f.getYears());
    }

    /** @return a reputation as exact stars: the football world knows a name the same way */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating reputationStars(int reputation) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(reputation, REPUTATION_CUTS);
    }

    /** CAREER-02 (placeholder D30): the doubt, in attribute points, of the man himself hearing his name; others hear less */
    public static final double SELF_SPREAD = 1.0;
    public static final double OTHER_SPREAD = 2.0;

    /**
     * CAREER-02 (D46): a name as stars by hearsay: the spread follows the observer, who hears of it from others and
     * is never sure of the exact standing ({@code spread} 0 = exact).
     */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating reputationStars(int reputation,
            double spread) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.around(reputation, REPUTATION_CUTS, spread);
    }

    /** CAREER-02: the last {@code max} lines of why his name moved, newest first */
    public static List<com.rndmodgames.futtoboru.engine.jobs.FameLog.Entry> fameWhy(Person person, int max) {
        List<com.rndmodgames.futtoboru.engine.jobs.FameLog.Entry> all =
                com.rndmodgames.futtoboru.engine.jobs.FameLog.entries(person);
        List<com.rndmodgames.futtoboru.engine.jobs.FameLog.Entry> out = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0 && out.size() < max; i--) {
            out.add(all.get(i));
        }
        return out;
    }

    private static String fameWhyWord(String reason) {
        String key;
        switch (reason) {
            case "finish_met" -> key = "fame_why_finish_met";
            case "finish_missed" -> key = "fame_why_finish_missed";
            case "title" -> key = "fame_why_title";
            case "cup_met" -> key = "fame_why_cup_met";
            case "cup_missed" -> key = "fame_why_cup_missed";
            case "books_met" -> key = "fame_why_books_met";
            case "books_missed" -> key = "fame_why_books_missed";
            case "steady" -> key = "fame_why_steady";
            case "dismissed" -> key = "fame_why_dismissed";
            case "reelected" -> key = "fame_why_reelected";
            case "idle" -> key = "fame_why_idle";
            case "history" -> key = "fame_why_history";
            default -> {
                return null;
            }
        }
        return com.rndmodgames.localization.LanguageModLoader.getValue(key);
    }

    /** CAREER-02: one why line in words (never a number): "1889-90: your name stood higher: a place at or above..." */
    public static String fameWhyLine(com.rndmodgames.futtoboru.engine.jobs.FameLog.Entry e) {
        StringBuilder reasons = new StringBuilder();
        for (String r : e.reasons()) {
            String word = fameWhyWord(r);
            if (word != null) {
                reasons.append(reasons.length() == 0 ? "" : "; ").append(word);
            }
        }
        String key = e.change() > 0 ? "fame_why_line_up" : e.change() < 0 ? "fame_why_line_down" : "fame_why_line_same";
        return com.rndmodgames.localization.LanguageModLoader.format(key,
                com.rndmodgames.futtoboru.data.Season.label(e.year()), reasons.toString());
    }

    /** @return the committee's confidence as exact stars: the secretary hears it from them in so many words */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating confidenceStars(int confidence) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(confidence, CONFIDENCE_CUTS);
    }

    /** one past season of the club's league: the edition name, the club's place (0 = not in the table) and points */
    public record Season(String name, int position, int points, boolean champion) {
    }

    public final Person person;
    public final Club club;
    public final long age;
    public final int reputation;
    /** 1-based league place of the club now, 0 when it has no league table */
    public final int leaguePosition;
    public final int leagueSize;
    public final int played;
    public final int won;
    public final int drawn;
    public final int lost;
    public final int goalsFor;
    public final int goalsAgainst;
    public final int points;
    /** the committee's confidence 0..100, -1 when there is no committee */
    public final int confidence;
    public final int warnings;
    public final Integer targetPosition;
    public final String standing;
    public final Integer wageBandPence;
    public final LocalDateTime inPostSince;
    public final List<Season> seasons;
    public final int titles;

    /** QOL2-U3: the club's league, resolved the way the committee and the Home table do (null when in none) */
    public final League league;

    private ManagerDetailsData(Person person, Club club, LocalDateTime today, League resolved) {
        this.person = person;
        this.club = club;
        this.age = PersonDisplay.age(person, today);
        this.reputation = person == null || person.getReputation() == null ? 50 : person.getReputation();
        this.played = n(club == null ? null : club.getMatchesPlayed());
        this.won = n(club == null ? null : club.getMatchesWon());
        this.drawn = n(club == null ? null : club.getMatchesDrawn());
        this.lost = n(club == null ? null : club.getMatchesLost());
        this.goalsFor = n(club == null ? null : club.getGoalsScored());
        this.goalsAgainst = n(club == null ? null : club.getGoalsConceded());
        this.points = n(club == null ? null : club.getPoints());
        League league = resolved != null ? resolved : club == null ? null : club.getCurrentLeague();
        this.league = league;
        List<Club> table = standings(league, club);
        this.leagueSize = table.size();
        this.leaguePosition = club == null ? 0 : table.indexOf(club) + 1;
        ClubCommittee committee = club == null ? null : club.getCommittee();
        this.confidence = committee == null ? -1 : committee.getConfidence();
        this.warnings = committee == null ? 0 : committee.getWarnings();
        this.targetPosition = committee == null ? null : committee.getTargetPosition();
        this.standing = committee == null ? null : committee.getStanding();
        this.wageBandPence = committee == null ? null : committee.getWageBandPence();
        this.inPostSince = committee == null ? null : committee.getSecretarySince();
        this.seasons = seasons(league, club);
        int champs = 0;
        for (Season s : seasons) {
            if (s.champion()) {
                champs++;
            }
        }
        this.titles = champs;
    }

    /** @param club the manager's club, null when he has none; @param today the game date, null allowed */
    public static ManagerDetailsData of(Person person, Club club, LocalDateTime today) {
        return new ManagerDetailsData(person, club, today, null);
    }

    /** QOL2-U3: as {@link #of(Person, Club, LocalDateTime)}, the league found through the game when the club names none */
    public static ManagerDetailsData of(com.rndmodgames.futtoboru.system.SaveGame game, Person person, Club club,
            LocalDateTime today) {
        return new ManagerDetailsData(person, club, today,
                game == null || club == null ? null
                        : com.rndmodgames.futtoboru.engine.committee.CommitteeManager.leagueOf(game, club));
    }

    public boolean hasClub() {
        return club != null;
    }

    private static int n(Integer value) {
        return value == null ? 0 : value;
    }

    /** the league's clubs in table order: points, goal difference, goals for (the club included even if not listed) */
    static List<Club> standings(League league, Club club) {
        List<Club> list = new ArrayList<>();
        if (club == null) {
            return list;
        }
        if (league != null && league.getLeagueClubs() != null) {
            list.addAll(league.getLeagueClubs());
        }
        if (!list.contains(club)) {
            list.add(club);
        }
        list.sort(Comparator.<Club>comparingInt(c -> -n(c.getPoints()))
                .thenComparingInt(c -> -(n(c.getGoalsScored()) - n(c.getGoalsConceded())))
                .thenComparingInt(c -> -n(c.getGoalsScored())));
        return list;
    }

    private static List<Season> seasons(League league, Club club) {
        List<Season> out = new ArrayList<>();
        if (league == null || club == null || club.getId() == null || league.getEditions() == null) {
            return out;
        }
        for (CompetitionEdition edition : league.getEditions()) {
            if (edition == null || edition.getFinalStandings() == null) {
                continue;
            }
            for (LeagueStandingRow row : edition.getFinalStandings()) {
                if (row != null && club.getId().equals(row.getClubId())) {
                    out.add(new Season(edition.getName() == null ? "" : edition.getName(), n(row.getPosition()),
                            n(row.getPoints()), club.getId().equals(edition.getChampionsId())));
                    break;
                }
            }
        }
        return out;
    }
}
