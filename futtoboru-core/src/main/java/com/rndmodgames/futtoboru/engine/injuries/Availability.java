package com.rndmodgames.futtoboru.engine.injuries;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;

/**
 * G-02: whether a man can be picked on a day, and why not. The one availability API: the instant result, the AI and
 * the player's team sheet (G-01 {@code TeamSheets.isAvailable}) all ask here, for every club alike. Today the only
 * reasons are an injury and (R-07) a registration not yet approved; a later reason (suspension, away at work...) is
 * one more {@link Reason}.
 */
public final class Availability {

    /** Men on a side (no substitutes in 1888: a club that cannot raise eleven plays short). */
    public static final int SIDE = 11;

    public enum Reason {
        AVAILABLE("availability_available"),
        INJURED("availability_injured"),
        /** R-07: signed, his registration not yet approved */
        UNREGISTERED("availability_unregistered"),
        /** DIS-01: left out by the club (a discipline case) */
        SUSPENDED("availability_suspended"),
        /** DIS-02: suspended by the FA commission (a letter with dates) */
        FA_SUSPENDED("availability_fa_suspended"),
        /** MOR-02: gone home, unhappy */
        AWAY("availability_away"),
        /** VH-5a: in a retreat for the drink */
        IN_RETREAT("availability_retreat"),
        /** TRF-15: barred by FIFA for leaving his body without its leave (a defector), until the bar runs out */
        DEFECTOR_BAR("availability_defector_bar"),
        /** CALL-UP (D44): away with his country for an international on that day */
        CALLED_UP("availability_called_up"),
        /**
         * TRF-06: signed after the competition's transfer deadline: may not play in it this season. Match-scoped
         * ({@code TransferDeadline}): {@link Availability#of} never returns it; the team sheet asks per match.
         */
        DEADLINE("availability_deadline"),
        /**
         * TRF-12: a foreign man the rules keep out of the match (residency not yet run, or the sheet already holds the
         * foreigners its body allows). Match-scoped ({@code ForeignSheet}): {@link Availability#of} never returns it.
         */
        FOREIGN("availability_foreign");

        private final String labelKey;

        Reason(String labelKey) {
            this.labelKey = labelKey;
        }

        public String labelKey() {
            return labelKey;
        }
    }

    /** A man's availability on one day. */
    public static final class Status {
        private final Reason reason;
        private final PlayerInjury injury;
        private final int daysLeft;

        Status(Reason reason, PlayerInjury injury, int daysLeft) {
            this.reason = reason;
            this.injury = injury;
            this.daysLeft = daysLeft;
        }

        public boolean isAvailable() {
            return reason == Reason.AVAILABLE;
        }

        public Reason getReason() {
            return reason;
        }

        /** The injury keeping him out, or null. */
        public PlayerInjury getInjury() {
            return injury;
        }

        /** Days until he is available again (0 when he is). */
        public int getDaysLeft() {
            return daysLeft;
        }

        /** The first day he is available again, or null when he is. */
        public LocalDateTime getUntil() {
            return injury != null ? injury.getUntil() : null;
        }
    }

    private static final Status AVAILABLE = new Status(Reason.AVAILABLE, null, 0);

    private Availability() {
    }

