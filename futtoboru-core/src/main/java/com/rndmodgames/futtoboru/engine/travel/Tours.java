package com.rndmodgames.futtoboru.engine.travel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tour;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * TOUR-01 (D60 / producer 5 Dec): the close-season tour abroad. From the season tours began
 * ({@code tour-from-season}) a club of some standing is asked in May to tour South America: the sea leg
 * ({@link Travel#ocean}) sets the weeks away and the fares, the hosts pay a guarantee and the club takes a share of the
 * gate of a few friendlies against the host country's clubs (clubs of that country if loaded, else generated sides,
 * labelled as such). The men come back tired and the paper reports the tour in one line. AI clubs are asked the same
 * (D31). Transfers with South America are news only: a tour's line may name a man the hosts admired, nothing more.
 * Every number is a placeholder ({@link TravelRules}, D30). The player's choice is {@link #accept}; the rest is
 * {@link #daily}, which draws only from streams forked per club and day.
 */
public final class Tours {

    /** the host countries, in the order a club is offered them (a club of the same id gets the same host each year) */
    static final String[] HOSTS = { "arg", "uru", "bra" };
    /** a word of each host country's name, to find its clubs when any are loaded */
    private static final String[] HOST_STEMS = { "argentin", "urugu", "brazil" };
    /** the day after 1 May on which AI clubs decide */
    static final int AI_DAY = 4;
    static final String NEWS = "TOUR_NEWS";

    private Tours() {
    }

    /** Why a tour cannot be taken (the bundle key says it to the secretary). */
    public enum Reason {
        NONE("tour_reason_none"), TOO_EARLY("tour_reason_early"), SMALL("tour_reason_small"),
        CLOSED("tour_reason_closed"), ALREADY("tour_reason_already"), BUSY("tour_reason_busy"),
        POOR("tour_reason_poor"), LATE("tour_reason_late");

        private final String key;

        Reason(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    /**
     * An invitation: where, when, what it costs and what the hosts pay. All money in pence.
     *
     * @param year      the calendar year of the tour
     * @param host      the host country code
     * @param departure the day the party sails
     * @param returning the day it is home
     * @param seaDays   days at sea each way
     * @param games     friendlies to be played
     * @param costPence fares and keep, paid at the departure
     * @param guaranteePence the hosts' guarantee
     * @param gatePence the expected gate share of the friendlies
     */
    public record Offer(int year, String host, LocalDate departure, LocalDate returning, int seaDays, int games,
            int costPence, int guaranteePence, int gatePence) {

        /** @return what the club should be the better or worse off by, pence */
        public int netPence() {
            return guaranteePence + gatePence - costPence;
        }

        /** @return whole weeks away, rounded up */
        public int weeksAway() {
            return (int) Math.ceil((returning.toEpochDay() - departure.toEpochDay()) / 7.0);
        }
    }

    private static LocalDate may1(int year) {
        return SeasonWindow.closeSeasonStart(year); // ARG-PLAY-2: 1 May; 1 September 1893
    }

    /** @return the host country code a club is offered in a year */
    public static String hostFor(Club club, int year) {
        long id = club != null && club.getId() != null ? club.getId() : 0L;
        return HOSTS[(int) Math.floorMod(id + year, (long) HOSTS.length)];
    }

    /** @return the bundle key of a host country's name */
    public static String hostKey(String host) {
        return "tour_host_" + host;
    }

    /**
     * The invitation a club has this year, whatever the date (the card shows it while it is open).
     *
     * @return the offer, or null when the club cannot be asked at all (no sea leg, no era)
     */
    public static Offer offerFor(TravelRules rules, Club club, int year, LocalDate today) {
        if (rules == null || club == null || year < rules.get("tour-from-season")) {
            return null;
        }
        int seaDays = Travel.oceanDays(rules, year);
        int games = rules.whole("tour-games");
        int gap = rules.whole("tour-game-gap-days");
        LocalDate first = may1(year).plusDays(rules.whole("tour-first-departure-days"));
        LocalDate departure = today != null && today.plusDays(2).isAfter(first) ? today.plusDays(2) : first;
        LocalDate arrive = departure.plusDays(seaDays);
        LocalDate lastGame = arrive.plusDays(2L + (long) gap * (games - 1));
        LocalDate returning = lastGame.plusDays(1L + seaDays);
        int party = rules.whole("party");
        int days = (int) (returning.toEpochDay() - departure.toEpochDay());
        double fares = (double) Travel.ocean(rules, year).farePence() * 2 * party;
        double keep = rules.get("tour-keep-pence-per-man-day") * party * days;
        double stature = ClubStature.points(club);
        double guarantee = rules.get("tour-guarantee-pounds") * 240
                * (0.8 + stature * rules.get("tour-guarantee-stature-mul"));
        double gate = rules.get("tour-gate-pounds") * 240 * rules.get("tour-gate-share") * games;
        return new Offer(year, hostFor(club, year), departure, returning, seaDays, games, (int) Math.round(fares + keep),
                (int) Math.round(guarantee), (int) Math.round(gate));
    }

    /** @return the open tour of a club, or null */
    public static Tour open(Club club) {
        if (club != null) {
            for (Tour t : club.getTours()) {
                if (t != null && t.isOpen()) {
                    return t;
                }
            }
        }
        return null;
    }

    /** @return true when {@code club}'s first team is on tour on {@code day} (friendlies and the like keep clear) */
    public static boolean awayOn(Club club, LocalDate day) {
        if (club == null || day == null) {
            return false;
        }
        for (Tour t : club.getTours()) {
            if (t != null && t.awayOn(day)) {
                return true;
            }
        }
        return false;
    }

    /** @return true when the day is one on which the invitation is still open (May and a little of June) */
    public static boolean offerOpen(TravelRules rules, LocalDate today) {
        if (today == null) {
            return false;
        }
        LocalDate from = may1(today.getYear());
        return !today.isBefore(from) && today.isBefore(from.plusDays(rules.whole("tour-offer-window-days")));
    }

    /** Checks a club can take the offer. */
    public static Reason check(TravelRules rules, Club club, Offer offer, LocalDate today, boolean ai) {
        if (offer == null) {
            return Reason.TOO_EARLY;
        }
        if (!offerOpen(rules, today)) {
            return Reason.CLOSED;
        }
        if (open(club) != null) {
            return Reason.ALREADY;
        }
        for (Tour t : club.getTours()) {
            if (t != null && t.getSeason() == offer.year()) {
                return Reason.ALREADY;
            }
        }
        if (ClubStature.points(club) < rules.get("tour-min-stature")) {
            return Reason.SMALL;
        }
        if (offer.returning().isAfter(may1(offer.year()).plusDays(rules.whole("tour-latest-return-days")))) {
            return Reason.LATE;
        }
        for (List<Match> list : List.of(club.getScheduledMatches(), club.getProposedMatches())) {
            for (Match m : list) {
                if (m != null && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null) {
                    LocalDate d = m.getMatchDateTime().toLocalDate();
                    if (!d.isBefore(offer.departure()) && d.isBefore(offer.returning())) {
                        return Reason.BUSY;
                    }
                }
            }
        }
        BigDecimal need = Shortlists.pounds(ai ? (int) Math.round(offer.costPence() * rules.get("tour-ai-reserve-mul"))
                : offer.costPence());
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        return balance.compareTo(need) < 0 ? Reason.POOR : Reason.NONE;
    }

    /**
     * The club takes the invitation: the tour is booked (the money moves at the departure and the games).
     *
     * @return the reason it cannot, {@link Reason#NONE} when it was booked
     */
    public static Reason accept(SaveGame game, TravelRules rules, Club club, Offer offer, LocalDate today, boolean ai) {
        Reason why = check(rules, club, offer, today, ai);
        if (why != Reason.NONE) {
            return why;
        }
        Tour t = new Tour();
        t.setSeason(offer.year());
        t.setHost(offer.host());
        t.setDeparture(offer.departure());
        t.setReturning(offer.returning());
        t.setSeaDays(offer.seaDays());
        t.setCostPence(offer.costPence());
        t.setGuaranteePence(offer.guaranteePence());
        LocalDate day = offer.departure().plusDays(offer.seaDays() + 2L);
        List<Club> hosts = hostClubs(game, offer.host());
        for (int i = 0; i < offer.games(); i++) {
            if (!hosts.isEmpty()) {
                Club h = hosts.get(i % hosts.size());
                t.getGames().add(new Tour.Game(day, h.getName(), false));
            } else {
                t.getGames().add(new Tour.Game(day, "tour_side_" + offer.host() + "_" + (i % 4 + 1), true));
            }
            day = day.plusDays(rules.whole("tour-game-gap-days"));
        }
        club.getTours().add(t);
        return Reason.NONE;
    }

    /** @return the display name of a tour friendly's opponent (a generated side is labelled as such) */
    public static String opponentName(Tour.Game g) {
        if (!g.isGenerated()) {
            return g.getOpponent();
        }
        return LanguageModLoader.format("tour_generated_side", LanguageModLoader.getValue(g.getOpponent()));
    }

    private static List<Club> hostClubs(SaveGame game, String host) {
        List<Club> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        String stem = "";
        for (int i = 0; i < HOSTS.length; i++) {
            if (HOSTS[i].equals(host)) {
                stem = HOST_STEMS[i];
            }
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            String name = c.getCountry() != null && c.getCountry().getCommonName() != null
                    ? c.getCountry().getCommonName().toLowerCase(java.util.Locale.ROOT) : "";
            if (!stem.isEmpty() && name.contains(stem) && c.getId() != null) {
                out.add(c);
            }
        }
        out.sort(Comparator.comparing(Club::getId));
        return out;
    }

    private static double opponentStature(TravelRules rules, SaveGame game, Tour.Game g, String host) {
        if (!g.isGenerated()) {
            for (Club c : hostClubs(game, host)) {
                if (g.getOpponent().equals(c.getName())) {
                    return ClubStature.points(c);
                }
            }
        }
        return rules.get("tour-host-stature");
    }

    private static int poisson(RandomSource r, double lambda) {
        double limit = Math.exp(-lambda);
        double p = 1;
        int k = 0;
        do {
            k++;
            p *= r.nextDouble();
        } while (p > limit && k < 9);
        return k - 1;
    }

    /**
     * One day of every club's tours: AI clubs decide on their invitation (early in May), a booked tour sails (the fares
     * are paid), the friendlies are played (the guarantee at the first, the gate share at each), the party comes home
     * tired and the paper has its line. Safe to call every day; does nothing outside the close season.
     *
     * @param news where the news line of a tour is sent (the tray), may be null
     */
    public static void daily(SaveGame game, TravelRules rules, LocalDate today, RandomSource root,
            Consumer<Message> news) {
        if (game == null || rules == null || today == null || root == null) {
            return;
        }
        List<Club> clubs = ContractManager.uniqueClubs(game);
        if (today.equals(may1(today.getYear()).plusDays(AI_DAY))) {
            aiDecide(game, rules, clubs, today, root);
        }
        LocalDateTime now = today.atTime(9, 0);
        for (Club club : clubs) {
            if (club.getTours().isEmpty()) {
                continue;
            }
            for (Tour t : new ArrayList<>(club.getTours())) {
                if (t == null || !t.isOpen()) {
                    continue;
                }
                if (Tour.BOOKED.equals(t.getState()) && !today.isBefore(t.getDeparture())) {
                    t.setState(Tour.AWAY);
                    Travel.book(club, t.getCostPence(), now);
                }
                if (Tour.AWAY.equals(t.getState())) {
                    play(game, rules, club, t, today, root, now);
                    if (!today.isBefore(t.getReturning())) {
                        finish(rules, club, t, today, news);
                    }
                }
            }
            // the club keeps only the last few tours
            while (club.getTours().size() > 3) {
                club.getTours().remove(0);
            }
        }
    }

    private static void aiDecide(SaveGame game, TravelRules rules, List<Club> clubs, LocalDate today, RandomSource root) {
        Club mine = game.getCurrentClub();
        List<Club> order = new ArrayList<>(clubs);
        order.sort(Comparator.comparingDouble((Club c) -> -ClubStature.points(c)).thenComparing(Club::getId,
                Comparator.nullsLast(Comparator.<Long>naturalOrder())));
        int made = 0;
        int cap = rules.whole("tour-ai-max");
        for (Club club : order) {
            if (made >= cap) {
                break;
            }
            if (club == mine || club.getId() == null) {
                continue;
            }
            Offer offer = offerFor(rules, club, today.getYear(), today);
            if (offer == null || check(rules, club, offer, today, true) != Reason.NONE) {
                continue;
            }
            RandomSource r = root.fork("tour:ai:" + today.getYear() + ":" + club.getId());
            if (r.nextDouble() < rules.get("tour-ai-chance")
                    && accept(game, rules, club, offer, today, true) == Reason.NONE) {
                made++;
            }
        }
    }

    private static void play(SaveGame game, TravelRules rules, Club club, Tour t, LocalDate today, RandomSource root,
            LocalDateTime now) {
        for (Tour.Game g : t.getGames()) {
            if (g.isPlayed() || g.getDate() == null || !g.getDate().equals(today)) {
                continue;
            }
            RandomSource r = root.fork("tour:game:" + today + ":" + club.getId());
            double own = ClubStature.points(club);
            double opp = opponentStature(rules, game, g, t.getHost());
            double par = rules.get("tour-goal-par");
            double edge = rules.get("tour-goal-edge");
            g.setResult(poisson(r, par * Math.pow(2, (own - opp) / edge)),
                    poisson(r, par * Math.pow(2, (opp - own) / edge)));
            if (!t.isGuaranteePaid()) {
                t.setGuaranteePaid(true);
                Shortlists.receive(club, t.getGuaranteePence(), now);
            }
            int gate = (int) Math.round(rules.get("tour-gate-pounds") * 240 * rules.get("tour-gate-share"));
            t.setGatePence(t.getGatePence() + gate);
            Shortlists.receive(club, gate, now);
        }
    }

    private static void finish(TravelRules rules, Club club, Tour t, LocalDate today, Consumer<Message> news) {
        t.setState(Tour.HOME);
        int played = 0;
        for (Tour.Game g : t.getGames()) {
            if (g.isPlayed()) {
                played++;
            }
        }
        double tired = Math.min(rules.get("sea-fatigue-max"), rules.get("sea-fatigue-per-day") * t.getSeaDays())
                + rules.get("tour-return-fatigue-per-game") * played;
        for (Player p : club.getPlayers()) {
            Fatigue.add(p, tired);
        }
        t.setNews(newsLine(rules, club, t, played));
        if (news != null) {
            news.accept(newsMessage(t));
        }
    }

    /** @return the one line the paper prints of a tour (and a rumour of a man admired, news only) */
    static String newsLine(TravelRules rules, Club club, Tour t, int played) {
        int won = 0;
        int lost = 0;
        for (Tour.Game g : t.getGames()) {
            if (g.isPlayed()) {
                won += g.getGoalsFor() > g.getGoalsAgainst() ? 1 : 0;
                lost += g.getGoalsFor() < g.getGoalsAgainst() ? 1 : 0;
            }
        }
        long net = (long) t.getGuaranteePence() + t.getGatePence() - t.getCostPence();
        String line = LanguageModLoader.format("tour_news_line", club.getName(),
                LanguageModLoader.getValue(hostKey(t.getHost())), played, won, played - won - lost, lost,
                Money.format(Shortlists.pounds((int) Math.abs(net))),
                LanguageModLoader.getValue(net >= 0 ? "tour_news_profit" : "tour_news_loss"));
        RandomSource r = RandomSource.seeded(club.getId() != null ? club.getId() * 31L + t.getSeason() : t.getSeason());
        if (!club.getPlayers().isEmpty() && r.nextDouble() < rules.get("tour-rumour-chance")) {
            Player p = club.getPlayers().get(r.nextInt(club.getPlayers().size()));
            if (p.getPerson() != null && p.getPerson().getName() != null) {
                line += " " + LanguageModLoader.format("tour_news_rumour", p.getPerson().getName(),
                        LanguageModLoader.getValue(hostKey(t.getHost())));
            }
        }
        return line;
    }

    private static Message newsMessage(Tour t) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(NEWS);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("tour_news_title", LanguageModLoader.getValue(hostKey(t.getHost()))));
        m.setPlainTextMessage(t.getNews());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
