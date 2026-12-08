package com.rndmodgames.futtoboru.engine.career;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FanStanding;
import com.rndmodgames.futtoboru.data.ManagerFans;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SUCC-08 (D83, docs/design/SUCCESSION_V2.md 4.4): the fan standing of the top-post man at each club, the same for
 * the player's man and AI clubs' (D31). Points from his honours at the club, derbies won and lost (the clubs'
 * {@code rivals} data, RIV-01) and years in post; the tier (0 unknown .. 5 legend, like G-10) from the band. The
 * weights are dated, per-country placeholder rows in {@code succession.json} (D30, D80). Its legacy feeds
 * {@link Inheritance}'s fan share by kind; an ex-player also carries his own playing standing at the club.
 */
public final class ManagerStanding {

    public static final int MAX_TIER = 5;

    private ManagerStanding() {
    }

    /** @return the points of a record */
    public static double points(int honours, int derbyWins, int derbyLosses, int years, String country, int year) {
        return honours * SuccessionRules.fanStanding("honour", country, year)
                + derbyWins * SuccessionRules.fanStanding("derby-win", country, year)
                + derbyLosses * SuccessionRules.fanStanding("derby-loss", country, year)
                + years * SuccessionRules.fanStanding("year", country, year);
    }

    /** @return the crowd's tier (0..5) for points */
    public static int tier(double points, String country, int year) {
        double band = SuccessionRules.fanStanding("band", country, year);
        if (band <= 0 || points <= 0) {
            return 0;
        }
        return Math.min(MAX_TIER, (int) Math.floor(points / band));
    }

    /** Recomputes his standing at a club from the derby record he holds there plus the honours and years given. */
    public static FanStanding refresh(Person man, Long clubId, int honours, int years, String country, int year) {
        ManagerFans f = man.managerFansOrCreate(clubId);
        f.setHonours(honours);
        f.setYears(years);
        double pts = points(honours, f.getDerbyWins(), f.getDerbyLosses(), years, country, year);
        f.getStanding().setPoints(pts);
        f.getStanding().setTier(tier(pts, country, year));
        return f.getStanding();
    }

    /** He takes the top post at the club in this year (his years in it count from here). */
    public static void appoint(Person man, Long clubId, int year) {
        man.managerFansOrCreate(clubId).setSinceYear(year);
    }

    /** @return the years he has held the post at the club in {@code year}: live from the appointment, never stored */
    public static int yearsAt(Person man, Long clubId, int year) {
        ManagerFans f = man.managerFansOrCreate(clubId);
        if (f.getSinceYear() == null) {
            f.setSinceYear(year); // first seen in the post: counted from now
        }
        return Math.max(0, year - f.getSinceYear());
    }

    /** Recomputes his standing from the live record (honours, derbies, years since appointment): every read goes through here. */
    public static FanStanding live(Person man, Long clubId, String country, int year) {
        return refresh(man, clubId, honoursAt(man, clubId), yearsAt(man, clubId, year), country, year);
    }

    /** @return his standing points at the club (0 when none) */
    public static double pointsAt(Person man, Long clubId) {
        ManagerFans f = man == null ? null : man.managerFansAt(clubId);
        return f == null ? 0 : f.getStanding().getPoints();
    }

    /** @return his tier at the club (0 when none) */
    public static int tierAt(Person man, Long clubId) {
        ManagerFans f = man == null ? null : man.managerFansAt(clubId);
        return f == null ? 0 : f.getStanding().getTier();
    }

    /** Records a derby result for the top-post man of each club (called once per recorded match, any club). */
    public static void afterMatch(SaveGame game, Match match, String country, int year) {
        if (game == null || match == null || match.getHomeGoals() == null || match.getAwayGoals() == null
                || !Derbies.isDerby(game, match)) {
            return;
        }
        int h = match.getHomeGoals();
        int a = match.getAwayGoals();
        side(game, match.getHomeClubId(), Integer.compare(h, a), country, year);
        side(game, match.getAwayClubId(), Integer.compare(a, h), country, year);
    }

    private static void side(SaveGame game, Long clubId, int result, String country, int year) {
        Club club = clubId == null ? null : game.getClubById(clubId);
        Person man = CareerLanguages.topPostOf(game, club);
        if (man == null || result == 0) {
            return;
        }
        ManagerFans f = man.managerFansOrCreate(clubId);
        if (result > 0) {
            f.setDerbyWins(f.getDerbyWins() + 1);
        } else {
            f.setDerbyLosses(f.getDerbyLosses() + 1);
        }
        live(man, clubId, country, year);
    }

    /** @return the honours he won at the club (his honour rows are {@code ...;...;clubId;...}) */
    public static int honoursAt(Person man, Long clubId) {
        int n = 0;
        for (String h : man.getHonours()) {
            String[] f = h.split(";", -1);
            if (f.length > 2 && String.valueOf(clubId).equals(f[2])) {
                n++;
            }
        }
        return n;
    }

    /** The legacy points this standing adds to the successor's fan share, by kind (SUCC-08). */
    static int legacyFans(String kind, Inheritance.Rules rules) {
        String c = rules.country();
        int y = rules.year();
        double own = rules.fanPoints() * SuccessionRules.legacySplit(kind, "standing", c, y);
        double carry = Inheritance.EX_PLAYER.equals(kind)
                ? rules.playerPoints() * SuccessionRules.fanStanding("ex-player-carry", c, y) : 0;
        return (int) Math.round(own + carry);
    }
}
