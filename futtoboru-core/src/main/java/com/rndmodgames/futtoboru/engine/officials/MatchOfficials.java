package com.rndmodgames.futtoboru.engine.officials;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * REF-01: the three officials of a fixture in 1888-89 (one umpire named by each club, a referee off the pitch; no
 * cards), chosen as a pure function of the fixture: no random stream is drawn, so schedules, results and determinism
 * are untouched and the same fixture always has the same men. The player's matches and the AI clubs' get them from
 * this one function (D31). At the whistle their names are recorded on the match ({@link #encode}), so a played
 * match keeps the men who stood that day; an older save without them works them out again.
 * <ul>
 * <li>the referee: from the pool ({@link OfficialsPool}), by a hash of the fixture (the two clubs and the day);</li>
 * <li>each club's umpire: one of its committee men (not the president or treasurer), the same man all season; a club
 * with no such man takes one from the pool's umpires, also for the season.</li>
 * </ul>
 * How the secretary sees a man (D46): a manner word from his strictness and an eye word with stars from his eye; the
 * eye is hearsay until he has stood at the club's matches, each match narrowing the spread ({@link #eyeView}); the
 * club's own umpire is known exactly. Traits and cuts are placeholders (D30). No effect on any result yet.
 */
public final class MatchOfficials {

    /** the four cuts between the five eye words and the stars (0-100); placeholder (D30) */
    public static final double[] EYE_CUTS = { 20, 40, 60, 80 };
    /** the four cuts between the five manner words (0-100); placeholder (D30) */
    public static final double[] STRICTNESS_CUTS = { 20, 40, 60, 80 };
    /** the eye by hearsay is this far out (points, half width) before he has stood at one of the club's matches */
    static final double HEARSAY_HALF_WIDTH = 30;
    /** each match he stood at narrows it: half width / (1 + matches) */
    static final double MATCH_NARROWS = 1.0;
    /** a half width this small or less is as good as exact */
    static final double MIN_HALF_WIDTH = 4;

    /**
     * The officials of one fixture.
     *
     * @param referee    the referee (off the pitch before 1891-92)
     * @param homeUmpire the home club's umpire
     * @param awayUmpire the away club's umpire
     * @param linesmen   ERA-1891-VIEW: true from 1891-92, when the referee is on the field and the two club men run
     *                   the lines as linesmen with flags (they no longer decide); false in the umpire era
     * @param neutral    FIX-MATCHREV (REV65-06): the linesmen are neutral men of the pool, not the clubs' (the era rule),
     *                   so no text names a club for them; distinct from a pool fallback (fromClub false too)
     */
    public record Crew(Official referee, Official homeUmpire, Official awayUmpire, boolean linesmen, boolean neutral) {

        /** a crew of the umpire era (1888-89 to 1890-91) */
        public Crew(Official referee, Official homeUmpire, Official awayUmpire) {
            this(referee, homeUmpire, awayUmpire, false, false);
        }

        /** a crew with club linesmen or umpires */
        public Crew(Official referee, Official homeUmpire, Official awayUmpire, boolean linesmen) {
            this(referee, homeUmpire, awayUmpire, linesmen, false);
        }

        /** @return the umpire of the home or the away club */
        public Official umpireOf(boolean home) {
            return home ? homeUmpire : awayUmpire;
        }

        /** @return referee, home umpire, away umpire (the ECS order) */
        public List<Official> all() {
            return List.of(referee, homeUmpire, awayUmpire);
        }
    }

    private MatchOfficials() {
    }

    /** @return the officials of a fixture of {@code game} (its clubs looked up; a missing club gets a pool umpire) */
    public static Crew of(SaveGame game, Match match) {
        return of(game, match, game.getClubById(match.getHomeClubId()), game.getClubById(match.getAwayClubId()));
    }

    /**
     * W-10b: the officials of a fixture as {@code game} stands: a referee the FA has banned (a scandal, see
     * {@code Hazards}) does not stand on a day inside his ban. No ban (Historical, an older save): same as the
     * three-argument form.
     */
    public static Crew of(SaveGame game, Match match, Club home, Club away) {
        java.util.Set<String> banned = game == null || match.getMatchDateTime() == null ? java.util.Set.of()
                : bannedOn(game, match.getMatchDateTime().toLocalDate());
        return of(poolOf(home, away).withoutReferees(banned), match, home, away);
    }

    /** W-10b: the ids of the officials banned on {@code day}. */
    public static java.util.Set<String> bannedOn(SaveGame game, java.time.LocalDate day) {
        java.util.Set<String> out = new java.util.HashSet<>();
        if (game != null) {
            for (java.util.Map.Entry<String, String> e : game.getBannedOfficials().entrySet()) {
                if (e.getValue() != null && !day.isAfter(java.time.LocalDate.parse(e.getValue()))) {
                    out.add(e.getKey());
                }
            }
        }
        return out;
    }

    /** @return the officials of a fixture between these clubs, from the pool of their country */
    public static Crew of(Match match, Club home, Club away) {
        return of(poolOf(home, away), match, home, away);
    }

    /**
     * ARG-PLAY-5: the pool of a fixture: the home club's country's ({@link OfficialsPool#forClub}; the away club's when
     * the home club is unknown). An AAFL match in Buenos Aires gets British community men, an English one the English
     * pool; the player's matches and the AI clubs' alike.
     */
    public static OfficialsPool poolOf(Club home, Club away) {
        return OfficialsPool.forClub(home != null && home.getCountry() != null ? home : away);
    }

    /** @return the officials of a fixture between these clubs, from {@code pool} */
    public static Crew of(OfficialsPool pool, Match match, Club home, Club away) {
        String key = fixtureKey(match);
        if (match.getMatchDateTime() != null) {
            pool = pool.onYear(match.getMatchDateTime().getYear()); // FIX-ARGREV-01: the men of that era
        }
        List<Official> refs = pool.referees();
        Official referee = refs.get(Math.floorMod(mix("referee:" + key), refs.size()));
        int season = seasonOf(match);
        // REV65-06: from the dated switch the linesmen are neutral men of the pool, no club tag (the same for AI matches)
        boolean neutral = match.getMatchDateTime() != null
                && EraRules.officialsNeutral(match.getMatchDateTime().toLocalDate(), EraRules.competitionOf(match),
                        EraRules.countryOf(home));
        Official homeUmpire = neutral ? neutralUmpire(pool, fixtureKey(match), "home", match.getHomeClubId(), null)
                : clubUmpire(pool, home, match.getHomeClubId(), season, null);
        Official awayUmpire = neutral
                ? neutralUmpire(pool, fixtureKey(match), "away", match.getAwayClubId(), homeUmpire.id())
                : clubUmpire(pool, away, match.getAwayClubId(), season, homeUmpire.id());
        boolean linesmen = match.getMatchDateTime() != null
                && EraRules.refereeOnField(match.getMatchDateTime().toLocalDate(), EraRules.competitionOf(match),
                        EraRules.countryOf(home)); // POL-01: a friendly reads the home club's default
        return recorded(new Crew(referee, homeUmpire, awayUmpire, linesmen, neutral), match.getOfficials());
    }

    /** the version tag of {@link #encode} */
    static final String ENCODING = "O1";
    private static final String SEP = "|";

    /**
     * The names to record on a played match ({@link Match#setOfficials}): "O1|referee|town|home umpire|away umpire",
     * so the report keeps naming the men who stood that day after a club's committee has changed.
     */
    public static String encode(Crew crew) {
        if (crew == null) {
            return null;
        }
        return String.join(SEP, ENCODING, clean(crew.referee().name()), clean(crew.referee().town()),
                clean(crew.homeUmpire().name()), clean(crew.awayUmpire().name()));
    }

    /** @return the four recorded names (referee, town, home umpire, away umpire), or null when none or unreadable */
    public static String[] decode(String recorded) {
        if (recorded == null || !recorded.startsWith(ENCODING + SEP)) {
            return null;
        }
        String[] parts = recorded.split("\\|", -1);
        if (parts.length != 5) {
            return null;
        }
        return new String[] { parts[1], parts[2], parts[3], parts[4] };
    }

    /** the crew worked out from the fixture, its names replaced by the ones recorded at the whistle (if any) */
    static Crew recorded(Crew crew, String recorded) {
        String[] names = decode(recorded);
        if (names == null) {
            return crew;
        }
        Official r = crew.referee();
        Official referee = names[0].isEmpty() ? r
                : new Official(names[0].equals(r.name()) ? r.id() : "rec:" + names[0], names[0],
                        names[1].isEmpty() ? r.town() : names[1], r.strictness(), r.eye(), r.clubId(), r.fromClub());
        return new Crew(referee, renamed(crew.homeUmpire(), names[2]), renamed(crew.awayUmpire(), names[3]),
                crew.linesmen(), crew.neutral());
    }

    /** an umpire under his recorded name: the same man when it matches, else the recorded man for that club */
    private static Official renamed(Official o, String name) {
        if (name.isEmpty() || name.equals(o.name())) {
            return o;
        }
        String key = "club:" + o.clubId() + ":" + name;
        return new Official(key, name, null, trait("strictness:" + key), trait("eye:" + key), o.clubId(),
                o.fromClub());
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace(SEP, " ").trim();
    }

    /** REV65-06: a neutral linesman of the pool for one fixture (not a club man), never the man {@code avoid}. */
    static Official neutralUmpire(OfficialsPool pool, String fixtureKey, String side, Long clubId, String avoid) {
        List<Official> pooled = pool.umpires();
        int i = Math.floorMod(mix("linesman:" + side + ":" + fixtureKey), pooled.size());
        if (pooled.size() > 1 && pooled.get(i).id().equals(avoid)) {
            i = (i + 1) % pooled.size();
        }
        return pooled.get(i).asUmpireOf(clubId, false);
    }

    /**
     * A club's umpire for a season: one of its committee men (not the president or the treasurer) by a hash of the
     * club and the season; else one of the pool's umpires the same way, never the man {@code avoid} (the other club's).
     */
    static Official clubUmpire(OfficialsPool pool, Club club, Long clubId, int season, String avoid) {
        String clubKey = club != null && club.getDataId() != null && !club.getDataId().isBlank() ? club.getDataId()
                : String.valueOf(clubId);
        long h = mix("umpire:" + clubKey + ":" + season);
        List<CommitteeMember> men = new ArrayList<>();
        if (club != null && club.getCommittee() != null) {
            for (CommitteeMember m : club.getCommittee().getMembers()) {
                if (m != null && CommitteeMember.MEMBER.equals(m.getRole()) && m.getLastname() != null
                        && !m.getLastname().isBlank()) {
                    men.add(m);
                }
            }
        }
        if (!men.isEmpty()) {
            CommitteeMember m = men.get(Math.floorMod(h, men.size()));
            String name = initialled(m);
            return new Official("club:" + clubKey + ":" + name, name, null, trait("strictness:" + clubKey + name),
                    trait("eye:" + clubKey + name), clubId, true);
        }
        List<Official> pooled = pool.umpires();
        int i = Math.floorMod(h, pooled.size());
        if (pooled.size() > 1 && pooled.get(i).id().equals(avoid)) {
            i = (i + 1) % pooled.size();
        }
        return pooled.get(i).asUmpireOf(clubId, false);
    }

    /**
     * How many of {@code observer}'s played matches each official stood at (by {@link Official#id()}): the referees
     * and both umpires, from the same function as today's.
     */
    public static Map<String, Integer> exposure(SaveGame game, Club observer) {
        Map<String, Integer> out = new HashMap<>();
        if (game == null || observer == null || observer.getPlayedMatches() == null) {
            return out;
        }
        for (Match m : observer.getPlayedMatches()) {
            if (m == null || m.getHomeClubId() == null || m.getAwayClubId() == null) {
                continue;
            }
            for (Official o : of(game, m).all()) {
                out.merge(o.id(), 1, Integer::sum);
            }
        }
        return out;
    }

    /**
     * POL-25: as {@link #exposure(SaveGame, Club)} but only the observer's played matches in the football year of
     * {@code current}: the "matches taken this season" of an official's card.
     */
    public static Map<String, Integer> exposureInSeasonOf(SaveGame game, Club observer, Match current) {
        Map<String, Integer> out = new HashMap<>();
        if (game == null || observer == null || current == null || observer.getPlayedMatches() == null) {
            return out;
        }
        int season = seasonOf(current);
        for (Match m : observer.getPlayedMatches()) {
            if (m == null || m.getHomeClubId() == null || m.getAwayClubId() == null || seasonOf(m) != season) {
                continue;
            }
            for (Official o : of(game, m).all()) {
                out.merge(o.id(), 1, Integer::sum);
            }
        }
        return out;
    }

    /**
     * The secretary's view of a man's eye (0-100): exact for his own club's umpire, else the hearsay spread narrowed by
     * each match the man stood at for his club ({@code matches}).
     */
    public static Perception.Range eyeView(Official o, int matches, boolean own) {
        if (o == null) {
            return Perception.UNSEEN;
        }
        double eye = o.eye();
        double half = own ? 0 : HEARSAY_HALF_WIDTH / (1 + MATCH_NARROWS * Math.max(0, matches));
        if (half <= MIN_HALF_WIDTH) {
            half = 0;
        }
        return Perception.seen((float) Math.max(0, eye - half), (float) Math.min(100, eye + half), (float) eye);
    }

    /** @return the view of a man for {@code observer}: his own umpire exact, else by the matches he stood at */
    public static Perception.Range eyeView(Official o, Club observer, Map<String, Integer> exposure) {
        boolean own = o != null && observer != null && o.clubId() != null && o.clubId().equals(observer.getId());
        return eyeView(o, o == null ? 0 : exposure.getOrDefault(o.id(), 0), own);
    }

    /** @return the stars of an eye view (as precise as the view) */
    public static PerceptionStars.Rating stars(Perception.Range eye) {
        return PerceptionStars.onScale(eye, EYE_CUTS);
    }

    /** @return the bundle key of a man's manner ({@code official_manner_1} lenient .. {@code _5} severe) */
    public static String mannerKey(Official o) {
        return "official_manner_" + PerceptionStars.band(o.strictness(), STRICTNESS_CUTS);
    }

    /** @return the bundle key of an eye view ({@code official_eye_1} misses a great deal .. {@code _5} misses nothing) */
    public static String eyeKey(Perception.Range eye) {
        return eye == null || !eye.seen() ? "perceive_no_opinion"
                : "official_eye_" + PerceptionStars.band(eye.centre(), EYE_CUTS);
    }

    /** the fixture: both clubs and the day (stable from the schedule to the result, whatever the match's id) */
    static String fixtureKey(Match match) {
        return match.getHomeClubId() + "-" + match.getAwayClubId() + "@"
                + (match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : "?");
    }

    /** the football year of a match (it starts in July), 0 when undated */
    static int seasonOf(Match match) {
        if (match.getMatchDateTime() == null) {
            return 0;
        }
        return SeasonWindow.yearOf(match.getMatchDateTime(), java.time.Month.JULY); // ARG-PLAY-2
    }

    /** "J. Holden" from a committee man */
    private static String initialled(CommitteeMember m) {
        String first = m.getName() != null ? m.getName().trim() : "";
        String last = m.getLastname().trim();
        return first.isEmpty() ? last : first.charAt(0) + ". " + last;
    }

    /** a committee man's placeholder trait (D30): 25..85 from a hash of the man */
    private static int trait(String s) {
        return 25 + (int) Math.floorMod(mix(s), 61L);
    }

    /** a stable 64-bit hash of a string (String.hashCode is fixed by the language; then a SplitMix64 finish) */
    static long mix(String s) {
        long z = s.hashCode() * 0x9E3779B97F4A7C15L + s.length();
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
