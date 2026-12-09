package com.rndmodgames.futtoboru.engine.grounds;

import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Provenance;

/**
 * HON-a (D82 Q-7): which figures of a ground rest on sourced history and which are estimates, read from the data and
 * never invented. A ground record may list the figures that are game estimates in its optional {@code estimates}
 * array ({@code capacity}, {@code value}, {@code landValue}, {@code annualRent}); its capacity history says the same
 * through each step's {@code confidence}, and a record gate through its own {@code confidence}.
 */
public final class GroundEstimates {

    /** the optional ground field that lists the figures that are estimates */
    public static final String FIELD = "estimates";
    public static final String CAPACITY = "capacity";
    public static final String VALUE = "value";
    public static final String RENT = "annualRent";

    private GroundEstimates() {
    }

    /** @return the season the career starts in (the key the data's grounds are read at), or Integer.MAX_VALUE if unknown */
    public static int startYear(GameData data) {
        DataRecord season = data == null || data.startSeason() == null ? null
                : data.get(GameData.SEASON, data.startSeason());
        if (season == null || season.str("start") == null) {
            return Integer.MAX_VALUE;
        }
        return SeasonCalendar.defaultStartYearOf(LocalDateTime.parse(season.str("start")).toLocalDate());
    }

    /** @return true when {@code confidence} is not a sourced grade (a guess or an estimate) */
    public static boolean weak(String confidence) {
        return Provenance.GUESS.equals(confidence) || "estimate".equals(confidence);
    }

    /** @return true when the ground record's {@code field} is a game estimate for the season starting in {@code startYear} */
    public static boolean estimated(DataRecord ground, String field, int startYear) {
        if (ground == null) {
            return false;
        }
        if (CAPACITY.equals(field)) {
            GroundHistory.Step inForce = null;
            for (GroundHistory.Step s : GroundHistory.of(ground).steps()) {
                if (s.from() <= startYear) {
                    inForce = s;
                }
            }
            if (inForce != null) {
                return weak(inForce.confidence());
            }
            if (ground.integer(CAPACITY) == null) {
                return true; // the default ground capacity (placeholder, D30) stands in
            }
        }
        List<String> listed = ground.strs(FIELD);
        return listed != null && listed.contains(field);
    }

    /** @return true when the ground's record gate in the data is a guess or an estimate */
    public static boolean recordGateEstimated(DataRecord ground) {
        GroundHistory.RecordGate gate = GroundHistory.of(ground).recordGate();
        return gate != null && weak(gate.confidence());
    }
}
