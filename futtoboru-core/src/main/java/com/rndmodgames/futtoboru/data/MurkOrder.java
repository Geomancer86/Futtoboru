package com.rndmodgames.futtoboru.data;

/**
 * ORD-FOG: the order before kick-off for a murky day (fog, unlit patches, dusk): "If it is murky: keep it on the
 * ground / play our usual game / leave it to the captain". The ECS sides adapt to the murk by themselves
 * ({@code match.ecs.ai.SightAdaptation}); this order says how far. Kept on the team sheet with the other orders to
 * the captain; an AI club's secretary gives it by its identity and the forecast ({@code engine.tactics.MurkOrders}).
 */
public enum MurkOrder {

    /** Leave it to the captain: the side's own shift, an order or place note for the long ball holding part back. */
    CAPTAIN('-'),
    /** Keep it on the ground: the side adapts fully, whatever its orders and place notes ask. */
    GROUND('G'),
    /** Play our usual game: the side holds most of the shift back. */
    USUAL('U');

    /** The letter of the order in the match's stored adaptation ({@code SightAdaptation.encode}). */
    public final char code;

    MurkOrder(char code) {
        this.code = code;
    }

    /** @return {@code order}, or {@link #CAPTAIN} for null */
    public static MurkOrder orCaptain(MurkOrder order) {
        return order != null ? order : CAPTAIN;
    }

    /** @return the order of {@code code}, or null (no letter: {@link #CAPTAIN} is never written) */
    public static MurkOrder of(char code) {
        for (MurkOrder o : values()) {
            if (o != CAPTAIN && o.code == code) {
                return o;
            }
        }
        return null;
    }

    /** @return the bundle key of the order in words */
    public String labelKey() {
        return switch (this) {
            case CAPTAIN -> "murk_order_captain";
            case GROUND -> "murk_order_ground";
            case USUAL -> "murk_order_usual";
        };
    }
}
