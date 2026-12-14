package com.rndmodgames.futtoboru.engine.committee;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.SaveGame;

/** Test-only door to CommitteeManager's package-private CUP65-09 helpers. */
public final class CommitteeTestAccess {
    private CommitteeTestAccess() {
    }

    public static boolean finalsPending(Club club, LocalDateTime today) {
        return CommitteeManager.finalsPending(club, today);
    }

    public static int trophyKind(SaveGame game, Club club, LocalDateTime from) {
        return CommitteeManager.trophyKind(game, club, from);
    }
}
