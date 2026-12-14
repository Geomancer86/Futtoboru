package com.rndmodgames.futtoboru.autotest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.WorksProposals;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;

/**
 * REV-NAC67-IN (D85): a reusable seam to see the 1967 Nacional from an interior club that took its Regional route.
 * Starts a 1967 Argentina career on the instant result and presses Continue day by day (mandatory letters read, the
 * day's match played from its preview) until the Nacional's edition exists (the Regional is done, its group winners
 * seated by the data's {@code STAGE GW} edge). So nobody waits for luck: the player's club's own Regional group matches
 * are given as wins (2-0) the day they fall due, the only thing the seam fakes; everything else is the game's own day.
 * Test code only; a run to the Nacional's eve is a few minutes on the instant result.
 */
public final class Nac67Seam {

    /** Group A of the 1967 Regional (qualification.json, argentine-torneo-regional): the interior club of the seam */
    public static final String INTERIOR_CLUB = "gimnasia-y-esgrima-de-jujuy";
    public static final String REGIONAL = "argentine-torneo-regional";

    public final Career1965 run;
    /** the club last dumped, kept when a dismissal leaves the game without a current club */
    private Club dumped;
    /** FIX-ARG68-D: a secretary who answers the socios' works letters with "accept" (false: leaves them to lapse) */
    public boolean acceptWorks = true;
    private final java.util.Map<Long, Object> trainers = new java.util.HashMap<>();
    private final java.util.Map<Long, Integer> openingBalance = new java.util.HashMap<>();
    /** AI trainer changes seen per month ("yyyy-MM"), and the clubs that changed at least once */
    public final java.util.Map<String, Integer> changesPerMonth = new java.util.TreeMap<>();
    public final java.util.Set<Long> changedClubs = new java.util.TreeSet<>();
    public int clubsWatched;

    private Nac67Seam(Career1965 run) {
        this.run = run;
    }

    /** a 1967 Argentina career as {@code clubDataId}'s manager on the instant result */
    public static Nac67Seam start(String clubDataId) {
        return new Nac67Seam(Career1965.start("1967", "argentina", clubDataId, List.of("argentina"), false));
    }

    public void finish() {
        Career1965.finish();
        com.rndmodgames.futtoboru.engine.finances.CareerCurrency.useGame(null);
    }

