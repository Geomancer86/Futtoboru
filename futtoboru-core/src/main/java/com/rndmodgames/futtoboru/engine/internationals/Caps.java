package com.rndmodgames.futtoboru.engine.internationals;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.CapRecord;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-09 (D88): caps and international goals. {@link InternationalPlay} calls {@link #award} for each played match;
 * {@link #lines} words a man's record for his profile. Only the men of the XI get a cap (the stand-in's bench is not
 * recorded); a scorer outside the XI gets no goal here.
 */
public final class Caps {

    /** Placeholder (D30): reputation a cap adds (the existing {@code Person.reputation} fame path), capped at 98. */
    static final int FAME_PER_CAP = 1;
    private static final int FAME_MAX = 98;

    private Caps() {
    }

    /**
     * @param xi       the men who started for {@code country}
     * @param scorers  person ids of its scorers, one per goal
     */
    public static void award(List<Player> xi, List<Long> scorers, String country, String opponent, String date) {
        for (Player p : xi) {
            Person person = p.getPerson();
            if (person == null) {
                continue;
            }
            record(p, country).cap(date, opponent);
            person.setReputation(Math.min(FAME_MAX, person.getReputation() + FAME_PER_CAP));
        }
        for (Long id : scorers) {
            for (Player p : xi) {
                if (p.getPerson() != null && id.equals(p.getPerson().getId())) {
                    record(p, country).goal();
                    break;
                }
            }
        }
    }

    private static CapRecord record(Player p, String country) {
        for (CapRecord r : p.getCapRecords()) {
            if (country.equals(r.getCountry())) {
                return r;
            }
        }
        CapRecord r = new CapRecord(country);
        p.getCapRecords().add(r);
        return r;
    }

    /** @return the record in words per country (empty for a man never capped) */
    public static List<String> lines(Player p) {
        List<String> out = new ArrayList<>();
        for (CapRecord r : p.getCapRecords()) {
            if (r.getCaps() == 0) {
                continue;
            }
            String first = r.getFirstDate() == null ? "" : r.getFirstDate().substring(0, 4);
            out.add(LanguageModLoader.format("nat66c_line", NationalWords.capsAndGoals(r.getCaps(), r.getGoals()),
                    CallUps.countryName(r.getCountry()), first, CallUps.countryName(r.getFirstOpponent()))); // NAT66C-07
        }
        return out;
    }
}
