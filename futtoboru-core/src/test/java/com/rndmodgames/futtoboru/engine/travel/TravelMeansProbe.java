package com.rndmodgames.futtoboru.engine.travel;

import com.rndmodgames.futtoboru.data.Club;

/** test door to the package-private means cut of {@link Travel} */
public final class TravelMeansProbe {
    private TravelMeansProbe() {
    }

    public static int affordable(int pence, Club club) {
        return Travel.affordable(pence, club);
    }
}
