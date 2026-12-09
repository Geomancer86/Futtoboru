package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRF-12 (D73, TRANSFERS_ABROAD 2.2 and 5.4): the residency clock of {@code RESIDENCY(n)} (the FA's two years from
 * 1931 to 1978). A man who moves to a club in another country arrives there: {@link Person#getResidentIn()} and
 * {@link Person#getResidentSince()} are set on the day. A man with no clock (every man before his first move abroad,
 * and every man of an old save) has always lived where he plays: he is resident in his club's country for good, and
 * nowhere else. The entry gate ({@link TransferGates}) and the team sheet ({@link ForeignSheet}) read the clock; no
 * draw, so nothing moves in domestic play.
 * <p>
 * TRF-13: a free man (no club to leave) whom the buying club's body counts as a foreigner, joining it while its market
 * asks {@code RESIDENCY(n)}, arrives on the day too: his clock starts, he is engaged but kept off the sheet, and he is
 * registered to play once his n years have run (the "amateur, then register after two years" path, the Trautmann
 * path of TRANSFERS_ABROAD 5.4). A man who already lives there (a clock in that country, or his last club played
 * there) keeps what he has. Every club alike (D31); no rule, no foreigner, nothing changes.
 */
public final class Residency {

    /** a man who has always lived in a country: more years than any rule asks */
    static final int ALWAYS = 99;

    private Residency() {
    }

    /**
     * He moves from {@code from} to {@code to} on {@code day} (every club alike, D31): when the two clubs are in
     * different countries his clock starts in the new one. A move inside one country keeps his clock as it is; a free
     * man (no club to leave) starts one only as TRF-13 says (a foreigner under a residency rule).
     */
    public static void arrive(Player man, Club from, Club to, LocalDate day) {
        arrive(null, man, from, to, day);
    }

    /**
     * {@link #arrive(Player, Club, Club, LocalDate)}, with the game to find a free man's last club (TRF-13: a free man
     * whose last club played in {@code to}'s country has lived there, so no clock starts).
     */
    public static void arrive(SaveGame game, Player man, Club from, Club to, LocalDate day) {
        Person person = man != null ? man.getPerson() : null;
        if (person == null || day == null || to == null) {
            return;
        }
        if (from == null) {
            arriveFree(game, man, person, to, day);
            return;
        }
        String x = ContractCalendar.countryOf(from);
        String y = ContractCalendar.countryOf(to);
        if (x == null || y == null || x.equals(y) || y.equals(person.getResidentIn())) {
            return;
        }
        person.setResidentIn(y);
        person.setResidentSince(day.atStartOfDay());
    }

    /** TRF-13: a free man joining a club under a residency rule starts his clock there when he is its foreigner */
    private static void arriveFree(SaveGame game, Player man, Person person, Club to, LocalDate day) {
        String y = ContractCalendar.countryOf(to);
        if (y == null || y.equals(person.getResidentIn())) {
            return;
        }
        TransferMarkets.Market m = TransferMarkets.of(TransferMarkets.all(), y, day);
        if (m == null || !"RESIDENCY".equals(m.foreignImport()) || !ForeignSheet.foreigner(man, to, m)) {
            return;
        }
        Club last = game != null && person.getResidentIn() == null && person.getPreviousClubId() != null
                ? game.getClubById(person.getPreviousClubId()) : null;
        if (last != null && y.equals(ContractCalendar.countryOf(last))) {
            return; // he has always lived here: his last club played in this country
        }
        person.setResidentIn(y);
        person.setResidentSince(day.atStartOfDay());
    }

    /**
     * TRF-13: true when a residency rule lets {@code club} register the man to play on {@code day} (no rule, no
     * foreigner, or his years have run); the team sheet keeps him out until then ({@link ForeignSheet}).
     */
    public static boolean registered(Player man, Club club, LocalDate day) {
        return !ForeignSheet.residencyBarred(man, club, day);
    }

    /**
     * @param club the club he plays for (null: a free man)
     * @return the whole years he has lived in {@code country} on {@code day}: {@link #ALWAYS} where he has always
     *         lived, 0 where he does not live
     */
    public static int years(Player man, Club club, String country, LocalDate day) {
        Person person = man != null ? man.getPerson() : null;
        if (country == null || day == null) {
            return 0;
        }
        if (person == null || person.getResidentIn() == null || person.getResidentSince() == null) {
            return club != null && country.equals(ContractCalendar.countryOf(club)) ? ALWAYS : 0;
        }
        if (!country.equals(person.getResidentIn())) {
            return 0;
        }
        LocalDate since = person.getResidentSince().toLocalDate();
        return day.isBefore(since) ? 0 : (int) ChronoUnit.YEARS.between(since, day);
    }

    /** @return true when he has lived {@code n} years in {@code country} on {@code day} */
    public static boolean served(Player man, Club club, String country, int n, LocalDate day) {
        return years(man, club, country, day) >= n;
    }
}
