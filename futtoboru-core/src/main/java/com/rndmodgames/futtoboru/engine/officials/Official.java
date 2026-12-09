package com.rndmodgames.futtoboru.engine.officials;

/**
 * REF-01: one match official as the game knows him: a referee from the pool, or a club's umpire (a man of its
 * committee, else one from the pool). Traits are 0-100 placeholders (D30): {@code strictness} how firmly he rules,
 * {@code eye} how little he misses.
 *
 * @param id         stable: the pool id ({@code ref-*}, {@code ump-*}) or {@code club:<club>:<name>} for a committee man
 * @param name       "J. Hartley"
 * @param town       where a referee comes from; null for an umpire
 * @param clubId     the club an umpire stands for; null for the referee
 * @param fromClub   true when the umpire is one of the club's own committee
 */
public record Official(String id, String name, String town, int strictness, int eye, Long clubId, boolean fromClub) {

    /** @return the surname ("Hartley"): the last word of the name */
    public String surname() {
        if (name == null) {
            return "?";
        }
        String n = name.trim();
        int space = n.lastIndexOf(' ');
        return space >= 0 ? n.substring(space + 1) : n;
    }

    /** the same man standing as a club's umpire */
    Official asUmpireOf(Long club, boolean own) {
        return new Official(id, name, null, strictness, eye, club, own);
    }
}
