package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-PLAY-3 (D71 Q4): strict amateurism as a rule of the governing body, by date, never "if Argentina". A body with
 * {@code amateurUntil} in authorities.json (the Argentine Association Football League, to 1931) allows no
 * professionals before that day: its clubs pay no wages (their band becomes an amateur band, professional share 0),
 * take and pay no transfer fees and hold no man by retain and transfer; a man's engagement is club membership, a
 * registration only. The English rules (league.retainAndTransfer, fees, the maximum wage) never reach such a club.
 *
 * <p>The body that governs a club is the authority of its league's competition (competitions.json {@code authority});
 * a club in no league (before its league is formed) answers to the first strictly amateur body of its country. A club
 * whose body has no {@code amateurUntil} (every English, Scottish, Welsh and Irish club) is never touched.
 *
 * <p>TRF-13 (D73, TRANSFERS_ABROAD 2.1 and 6.1): {@code amateurUntil} is read as {@code amateur.status}. Where the
 * club's body is an amateur body of this career and its country has a transfer market row on the day
 * ({@code transfers/markets.json}), the row's {@code amateur} word names the day: {@code STRICT} is strict amateurism,
 * anything else is not. While two bodies run the game the row's {@code professionalLevels} names how deep the
 * professional body reaches: Argentina from the professional league of 31 May 1931 to the merger of 3 November 1934,
 * only the top division pays and holds a man by his <i>pase</i>; a club below it, or in no league, stays with the
 * amateur association. A country with no row falls back to the body's {@code amateurUntil}; a club whose body has
 * none (England's; the Scots of an English start, {@code amateurStartOnly}) is never strict. Every club alike (D31).
 */
public final class Amateurism {

    private Amateurism() {
    }

    /** @return the data id of the authority that governs the club, or null when none is known */
    public static String bodyOf(SaveGame game, Club club) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (db == null || club == null) {
            return null;
        }
        League league = game != null ? Leagues.of(game, club) : null;
        if (league != null) {
            String body = db.getCompetitionAuthority(Leagues.dataIdOf(game, league));
            if (body != null) {
                return body;
            }
        }
        if (club.getCountry() == null || club.getCountry().getDataId() == null) {
            return null;
        }
        List<String> amateur = db.getAmateurAuthoritiesOf(club.getCountry().getDataId());
        return amateur.isEmpty() ? null : amateur.get(amateur.size() - 1);
    }

    /** @return true when the authority allows no professionals on {@code day} */
    public static boolean strictBody(String authorityDataId, LocalDate day) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (db == null || authorityDataId == null || day == null) {
            return false;
        }
        LocalDate until = db.getAmateurUntil(authorityDataId);
        return until != null && day.isBefore(until);
    }

    /** SCOT-PLAY-2: @return true when a strictly amateur body of the country allows no professionals on {@code day} */
    public static boolean strictCountry(String countryDataId, LocalDate day) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (db == null || countryDataId == null || day == null) {
            return false;
        }
        for (String id : db.getAmateurAuthoritiesOf(countryDataId)) {
            if (strictBody(id, day)) {
                return true;
            }
        }
        return false;
    }

    /** @return true when the club's governing body is strictly amateur on {@code day} (no wages, fees or retain) */
    public static boolean strict(SaveGame game, Club club, LocalDate day) {
        return STRICT.equals(status(game, club, day));
    }

    public static final String STRICT = "STRICT";
    public static final String NONE = "NONE";

    /**
     * TRF-13: the club's {@code amateur.status} on {@code day}. Only a body with an {@code amateurUntil} in force in
     * this career (the AAFL; the SFA in a Scottish start) is ever strict; for such a body the country's market row
     * names the day ({@code STRICT}, else {@code NONE}; {@code STRICT} below the row's {@code professionalLevels}),
     * and with no row its {@code amateurUntil} does.
     */
    public static String status(SaveGame game, Club club, LocalDate day) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        String body = day == null || club == null || db == null ? null : bodyOf(game, club);
        LocalDate until = body != null ? db.getAmateurUntil(body) : null;
        if (until == null) {
            return NONE;
        }
        String country = club.getCountry() != null ? club.getCountry().getDataId() : null;
        TransferMarkets.Market row = country == null ? null
                : TransferMarkets.of(TransferMarkets.all(), country, day);
        if (row == null) {
            return day.isBefore(until) ? STRICT : NONE;
        }
        if (row.professionalLevels() > 0 && !professionalBody(game, club, row.professionalLevels())) {
            return STRICT;
        }
        return STRICT.equals(row.amateur()) ? STRICT : NONE;
    }

    /** TRF-13: true when the club plays at one of the top {@code levels} levels (the professional body's league) */
    static boolean professionalBody(SaveGame game, Club club, int levels) {
        League league = game != null ? Leagues.of(game, club) : null;
        return league != null && Leagues.effectiveLevelOf(game, league) <= levels;
    }

    /** @return the short name of the club's governing body ("AAFL"), or null */
    public static String bodyName(SaveGame game, Club club) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        String id = bodyOf(game, club);
        Authority a = db != null ? db.getAuthorityByDataId(id) : null;
        if (a == null) {
            return null;
        }
        return a.getShortName() != null ? a.getShortName() : a.getName();
    }
}
