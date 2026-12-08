package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.data.PersonBar;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-14 (D73, TRANSFERS_ABROAD 6.2): strikes and outlaw leagues, as dated rules on the transfer market.
 * <ul>
 * <li><b>The 1948 Argentine players' strike</b> (era event {@code afa-1948-players-strike}): while it lasts, a man of an
 * Argentine club weighs an approach from abroad as more welcome ({@link #strikePull}, read by {@link ForeignAnswer}).</li>
 * <li><b>El Dorado</b>: a body outside FIFA ({@code outsideFifa} of its market row, Colombia's DiMayor 1949-54) signs a
 * man from a FIFA body with no clearance and so with <b>no fee</b> ({@link #noFee}, read by {@link Poaching#fee}); the man
 * who goes is an <b>outlaw</b>: a FIFA bar from the day he moves ({@link #outlaw}, read by {@link TransferGates}'s
 * clearance gate), so no club inside FIFA may engage him. El Dorado clubs also approach more often
 * ({@link #approachScale}).</li>
 * <li><b>The Pact of Lima amnesty</b>: the outlaw bars are lifted on {@link #amnesty()} ({@link #amnesty}; a bar read on
 * or after that day no longer stands, {@link Bars#standing}).</li>
 * </ul>
 * Every number and day is a placeholder (D30, verify). The same rules for AI clubs and the player's (D31): they sit on
 * the move paths every club uses ({@link Poaching}). England and every FIFA-to-FIFA move are unchanged.
 */
public final class OutlawLeagues {

    /** the country whose union struck in 1948 */
    static final String STRIKE_COUNTRY = "argentina";
    /** the 1948 strike's first day: placeholder (D30, verify the day; month of the era event) */
    public static LocalDate strikeFrom() {
        return EraRules.dateParam(null, STRIKE_COUNTRY, "league.strikeFrom");
    }
    /** the day after the strike ended: placeholder (D30, verify) */
    public static LocalDate strikeTo() {
        return EraRules.dateParam(null, STRIKE_COUNTRY, "league.strikeTo");
    }
    /** how much more welcome an approach from abroad is while his union is on strike: placeholder (D30) */
    static final double STRIKE_PULL = 1.6;
    /** an El Dorado club looks for men this many times as often: placeholder (D30) */
    static final double EL_DORADO_APPROACHES = 3.0;
    /** the Pact of Lima (1951): the outlaws' bars are lifted on this day; placeholder (D30, verify the day) */
    public static LocalDate amnesty() {
        return EraRules.dateParam(null, null, "league.outlawAmnestyFrom");
    }

    static final String KEY = "trf14_";

    private OutlawLeagues() {
    }

    /** @return true while the 1948 Argentine players' strike runs on {@code day} */
    public static boolean striking(LocalDate day) {
        return day != null && !day.isBefore(strikeFrom()) && day.isBefore(strikeTo());
    }

    /** @return the pull on a man of {@code own} towards an approach from abroad: {@link #STRIKE_PULL} in the strike, else 1 */
    public static double strikePull(Club own, LocalDate day) {
        return striking(day) && STRIKE_COUNTRY.equals(ContractCalendar.countryOf(own)) ? STRIKE_PULL : 1.0;
    }

    /** @return true when the club's body is outside FIFA on {@code day} (and FIFA exists) */
    public static boolean outsideFifa(Club club, LocalDate day) {
        if (club == null || day == null || day.isBefore(TransferGates.FIFA_FROM)) {
            return false;
        }
        TransferMarkets.Market m = TransferMarkets.of(TransferMarkets.all(), ContractCalendar.countryOf(club), day);
        return m != null && m.outsideFifa();
    }

    /**
     * @return true when {@code buyer}, outside FIFA, takes a man from {@code seller}, a FIFA body, across a border: no
     *         clearance, so no fee to his club, and he goes on his own answer
     */
    public static boolean noFee(Club seller, Club buyer, LocalDate day) {
        return seller != null && buyer != null && TransferGates.crossBorder(seller, buyer) && outsideFifa(buyer, day)
                && !outsideFifa(seller, day);
    }

    /** @return true when the move makes him an outlaw (an El Dorado move before the amnesty) */
    public static boolean laysBar(Club from, Club to, LocalDate day) {
        return day != null && day.isBefore(amnesty()) && noFee(from, to, day);
    }

    /** @return the weekly approach chance of {@code buyer} scaled for an El Dorado club */
    public static double approachScale(Club buyer, LocalDate day) {
        return outsideFifa(buyer, day) ? EL_DORADO_APPROACHES : 1.0;
    }

    /** @return the outlaw bar standing on him on {@code day}, or null */
    public static PersonBar outlawBar(Player man, LocalDate day) {
        for (PersonBar b : Bars.inForce(man, day)) {
            if (PersonBar.KIND_OUTLAW.equals(b.getKind())) {
                return b;
            }
        }
        return null;
    }

    /**
     * The man went from {@code from} to {@code to} on {@code day}: an El Dorado move makes him an outlaw, barred by
     * FIFA (once; a man already barred keeps his first bar).
     *
     * @return true when a bar was laid
     */
    public static boolean outlaw(Player man, Club from, Club to, LocalDate day) {
        if (man == null || man.getPerson() == null || !laysBar(from, to, day) || outlawBar(man, day) != null) {
            return false;
        }
        man.getPerson().getBars().add(new PersonBar(PersonBar.KIND_OUTLAW, TransferGates.BODY_FIFA, day, null,
                PersonBar.REASON_EL_DORADO));
        return true;
    }

    /** @return the line of an outcome letter when the move makes him an outlaw, else null */
    public static String outlawLine(Club from, Club to, LocalDate day) {
        return laysBar(from, to, day) ? LanguageModLoader.format(KEY + "outlaw_line", to.getName()) : null;
    }

    /** @return the line added to a man's answer from abroad while his union is on strike, else null */
    public static String strikeLine(Club own, LocalDate day) {
        return strikePull(own, day) > 1.0 ? LanguageModLoader.getValue(KEY + "strike_line") : null;
    }

    /**
     * The Pact of Lima amnesty: on {@link #amnesty()} every outlaw bar still standing is lifted from that day, for every
     * man of the game (AI clubs' men alike, D31). A day before it changes nothing.
     *
     * @return how many bars were lifted
     */
    public static int amnesty(SaveGame game, LocalDate day) {
        if (game == null || day == null || day.isBefore(amnesty())) {
            return 0;
        }
        int n = 0;
        if (game.getAllPlayers() != null) {
            for (Player p : game.getAllPlayers()) {
                n += lift(p);
            }
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club != null && club.getPlayers() != null) {
                for (Player p : club.getPlayers()) {
                    n += lift(p);
                }
            }
        }
        return n;
    }

    /** The day's step: the amnesty on its day (a later read already treats the bars as lifted, {@link Bars#standing}). */
    static void daily(SaveGame game, LocalDate day) {
        if (amnesty().equals(day)) {
            amnesty(game, day);
        }
    }

    private static int lift(Player p) {
        int n = 0;
        for (PersonBar b : Bars.of(p)) {
            if (PersonBar.KIND_OUTLAW.equals(b.getKind()) && b.getUntil() == null) {
                b.setUntil(amnesty());
                n++;
            }
        }
        return n;
    }
}
