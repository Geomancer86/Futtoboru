package com.rndmodgames.futtoboru.engine.grounds;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.GroundLoan;
import com.rndmodgames.futtoboru.data.GroundWork;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * GRD-01a: close-season ground works. The secretary proposes a work as a motion ({@link Motions}, the kinds below),
 * the committee votes, a carried work is paid from the balance at once and is ready on a date; on that day the
 * ground's capacity rises and a letter says so. Works are put only in the close season (May to August; ARG-PLAY-2:
 * {@code SeasonWindow.isCloseSeason}, the months outside the league on the calendar year), one at a time, and never past {@link #MAX_CAPACITY}. AI clubs do the same by their
 * balance (D31, {@link #aiMonthly}). The price list is a placeholder (D30): the secretary has no sourced prices yet.
 */
public final class GroundWorks {

    public static final String STAND = "ground_stand";
    public static final String BANKING = "ground_banking";
    public static final String FENCING = "ground_fencing";
    public static final String PRESS = "ground_press";
    /** GRD-02: turnstiles at the gate; they add no room but less of the gate goes missing ({@link GateLeakage}) */
    public static final String TURNSTILES = "ground_turnstiles";
    /** WEATHER-01: drains and straw cover: a frozen or flooded ground is found unfit less often (Postponements) */
    public static final String DRAINAGE = "ground_drainage";
    /** ECO-14: floodlights: offered once the era allows matches under lights; weekday evening friendlies (Floodlights) */
    public static final String FLOODLIGHTS = "ground_floodlights";

    /**
     * One line of the price list.
     *
     * @param kind       the motion kind (also the suffix of the bundle keys)
     * @param costPence  what it costs the club
     * @param places     people it adds to the capacity
     * @param weeks      weeks to build
     */
    public record Work(String kind, int costPence, int places, int weeks) {
    }

    /** placeholder prices (D30): pence of the old money, 240 to the pound */
    public static final List<Work> PRICES = List.of(
            new Work(STAND, 600 * 240, 1500, 10),
            new Work(BANKING, 400 * 240, 4000, 8),
            new Work(FENCING, 150 * 240, 500, 3),
            new Work(PRESS, 80 * 240, 200, 2),
            // GRD-02: turnstiles (sourced purchase: Gregory Ground's fencing and turnstiles came to nearly 400 pounds,
            // Everton fitted them 1889-90; the turnstiles' own price is a placeholder)
            new Work(TURNSTILES, 60 * 240, 0, 3),
            // WEATHER-01: drains and cover (placeholder price, D30); adds no room
            new Work(DRAINAGE, 120 * 240, 0, 4),
            // ECO-14: floodlights (placeholder price, D30: "tens of thousands of pounds" in the 1950s, verify); no room
            // (1888 pounds: about 12,000 at the 1960s price level, "tens of thousands" in the 1950s, verify)
            new Work(FLOODLIGHTS, 1900 * 240, 0, 12));
    public static final List<String> KINDS = List.of(STAND, BANKING, FENCING, PRESS, TURNSTILES, DRAINAGE, FLOODLIGHTS);

    /** a ground is not built past this many people (placeholder) */
    public static final int MAX_CAPACITY = 40000;

    /** D60 P6: the most people the club's own ground may hold: {@link #MAX_CAPACITY} scaled by its stature (60% to 100%). */
    public static int capacityCap(Club club) {
        return (int) Math.round(MAX_CAPACITY * com.rndmodgames.futtoboru.engine.club.ClubStature.capacityFactor(club));
    }
    /** an AI club builds only with this many times the cost in hand (the AI debt guard) */
    static final int AI_PURSE_TIMES = 5;
    static final double AI_CHANCE = 0.5;
    public static final String MSG_READY = "GROUND_WORK_READY";
    public static final String SENDER = "committee";

    private GroundWorks() {
    }

    /** @return the bundle key naming a work */
    public static String nameKey(String kind) {
        return GroundExtension.KIND.equals(kind) ? "motion_kind_ground_extension"
                : STAND.equals(kind) ? "motion_kind_ground_stand" : BANKING.equals(kind) ? "motion_kind_ground_banking"
                : FENCING.equals(kind) ? "motion_kind_ground_fencing"
                : TURNSTILES.equals(kind) ? "motion_kind_ground_turnstiles"
                : DRAINAGE.equals(kind) ? "motion_kind_ground_drainage"
                : FLOODLIGHTS.equals(kind) ? "motion_kind_ground_floodlights" : "motion_kind_ground_press";
    }

    /** @return the bundle key naming a side of the ground ({@code GroundBuilt#getSide}) */
    static String sideKey(String side) {
        return "FAR".equals(side) ? "ground_side_far" : "NEAR".equals(side) ? "ground_side_near"
                : "LEFT".equals(side) ? "ground_side_left" : "ground_side_right";
    }

    public static boolean isKind(String kind) {
        return KINDS.contains(kind);
    }

    /** @return the work of a kind, or null */
    public static Work of(String kind) {
        for (Work w : PRICES) {
            if (w.kind().equals(kind)) {
                return w;
            }
        }
        return null;
    }

    /**
     * ENGREV-13/21: the work of a kind at the game's price level: the list above is in 1888 pounds, carried to the
     * career's season by the money-and-inflation index ({@code Inflation.costFactor}); 1.0 in 1888-89 and with no
     * game. Places and weeks do not change.
     */
    public static Work priced(SaveGame game, String kind) {
        Work w = of(kind);
        if (w == null) {
            return null;
        }
        java.math.BigDecimal f = levelOf(game);
        return f.compareTo(java.math.BigDecimal.ONE) == 0 ? w
                : new Work(w.kind(), scaled(w.costPence(), f), w.places(), w.weeks());
    }

    /** {@link #priced(SaveGame, String)} for the game being played. */
    public static Work priced(String kind) {
        return priced(com.rndmodgames.futtoboru.engine.era.EraRules.currentGame(), kind);
    }

    /** the committee's loan cap at the game's price level, in pence */
    public static int loanCapPence() {
        return scaled(LOAN_CAP_PENCE, levelOf(com.rndmodgames.futtoboru.engine.era.EraRules.currentGame()));
    }

    private static java.math.BigDecimal levelOf(SaveGame game) {
        return game == null || game.getGameDate() == null ? java.math.BigDecimal.ONE
                : com.rndmodgames.futtoboru.system.newgame.Inflation.costFactor(game, game.getGameDate().toLocalDate());
    }

    private static int scaled(int pence, java.math.BigDecimal factor) {
        return (int) Math.min(Integer.MAX_VALUE, Math.round(pence * factor.doubleValue()));
    }

    public static boolean closeSeason(LocalDateTime now) {
        return now != null && SeasonWindow.isCloseSeason(now.toLocalDate()); // ARG-PLAY-2
    }

    /** REV3-03: the close season of the club's own country (its season window), not the career's */
    public static boolean closeSeason(Club club, LocalDateTime now) {
        return now != null && (club == null ? closeSeason(now)
                : com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.isCloseSeason(club, now.toLocalDate()));
    }

    /** @return the work under way at the club, or null */
    public static GroundWork underWay(Club club) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        return c == null || c.getGroundWorks().isEmpty() ? null : c.getGroundWorks().get(0);
    }

    /** @return the bundle key of why this work cannot be put now, or null when it can (the month's motion is checked by Motions) */
    public static String whyNot(Club club, String kind, LocalDateTime now) {
        Work w = priced(kind);
        Stadium ground = club != null ? club.getStadium() : null;
        if (w == null || ground == null || ground.getCapacity() == null) {
            return "motion_ground_none";
        }
        if (FLOODLIGHTS.equals(kind) && !Floodlights.allowed(club, now != null ? now.toLocalDate() : null)) {
            return "motion_ground_dark"; // ECO-14: no matches under lights in this era yet
        }
        if (!closeSeason(club, now)) {
            return "motion_ground_season";
        }
        if (underWay(club) != null) {
            return "motion_ground_building";
        }
        if (GroundMoves.underWay(club)) {
            return "ground_move_busy"; // GRD-03b: no works at a ground the club is leaving
        }
        if (w.places() == 0 && built(club, kind)) {
            return "motion_ground_have"; // GRD-02: turnstiles are fitted once
        }
        if (ground.getCapacity() + w.places() > capacityCap(club)) { // D60 P6: the club's stature scales the cap
            return "motion_ground_full";
        }
        java.math.BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
        if (balance.compareTo(Shortlists.pounds(w.costPence())) >= 0) {
            return null;
        }
        return loanWhyNot(club, w);
    }

    // ---------------------------------------------------------------------------------------------- GRD-01b: the loan

    /** the most the committee lends for one work, in pence (placeholder, D30) */
    public static final int LOAN_CAP_PENCE = 700 * 240;
    /** the committee lends this share of the cost over the shortfall, a purse to run on (placeholder) */
    static final double LOAN_RESERVE = 0.1;
    /** the share of each home gate that goes to the loan until it is clear (placeholder) */
    public static final double LOAN_GATE_SHARE = 0.25;
    /** a work lifts the crowd by these shares (placeholder; each kind counts once however often it is built) */
    public static final double STAND_CROWD = 0.05;
    public static final double FENCING_CROWD = 0.04;
    /** the press seats warm the supporters by this many points of the mood, once (placeholder) */
    public static final int PRESS_WARMTH = 3;
    public static final String CAUSE_PRESS = "press_seats";

    /** @return the bundle key of why no loan can meet {@code w} (the purse is short), or null when the committee would lend */
    private static String loanWhyNot(Club club, Work w) {
        java.math.BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
        ClubCommittee c = club.getCommittee();
        if (balance.signum() < 0) {
            return "motion_no_money"; // a club already in debt to the bank is not lent to
        }
        if (c.getGroundLoan() != null && !c.getGroundLoan().isClear()) {
            return "motion_ground_loan_have";
        }
        return loanFor(club, w.kind()) > 0 ? null : "motion_ground_loan_limit";
    }

    /**
     * @return the pence the committee would lend for this work now: the shortfall and a tenth of the cost over it,
     *         0 when the purse meets the cost or the sum is past {@link #LOAN_CAP_PENCE}
     */
    public static int loanFor(Club club, String kind) {
        Work w = priced(kind);
        if (w == null || club == null) {
            return 0;
        }
        java.math.BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
        java.math.BigDecimal short1 = Shortlists.pounds(w.costPence()).subtract(balance);
        if (short1.signum() <= 0) {
            return 0;
        }
        int pence = short1.multiply(java.math.BigDecimal.valueOf(240)).setScale(0, java.math.RoundingMode.CEILING).intValue()
                + (int) Math.round(w.costPence() * LOAN_RESERVE);
        return pence <= loanCapPence() ? pence : 0;
    }

    /** @return the loan the club still owes, or null */
    public static GroundLoan loanOf(Club club) {
        GroundLoan l = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLoan() : null;
        return l != null && !l.isClear() ? l : null;
    }

    /**
     * Each home gate day: {@link #LOAN_GATE_SHARE} of the takings (what the club was paid) goes to its loan until it is
     * clear, booked as one-off expenditure. The same for every club.
     *
     * @return the pounds repaid
     */
    public static java.math.BigDecimal repayFromGate(Club club, java.math.BigDecimal takings, LocalDateTime now) {
        java.math.BigDecimal patron = GroundLeases.repayPatron(club, takings, now); // GRD-03a: a patron's loan
        GroundLoan loan = loanOf(club);
        if (loan == null || takings == null || takings.signum() <= 0) {
            return patron;
        }
        java.math.BigDecimal pay = takings.multiply(java.math.BigDecimal.valueOf(LOAN_GATE_SHARE))
                .setScale(2, java.math.RoundingMode.HALF_UP).min(loan.getOwed());
        if (pay.signum() <= 0) {
            return java.math.BigDecimal.ZERO;
        }
        loan.setOwed(loan.getOwed().subtract(pay));
        Shortlists.book(club, pay.multiply(java.math.BigDecimal.valueOf(240)).setScale(0, java.math.RoundingMode.HALF_UP).intValue(), now);
        return pay.add(patron);
    }

    /** @return the pounds a club's home gates brought in over the last year to {@code now} (what could repay a loan) */
    static java.math.BigDecimal gatesLastYear(Club club, LocalDateTime now) {
        java.math.BigDecimal sum = java.math.BigDecimal.ZERO;
        for (com.rndmodgames.futtoboru.data.MatchIncome i : club.getMatchIncomes()) {
            if (i != null && i.getTicketRevenue() != null && i.getMatchDate() != null
                    && i.getMatchDate().isAfter(now.minusDays(364)) && !i.getMatchDate().isAfter(now)) {
                sum = sum.add(i.getTicketRevenue());
            }
        }
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.toPounds(club, sum); // ECO-06: the gates are books, the loan pounds
    }

    /** @return true when the club's last year of gates, at the repaying share, would clear {@code pence} within a year */
    public static boolean gatesCanRepay(Club club, int pence, LocalDateTime now) {
        return gatesLastYear(club, now).multiply(java.math.BigDecimal.valueOf(LOAN_GATE_SHARE))
                .compareTo(Shortlists.pounds(pence)) >= 0;
    }

    // ------------------------------------------------------------------------------------------- GRD-01b: the effects

    /** @return the works of a kind built at the club */
    public static boolean built(Club club, String kind) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c != null) {
            for (GroundWork w : c.getGroundBuilt()) {
                if (kind.equals(w.getKind())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** @return the share of the crowd the club's works bring (1.0 for none): a stand and fencing, each counted once */
    public static double crowdFactor(Club club) {
        return (1.0 + (built(club, STAND) ? STAND_CROWD : 0)) * (1.0 + (built(club, FENCING) ? FENCING_CROWD : 0));
    }

    /** @return the bundle key of what a kind of work does beyond the room it adds */
    public static String effectKey(String kind) {
        return "ground_work_gain_" + kind.substring("ground_".length());
    }

    /** @return "stand (Aug 1889), fencing (Jun 1890)" for the club's built works, or null when none */
    public static String builtLine(Club club) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || c.getGroundBuilt().isEmpty()) {
            return null;
        }
        List<String> parts = new ArrayList<>();
        Stadium ground = club.getStadium();
        java.util.Map<String, Integer> nth = new java.util.HashMap<>();
        for (GroundWork w : c.getGroundBuilt()) {
            String date = GameFormat.mediumDate(w.getReadyOn().toLocalDate());
            com.rndmodgames.futtoboru.data.GroundBuilt b = ground == null ? null : recorded(ground, w.getKind(), nth.merge(w.getKind(), 1, Integer::sum) - 1);
            parts.add(b != null && b.getSide() != null
                    ? LanguageModLoader.format("ground_work_built_side", LanguageModLoader.getValue(nameKey(w.getKind())),
                            LanguageModLoader.getValue(sideKey(b.getSide())),
                            date, GameFormat.integer(b.getPlaces()))
                    : LanguageModLoader.format("ground_work_built_item", LanguageModLoader.getValue(nameKey(w.getKind())),
                            date));
        }
        return String.join(", ", parts);
    }

    /** @return the ground's record of the {@code nth} built work of a kind (0 first) with places, or null */
    private static com.rndmodgames.futtoboru.data.GroundBuilt recorded(Stadium ground, String kind, int nth) {
        int seen = 0;
        for (com.rndmodgames.futtoboru.data.GroundBuilt b : ground.getBuilt()) {
            if (kind.equals(b.getKind()) && seen++ == nth) {
                return b;
            }
        }
        return null;
    }

    /** A carried work: pays from the balance and puts the work under way. @return false when it cannot be done */
    public static boolean start(Club club, String kind, LocalDateTime now) {
        Work w = priced(kind);
        if (w == null || whyNot(club, kind, now) != null) {
            return false;
        }
        int loan = loanFor(club, kind);
        if (loan > 0) {
            Shortlists.receive(club, loan, now);
            club.getCommittee().setGroundLoan(new GroundLoan(kind, now, Shortlists.pounds(loan)));
        }
        Shortlists.book(club, w.costPence(), now);
        club.getCommittee().getGroundWorks().add(new GroundWork(kind, now, now.plusWeeks(w.weeks()), w.costPence(),
                w.places()));
        return true;
    }

    /**
     * Each day: a work whose date has come is built, the ground's capacity rises, and the player's club gets a letter.
     *
     * @return the works finished today
     */
    public static int daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        if (game == null || today == null) {
            return 0;
        }
        int done = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            ClubCommittee c = club.getCommittee();
            Stadium ground = club.getStadium();
            if (c == null || c.getGroundWorks().isEmpty()) {
                continue;
            }
            for (GroundWork w : new ArrayList<>(c.getGroundWorks())) {
                if (w.getReadyOn() == null || w.getReadyOn().isAfter(today)) {
                    continue;
                }
                c.getGroundWorks().remove(w);
                c.getGroundBuilt().add(w);
                if (PRESS.equals(w.getKind())) {
                    warmSupporters(club, today);
                }
                if (ground != null && ground.getCapacity() != null) {
                    int before = ground.getCapacity();
                    ground.setCapacity(Math.min(MAX_CAPACITY, before + w.getPlaces() + w.getDipped()));
                    recordBuilt(ground, w, ground.getCapacity() - before - w.getDipped(), today);
                }
                done++;
                if (messages != null && TeamSheets.isManaged(club, game)) {
                    messages.deliverMessage(readyLetter(club, ground, w, today));
                } else if (messages != null && GroundExtension.KIND.equals(w.getKind())) {
                    messages.deliverMessage(GroundExtension.news(club, ground, w, today)); // GP-09c
                }
            }
        }
        return done;
    }

    /** GRD-VIS: keeps the work with the ground, on the side the viewer draws it (least cover; placeholder rule, D30). */
    static void recordBuilt(Stadium ground, GroundWork w, int places, LocalDateTime today) {
        String side = places > 0 ? com.rndmodgames.futtoboru.match.ecs.view.GroundBuiltStands.pickSide(
                com.rndmodgames.futtoboru.match.ecs.view.GroundStands.generatedFor(ground), w.getKind()) : null;
        ground.getBuilt().add(new com.rndmodgames.futtoboru.data.GroundBuilt(w.getKind(), side, today.getYear(), places));
    }

    /**
     * STANDS-ALL (D31, GRD-VIS): a save made before GRD-VIS has its completed works in the committee record but none on
     * the ground. For each club whose ground holds fewer records than its committee has finished works, the missing
     * (earliest) works get a {@link com.rndmodgames.futtoboru.data.GroundBuilt} on the side {@link #recordBuilt} would
     * have picked, placed before the records already there. Idempotent: a second call finds nothing missing.
     *
     * @return how many records were added
     */
    public static int backfillBuilt(SaveGame game) {
        if (game == null) {
            return 0;
        }
        int added = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            ClubCommittee c = club.getCommittee();
            Stadium ground = club.getStadium();
            if (c == null || ground == null) {
                continue;
            }
            int missing = c.getGroundBuilt().size() - ground.getBuilt().size();
            if (missing <= 0) {
                continue;
            }
            List<com.rndmodgames.futtoboru.data.GroundBuilt> existing = new ArrayList<>(ground.getBuilt());
            ground.getBuilt().clear();
            for (int i = 0; i < missing; i++) {
                GroundWork w = c.getGroundBuilt().get(i);
                String side = w.getPlaces() > 0 ? com.rndmodgames.futtoboru.match.ecs.view.GroundBuiltStands.pickSide(
                        com.rndmodgames.futtoboru.match.ecs.view.GroundStands.generatedFor(ground), w.getKind()) : null;
                int year = w.getReadyOn() != null ? w.getReadyOn().getYear() : 0;
                ground.getBuilt().add(new com.rndmodgames.futtoboru.data.GroundBuilt(w.getKind(), side, year, w.getPlaces()));
                added++;
            }
            ground.getBuilt().addAll(existing);
        }
        return added;
    }

    private static void warmSupporters(Club club, LocalDateTime today) {
        com.rndmodgames.futtoboru.data.SupportersMood mood = com.rndmodgames.futtoboru.engine.fans.Supporters.of(club);
        mood.setMood(Math.min(100, mood.getMood() + PRESS_WARMTH));
        mood.addCauses(List.of(new com.rndmodgames.futtoboru.data.CommitteeMover(today, CAUSE_PRESS, true,
                PRESS_WARMTH, null)));
    }

    private static Message readyLetter(Club club, Stadium ground, GroundWork w, LocalDateTime today) {
        String what = LanguageModLoader.getValue(nameKey(w.getKind()));
        String word = LanguageModLoader.getValue(GroundView.capacityWordKey(
                GroundView.capacity(new GroundView.Facts(ground != null ? ground.getCapacity() : null, null, null,
                        GroundView.OWN_VISITS))));
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_READY);
        m.setSender(SENDER);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("ground_work_ready_title", what));
        String where = ground != null && ground.getName() != null ? ground.getName() : club.getName();
        if (w.getPlaces() == 0) { // GRD-02: fitted, no room added
            m.setPlainTextMessage(LanguageModLoader.format("ground_work_ready_body_fitted", what, where));
        } else {
            m.setPlainTextMessage(LanguageModLoader.format("ground_work_ready_body", what, where,
                    GameFormat.integer(w.getPlaces()), word));
        }
        m.setMessageTime(today);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** @return the capacity's word key once the work is built (for the proposal's line) */
    public static String wordAfter(Club club, String kind) {
        Work w = of(kind);
        Stadium ground = club != null ? club.getStadium() : null;
        if (w == null || ground == null || ground.getCapacity() == null) {
            return "ground_not_known";
        }
        Perception.Range r = GroundView.capacity(new GroundView.Facts(ground.getCapacity() + w.places(), null, null,
                GroundView.OWN_VISITS));
        return GroundView.capacityWordKey(r);
    }

    /**
     * ECO-INT (D31): the AI debt guard, one rule for every way an AI committee puts a work: it builds only with
     * {@link #AI_PURSE_TIMES} times the cost in hand (GRD-01b: or a loan its home gates can clear within the year).
     * The tabled-motion path had only "the balance meets the cost", so a small club's carried stand spent its whole
     * opening purse (Atlético Tucumán 1967: m$n 2.63M of 2.82M on the 15th of January).
     */
    public static boolean aiCanAfford(Club club, String kind, LocalDateTime now) {
        Work w = priced(kind);
        if (w == null || club == null) {
            return false;
        }
        java.math.BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
        boolean rich = balance.compareTo(Shortlists.pounds(w.costPence()).multiply(
                java.math.BigDecimal.valueOf(AI_PURSE_TIMES))) >= 0;
        int loan = loanFor(club, kind);
        return rich || (loan > 0 && gatesCanRepay(club, loan, now));
    }

    /**
     * D31: in the close season, on the day the AI secretaries meet (the 8th), each AI club with the cost
     * {@link #AI_PURSE_TIMES} times over in hand may put a work (chance {@link #AI_CHANCE}, the work drawn from those it
     * can pay), on the stream {@code committee-ground:<club>:<year-month>}. The vote is the same as the player's.
     *
     * @return the works put (carried or lost)
     */
    public static int aiMonthly(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || root == null || now.getDayOfMonth() != Motions.AI_DAY) {
            return 0;
        }
        int put = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getCommittee() == null || TeamSheets.isManaged(club, game) || !closeSeason(club, now)) {
                continue;
            }
            RandomSource rng = root.fork("committee-ground:" + (club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId())) + ":" + now.getYear() + "-"
                    + now.getMonthValue());
            if (rng.nextDouble() >= AI_CHANCE) {
                continue;
            }
            List<String> may = new ArrayList<>();
            for (Work w : PRICES) {
                if (whyNot(club, w.kind(), now) != null || Motions.whyNot(game, club, w.kind(), now) != null) {
                    continue;
                }
                if (aiCanAfford(club, w.kind(), now)) {
                    may.add(w.kind());
                }
            }
            if (!may.isEmpty() && Motions.put(game, club, may.get(rng.nextInt(may.size())), now, root) != null) {
                put++;
            }
        }
        return put;
    }
}
