package com.rndmodgames.futtoboru.engine.grounds;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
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

/**
 * GRD-01a: close-season ground works. The secretary proposes a work as a motion ({@link Motions}, the kinds below),
 * the committee votes, a carried work is paid from the balance at once and is ready on a date; on that day the
 * ground's capacity rises and a letter says so. Works are put only in the close season ({@link #CLOSE_SEASON_FROM} to
 * {@link #CLOSE_SEASON_TO}), one at a time, and never past {@link #MAX_CAPACITY}. AI clubs do the same by their
 * balance (D31, {@link #aiMonthly}). The price list is a placeholder (D30): the secretary has no sourced prices yet.
 */
public final class GroundWorks {

    public static final String STAND = "ground_stand";
    public static final String BANKING = "ground_banking";
    public static final String FENCING = "ground_fencing";
    public static final String PRESS = "ground_press";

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
            new Work(PRESS, 80 * 240, 200, 2));
    public static final List<String> KINDS = List.of(STAND, BANKING, FENCING, PRESS);

    /** the close season, in months of the year (May to August; placeholder) */
    public static final int CLOSE_SEASON_FROM = 5;
    public static final int CLOSE_SEASON_TO = 8;
    /** a ground is not built past this many people (placeholder) */
    public static final int MAX_CAPACITY = 40000;
    /** an AI club builds only with this many times the cost in hand (the AI debt guard) */
    static final int AI_PURSE_TIMES = 5;
    static final double AI_CHANCE = 0.5;
    public static final String MSG_READY = "GROUND_WORK_READY";
    public static final String SENDER = "committee";

    private GroundWorks() {
    }

    /** @return the bundle key naming a work */
    public static String nameKey(String kind) {
        return STAND.equals(kind) ? "motion_kind_ground_stand" : BANKING.equals(kind) ? "motion_kind_ground_banking"
                : FENCING.equals(kind) ? "motion_kind_ground_fencing" : "motion_kind_ground_press";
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

    public static boolean closeSeason(LocalDateTime now) {
        return now != null && now.getMonthValue() >= CLOSE_SEASON_FROM && now.getMonthValue() <= CLOSE_SEASON_TO;
    }

    /** @return the work under way at the club, or null */
    public static GroundWork underWay(Club club) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        return c == null || c.getGroundWorks().isEmpty() ? null : c.getGroundWorks().get(0);
    }

    /** @return the bundle key of why this work cannot be put now, or null when it can (the month's motion is checked by Motions) */
    public static String whyNot(Club club, String kind, LocalDateTime now) {
        Work w = of(kind);
        Stadium ground = club != null ? club.getStadium() : null;
        if (w == null || ground == null || ground.getCapacity() == null) {
            return "motion_ground_none";
        }
        if (!closeSeason(now)) {
            return "motion_ground_season";
        }
        if (underWay(club) != null) {
            return "motion_ground_building";
        }
        if (ground.getCapacity() + w.places() > MAX_CAPACITY) {
            return "motion_ground_full";
        }
        java.math.BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : java.math.BigDecimal.ZERO;
        return balance.compareTo(Shortlists.pounds(w.costPence())) >= 0 ? null : "motion_no_money";
    }

    /** A carried work: pays from the balance and puts the work under way. @return false when it cannot be done */
    public static boolean start(Club club, String kind, LocalDateTime now) {
        Work w = of(kind);
        if (w == null || whyNot(club, kind, now) != null) {
            return false;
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
                if (ground != null && ground.getCapacity() != null) {
                    ground.setCapacity(Math.min(MAX_CAPACITY, ground.getCapacity() + w.getPlaces()));
                }
                done++;
                if (messages != null && TeamSheets.isManaged(club, game)) {
                    messages.deliverMessage(readyLetter(club, ground, w, today));
                }
            }
        }
        return done;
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
        m.setPlainTextMessage(LanguageModLoader.format("ground_work_ready_body", what,
                ground != null && ground.getName() != null ? ground.getName() : club.getName(),
                GameFormat.integer(w.getPlaces()), word));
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
     * D31: in the close season, on the day the AI secretaries meet (the 8th), each AI club with the cost
     * {@link #AI_PURSE_TIMES} times over in hand may put a work (chance {@link #AI_CHANCE}, the work drawn from those it
     * can pay), on the stream {@code committee-ground:<club>:<year-month>}. The vote is the same as the player's.
     *
     * @return the works put (carried or lost)
     */
    public static int aiMonthly(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || root == null || now.getDayOfMonth() != Motions.AI_DAY || !closeSeason(now)) {
            return 0;
        }
        int put = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getCommittee() == null || TeamSheets.isManaged(club, game)) {
                continue;
            }
            RandomSource rng = root.fork("committee-ground:" + (club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId())) + ":" + now.getYear() + "-"
                    + now.getMonthValue());
            if (rng.nextDouble() >= AI_CHANCE) {
                continue;
            }
            List<String> may = new ArrayList<>();
            for (Work w : PRICES) {
                java.math.BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance()
                        : java.math.BigDecimal.ZERO;
                if (whyNot(club, w.kind(), now) == null && Motions.whyNot(game, club, w.kind(), now) == null
                        && balance.compareTo(Shortlists.pounds(w.costPence()).multiply(
                                java.math.BigDecimal.valueOf(AI_PURSE_TIMES))) >= 0) {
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