    /** @return the 1967 edition of {@code competition}, or null */
    public CompetitionEdition edition(String competition) {
        for (Competition c : run.game.getAllLeagues()) {
            if (c != null && competition.equals(c.getDataId()) && c.getEditions() != null) {
                for (CompetitionEdition e : c.getEditions()) {
                    if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == 1967) {
                        return e;
                    }
                }
            }
        }
        return null;
    }

    /** presses Continue until the Nacional's edition exists (its first day is still to come) or {@code limit} passes */
    public CompetitionEdition seatNacional(LocalDate limit) {
        while (!today().isAfter(limit)) {
            CompetitionEdition nac = edition("argentine-nacional");
            if (nac != null) {
                return nac;
            }
            day(true);
        }
        return null;
    }

    public LocalDate today() {
        return run.game.getGameDate().toLocalDate();
    }

    /** one day as the Continue button plays it; {@code rig}: the player's Regional group matches due are 2-0 wins */
    public void day(boolean rig) {
        FuttoboruGameEngine engine = run.engine;
        watch();
        LocalDateTime before = run.game.getGameDate();
        for (int press = 0; press < 8 && !run.game.getGameDate().isAfter(before); press++) {
            for (Message m : run.game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (rig) {
                rigRegional();
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
        }
    }

    /** FIX-ARGMONEY: the works letters answered so far, one line each (the seam dump appends it) */
    public final StringBuilder worksEvents = new StringBuilder();

    /** FIX-ARG68-D: answers the open works letters and counts the member clubs' trainer changes (AI and not) */
    private void watch() {
        SaveGame game = run.game;
        if (acceptWorks) {
            for (Message m : new ArrayList<>(game.getAllMessages())) {
                Club c = WorksProposals.ofLetter(game, m);
                if (c != null && !WorksProposals.answered(game, m)) {
                    java.math.BigDecimal offered = c.getMembership() != null ? c.getMembership().getWorksOffer() : null;
                    java.math.BigDecimal before = c.getClubBalance();
                    java.math.BigDecimal paid = WorksProposals.answer(c, WorksProposals.ACCEPT, game.getGameDate());
                    // FIX-ARGMONEY (BIG67-05): one money-event line per works letter: offered, accepted, debited once
                    worksEvents.append("WORKS ").append(game.getGameDate().toLocalDate()).append(' ').append(c.getName())
                            .append(" offered ").append(offered).append(" accepted ").append(paid).append(" balance ")
                            .append(before).append(" -> ").append(c.getClubBalance()).append(" debited ")
                            .append(before == null || c.getClubBalance() == null ? null : before.subtract(c.getClubBalance()))
                            .append('\n');
                }
            }
        }
        if (game.getGameDate().getDayOfMonth() != 2) {
            return;
        }
        int watched = 0;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getMembership() == null || c.getMembership().getSocios() <= 0) {
                continue;
            }
            watched++;
            Object now = StaffRoles.trainerOf(game, c);
            if (trainers.containsKey(c.getId()) && trainers.get(c.getId()) != now && now != null && trainers.get(c.getId()) != null
                    && c != dumped) {
                changesPerMonth.merge(game.getGameDate().toString().substring(0, 7), 1, Integer::sum);
                changedClubs.add(c.getId());
            }
            trainers.put(c.getId(), now);
        }
        clubsWatched = Math.max(clubsWatched, watched);
    }

    /** a line on the money of the member clubs against their first-seen balance: AI clubs' pile-up check */
    public void moneyLine(String label, StringBuilder out) {
        java.util.List<Double> ratios = new ArrayList<>();
        java.util.List<Object[]> named = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(run.game)) {
            if (c.getMembership() == null || c.getMembership().getSocios() <= 0 || c.getClubBalance() == null || c == dumped) {
                continue;
            }
            int now = c.getClubBalance().intValue();
            Integer open = openingBalance.putIfAbsent(c.getId(), now);
            if (open != null && open > 0) {
                ratios.add((double) now / open);
                named.add(new Object[] { (double) now / open, c, open, now });
            }
        }
        java.util.Collections.sort(ratios);
        out.append("AIMONEY ").append(label).append(" clubs ").append(ratios.size());
        if (!ratios.isEmpty()) {
            out.append(" balance/opening p25 ").append(String.format("%.2f", ratios.get(ratios.size() / 4)))
                    .append(" median ").append(String.format("%.2f", ratios.get(ratios.size() / 2)))
                    .append(" p75 ").append(String.format("%.2f", ratios.get(ratios.size() * 3 / 4)))
                    .append(" max ").append(String.format("%.2f", ratios.get(ratios.size() - 1)));
        }
        out.append('\n');
        named.sort((a, b) -> Double.compare((Double) b[0], (Double) a[0]));
        for (int i = 0; i < Math.min(3, named.size()); i++) {
            Club c = (Club) named.get(i)[1];
            java.math.BigDecimal reserve = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(c, false)
                    .multiply(java.math.BigDecimal.valueOf(52)).multiply(com.rndmodgames.futtoboru.engine.finances.MemberClubs.WORKS_RESERVE_YEARS);
            out.append("AIMONEY-TOP ").append(label).append(' ').append(c.getName()).append(" x")
                    .append(String.format("%.2f", (Double) named.get(i)[0])).append(" opening ").append(named.get(i)[2])
                    .append(" now ").append(named.get(i)[3]).append(" reserve ").append(reserve.intValue())
                    .append(" socios ").append(c.getMembership().getSocios()).append(" ownMoney ")
                    .append(com.rndmodgames.futtoboru.engine.finances.BookMoney.rate(c) != null).append(" base ")
                    .append(c.getMembership().getDividendBase()).append(" league ")
                    .append(c.getCurrentLeague() != null ? c.getCurrentLeague().getName() : null).append('\n');
        }
        java.util.List<Object[]> low = new ArrayList<>(named);
        low.sort((a, b) -> Double.compare((Double) a[0], (Double) b[0]));
        lowLines(label, low, out);
    }

    /** FIX-JUJ-B: for the 3 lowest clubs, the weekly bill against the weekly means (wages, other outgo, subscriptions, dues, gates) */
    private void lowLines(String label, java.util.List<Object[]> named, StringBuilder out) {
        for (int i = 0; i < Math.min(3, named.size()); i++) {
            Club c = (Club) named.get(i)[1];
            java.util.List<com.rndmodgames.futtoboru.data.ClubExpenses> hist = c.getExpensesHistory();
            int n = 0;
            double wages = 0, total = 0, subs = 0;
            for (int k = hist.size() - 1; k >= 0 && n < 8; k--) { // the last 8 weekly rows: ONE_OFF rows are not weekly outgo
                if (com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ONE_OFF.equals(hist.get(k).getPeriodType())) {
                    continue;
                }
                wages += hist.get(k).getPlayerWages().doubleValue();
                total += hist.get(k).getTotalExpenses().doubleValue();
                subs += hist.get(k).getSubscriptions().doubleValue();
                n++;
            }
            n = Math.max(1, n);
            out.append("AIMONEY-LINES ").append(label).append(' ').append(c.getName()).append(' ').append(outgoLines(hist, n)).append('\n');
            com.rndmodgames.futtoboru.data.DuesEntry dues = com.rndmodgames.futtoboru.engine.finances.MemberClubs.lastDues(c);
            double duesWeek = dues == null ? 0 : dues.getAmount().doubleValue() * 12 / 52;
            out.append("AIMONEY-LOW ").append(label).append(' ').append(c.getName()).append(" x")
                    .append(String.format("%.2f", (Double) named.get(i)[0])).append(" week: playerWages ")
                    .append((int) (wages / n)).append(" allOutgo ").append((int) (total / n)).append(" subs ")
                    .append((int) (subs / n)).append(" dues ").append((int) duesWeek).append(" | season income ")
                    .append(c.getSeasonIncome().intValue()).append(" expenditure ").append(c.getSeasonExpenditure().intValue())
                    .append(" | wageBill/wk ").append(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(c, false).intValue())
                    .append(" squad ").append(c.getPlayerContracts() == null ? 0 : c.getPlayerContracts().size())
                    .append(" socios ").append(c.getMembership().getSocios()).append('\n');
        }
    }

    /** FIX-ARGM-08: the last {@code n} weekly rows' non-wage outgo lines, largest first, as "name=weekly mean" */
    private static String outgoLines(java.util.List<com.rndmodgames.futtoboru.data.ClubExpenses> hist, int n) {
        java.util.Map<String, Double> sum = new java.util.TreeMap<>();
        int seen = 0;
        for (int k = hist.size() - 1; k >= 0 && seen < n; k--) {
            com.rndmodgames.futtoboru.data.ClubExpenses e = hist.get(k);
            if (com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ONE_OFF.equals(e.getPeriodType())) {
                continue;
            }
            seen++;
            sum.merge("staff", e.getStaffWages().doubleValue(), Double::sum);
            sum.merge("secretary", e.getSecretaryWage().doubleValue(), Double::sum);
            sum.merge("stadium", e.getStadiumMaintenance().doubleValue(), Double::sum);
            sum.merge("pitch", e.getPitchMaintenance().doubleValue(), Double::sum);
            sum.merge("kit", e.getMaterialsEquipment().doubleValue(), Double::sum);
            sum.merge("admin", e.getAdministrativeExpenses().doubleValue(), Double::sum);
            sum.merge("rent", e.getStadiumRent().doubleValue(), Double::sum);
            sum.merge("other", e.getOtherExpenses().doubleValue(), Double::sum);
            sum.merge("interest", e.getInterestExpenses().doubleValue(), Double::sum);
            sum.merge("men", e.getMenExpenses().doubleValue(), Double::sum);
            sum.merge("travel", e.getTravelExpenses().doubleValue(), Double::sum);
            sum.merge("matchday", e.getMatchdayExpenses().doubleValue(), Double::sum);
        }
        StringBuilder b = new StringBuilder();
        double d = Math.max(1, seen);
        sum.entrySet().stream().sorted((x, y) -> Double.compare(y.getValue(), x.getValue()))
                .forEach(en -> b.append(en.getKey()).append('=').append((int) (en.getValue() / d)).append(' '));
        return b.toString();
    }

    /** the player's own Regional matches of today: 2-0 to his club, recorded the way a played match is */
    private void rigRegional() {
        Club mine = run.game.getCurrentClub();
        CompetitionEdition regional = edition(REGIONAL);
        if (mine == null || regional == null || mine.getScheduledMatches() == null) {
            return;
        }
        for (Match m : new ArrayList<>(mine.getScheduledMatches())) {
            if (m != null && regional.getId().equals(m.getCompetitionEditionId()) && !Boolean.TRUE.equals(m.getIsPlayed())
                    && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isAfter(today())) {
                boolean home = mine.getId().equals(m.getHomeClubId());
                m.setHomeGoals(home ? 2 : 0);
                m.setAwayGoals(home ? 0 : 2);
                m.setIsPlayed(Boolean.TRUE);
                new MatchResultRecorder(run.app, run.engine.getMessageManager()).record(m);
            }
        }
    }

    /**
     * REV-ARG68-TURN: presses Continue (nothing rigged) until {@code end}, appending each new letter and the player's
     * played matches to {@code out}; the 1968 turn as the player sees it.
     */
    public void playTo(LocalDate end, java.util.Set<Long> seen, StringBuilder out) {
        while (!today().isAfter(end)) {
            day(false);
            for (Message m : run.game.getAllMessages()) {
                if (m != null && seen.add(m.getId())) {
                    String t = m.getPlainTextMessage();
                    out.append("MSG ").append(m.getMessageTime()).append(" [").append(m.getMessageType()).append("] ")
                            .append(m.getTitle()).append(" :: ").append(t == null ? "" : t.replace('\n', ' ')).append('\n');
                }
            }
        }
    }

    /** the player's club, or the one last dumped when its election dismissed the manager */
    public Club club() {
        return run.game.getCurrentClub() != null ? run.game.getCurrentClub() : dumped;
    }

    /** a dump of where the player's club stands: its editions of {@code year}, next matches, squad contracts, money */
    public void snapshot(String label, int year, StringBuilder out) {
        Club me = run.game.getCurrentClub();
        if (me == null) { // the club's election dismissed the bot manager (correct): keep dumping the club
            out.append("SNAP ").append(label).append(" manager dismissed\n");
            me = dumped;
        } else {
            dumped = me;
        }
        if (me == null) {
            return;
        }
        moneyLine(label, out);
        out.append(worksEvents);
        worksEvents.setLength(0);
        out.append("SNAP ").append(label).append(' ').append(today()).append(" balance ").append(me.getClubBalance())
                .append(" wageBill/wk ").append(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(me, false))
                .append(" reserve ").append(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(me, false)
                        .multiply(java.math.BigDecimal.valueOf(26)).intValue())
                .append(" worksBase ").append(me.getMembership() == null ? null : me.getMembership().getDividendBase()).append('\n');
        for (Competition c : run.game.getAllLeagues()) {
            if (c == null || c.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : c.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year
                        && e.getParticipantClubsIds() != null && e.getParticipantClubsIds().contains(me.getId())) {
                    out.append("  EDITION ").append(c.getDataId()).append(' ').append(e.getStartDate()).append(" clubs ")
                            .append(e.getParticipantClubsIds().size()).append('\n');
                }
            }
        }
        int n = 0;
        List<Match> next = new ArrayList<>(me.getScheduledMatches());
        next.sort(java.util.Comparator.comparing(Match::getMatchDateTime));
        for (Match m : next) {
            if (m != null && !Boolean.TRUE.equals(m.getIsPlayed()) && n++ < 8) {
                out.append("  NEXT ").append(m.getMatchDateTime()).append(' ').append(m.getHomeClubId()).append(" v ")
                        .append(m.getAwayClubId()).append(" ed ").append(m.getCompetitionEditionId()).append('\n');
            }
        }
        for (com.rndmodgames.futtoboru.data.Player p : me.getPlayers()) {
            com.rndmodgames.futtoboru.data.PlayerContract k = me.getContractForPlayer(p.getId());
            out.append("  CONTRACT ").append(p.getId()).append(' ').append(k == null ? "none"
                    : k.getEndDate() + " wage " + k.getWeeklyWage()).append('\n');
        }
    }

    /** a convenience for tests: has the SplitYear Nacional of 1967 been opened by the game itself */
    public static boolean opened(CompetitionEdition nacional) {
        return nacional != null && !nacional.getParticipantClubsIds().isEmpty();
    }
}