    /** @return the man's availability on that day (by date: the time of day does not matter) */
    public static Status of(Player player, LocalDateTime date) {
        PlayerInjury injury = player != null ? player.getInjury() : null;
        if (player != null && player.getRegistrationDue() != null && (date == null
                || date.toLocalDate().isBefore(player.getRegistrationDue().toLocalDate()))) {
            long left = date == null ? 1 : java.time.temporal.ChronoUnit.DAYS.between(date.toLocalDate(),
                    player.getRegistrationDue().toLocalDate());
            return new Status(Reason.UNREGISTERED, null, (int) Math.max(1, left));
        }
        if (player != null && player.getSuspendedUntil() != null && (date == null
                || !date.toLocalDate().isAfter(player.getSuspendedUntil().toLocalDate()))) {
            return new Status(Reason.SUSPENDED, null, 1);
        }
        if (player != null && player.getFaBanUntil() != null && (date == null
                || !date.toLocalDate().isAfter(player.getFaBanUntil().toLocalDate()))) {
            long left = date == null ? 1 : java.time.temporal.ChronoUnit.DAYS.between(date.toLocalDate(),
                    player.getFaBanUntil().toLocalDate()) + 1;
            return new Status(Reason.FA_SUSPENDED, null, (int) Math.max(1, left));
        }
        if (player != null && player.getAwayUntil() != null && (date == null
                || !date.toLocalDate().isAfter(player.getAwayUntil().toLocalDate()))) {
            return new Status(Reason.AWAY, null, 1);
        }
        if (player != null && player.getRetreatUntil() != null && (date == null
                || !date.toLocalDate().isAfter(player.getRetreatUntil().toLocalDate()))) {
            long left = date == null ? 1 : java.time.temporal.ChronoUnit.DAYS.between(date.toLocalDate(),
                    player.getRetreatUntil().toLocalDate()) + 1;
            return new Status(Reason.IN_RETREAT, null, (int) Math.max(1, left));
        }
        if (player != null && player.getDefectorBarUntil() != null && (date == null
                || date.toLocalDate().isBefore(player.getDefectorBarUntil().toLocalDate()))) {
            long left = date == null ? 1 : java.time.temporal.ChronoUnit.DAYS.between(date.toLocalDate(),
                    player.getDefectorBarUntil().toLocalDate());
            return new Status(Reason.DEFECTOR_BAR, null, (int) Math.max(1, left));
        }
        // NAT-05 (D88): away with his country from the assemble day to the release day (the match day alone when
        // his call-up has no window)
        if (player != null && player.getCallUpDate() != null) {
            java.time.LocalDate from = player.callUpAwayFrom();
            java.time.LocalDate until = player.callUpAwayUntil();
            if (date == null ? player.isCallUpActive()
                    : !date.toLocalDate().isBefore(from) && !date.toLocalDate().isAfter(until)) {
                long left = date == null ? 1
                        : java.time.temporal.ChronoUnit.DAYS.between(date.toLocalDate(), until) + 1;
                return new Status(Reason.CALLED_UP, null, (int) Math.max(1, left));
            }
        }
        if (injury == null || injury.getUntil() == null || date == null) {
            return AVAILABLE;
        }
        long left = java.time.temporal.ChronoUnit.DAYS.between(date.toLocalDate(), injury.getUntil().toLocalDate());
        return left > 0 ? new Status(Reason.INJURED, injury, (int) left) : AVAILABLE;
    }

    public static boolean isAvailable(Player player, LocalDateTime date) {
        return of(player, date).isAvailable();
    }

    /**
     * Today's availability without a date: he is out while he has an injury record (the daily recovery clears it on
     * the day he is fit, before that day's matches), he is suspended by the club (DIS-01, cleared the day after the
     * match he is left out of), he is away with his country (CALL-UP; NAT-05: from the assemble to the release day) or his registration is pending (R-07: approved on the day, before
     * that day's matches). Used by G-01 {@code TeamSheets.isAvailable}.
     */
    public static boolean isAvailable(Player player) {
        return player != null && player.getInjury() == null && player.getRegistrationDue() == null
                && player.getSuspendedUntil() == null && player.getFaBanUntil() == null && player.getAwayUntil() == null
                && player.getDefectorBarUntil() == null // TRF-15
                && !player.isCallUpActive();
    }

    /** @return the club's men available on that day, in squad order */
    public static List<Player> available(Club club, LocalDateTime date) {
        if (club == null || club.getPlayers() == null) {
            return Collections.emptyList();
        }
        List<Player> out = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && isAvailable(p, date)) {
                out.add(p);
            }
        }
        return out;
    }
}
