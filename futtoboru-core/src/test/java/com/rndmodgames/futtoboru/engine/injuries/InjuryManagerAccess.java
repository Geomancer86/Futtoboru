package com.rndmodgames.futtoboru.engine.injuries;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;

/** Test access to the package-private {@link InjuryManager#replaced} (FIX-MATCHREV). */
public final class InjuryManagerAccess {

    private InjuryManagerAccess() {
    }

    public static boolean replaced(Match match, Club club, Player p, InjuryKind kind) {
        return InjuryManager.replaced(match, club, p, kind);
    }
}
