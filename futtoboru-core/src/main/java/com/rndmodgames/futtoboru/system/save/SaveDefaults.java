package com.rndmodgames.futtoboru.system.save;

import java.util.Collection;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;

/** PT-E01: load fix-ups for optional fields an older save left empty (additive, no save version bump). */
public final class SaveDefaults {

    private SaveDefaults() {
    }

    /**
     * Gives every person without a country his club's country, else {@code fallback} (england); a missing current
     * country becomes the person's country.
     *
     * @return how many persons were changed
     */
    public static int fillMissingCountry(Collection<Person> people, Function<Long, Club> clubById, Country fallback) {
        int n = 0;
        for (Person p : people) {
            if (p == null) {
                continue;
            }
            boolean changed = false;
            if (p.getCountry() == null) {
                Club club = p.getCurrentClubId() == null ? null : clubById.apply(p.getCurrentClubId());
                Country c = club != null && club.getCountry() != null ? club.getCountry() : fallback;
                if (c != null) {
                    p.setCountry(c);
                    changed = true;
                }
            }
            if (p.getCurrentCountry() == null && p.getCountry() != null) {
                p.setCurrentCountry(p.getCountry());
                changed = true;
            }
            if (changed) {
                n++;
            }
        }
        return n;
    }
}
