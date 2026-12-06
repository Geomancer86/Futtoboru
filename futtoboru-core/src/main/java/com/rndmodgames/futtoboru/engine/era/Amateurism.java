package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-PLAY-3 (D71 Q4): strict amateurism as a rule of the governing body, by date, never "if Argentina". A body with
 * {@code amateurUntil} in authorities.json (the Argentine Association Football League, to 1931) allows no
 * professionals before that day: its clubs pay no wages (their band becomes an amateur band, professional share 0),
 * take and pay no transfer fees and hold no man by retain and transfer; a man's engagement is club membership, a
 * registration only. The English rules (RETAIN_AND_TRANSFER_FROM, fees, the maximum wage) never reach such a club.
 *
 * <p>The body that governs a club is the authority of its league's competition (competitions.json {@code authority});
 * a club in no league (before its league is formed) answers to the first strictly amateur body of its country. A club
 * whose body has no {@code amateurUntil} (every English, Scottish, Welsh and Irish club) is never touched.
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
        return day != null && strictBody(bodyOf(game, club), day);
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
