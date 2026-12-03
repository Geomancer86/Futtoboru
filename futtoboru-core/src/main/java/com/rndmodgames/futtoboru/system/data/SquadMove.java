package com.rndmodgames.futtoboru.system.data;

/**
 * GD-PACK (VAL-03): a sourced move of a man between two clubs inside one season. He is in both squads of that season
 * (the one way a man may be in two); registration reads the date when it lands.
 *
 * @param person canonical person id
 * @param from canonical club id he left
 * @param to canonical club id he joined
 * @param date the date of the move ({@code YYYY[-MM[-DD]]}) or null
 * @param source where the move is from
 */
public record SquadMove(String person, String from, String to, String date, String source) {
}
