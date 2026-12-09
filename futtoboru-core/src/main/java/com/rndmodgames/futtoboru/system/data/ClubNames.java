package com.rndmodgames.futtoboru.system.data;

import java.util.List;

/**
 * FIX-DATED-NAMES: the one place a club's shown name is resolved by the game year, for every world (the start
 * season, companion packs, background and arriving clubs). A club's record {@code name} is the name of its first
 * pack; its {@code nameHistory} (oldest first) says what it was called when. The name in force in the year is the
 * latest entry whose {@code from} is on or before it, if that entry has not ended. Only a real chain of renames is
 * read (two entries or more: Newton Heath to Manchester United, Royal Arsenal to Arsenal); a lone entry is a
 * pre-name or a gap in the data and never changes the shown name, and nor does an entry that only lengthens the
 * record name (Newton Heath LYR, Ardwick Association Football Club), unless it is marked {@code rename}
 * (Stoke to Stoke City).
 */
public final class ClubNames {

    private ClubNames() {
    }

    /** @return the name a club with record name {@code base} shows in {@code year}: its dated name, else {@code base} */
    public static String nameIn(String base, List<HistoryName> history, int year) {
        if (base == null || history == null || history.size() < 2) {
            return base;
        }
        HistoryName inForce = null;
        for (HistoryName n : history) {
            if (n.getFrom() != 0 && n.getFrom() <= year && (inForce == null || n.getFrom() >= inForce.getFrom())) {
                inForce = n;
            }
        }
        if (inForce == null || (inForce.getTo() != 0 && inForce.getTo() < year)
                || (!inForce.isRename() && inForce.getName().toLowerCase().contains(base.toLowerCase()))) {
            return base;
        }
        return inForce.getName();
    }

    /** @return the name of the club record in {@code year} (see {@link #nameIn(String, List, int)}) */
    public static String nameIn(GameData data, DataRecord club, int year) {
        return nameIn(club.str("name"), data.nameHistory(club), year);
    }
}
