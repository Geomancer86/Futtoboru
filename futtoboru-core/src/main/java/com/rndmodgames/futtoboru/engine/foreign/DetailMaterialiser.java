package com.rndmodgames.futtoboru.engine.foreign;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.Detail;

/**
 * LD-07 (D73, docs/design/LEAGUE_DETAIL.md section 3.4 "Scores to Squads"): materialises clubs up to Squads detail.
 * Two triggers, ONE generator path ({@link AiSquads#ensure}, fork {@code detail:<league>:<season>:squads} then
 * {@code club:<id>}):
 * <ul>
 * <li>{@link #raiseLeague}: a league's detail rises from Scores (or Names/Off) to Squads or more, so its clubs get
 * squads;</li>
 * <li>{@link #onEntry}: a club of a lower-detail league enters a competition that needs squads (a T3 club in a
 * European cup, COMPETITIONS_V2 Q3 A): the club alone gets a squad, forked by its <b>own league</b>, never the cup, so
 * the squad is the same man for man as the one its league's rise would have made.</li>
 * </ul>
 * Saved once ({@link SaveGame#getAiSquads()}): a club already materialised keeps its men, whichever trigger came
 * first. A Quick/Full league's clubs have real people records, so nothing is made for them here. AI only.
 */
public final class DetailMaterialiser {

    private DetailMaterialiser() {
    }

    /** @return true when a league moving from {@code from} to {@code to} crosses up into Squads (needs squads made) */
    public static boolean crossesUp(Detail from, Detail to) {
        return from != null && to != null && !hasSquads(from) && hasSquads(to);
    }

    /** @return true when a level at this detail keeps saved squads (Squads, Quick or Full) */
    public static boolean hasSquads(Detail d) {
        return d != null && d.stars() >= Detail.SQUADS.stars();
    }

    /**
     * A league's detail rose: every club of it gets its squad (made once; one already made is kept). A move that does
     * not cross up into Squads, or one into Quick/Full (real records, built by the database), makes nothing.
     *
     * @param data   for each club's sourced stars ({@link AiSquads#starsOf}); may be null (no stars)
     * @param names  the name lists of a club (its country)
     * @return the squads of the league's clubs, in {@code clubIds} order; empty when nothing was to be made
     */
    public static List<AiSquad> raiseLeague(SaveGame game, RandomSource root, GameData data, String league,
            String season, Detail from, Detail to, List<String> clubIds, Function<String, AiSquads.Names> names) {
        if (!crossesUp(from, to) || to.canBePlayable()) {
            return Collections.emptyList();
        }
        List<AiSquad> out = new ArrayList<>(clubIds.size());
        for (String clubId : clubIds) {
            out.add(materialise(game, root, data, league, season, clubId, names.apply(clubId)));
        }
        return out;
    }

    /**
     * A club enters a competition. When the competition needs squads and the club's own league runs below Squads
     * (or at Squads, idempotent), the club gets its squad through the same path as its league's rise. A club of a
     * Quick/Full league has real records: null.
     *
     * @param competitionDetail the detail the competition needs (Squads or more needs squads)
     * @param clubLeague        the data id of the club's own league (the fork is named by it, not by the cup)
     * @param clubLeagueDetail  that league's detail in this world
     * @return the club's squad, or null when none is needed (competition below Squads, or a Quick/Full club)
     */
    public static AiSquad onEntry(SaveGame game, RandomSource root, GameData data, Detail competitionDetail,
            String clubLeague, Detail clubLeagueDetail, String season, String clubId, AiSquads.Names names) {
        if (!hasSquads(competitionDetail) || (clubLeagueDetail != null && clubLeagueDetail.canBePlayable())) {
            return null;
        }
        return materialise(game, root, data, clubLeague, season, clubId, names);
    }

    /** the one path: the saved squad, else made by {@link AiSquads} and saved */
    static AiSquad materialise(SaveGame game, RandomSource root, GameData data, String league, String season,
            String clubId, AiSquads.Names names) {
        List<AiSquads.Star> stars = data == null ? List.of() : AiSquads.starsOf(data, clubId);
        return AiSquads.ensure(game, root, league, season, clubId, stars, names);
    }
}
