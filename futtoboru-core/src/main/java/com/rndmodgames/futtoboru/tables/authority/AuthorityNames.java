package com.rndmodgames.futtoboru.tables.authority;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;

/**
 * FIX-REV3-ARG (REV3-04): the one reader of a governing body's name of the day. An authority row whose era body has a
 * {@code nameHistory} (the AAFL of 1893 is the Asociacion del Futbol Argentino from 1934) shows the dated name; every
 * other row, and a null day, shows the row's own name.
 */
public final class AuthorityNames {

    private AuthorityNames() {
    }

    /** the name {@code a} bore on {@code day}; "" for a null authority or a nameless row */
    public static String on(Authority a, LocalDate day) {
        if (a == null) {
            return "";
        }
        String own = a.getName() == null ? "" : a.getName();
        if (day == null || a.getDataId() == null) {
            return own;
        }
        LivingHistoryData data = Meetings.data();
        for (LivingHistoryData.Body b : data.bodies()) {
            if (a.getDataId().equals(b.authority()) && data.hasDatedNames(b.id())) {
                String dated = data.nameOn(b.id(), day);
                return dated == null ? own : dated;
            }
        }
        return own;
    }
}
