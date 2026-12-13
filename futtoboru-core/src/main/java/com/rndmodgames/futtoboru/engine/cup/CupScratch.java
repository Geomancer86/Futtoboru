package com.rndmodgames.futtoboru.engine.cup;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.messages.ResultsDigest;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.travel.Travel;
import com.rndmodgames.futtoboru.engine.travel.TravelRules;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-LINDEBT3 (D31, producer pick "Scratch unaffordable ties"): an AI committee whose books are bare
 * ({@link StartingTerms#booksBare}: last year's books carry no wage) and which cannot meet the fare of an away cup tie
 * (the journey {@link Travel#atKickOff} would book, against its cash and what is left of its overdraft facility)
 * scratches the tie: the other club goes through on a walkover. Period clubs did: Queen's Park withdrew from the FA Cup
 * rather than pay a second journey to London, and poor clubs scratched ties for the fare all through the qualifying
 * rounds. Before it Linfield, all amateur on bare books, went to England for three FA Cup ties in 1890-91 at £30-53 a
 * journey (the visitors take no share of a cup gate) and slid into debt season on season.
 *
 * <p>Decided on the morning of the match day, after the weather's call-offs. Home ties, neutral grounds, a continental
 * tie, a cup section and a charity cup are never scratched. The player's club is never scratched for him: when its own
 * committee could not meet the fare it writes to the secretary with the cost and the room left, and the tie is played.
 * A scratched tie is a line in the week's results digest (a letter when the player's club is in it).
 *
 * <p>FIX-SCRATCHPRO (producer, 8 Dec): only an amateur club or a club outside a league may scratch
 * ({@link #mayScratch}). A professional League club ({@link #professionalLeagueClub}: in a league, professionals
 * allowed for it on the day, and not an amateur club by stance) owes the League and its gate-sharing opponents its
 * fixtures and has the credit of its guarantors: it travels and the fare is booked at kick-off as any other, taking
 * it into its overdraft (past the facility the guarantors are called on, {@code Guarantors}). The debt shows on its
 * books. Derby County and Notts County travel to their FA Cup ties of February 1889; Linfield (in no league before
 * the Irish League of 1890) still scratches at Everton.
 */
public final class CupScratch {

    /** The player's club's letter: an opponent scratched, or a tie the other club gave up */
    public static final String MSG_SCRATCHED = "CUP_SCRATCHED";
    /** The player's club's letter: its committee cannot meet the fare of today's away tie */
    public static final String MSG_FARE_WARNING = "CUP_FARE_WARNING";

    /** A tie given up: the match, the club that scratched, the club through, the fare it could not meet (book money) */
    public record Scratch(Match match, Club scratched, Club through, BigDecimal fare) {
    }

    private CupScratch() {
    }

    /**
     * The morning of {@code today}: every away cup tie whose AI visitors cannot meet the fare on bare books is
     * scratched through {@code walkover} (the match recorded to the home club); the player's club gets its letters.
     *
     * @param walkover records the walkover (match, club through); true when it was recorded
     * @param letters  where the player's letters go (null: none)
     * @return the ties scratched today, in match id order
     */
    public static List<Scratch> daily(SaveGame game, LocalDate today, TravelRules rules,
            BiPredicate<Match, Club> walkover, Consumer<Message> letters) {
        List<Scratch> out = new ArrayList<>();
        if (game == null || today == null || rules == null || walkover == null || game.getAllClubs() == null) {
            return out;
        }
        for (Match match : todaysTies(game, today)) {
            Club home = game.getClubById(match.getHomeClubId());
            Club away = game.getClubById(match.getAwayClubId());
            if (home == null || away == null || !scratchable(game, match)) {
                continue;
            }
            BigDecimal fare = fare(rules, game, match, home, away);
            if (fare == null || !cannotMeet(away, fare, today)) {
                continue;
            }
            if (!Shortlists.isHuman(game, away) && !mayScratch(game, away, today)) {
                Log.info(Log.ENGINE_CUP, "CupScratch", away.getName() + " travels to " + home.getName() + " on " + today
                        + " on credit: fare " + fare + " against room " + room(away)
                        + " on bare books; a professional League club does not scratch");
                continue;
            }
            if (Shortlists.isHuman(game, away)) {
                if (letters != null) { // the secretary decides: the committee warns him of the cost
                    letters.accept(warning(match, home, away, fare));
                }
                continue;
            }
            if (!walkover.test(match, home)) {
                continue;
            }
            Scratch s = new Scratch(match, away, home, fare);
            out.add(s);
            Log.info(Log.ENGINE_CUP, "CupScratch", away.getName() + " scratched at " + home.getName() + " on " + today
                    + ": fare " + fare + " against room " + room(away) + " on bare books; " + whyMay(game, away, today));
            if (ResultsDigest.files(game, match)) {
                ResultsDigest.file(game, match, home, away);
            } else if (letters != null) {
                letters.accept(letter(match, home, away));
            }
        }
        return out;
    }

    /**
     * FIX-SCRATCHPRO: true when the club may scratch a tie for the fare: an amateur club or a club in no league. A
     * professional League club travels on credit instead.
     */
    public static boolean mayScratch(SaveGame game, Club club, LocalDate day) {
        return !professionalLeagueClub(game, club, day);
    }

    /**
     * FIX-SCRATCHPRO: a professional League club: it plays in a league, its governing body allows professionals on
     * the day ({@link Registrations#professionalsAllowed(SaveGame, Club, LocalDate)}) and it is not an amateur club.
     * An amateur club is one of the data's {@code amateur} wage band (the old boys' and southern amateurs) with no
     * professional on its books; a club that engages only amateurs for want of money is a professional club still.
     */
    public static boolean professionalLeagueClub(SaveGame game, Club club, LocalDate day) {
        return game != null && club != null && day != null && Leagues.of(game, club) != null
                && Registrations.professionalsAllowed(game, club, day) && !amateurClub(game, club, day);
    }

    /** FIX-SCRATCHPRO: why a club may scratch, for the engine log */
    static String whyMay(SaveGame game, Club club, LocalDate day) {
        if (Leagues.of(game, club) == null) {
            return "in no league";
        }
        return !Registrations.professionalsAllowed(game, club, day) ? "no professionals allowed" : "an amateur club";
    }

    /** FIX-SCRATCHPRO: an amateur club by stance: of the amateur band, with no man paid on its books */
    static boolean amateurClub(SaveGame game, Club club, LocalDate day) {
        return ContractBand.AMATEUR.equals(ContractManager.standingOf(game, club, ContractCalendar.seasonOf(club, day)))
                && !paysMen(club);
    }

    /** True when the club has an active engagement that is not amateur */
    static boolean paysMen(Club club) {
        if (club.getPlayerContracts() == null) {
            return false;
        }
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && !Boolean.FALSE.equals(c.getIsActive()) && !c.isAmateur()) {
                return true;
            }
        }
        return false;
    }

    /** True for a tie a club travels to and may scratch: a bracket cup tie on the home club's ground */
    static boolean scratchable(SaveGame game, Match m) {
        return m.getMatchType() != null && m.getMatchType() == Match.CUP_MATCH && m.getCompetitionEditionId() != null
                && Travel.awayTrip(m, NeutralVenues.isNeutral(m)) && !CupGroupStage.isSectionMatch(m)
                && !CharityCups.isCharityMatch(m) && !ContinentalCups.isContinentalTie(game, m);
    }

    /**
     * True when the club's books are bare ({@link StartingTerms#booksBare}) and the fare is more than its cash and
     * what is left of its overdraft facility.
     */
    public static boolean cannotMeet(Club club, BigDecimal fare, LocalDate day) {
        return club != null && fare != null && day != null
                && StartingTerms.booksBare(club, ContractCalendar.seasonOf(club, day), day)
                && fare.compareTo(room(club)) > 0;
    }

    /** The cash a club can spend: its balance and what is left of its overdraft facility (book money) */
    public static BigDecimal room(Club club) {
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        BigDecimal limit = club.getBudget() != null && club.getBudget().getFacilityLimit() != null
                ? club.getBudget().getFacilityLimit() : BigDecimal.ZERO;
        return balance.add(limit);
    }

    /** What the away side's journey would cost, in its book money: the plan and cost {@link Travel#atKickOff} books */
    public static BigDecimal fare(TravelRules rules, SaveGame game, Match match, Club home, Club away) {
        if (match.getMatchDateTime() == null) {
            return null;
        }
        String from = away.getStadium() != null ? away.getStadium().getDataId() : null;
        String to = home.getStadium() != null ? home.getStadium().getDataId() : null;
        int season = SeasonWindow.yearOf(match.getMatchDateTime(), java.time.Month.JULY);
        Travel.Journey j = Travel.journey(rules, from, to, season);
        Travel.Option o = Travel.option(rules, j, Travel.planFor(rules, match, away, j));
        double mul = com.rndmodgames.futtoboru.engine.career.CareerLanguages.tourFactor(game, away, home);
        int pence = mul != 1.0 ? (int) Math.round(o.costPence() * mul) : o.costPence();
        return BookMoney.toBooks(away, Shortlists.pounds(pence));
    }

    /** The day's unplayed cup ties with both clubs known, each once, in id order */
    static List<Match> todaysTies(SaveGame game, LocalDate today) {
        Map<Long, Match> found = new LinkedHashMap<>();
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getScheduledMatches() == null) {
                continue;
            }
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m.getId() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                        && m.getMatchType() != null && m.getMatchType() == Match.CUP_MATCH
                        && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(today)
                        && m.getHomeClubId() != null && m.getAwayClubId() != null) {
                    found.putIfAbsent(m.getId(), m);
                }
            }
        }
        List<Match> list = new ArrayList<>(found.values());
        list.sort(Comparator.comparing(Match::getId));
        return list;
    }

    /** The digest's line for a scratched tie */
    public static String line(String competition, Club home, Club away) {
        return LanguageModLoader.format("lindebt3_scratch_line", competition, name(away), name(home));
    }

    static Message letter(Match match, Club home, Club away) {
        Message m = message(MSG_SCRATCHED);
        m.setTitle(LanguageModLoader.format("lindebt3_scratch_title", name(away), name(home)));
        LetterTokens.set(m, LanguageModLoader.format("lindebt3_scratch_body", LetterTokens.club(away),
                LetterTokens.club(home)));
        return m;
    }

    static Message warning(Match match, Club home, Club away, BigDecimal fare) {
        Message m = message(MSG_FARE_WARNING);
        m.setPriority(MessagePriority.URGENT);
        m.setTitle(LanguageModLoader.format("lindebt3_fare_title", name(home)));
        LetterTokens.set(m, LanguageModLoader.format("lindebt3_fare_body", LetterTokens.club(home),
                BookMoney.text(away, fare), BookMoney.text(away, room(away).max(BigDecimal.ZERO))));
        return m;
    }

    private static Message message(String type) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    private static String name(Club c) {
        return c != null && c.getName() != null ? c.getName() : "";
    }
}
