package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * GATE-01: the price at the gate. One function for every club (D31): the admission is the club's own choice for the
 * kind of match when it has made one, else its standing's data price ({@code economy.json}). The steps a club may
 * choose are sourced (2d, 3d, 4d, 6d: Burnley 4d, Bolton 3d and 6d, 2d at a fenced small ground).
 *
 * <p>How the crowd answers a price is a placeholder (D30), built so that no step wins everywhere: the crowd has a
 * fair price, the data price scaled by how much the fixture draws (the two clubs' points a match, a Cup tie a little
 * more). Below it the sale grows slowly (a cheap ground is not emptier but is not fuller by much), above it the
 * sale falls fast. At the data price the answer is exactly 1, so a club that never chooses moves no number.
 */
public final class GatePrice {

    /** How fast the sale grows as the price falls below the fair price (placeholder, D30). */
    static final double CHEAP_GAIN = 0.6;
    /** How fast the sale falls as the price rises above the fair price: x to the minus this (placeholder, D30). */
    static final double DEAR_LOSS = 2.0;
    /** The fixture's pull when a club has played too few matches to judge (average side). */
    static final double NEUTRAL_PULL = 1.0;
    static final int MIN_PLAYED = 3;
    /** A Cup tie draws more than its two clubs' form says (placeholder). */
    static final double CUP_PULL = 0.25;
    /** RIV-01: a derby (two clubs listing each other as rivals) sells this much more a day (placeholder, D30). */
    public static final double DERBY_CROWD = 1.3;

    private GatePrice() {
    }

    /** The admission in pence the club charges for {@code matchType}: its choice, else the data price. */
    public static double pence(Club club, ClubEconomy economy, Integer matchType) {
        AdmissionChoice choice = club != null ? club.getAdmissionChoice() : null;
        Integer chosen = choice != null ? choice.get(matchType) : null;
        return chosen != null ? chosen : economy.admissionPence(matchType);
    }

    /** GATE-02: the price one step dearer than the club's own for {@code matchType} (the same at the top step). */
    public static double occasionPence(Club club, ClubEconomy economy, Integer matchType) {
        double now = pence(club, economy, matchType);
        for (double s : economy.getAdmissionSteps()) {
            if (s > now) {
                return s;
            }
        }
        return now;
    }

    /** GATE-02: a Cup tie or a holiday (Christmas, New Year, Good Friday, Easter Monday) charges a step dearer, for every club. */
    public static boolean isOccasion(Match match) {
        if (match == null) {
            return false;
        }
        if (match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH) {
            return true;
        }
        if (com.rndmodgames.futtoboru.engine.season.SplitYear.NAC.equals(match.getBracketPath())) {
            return true; // FIX-ARGMONEY (BIG67-04): the national stage of a split year is a league match that draws like a Cup tie
        }
        return match.getMatchDateTime() != null && Holidays.isHoliday(match.getMatchDateTime().toLocalDate());
    }

    /**
     * GATE-02: the admission in pence charged at the gate of {@code match}: the club's price, a step dearer on an
     * occasion. The crowd's answer ({@link #crowd(SaveGame, Club, Match, ClubEconomy)}) reads the club's own price:
     * the big day's crowd carries the step (placeholder, D30).
     */
    public static double matchPence(Club club, ClubEconomy economy, Match match) {
        return isOccasion(match) && occasionStep(club) ? occasionPence(club, economy, match.getMatchType())
                : pence(club, economy, match.getMatchType());
    }

    /**
     * FIX-ECORATE: the admission in engine pounds the home club charges at the gate of {@code match} on {@code day},
     * the one price the sale ({@code MatchScheduler.ticketPrice}) and the forecast ({@link GateBook#forecast}) share:
     * {@link #tablePounds}, times the exhibition factor (E-05) and a carried admission motion (PRESS-01).
     */
    public static BigDecimal salePounds(Club club, ClubEconomy economy, Match match, LocalDate day) {
        BigDecimal price = tablePounds(club, economy, match, day)
                .multiply(BigDecimal.valueOf(ExhibitionGate.admissionFactorOf(match))); // E-05
        if (club != null && club.getCommittee() != null && club.getCommittee().getAdmissionPercent() != 100) {
            // PRESS-01: a carried admission-price motion
            price = price.multiply(BigDecimal.valueOf(club.getCommittee().getAdmissionPercent()))
                    .divide(BigDecimal.valueOf(100), 6, java.math.RoundingMode.HALF_UP);
        }
        return price;
    }

