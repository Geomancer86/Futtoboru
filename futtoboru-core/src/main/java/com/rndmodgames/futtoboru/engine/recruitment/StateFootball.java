package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PersonBar;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-15 (D73, TRANSFERS_ABROAD 4 and 7): state football and amateurs abroad, on the market rows of
 * {@link TransferMarkets}.
 * <ul>
 * <li><b>No exits.</b> A body whose row says {@code exitAllowed = NONE} (the East bloc's {@code STATE} system) lets no
 * man sign abroad: {@link TransferGates}' exit gate refuses with its why line, and the Candidates screen's Abroad list
 * names those bodies ({@link #closedExits}).</li>
 * <li><b>Defectors.</b> A man who leaves such a body without its leave ({@link #defect}) is off his club's books and
 * barred by FIFA for the row's {@code defectorBarMonths} (absent: {@link #DEFAULT_BAR_MONTHS}, placeholder D30): a
 * {@link PersonBar} with its why line (the clearance gate refuses every move while it stands) and he cannot play
 * ({@code Availability}) until it runs out; then he is cleared.</li>
 * <li><b>Amateurs lost to the national side.</b> A man of a strictly amateur body ({@code amateur = STRICT}: Sweden,
 * Norway, Denmark after the war, Argentina to 1931) who turns professional with a club abroad is lost to his national
 * side ({@link #turnedPro}): the flag on his person ({@link Person#getAmateurLostTo()}) is read by the call-ups
 * ({@link #lostTo}).</li>
 * </ul>
 * Every club alike (D31): the bar and the flag are on the man, laid by the same move paths for AI clubs and the
 * player's. A country with no row (England, every 1888 club) is untouched: no draw, nothing changes in domestic play.
 */
public final class StateFootball {

    /** months a defector may not play when his body's row names none (placeholder D30: the Hungarians of 1956, ~18) */
    public static final int DEFAULT_BAR_MONTHS = 18;

    private StateFootball() {
    }

    // ------------------------------------------------------------------------------------------------ exits

    /** @return true when the body of {@code from} would let the man sign for a club abroad on {@code day} */
    public static boolean hasLeave(Player man, Club from, LocalDate day) {
        if (man == null || from == null || day == null) {
            return true;
        }
        TransferMarkets.Market sell = TransferMarkets.of(TransferMarkets.all(), ContractCalendar.countryOf(from), day);
        return TransferGates.exit(man, from, sell, day).passed();
    }

    /**
     * The bodies that let no man go abroad on {@code day} ({@code exitAllowed = NONE}), among the clubs of other
     * countries in the game: one why line each, in the order the clubs are met (empty when none).
     */
    public static List<String> closedExits(SaveGame game, Club mine, LocalDate day) {
        Map<String, String> lines = new LinkedHashMap<>();
        if (game == null || mine == null || day == null) {
            return new ArrayList<>();
        }
        Map<String, List<TransferMarkets.Market>> markets = TransferMarkets.all();
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club == null || !TransferGates.crossBorder(club, mine)) {
                continue;
            }
            String country = ContractCalendar.countryOf(club);
            if (lines.containsKey(country)) {
                continue;
            }
            TransferMarkets.Market m = TransferMarkets.of(markets, country, day);
            if (m != null && "NONE".equals(m.exitAllowed())) {
                lines.put(country, TransferGates.exit(null, club, m, day).why());
            }
        }
        return new ArrayList<>(lines.values());
    }

    // ------------------------------------------------------------------------------------------------ defectors

    /** @return the months a man who leaves {@code country}'s body without leave on {@code day} is barred */
    public static int barMonths(String country, LocalDate day) {
        TransferMarkets.Market m = TransferMarkets.of(TransferMarkets.all(), country, day);
        return m != null && m.defectorBarMonths() != null && m.defectorBarMonths() > 0 ? m.defectorBarMonths()
                : DEFAULT_BAR_MONTHS;
    }

    /**
     * The man leaves {@code from} on {@code day} without his body's leave: off its books, his engagement ended, and
     * FIFA bars him from playing anywhere for the body's {@link #barMonths}. A man whose body would have let him go is
     * no defector: nothing happens.
     *
     * @return the bar laid, or null when he had leave (or no club to leave)
     */
    public static PersonBar defect(SaveGame game, Player man, Club from, LocalDate day) {
        if (man == null || man.getPerson() == null || from == null || day == null || hasLeave(man, from, day)) {
            return null;
        }
        LocalDate until = day.plusMonths(barMonths(ContractCalendar.countryOf(from), day));
        PersonBar bar = new PersonBar(PersonBar.KIND_DEFECTOR, PersonBar.BODY_FIFA, day, until,
                PersonBar.REASON_DEFECTED);
        man.getPerson().getBars().add(bar);
        man.setDefectorBarUntil(until.atStartOfDay());
        PlayerContract c = man.getId() != null ? from.getContractForPlayer(man.getId()) : null;
        if (c != null) {
            c.setIsActive(false);
        }
        from.getPlayers().remove(man);
        man.getPerson().setPreviousClubId(from.getId());
        man.getPerson().setCurrentClubId(null);
        return bar;
    }

    /** @return the defector's bar standing on {@code day}, or null */
    public static PersonBar defectorBar(Player man, LocalDate day) {
        for (PersonBar b : Bars.of(man)) {
            if (PersonBar.KIND_DEFECTOR.equals(b.getKind()) && b.inForce(day)) {
                return b;
            }
        }
        return null;
    }

    /** @return true when a defector's bar keeps him from playing on {@code day} (null day: a bar not yet run out) */
    public static boolean barred(Player man, LocalDateTime day) {
        LocalDateTime until = man != null ? man.getDefectorBarUntil() : null;
        return until != null && (day == null || day.toLocalDate().isBefore(until.toLocalDate()));
    }

    /** Daily: a defector whose bar has run out by {@code today} is cleared to play. */
    public static void expire(Player man, LocalDateTime today) {
        if (man != null && today != null && man.getDefectorBarUntil() != null && !barred(man, today)) {
            man.setDefectorBarUntil(null);
        }
    }

    // ------------------------------------------------------------------------------------------------ amateurs

    /**
     * The man signs professional terms with {@code to} on {@code day} (every move path, every club): when his own
     * body (his nationality) is strictly amateur on the day and {@code to} plays in another country (not two home
     * nations), he is lost to his national side from the day. Once lost, kept.
     *
     * @return true when he was lost by this move
     */
    public static boolean turnedPro(Player man, Club to, boolean professional, LocalDate day) {
        Person person = man != null ? man.getPerson() : null;
        if (!professional || person == null || to == null || day == null || person.getAmateurLostTo() != null) {
            return false;
        }
        String home = nationality(person);
        String abroad = ContractCalendar.countryOf(to);
        if (home == null || abroad == null || home.equals(abroad)
                || com.rndmodgames.futtoboru.engine.country.CountryFacts.bothIn(home, abroad,
                        TransferGates.HOME_NATIONS)) {
            return false;
        }
        TransferMarkets.Market m = TransferMarkets.of(TransferMarkets.all(), home, day);
        if (m == null || !"STRICT".equals(m.amateur())) {
            return false;
        }
        person.setAmateurLostTo(home);
        person.setAmateurLostSince(day.atStartOfDay());
        return true;
    }

    /** @return true when the man was lost to {@code country}'s national side by turning professional abroad */
    public static boolean lostTo(Player man, String country) {
        Person person = man != null ? man.getPerson() : null;
        return person != null && country != null && country.equals(person.getAmateurLostTo());
    }

    /** @return the line saying he was lost to his national side and since when, or null when he was not */
    public static String lostLine(Player man) {
        Person person = man != null ? man.getPerson() : null;
        if (person == null || person.getAmateurLostTo() == null) {
            return null;
        }
        Country c = person.getCountry();
        String side = c != null && person.getAmateurLostTo().equals(c.getDataId()) && c.getCommonName() != null
                ? c.getCommonName() : person.getAmateurLostTo();
        return LanguageModLoader.format("trf15_lost_to_side", side, person.getAmateurLostSince() != null
                ? GameFormat.longDate(person.getAmateurLostSince().toLocalDate()) : "?");
    }

    private static String nationality(Person person) {
        Country c = person.getCountry();
        return c != null ? c.getDataId() : null;
    }
}
