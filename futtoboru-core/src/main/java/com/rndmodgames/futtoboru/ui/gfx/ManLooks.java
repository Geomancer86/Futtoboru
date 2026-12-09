package com.rndmodgames.futtoboru.ui.gfx;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.view.ManLook;

/**
 * DESK-ART (Council FUT-04 G-5b): the one look source of a man. The watch screen's roster (SPR-01) and the desk
 * portrait ({@link PortraitArt}) both take his number and age from here and hand them to {@link ManLook#of}, so his
 * hair, moustache or beard and cap are the same on the desk and on the pitch. Reads only: {@link ManLook} itself is not
 * changed, so no match or snapshot moves.
 */
public final class ManLooks {

    private ManLooks() {
    }

    /** His stable number for the look: the player id, 0 when unknown (the pitch then falls back to team and slot). */
    public static long id(Player p) {
        return p == null || p.getId() == null ? 0 : p.getId();
    }

    /** His age in whole years on {@code year}'s calendar (year minus birth year), 0 when unknown: no grey hair then. */
    public static int age(Player p, int year) {
        return p == null || p.getPerson() == null || p.getPerson().getBirthDate() == null || year <= 0 ? 0
                : Math.max(0, year - p.getPerson().getBirthDate().getYear());
    }

    /** {@link #age(Player, int)} on a date; 0 when the date is null. */
    public static int age(Player p, LocalDate when) {
        return when == null ? 0 : age(p, when.getYear());
    }

    /** On the desk a man is drawn as a keeper when keeping goal is his position (on the pitch: when he is in goal). */
    public static boolean keeper(Player p) {
        return p != null && p.getPosition() == Position.GOALKEEPER;
    }

    /** His packed {@link ManLook} on a date. */
    public static int of(Player p, LocalDate when) {
        return ManLook.of(id(p), age(p, when), keeper(p));
    }
}