    /**
     * ENG65MB-04: {@link #salePounds(Club, ClubEconomy, Match, LocalDate)} at a ground that is nobody's own (a neutral
     * venue, a continental tie): the drawn "home" club's own ladder set the price, so a semi-final of two small clubs
     * sold at a Fourth Division price in a big stadium. The gate there is the dearer of the two clubs' prices (each as
     * its own ground would charge, the same rule for every club). Any other match: the home club's price alone.
     */
    public static BigDecimal salePounds(SaveGame game, Club seller, ClubEconomy economy, Match match, LocalDate day) {
        BigDecimal price = continentalFloor(seller, economy, match, day, salePounds(seller, economy, match, day));
        if (game == null || match == null || (match.getVenue() == null && !match.isContinental())
                || match.getAwayClubId() == null) {
            return price;
        }
        Club away = game.getClubById(match.getAwayClubId());
        if (away == null || away == seller) {
            return price;
        }
        ClubEconomy theirs = ClubEconomies.of(game, away, day);
        if (theirs == null) {
            return price;
        }
        return price.max(continentalFloor(away, theirs, match, day, salePounds(away, theirs, match, day)));
    }

    /**
     * ENG65MC-03 (D31): a continental tie never sells below the club's own League price: the ties booked 0.153 a head
     * against the League's 0.207 though their sale volume was covered, the price of a "cup" step on a low ladder
     * sitting under the dated League table. {@code price} for any other match.
     */
    private static BigDecimal continentalFloor(Club club, ClubEconomy economy, Match match, LocalDate day, BigDecimal price) {
        if (match == null || !match.isContinental() || economy == null) {
            return price;
        }
        BigDecimal league = kindTablePounds(club, economy, Match.LEAGUE_MATCH, false, day);
        if (league == null) {
            league = ClubEconomy.pounds(pence(club, economy, Match.LEAGUE_MATCH));
        }
        return price.max(league);
    }

    /**
     * The club's admission for {@code match} in engine pounds on {@code day} ({@link #matchPence}). ECO-08
     * (ECONOMY_1965 §4.1): admission is football rule/market money, not a price index, so it takes no inflation
     * factor. ECO-12: from 1946 the country's dated admission table sets the League price; the club's own step, the
     * kind of match and the occasion step keep their ratio to the League data price.
     */
    public static BigDecimal tablePounds(Club club, ClubEconomy economy, Match match, LocalDate day) {
        double pence = matchPence(club, economy, match);
        BigDecimal table = onTable(club, economy, pence, day);
        return table != null ? table : ClubEconomy.pounds(pence);
    }

    /**
     * FIX-ECORATE: the price panel's admission for {@code matchType} (a step dearer with {@code occasion}) in engine
     * pounds from the country's dated table on {@code day}; null when no table applies (before 1946: the panel shows
     * the club's pence step as it always did).
     */
    public static BigDecimal kindTablePounds(Club club, ClubEconomy economy, Integer matchType, boolean occasion,
            LocalDate day) {
        return onTable(club, economy, occasion ? occasionPence(club, economy, matchType)
                : pence(club, economy, matchType), day);
    }

    /**
     * FIX-GATE65: the one rule for what a home crowd pays from 1946, the same for every club. The price is the club's
     * own step on its season's ladder ({@code economy.json}: {@code pence}, relative to the standing's League price),
     * and never below the League's dated minimum ({@code admission.json}). The standing's League price is anchored at
     * the dearer of the table's minimum and its own ladder price ({@link #leagueAnchor}), so a ladder in the season's
     * real money (1965-66: 4s) is paid as it is, while a carried-over cheap ladder is priced by the table; the other
     * steps keep their ratio to it. Null without a table (before 1946: the club's pence, untouched).
     */
    private static BigDecimal onTable(Club club, ClubEconomy economy, double pence, LocalDate day) {
        BigDecimal table = AdmissionTables.leaguePounds(club, day);
        double base = table == null || economy == null ? 0 : economy.admissionPence(Match.LEAGUE_MATCH);
        if (table == null || base <= 0) {
            return null;
        }
        BigDecimal anchor = leagueAnchor(table, base);
        BigDecimal price = pence == base ? anchor
                : anchor.multiply(BigDecimal.valueOf(pence / base)).setScale(6, java.math.RoundingMode.HALF_UP);
        return price.max(table);
    }

    /** FIX-GATE65: the standing's League price in engine pounds: the dearer of the table's minimum and its ladder price */
    private static BigDecimal leagueAnchor(BigDecimal table, double basePence) {
        return table.max(ClubEconomy.pounds(basePence).setScale(6, java.math.RoundingMode.HALF_UP));
    }

    /**
     * FIX-GATE65: the League admission in pence the club's {@code matchType}-independent League price comes to on
     * {@code day} (what estimates of a season's gates read): the same price the gate charges, never the raw ladder.
     */
    public static double leaguePence(Club club, ClubEconomy economy, LocalDate day) {
        BigDecimal pounds = onTable(club, economy, pence(club, economy, Match.LEAGUE_MATCH), day);
        return pounds != null ? pounds.doubleValue() * 240.0 : economy.getLeagueAdmissionPence();
    }

    /** GATE-02: does the club charge a step dearer on a Cup tie or holiday? Yes by default (every AI club). */
    public static boolean occasionStep(Club club) {
        AdmissionChoice choice = club != null ? club.getAdmissionChoice() : null;
        return choice == null || choice.isOccasionStep();
    }

