package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FC-01c: the gate book. A forecast of what a fixture should bring at the gate, fixed when the fixture is agreed
 * ({@link #fix}, kept on {@link Match#getExpectedGate()} and never changed after), and the read-out of the book:
 * for each friendly the expected gate, what was taken, what the visitors were paid and the net (G-13); QOL-13: and
 * every League and Cup gate the club took at its own ground, so the book can be filtered by competition.
 * The forecast reads the existing gate model of {@code MatchScheduler.checkClubSheduledMatches}: the home club sells
 * tickets on the days up to the match ({@link #SELLING_DAYS}), between a minimum and a maximum a day, at the
 * standing's admission, never more than the crowd a friendly draws. AI clubs keep the same book (D31): the page is
 * made for any club. Reads only.
 */
public final class GateBook {

    /** The home club sells tickets from seven days before the match: eight selling days with the day itself. */
    public static final int SELLING_DAYS = 8;
    /** The most rows the card lists (after its sort and filter, QOL-13). */
    public static final int MAX_ROWS = 12;

    private GateBook() {
    }

    /**
     * One line of the book. {@code taken}, {@code visitors} and {@code net} are null until the match is played.
     * QOL-13: {@code matchType} ({@link Match#FRIENDLY_MATCH}, league or cup) and the competition's id (null for a
     * friendly).
     */
    public record Row(Long matchId, LocalDateTime date, String opponent, boolean home, ExpectedGate expected,
            BigDecimal taken, BigDecimal visitors, BigDecimal net, BigDecimal charged, int matchType,
            Long competitionId, String galaKind, BigDecimal galaCost, BigDecimal galaBonus) {

        public boolean gala() {
            return galaKind != null;
        }

        public boolean played() {
            return net != null;
        }

        public boolean friendly() {
            return matchType == Match.FRIENDLY_MATCH;
        }

        /** QOL-13: what came in once played, else the middle of the expected gate; zero without either. */
        public BigDecimal gate() {
            if (played()) {
                return home && taken != null ? taken : net;
            }
            if (expected != null && expected.getLow() != null && expected.getHigh() != null) {
                return expected.getLow().add(expected.getHigh()).divide(BigDecimal.valueOf(2), 2,
                        java.math.RoundingMode.HALF_UP);
            }
            return BigDecimal.ZERO;
        }
    }

    /** The book of one club. */
    public record Page(List<Row> rows) {
    }

    /**
     * The gate the home club can expect from {@code match}, from the day {@code today}: the tickets it can sell on
     * the days left, between the model's minimum and maximum a day, times the admission. Null for a match without
     * clubs, date or ground.
     */
    public static ExpectedGate forecast(SaveGame game, Match match, LocalDate today) {
        if (game == null || match == null || match.getMatchDateTime() == null || match.getHomeClubId() == null) {
            return null;
        }
        Club home = game.getClubById(match.getHomeClubId());
        Stadium ground = home != null ? home.getStadium() : null;
        if (ground == null || ground.getCapacity() == null) {
            return null;
        }
        LocalDate day = match.getMatchDateTime().toLocalDate();
        ClubEconomy economy = ClubEconomies.of(game, home, day);
        boolean friendly = FriendlyArranger.isFriendly(match);
        int capacity = ground.getCapacity();
        int ceiling = capacity;
        // the sale a day: the model's share of the ground, a friendly's own share, the crowd's answer to the price (GATE-01)
        double share = (friendly ? economy.getFriendlyCrowd() * FriendlyDraw.factor(game, match) : 1.0) * GatePrice.crowd(game, home, match, economy)
                * ExhibitionGate.crowdFactorOf(game, match, false) // E-05: the curiosity of a night under the lamps
                * LeagueGate.crowdFactor(game, match) // ALL-01e: an Alliance match draws its league's share
                * com.rndmodgames.futtoboru.engine.grounds.KickOffLight.crowdFactor(match); // POL-KICKOFF-LIGHT
        int maxPerDay = (int) ((capacity / 7) * share);
        int minPerDay = Math.max((int) ((friendly ? 5 : 20) * share), 1);
        if (friendly && economy.getFriendlyCrowdMax() > 0) {
            ceiling = Math.min(ceiling, economy.getFriendlyCrowdMax());
        }
        int leagueAverage = friendly ? FriendlyDraw.cap(game, match) : 0; // FIX-L4-MISC: never above the League's average
        if (leagueAverage > 0) {
            ceiling = Math.min(ceiling, leagueAverage);
        }
        maxPerDay = Math.max(1, Math.min(maxPerDay, ceiling));
        minPerDay = Math.min(Math.max(minPerDay, 1), maxPerDay);
        long until = Math.max(0, ChronoUnit.DAYS.between(today != null ? today : day, day));
        int days = (int) Math.min(SELLING_DAYS, until + 1);
        // FIX-ECORATE: the very price the sale charges (ECO-12's table from 1946, E-05, PRESS-01)
        BigDecimal admission = GatePrice.salePounds(game, home, economy, match, day);
        // GATE-02: the season-ticket holders pass a League gate free, so that many fewer pay on the days left
        int holders = SeasonTickets.holdersAt(home, match);
        int free = holders <= 0 ? 0 : (int) Math.round((double) holders * days / SELLING_DAYS);
        int least = Math.max(0, Math.min(ceiling, days * minPerDay) - free);
        int most = Math.max(0, Math.min(ceiling, days * maxPerDay) - free);
        // ENGREV-17: what is booked is what is counted: the gatemen's expected loss comes off the forecast (GRD-02)
        return new ExpectedGate(counted(home, match, pounds(admission, least), least),
                counted(home, match, pounds(admission, most), most));
    }

    /** {@code paid} less the share the club's gatemen are expected to lose at a crowd of {@code crowd} (own ground only) */
    public static BigDecimal counted(Club home, Match match, BigDecimal paid, int crowd) {
        if (match.getVenue() != null || paid.signum() <= 0) {
            return paid;
        }
        double lost = com.rndmodgames.futtoboru.engine.grounds.GateLeakage.expectedShare(home, crowd);
        return paid.subtract(paid.multiply(BigDecimal.valueOf(lost))).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private static BigDecimal pounds(BigDecimal admission, int tickets) {
        return admission.multiply(BigDecimal.valueOf(tickets)).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * Fixes the forecast on {@code match} once, at agreement; a match that has one keeps it.
     *
     * @return the forecast kept on the match, or null when none can be made
     */
    public static ExpectedGate fix(SaveGame game, Match match) {
        if (match == null) {
            return null;
        }
        if (match.getExpectedGate() == null) {
            LocalDate today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
            match.setExpectedGate(forecast(game, match, today));
        }
        return match.getExpectedGate();
    }

    /** "Expected gate £30.00 to £45.00", from the language bundle; empty without a forecast. */
    public static String describe(ExpectedGate gate) {
        if (gate == null) {
            return "";
        }
        return LanguageModLoader.format("gate_book_expected", Money.format(gate.getLow()), Money.format(gate.getHigh()));
    }

    /** GALA-01: "Gala: athletic sports. Cost £50.00; the bonus brought £12.00 at the gate", from the language bundle. */
    public static String galaLine(Row row) {
        com.rndmodgames.futtoboru.system.data.GameData data = com.rndmodgames.futtoboru.system.DatabaseLoader
                .getInstance().getGameData();
        var kind = data != null ? data.galas().kind(row.galaKind()) : null;
        String name = kind != null ? kind.name() : row.galaKind();
        String cost = row.galaCost() != null ? Money.format(row.galaCost()) : "-";
        return row.galaBonus() != null
                ? LanguageModLoader.format("gate_book_gala_played", name, cost, Money.format(row.galaBonus()))
                : LanguageModLoader.format("gate_book_gala", name, cost);
    }

    /** The sentence the offer letter adds to its body (a space first), or empty without a forecast. */
    public static String expectedLine(Match match) {
        String text = match != null ? describe(match.getExpectedGate()) : "";
        return text.isEmpty() ? "" : " " + text + ".";
    }

    /** What a friendly of the home club on {@code day} should bring, for the arrange panel (nothing is stored). */
    public static ExpectedGate forecastFriendly(SaveGame game, Club home, LocalDate day) {
        return forecastFriendly(game, home, day, null);
    }

    /** POL-KICKOFF-LIGHT: the same at the kick-off the secretary picked (null: the usual one). */
    public static ExpectedGate forecastFriendly(SaveGame game, Club home, LocalDate day, java.time.LocalTime kickOff) {
        if (game == null || home == null || day == null) {
            return null;
        }
        Match probe = new Match();
        probe.setMatchType(Match.FRIENDLY_MATCH);
        probe.setHomeClubId(home.getId());
        probe.setMatchDateTime(kickOff != null ? day.atTime(kickOff) : day.atTime(FriendlyArranger.KICK_OFF_HOUR, 0));
        return forecast(game, probe, game.getGameDate() != null ? game.getGameDate().toLocalDate() : null);
    }

    /** E-05: the same forecast for a night under the lamps at the ground of {@code home} on {@code day} (evening, x gate, x admission). */
    public static ExpectedGate forecastExhibition(SaveGame game, Club home, LocalDate day,
            com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Kind kind) {
        if (game == null || home == null || day == null || kind == null) {
            return null;
        }
        Match probe = new Match();
        probe.setMatchType(Match.FRIENDLY_MATCH);
        probe.setHomeClubId(home.getId());
        probe.setMatchDateTime(day.atTime(19, 30));
        probe.setExhibition(new com.rndmodgames.futtoboru.data.ExhibitionPlan(kind.id(), kind.lampCount(),
                kind.hireShillings()));
        return forecast(game, probe, game.getGameDate() != null ? game.getGameDate().toLocalDate() : null);
    }

    /** GALA-01: the same forecast for a gala (the kind's gate bonus in the crowd) at the ground of {@code home} on {@code day}. */
    public static ExpectedGate forecastGala(SaveGame game, Club home, LocalDate day,
            com.rndmodgames.futtoboru.engine.temporal.GalaKinds.Kind kind) {
        if (game == null || home == null || day == null || kind == null) {
            return null;
        }
        Match probe = new Match();
        probe.setMatchType(Match.FRIENDLY_MATCH);
        probe.setHomeClubId(home.getId());
        probe.setMatchDateTime(day.atTime(FriendlyArranger.KICK_OFF_HOUR, 0));
        probe.setGalaKind(kind.id());
        return forecast(game, probe, game.getGameDate() != null ? game.getGameDate().toLocalDate() : null);
    }

    /** GALA-01: what the gala cost the home club in pounds (engine pounds), null for no gala or the visitors' book. */
    private static BigDecimal galaCostOf(Match m, boolean home) {
        if (m.getGalaKind() == null || !home || m.getGalaCostShillings() == null) {
            return null;
        }
        return BigDecimal.valueOf(m.getGalaCostShillings()).divide(BigDecimal.valueOf(20), 2,
                java.math.RoundingMode.HALF_UP);
    }

    /**
     * GATE-01: what a full week of sale should bring for a home match of {@code matchType} at the price the club
     * charges now, for the price panel beside each step. The next home match of that kind names the opponent (the
     * fixture's pull); without one the fixture is an average one. Nothing is stored.
     */
    public static ExpectedGate forecastKind(SaveGame game, Club home, int matchType) {
        if (game == null || home == null || game.getGameDate() == null) {
            return null;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        Match probe = new Match();
        probe.setMatchType(matchType);
        probe.setHomeClubId(home.getId());
        LocalDate day = today.plusDays(SELLING_DAYS - 1);
        while (Holidays.isHoliday(day)) {
            day = day.plusDays(1); // the panel shows the ordinary day; a holiday is a step up (GATE-02)
        }
        probe.setMatchDateTime(day.atTime(FriendlyArranger.KICK_OFF_HOUR, 0));
        for (Match m : home.getScheduledMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() == matchType
                    && home.getId().equals(m.getHomeClubId()) && m.getMatchDateTime() != null
                    && !m.getMatchDateTime().toLocalDate().isBefore(today)) {
                probe.setAwayClubId(m.getAwayClubId());
                probe.setCompetitionId(m.getCompetitionId()); // ALL-01e: its league's crowd
                break;
            }
        }
        if (probe.getCompetitionId() == null && matchType == Match.LEAGUE_MATCH) { // ALL-01e: the club's own league
            probe.setCompetitionId(com.rndmodgames.futtoboru.engine.season.Leagues.competitionIdOf(game,
                    com.rndmodgames.futtoboru.engine.season.Leagues.of(game, home)));
        }
        return forecast(game, probe, today);
    }

    /**
     * The club's gate book, newest first: its friendlies, played or agreed, and (QOL-13) the League and Cup matches
     * it played at its own ground. Every line: the card keeps {@link #MAX_ROWS} after its sort and filter.
     */
    public static Page of(SaveGame game, Club club) {
        List<Row> rows = new ArrayList<>();
        if (game == null || club == null || club.getId() == null) {
            return new Page(rows);
        }
        Set<Long> seen = new HashSet<>();
        List<Match> all = new ArrayList<>();
        all.addAll(club.getScheduledMatches());
        all.addAll(club.getPlayedMatches());
        for (Match m : all) {
            if (m == null || m.getId() == null || !seen.add(m.getId()) || m.getMatchDateTime() == null
                    || !FriendlyArranger.isClubFixture(club, m)) {
                continue;
            }
            boolean friendly = FriendlyArranger.isFriendly(m);
            boolean played = Boolean.TRUE.equals(m.getIsPlayed());
            boolean home = club.getId().equals(m.getHomeClubId());
            if (!friendly && (!played || !home || m.getVenue() != null)) {
                continue; // QOL-13: a League or Cup gate once taken, at the club's own ground
            }
            if (!played && m.getExpectedGate() == null) {
                continue;
            }
            Club other = game.getClubById(home ? m.getAwayClubId() : m.getHomeClubId());
            BigDecimal visitors = null;
            BigDecimal taken = null;
            BigDecimal net = null;
            BigDecimal charged = m.getAdmissionCharged();
            if (played) {
                BigDecimal gate = m.getMatchRevenue() != null ? m.getMatchRevenue() : BigDecimal.ZERO;
                BigDecimal paid = m.getGuarantee() != null ? m.getGuarantee() : BigDecimal.ZERO;
                visitors = paid;
                taken = home ? gate : BigDecimal.ZERO;
                net = home ? gate.subtract(paid) : paid;
            }
            rows.add(new Row(m.getId(), m.getMatchDateTime(), other != null ? other.getName() : "", home,
                    m.getExpectedGate(), taken, visitors, net, charged,
                    friendly || m.getMatchType() == null ? Match.FRIENDLY_MATCH : m.getMatchType(),
                    friendly ? null : m.getCompetitionId(), m.getGalaKind(), galaCostOf(m, home), m.getGalaBonusTaken()));
        }
        rows.sort(Comparator.comparing(Row::date).reversed());
        return new Page(rows);
    }
}
