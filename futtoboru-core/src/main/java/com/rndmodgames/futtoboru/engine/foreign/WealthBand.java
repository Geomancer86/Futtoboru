package com.rndmodgames.futtoboru.engine.foreign;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.AiSquad;

/**
 * LD-08 (D73, LEAGUE_DETAIL section 3.2 "Squads": "no finances beyond a wealth band"): how rich an AI club of a
 * Squads league is, in words and 1-5 stars (D46). When its league rises to Full, its books open from the band
 * ({@link DetailMaterialiser#raiseToFull}): the opening balance, the ground, the men's and staff's pay and the gate.
 * A club's band is read once from its squad's place in its league (the strongest fifth rich, the weakest poor) and
 * kept on the saved squad ({@link AiSquad#getWealthBand()}).
 *
 * <p>Every figure is in engine pounds (converted to the club's book money where it is booked, ECO-06) and is a
 * {@code placeholder} (D30) until ECONOMY_1965 calibration sets them per country and era.
 */
public enum WealthBand {

    /** opening balance, ground capacity, ground value, a middling man's weekly wage, a staff man's weekly pence,
     *  the share of the ground a home match fills, the price of a seat */
    POOR(1, "500", 6000, "8000", "6", 1200, 0.30, "0.10"),
    MODEST(2, "2000", 12000, "20000", "10", 1800, 0.35, "0.12"),
    COMFORTABLE(3, "6000", 20000, "45000", "15", 2400, 0.40, "0.15"),
    WEALTHY(4, "15000", 32000, "90000", "22", 3600, 0.45, "0.18"),
    RICH(5, "40000", 50000, "180000", "32", 4800, 0.50, "0.22");

    private final int stars;
    private final BigDecimal opening;
    private final int capacity;
    private final BigDecimal groundValue;
    private final BigDecimal wage;
    private final int staffPence;
    private final double crowd;
    private final BigDecimal price;

    WealthBand(int stars, String opening, int capacity, String groundValue, String wage, int staffPence, double crowd,
            String price) {
        this.stars = stars;
        this.opening = new BigDecimal(opening);
        this.capacity = capacity;
        this.groundValue = new BigDecimal(groundValue);
        this.wage = new BigDecimal(wage);
        this.staffPence = staffPence;
        this.crowd = crowd;
        this.price = new BigDecimal(price);
    }

    /** @return the save id ("poor" .. "rich") */
    public String id() {
        return name().toLowerCase();
    }

    /** @return 1 (poor) to 5 (rich) */
    public int stars() {
        return stars;
    }

    /** @return the language key of its word */
    public String wordKey() {
        return "wealth_band_" + id();
    }

    /** @return the band of a save id, or null */
    public static WealthBand of(String id) {
        for (WealthBand b : values()) {
            if (b.id().equals(id)) {
                return b;
            }
        }
        return null;
    }

    /** @return the band of a place in the league: {@code share} 0 (the weakest) to 1 (the strongest), in fifths */
    public static WealthBand ofShare(double share) {
        int i = (int) Math.floor(Math.max(0, Math.min(0.999, share)) * values().length);
        return values()[i];
    }

    /** in engine pounds */
    public BigDecimal opening() {
        return opening;
    }

    public int capacity() {
        return capacity;
    }

    /** in engine pounds */
    public BigDecimal groundValue() {
        return groundValue;
    }

    /** a middling man's weekly wage in engine pounds (a man's own wage moves with his rating) */
    public BigDecimal wage() {
        return wage;
    }

    /** a staff man's weekly wage in engine pence (the trainer-wage map's unit) */
    public int staffPence() {
        return staffPence;
    }

    /** the share of the ground a home league match fills */
    public double crowd() {
        return crowd;
    }

    /** the price of a seat in engine pounds */
    public BigDecimal price() {
        return price;
    }

    /**
     * Gives each squad of a league its band when it has none, by its strength's place among them (ties by club id),
     * and keeps it on the squad; a squad with a band keeps it.
     *
     * @return the band of each squad
     */
    public static Map<AiSquad, WealthBand> assign(List<AiSquad> league) {
        List<AiSquad> ranked = new ArrayList<>(league);
        ranked.sort(Comparator.comparingDouble(AiSquads::strength).thenComparing(AiSquad::getClubId,
                Comparator.reverseOrder()));
        Map<AiSquad, WealthBand> out = new IdentityHashMap<>();
        int n = ranked.size();
        for (int i = 0; i < n; i++) {
            AiSquad s = ranked.get(i);
            WealthBand kept = of(s.getWealthBand());
            if (kept == null) {
                kept = ofShare(n <= 1 ? 0.5 : i / (double) (n - 1));
                s.setWealthBand(kept.id());
            }
            out.put(s, kept);
        }
        return out;
    }
}