    /** GATE-02: the player's choice: the holiday and Cup step on or off. */
    public static void setOccasionStep(Club club, boolean on) {
        if (club == null) {
            return;
        }
        if (club.getAdmissionChoice() == null) {
            club.setAdmissionChoice(new AdmissionChoice());
        }
        club.getAdmissionChoice().setOccasionStep(on);
    }

    /** The admission in pounds the club charges for {@code matchType} on {@code day}. */
    public static BigDecimal admission(SaveGame game, Club club, Integer matchType, LocalDate day) {
        ClubEconomy economy = ClubEconomies.of(game, club, day);
        return ClubEconomy.pounds(pence(club, economy, matchType));
    }

    /** What a fixture draws, 0 (two clubs without a point) to 2 (two clubs winning everything); neutral when unknown. */
    public static double pull(SaveGame game, Club home, Long awayClubId, Integer matchType) {
        double home1 = pointsAMatch(home);
        Club away = game != null && awayClubId != null ? game.getClubById(awayClubId) : null;
        double away1 = pointsAMatch(away);
        double pull = (home1 + away1) / 2;
        if (matchType != null && matchType == Match.CUP_MATCH) {
            pull += CUP_PULL;
        }
        return Math.max(0, Math.min(2, pull));
    }

    public static double pointsAMatch(Club club) {
        if (club == null || club.getMatchesPlayed() == null || club.getMatchesPlayed() < MIN_PLAYED
                || club.getPoints() == null) {
            return NEUTRAL_PULL;
        }
        return (double) club.getPoints() / club.getMatchesPlayed();
    }

    /** The price the crowd calls fair for a fixture of that pull, in pence. */
    public static double fairPence(ClubEconomy economy, Integer matchType, double pull) {
        return economy.admissionPence(matchType) * (0.5 + 0.5 * pull);
    }

    private static double answer(double x) {
        return x < 1 ? 1 + CHEAP_GAIN * (1 - x) : Math.pow(x, -DEAR_LOSS);
    }

    /**
     * The crowd's answer to {@code pence}: the factor on the tickets sold a day, 1 at the data price (the numbers
     * the game had before GATE-01), above 1 for a cheaper gate (less than the price falls), below 1 for a dearer one.
     */
    public static double crowd(ClubEconomy economy, Integer matchType, double pull, double pence) {
        double data = economy.admissionPence(matchType);
        if (pence == data || data <= 0 || pence <= 0) {
            return 1.0;
        }
        double fair = fairPence(economy, matchType, pull);
        return answer(pence / fair) / answer(data / fair);
    }

    /** {@link #crowd(ClubEconomy, Integer, double, double)} for the price {@code club} charges for {@code match}. */
    public static double crowd(SaveGame game, Club home, Match match, ClubEconomy economy) {
        double pence = pence(home, economy, match.getMatchType());
        double pull = pull(game, home, match.getAwayClubId(), match.getMatchType());
        double derby = com.rndmodgames.futtoboru.engine.fans.Derbies.isDerby(game, match) ? DERBY_CROWD : 1.0;
        return derby * com.rndmodgames.futtoboru.engine.club.ClubStature.gateFactor(home) // D60 P6: stature on
                * com.rndmodgames.futtoboru.engine.grounds.GroundWorks.crowdFactor(home) // GRD-01b: the works built
                * com.rndmodgames.futtoboru.engine.grounds.GroundMoves.crowd(home, match.getMatchDateTime()) // GRD-03b: a new ground
                * crowd(economy, match.getMatchType(), pull, pence);
    }

    /** The choosable steps in pence, ascending. */
    public static double[] steps(SaveGame game, Club club, LocalDate day) {
        return ClubEconomies.of(game, club, day).getAdmissionSteps();
    }

    /**
     * Moves the club's admission for {@code matchType} one step dearer ({@code direction > 0}) or cheaper, to the
     * nearest step beyond the current price; stays at the end of the list. This is the one place a choice is made.
     *
     * @return the pence now charged
     */
    public static double step(SaveGame game, Club club, Integer matchType, int direction, LocalDate day) {
        ClubEconomy economy = ClubEconomies.of(game, club, day);
        double now = pence(club, economy, matchType);
        double[] steps = economy.getAdmissionSteps();
        double next = now;
        if (direction > 0) {
            for (double s : steps) {
                if (s > now) {
                    next = s;
                    break;
                }
            }
        } else {
            for (int i = steps.length - 1; i >= 0; i--) {
                if (steps[i] < now) {
                    next = steps[i];
                    break;
                }
            }
        }
        if (next != now) {
            if (club.getAdmissionChoice() == null) {
                club.setAdmissionChoice(new AdmissionChoice());
            }
            club.getAdmissionChoice().set(matchType, (int) Math.round(next));
        }
        return next;
    }
}
