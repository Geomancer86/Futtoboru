package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ER66-09 (ERA_RULES_1966_1972, Q-ER66-5): kicks from the penalty mark. A level tie whose competition's era says
 * {@code tie.decider} {@code SHOOTOUT} (the European Cup and the Cup Winners' Cup from 1970-71) is settled by five kicks
 * a side, taken in turn, stopped as soon as one side cannot be caught, then one kick each until one side scores and the
 * other does not. Before the era event nothing here is read: the lot or the coin decides as before.
 * <p>
 * The takers: the order the secretary chose on the sheet ({@link TeamSheet#getShootoutTakerIds}), the rest from the
 * trainer's list ({@link #trainerList}: best from the spot first, the keeper last); AI clubs take the trainer's list
 * (D31). After the eleven have kicked the order starts again. Each kick is the taker's skill against the other keeper
 * ({@link PenaltyKicks#scoredShare}), the same law as a penalty in play. Every draw comes from the stream
 * {@code shootout:<match id>}, so the same seed gives the same shoot-out, and no other draw moves. Both engines: the
 * shoot-out is played after the match by the tie's resolver, whatever engine played the ninety minutes.
 * <p>
 * ER66-09b: only the men on the pitch at the final whistle kick and keep goal ({@link #onPitch}: substitutes who came
 * on count, men taken off do not). The watch screen shows these same kicks on the pitch (the ECS view's
 * {@code ShootoutScene}, read back with {@link #decode}): no second result is ever drawn.
 */
public final class PenaltyShootout {

    /** Kicks a side takes before sudden death. */
    public static final int KICKS = 5;

    /** The stream prefix of a shoot-out's draws. */
    public static final String STREAM = "shootout:";

    /** The words of {@link #ERA_PARAM}. */
    public static final String REPLAY = "REPLAY";
    public static final String SHOOTOUT = "SHOOTOUT";

    /** The era parameter that brings the shoot-out in. */
    public static final String ERA_PARAM = "tie.decider";

    /** Safety cap on sudden-death rounds (then the first side's last kick decides: never met in practice). */
    static final int SUDDEN_DEATH_CAP = 60;

    /** placeholder (D30): a taker's skill when the side has nobody (a background tie with no squads). */
    static final double EVEN_SKILL = 10.5;

    private PenaltyShootout() {
    }

    /** One kick, in the order taken. */
    public record Kick(boolean home, Long takerId, PenaltyKicks.Result result) {
    }

    /** The shoot-out: kicks scored by each side and every kick. */
    public record Result(int home, int away, List<Kick> kicks) {

        public boolean homeWins() {
            return home > away;
        }

        /** The saved form: {@code H|A:personId:RESULT} per kick, joined by {@code ;}. */
        public String encode() {
            StringBuilder out = new StringBuilder();
            for (Kick k : kicks) {
                if (out.length() > 0) {
                    out.append(';');
                }
                out.append(k.home() ? 'H' : 'A').append(':').append(k.takerId() != null ? k.takerId() : "")
                        .append(':').append(k.result().name());
            }
            return out.toString();
        }
    }

    /**
     * ER66-09b: the kicks of {@link Result#encode()}'s form, in the order taken (empty for null or blank). A part that
     * cannot be read is left out.
     */
    public static List<Kick> decode(String encoded) {
        List<Kick> out = new ArrayList<>();
        if (encoded == null || encoded.isBlank()) {
            return out;
        }
        for (String part : encoded.split(";")) {
            String[] f = part.split(":", -1);
            if (f.length != 3 || f[0].length() != 1) {
                continue;
            }
            try {
                Long taker = f[1].isEmpty() ? null : Long.valueOf(f[1]);
                out.add(new Kick(f[0].charAt(0) == 'H', taker, PenaltyKicks.Result.valueOf(f[2])));
            } catch (IllegalArgumentException e) {
                // a damaged part: skipped
            }
        }
        return out;
    }

    /** One side at the spot: the takers in order (cycled) and the chance each scores against the other keeper. */
    public interface Side {
        int size();

        Long taker(int i);

        double scored(int i);
    }

    /** A side with no men known: every kick at the even chance ({@code EVEN_SKILL} against an even keeper). */
    public static Side even() {
        double share = PenaltyKicks.scoredShare(EVEN_SKILL, EVEN_SKILL);
        return new Side() {
            @Override
            public int size() {
                return 1;
            }

            @Override
            public Long taker(int i) {
                return null;
            }

            @Override
            public double scored(int i) {
                return share;
            }
        };
    }

    /** A side of {@code takers} (in order) against a keeper of skill {@code keeper}; even with nobody. */
    public static Side side(List<Player> takers, double keeper) {
        if (takers == null || takers.isEmpty()) {
            return even();
        }
        List<Player> list = List.copyOf(takers);
        return new Side() {
            @Override
            public int size() {
                return list.size();
            }

            @Override
            public Long taker(int i) {
                Player p = list.get(i % list.size());
                return p.getPerson() != null ? p.getPerson().getId() : p.getId();
            }

            @Override
            public double scored(int i) {
                return PenaltyKicks.scoredShare(skill(list.get(i % list.size())), keeper);
            }
        };
    }

    /**
     * The trainer's mark of a man for a shoot-out: penalty kicks first, then his kicking (finishing) and his nerve
     * (concentration, the game's composure).
     */
    public static double skill(Player p) {
        double kick = p.getPenaltyKicks() != null ? p.getPenaltyKicks() : EVEN_SKILL;
        double finish = p.getKicking() != null ? p.getKicking() : EVEN_SKILL;
        double nerve = p.getConcentration() != null ? p.getConcentration() : EVEN_SKILL;
        return 0.6 * kick + 0.2 * finish + 0.2 * nerve;
    }

    /**
     * ER66-09b: the men on the pitch at the final whistle: the sheet's eleven in slot order, each substitute who came
     * on in the place of the man he replaced (a man taken off is gone; a substitute of a substitute replaces him in
     * turn), and the man in goal (the sheet's keeper, or whoever took the gloves when he went off). Both engines record
     * their changes on the match ({@link Match#getSubstitutions()}), so this reads the same after either.
     *
     * @param ids    player ids by sheet slot (null for an empty place), substitutes in their man's place
     * @param keeper the player id of the man in goal at the whistle (null: none known)
     */
    public record OnPitch(List<Long> ids, Long keeper, boolean keeperSentOff, boolean standIn) {

        /** The men and the man in goal, nobody sent off from goal. */
        public OnPitch(List<Long> ids, Long keeper) {
            this(ids, keeper, false, false);
        }

        /** The men on the pitch, empty places left out, in slot order. */
        public List<Long> men() {
            List<Long> out = new ArrayList<>();
            for (Long id : ids) {
                if (id != null) {
                    out.add(id);
                }
            }
            return out;
        }

        /** The slot of {@code playerId} at the whistle, -1 when he is not on the pitch. */
        public int slotOf(Long playerId) {
            return playerId == null ? -1 : ids.indexOf(playerId);
        }
    }

    /** ER66-09b: who of {@code clubId}'s {@code sheet} is on the pitch after {@code subs} (any order of clubs). */
    public static OnPitch onPitch(TeamSheet sheet, List<Substitution> subs, Long clubId) {
        return onPitch(sheet, subs, clubId, Set.of());
    }

    /**
     * FIX-ET-WATCH: who of {@code clubId}'s {@code sheet} is on the pitch at the whistle of {@code match}: its
     * substitutions and its sendings-off ({@link #sentOff}) both read from the record.
     */
    public static OnPitch onPitch(Match match, TeamSheet sheet, Long clubId) {
        return match == null ? onPitch(sheet, null, clubId)
                : onPitch(sheet, match.getSubstitutions(), clubId, sentOff(match));
    }

    /**
     * FIX-ET-WATCH: as {@link #onPitch(TeamSheet, List, Long)}, and a man sent off ({@code sentOff}: player ids) has
     * left the pitch for good: he neither kicks nor keeps goal. A keeper sent off leaves {@code keeper} null with
     * {@link OnPitch#keeperSentOff}; {@link #withKeeper} then puts one of the men on the pitch in goal.
     */
    public static OnPitch onPitch(TeamSheet sheet, List<Substitution> subs, Long clubId, Set<Long> sentOff) {
        List<Long> ids = new ArrayList<>();
        Long keeper = null;
        if (sheet == null) {
            return new OnPitch(ids, null);
        }
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            ids.add(id);
            if (sheet.position(s) == Position.GOALKEEPER) {
                keeper = id;
            }
        }
        if (subs != null) {
            for (Substitution sub : subs) {
                if (sub == null || clubId == null || !clubId.equals(sub.getClubId())) {
                    continue;
                }
                int at = ids.indexOf(sub.getOffId());
                if (at < 0) {
                    continue; // not on the pitch (a bad record): nobody comes on in his place
                }
                ids.set(at, sub.getOnId());
                if (sub.getOffId() != null && sub.getOffId().equals(keeper)) {
                    keeper = sub.getKeeperId() != null ? sub.getKeeperId() : sub.getOnId();
                }
            }
        }
        boolean keeperOff = false;
        if (sentOff != null && !sentOff.isEmpty()) {
            for (int s = 0; s < ids.size(); s++) {
                if (ids.get(s) != null && sentOff.contains(ids.get(s))) {
                    ids.set(s, null);
                }
            }
            if (keeper != null && sentOff.contains(keeper)) {
                keeper = null;
                keeperOff = true;
            }
        }
        return new OnPitch(Collections.unmodifiableList(ids), keeper, keeperOff, false);
    }

    /**
     * FIX-ET-WATCH: a side whose man in goal was sent off does not face the kicks with an empty goal: one of the men on
     * the pitch keeps goal, the man the trainer ranks lowest as a taker ({@link #trainerList}, his last), and he takes
     * no kick ({@link OnPitch#standIn}). A man the match itself left in goal (a swap at a substitution, its
     * {@code keeperId}) stays there: this changes nothing then, nor when the keeper was not sent off.
     */
    public static OnPitch withKeeper(OnPitch on, Map<Long, Player> squad) {
        if (on == null || !on.keeperSentOff() || on.keeper() != null) {
            return on;
        }
        List<Player> ranked = trainerList(on, squad);
        if (ranked.isEmpty()) {
            return on;
        }
        return new OnPitch(on.ids(), ranked.get(ranked.size() - 1).getId(), true, true);
    }

    /**
     * FIX-ET-WATCH: the player ids of the men sent off in {@code match}, read from its event log (the ECS engine's
     * {@code SENDING_OFF} events; the instant result sends nobody off and keeps no events, so it gives none). A sending
     * off names a slot: the man in it then is found by replaying the record's substitutions in the log's order (each
     * {@code SUBSTITUTION} event is the side's next recorded {@link Substitution}). Empty when nobody was sent off or
     * the log cannot be read.
     */
    public static Set<Long> sentOff(Match match) {
        Set<Long> out = new LinkedHashSet<>();
        MatchEventLog log;
        try {
            log = match != null ? MatchEventLog.decode(match.getEventLog()) : null;
        } catch (RuntimeException e) {
            return out;
        }
        if (log == null || log.of(MatchEventType.SENDING_OFF).isEmpty()) {
            return out;
        }
        Long[] clubs = { match.getHomeClubId(), match.getAwayClubId() };
        TeamSheet[] sheets = { match.getHomeSheet(), match.getAwaySheet() };
        List<List<Long>> slots = new ArrayList<>();
        List<ArrayDeque<Substitution>> subs = new ArrayList<>();
        for (int t = 0; t < 2; t++) {
            List<Long> ids = new ArrayList<>();
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                ids.add(sheets[t] != null ? sheets[t].getPlayerId(s) : null);
            }
            slots.add(ids);
            ArrayDeque<Substitution> q = new ArrayDeque<>();
            for (Substitution sub : match.getSubstitutions()) {
                if (sub != null && clubs[t] != null && clubs[t].equals(sub.getClubId())) {
                    q.add(sub);
                }
            }
            subs.add(q);
        }
        for (MatchEvent e : log.events()) {
            if (e.type() == MatchEventType.SUBSTITUTION && e.side() != null) {
                int t = e.side().ordinal();
                Substitution sub = subs.get(t).poll();
                int at = sub != null ? slots.get(t).indexOf(sub.getOffId()) : -1;
                if (at >= 0) {
                    slots.get(t).set(at, sub.getOnId());
                }
            } else if (e.type() == MatchEventType.SENDING_OFF) {
                Team team = MatchEvent.refTeam(e.actor());
                int slot = MatchEvent.refSlot(e.actor());
                if (team != null && slot >= 0 && slot < TeamShape.SLOTS) {
                    Long id = slots.get(team.ordinal()).get(slot);
                    if (id != null) {
                        out.add(id);
                    }
                }
            }
        }
        return out;
    }

    /**
     * The trainer's list: the men of the sheet's eleven by {@link #skill}, best first (ties to the lower id), the keeper
     * last. Empty without a sheet.
     */
    public static List<Player> trainerList(TeamSheet sheet, Map<Long, Player> squad) {
        return trainerList(onPitch(sheet, null, null), squad);
    }

    /**
     * ER66-09b: the trainer's list of the men on the pitch at the whistle ({@link #onPitch}): by {@link #skill}, best
     * first (ties to the lower id), the man in goal last.
     */
    public static List<Player> trainerList(OnPitch on, Map<Long, Player> squad) {
        List<Player> out = new ArrayList<>();
        if (on == null || squad == null) {
            return out;
        }
        for (Long id : on.men()) {
            Player p = squad.get(id);
            if (on.standIn() && id.equals(on.keeper())) {
                continue; // FIX-ET-WATCH: the man who went in goal for the man sent off takes no kick
            }
            if (p != null && !out.contains(p)) {
                out.add(p);
            }
        }
        final Long keeper = on.keeper();
        out.sort(Comparator.<Player>comparingInt(p -> p.getId().equals(keeper) ? 1 : 0)
                .thenComparing(Comparator.comparingDouble(PenaltyShootout::skill).reversed())
                .thenComparingLong(Player::getId));
        return out;
    }

    /** The order the side kicks in: the secretary's chosen men (on the sheet) first, then the trainer's list. */
    public static List<Player> takers(TeamSheet sheet, Map<Long, Player> squad) {
        return takers(sheet, onPitch(sheet, null, null), squad);
    }

    /**
     * ER66-09b: the order the side kicks in: the secretary's chosen men still on the pitch first, then the trainer's
     * list of the men on the pitch at the whistle. A man taken off never kicks; a substitute who came on may.
     */
    public static List<Player> takers(TeamSheet sheet, OnPitch on, Map<Long, Player> squad) {
        List<Player> trainer = trainerList(on, squad);
        List<Long> chosen = sheet != null ? sheet.getShootoutTakerIds() : null;
        if (chosen == null || chosen.isEmpty()) {
            return trainer;
        }
        List<Player> out = new ArrayList<>();
        for (Long id : chosen) {
            for (Player p : trainer) {
                if (p.getId().equals(id) && !out.contains(p)) {
                    out.add(p);
                }
            }
        }
        for (Player p : trainer) {
            if (!out.contains(p)) {
                out.add(p);
            }
        }
        return out;
    }

    /** ER66-09b: the skill in goal of the man {@code on} names as keeper ({@link PenaltyKicks#NO_KEEPER}: nobody). */
    public static double keeperSkill(OnPitch on, Map<Long, Player> squad) {
        Player k = on != null && on.keeper() != null && squad != null ? squad.get(on.keeper()) : null;
        return k != null ? TeamRatings.line(k, Position.Line.GOAL) : PenaltyKicks.NO_KEEPER;
    }

    /**
     * Plays a shoot-out: who kicks first is a coin on the stream (placeholder, D30), then the kicks in turn.
     *
     * @param stream the shoot-out's own stream ({@code shootout:<match id>})
     */
    public static Result play(Side home, Side away, RandomSource stream) {
        boolean homeFirst = stream.nextBoolean();
        Side first = homeFirst ? home : away;
        Side second = homeFirst ? away : home;
        List<Kick> kicks = new ArrayList<>();
        int a = 0;
        int b = 0;
        for (int i = 0; i < KICKS; i++) {
            if (kick(first, i, homeFirst, stream, kicks)) {
                a++;
            }
            if (decidedEarly(a, b, i + 1, i)) {
                break;
            }
            if (kick(second, i, !homeFirst, stream, kicks)) {
                b++;
            }
            if (decidedEarly(a, b, i + 1, i + 1)) {
                break;
            }
        }
        for (int i = KICKS; a == b && i < KICKS + SUDDEN_DEATH_CAP; i++) {
            boolean x = kick(first, i, homeFirst, stream, kicks);
            boolean y = kick(second, i, !homeFirst, stream, kicks);
            a += x ? 1 : 0;
            b += y ? 1 : 0;
        }
        if (a == b) {
            a++; // the cap: never met in practice
        }
        return homeFirst ? new Result(a, b, Collections.unmodifiableList(kicks))
                : new Result(b, a, Collections.unmodifiableList(kicks));
    }

    /** True when, after {@code takenA} and {@code takenB} kicks, one side of the first five cannot be caught. */
    static boolean decidedEarly(int a, int b, int takenA, int takenB) {
        return a + (KICKS - takenA) < b || b + (KICKS - takenB) < a;
    }

    private static boolean kick(Side side, int i, boolean home, RandomSource stream, List<Kick> kicks) {
        double share = side.scored(i);
        double r = stream.nextDouble();
        PenaltyKicks.Result result = r < share ? PenaltyKicks.Result.SCORED
                : r < share + (1 - share) * PenaltyKicks.MISSED_SHARE ? PenaltyKicks.Result.MISSED
                        : PenaltyKicks.Result.SAVED;
        kicks.add(new Kick(home, side.taker(i), result));
        return result == PenaltyKicks.Result.SCORED;
    }

    // ------------------------------------------------------------------------------------------------ the era

    /** True when the era settles a level tie of {@code competition} on {@code date} by a shoot-out. */
    public static boolean inForce(LocalDate date, String competition) {
        if (date == null || competition == null) {
            return false;
        }
        EraProfile.Resolved r = EraRules.at(date, competition);
        return r.has(ERA_PARAM) && SHOOTOUT.equals(r.getString(ERA_PARAM));
    }

    /**
     * True when {@code match} is a cup tie whose competition the era settles from the penalty mark on its day (the
     * match preview offers the takers then).
     */
    public static boolean mayDecide(SaveGame save, Match match) {
        if (save == null || match == null || match.getMatchType() == null || match.getMatchType() != Match.CUP_MATCH
                || match.getMatchDateTime() == null) {
            return false;
        }
        String comp = EraRules.competitionOf(save, match);
        if (comp == null) {
            com.rndmodgames.futtoboru.data.Competition c = com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar
                    .competitionOf(save, match.getCompetitionId());
            comp = c != null ? c.getDataId() : null;
        }
        return inForce(match.getMatchDateTime().toLocalDate(), comp);
    }

    // ------------------------------------------------------------------------------------------------ a match

    /**
     * The side of {@code match}'s club {@code home} at the spot: its frozen sheet (else the club's standing sheet)
     * against the other side's keeper; even when the club or its men are unknown.
     */
    public static Side sideOf(SaveGame save, Match match, boolean home) {
        if (save == null || match == null) {
            return even();
        }
        Club club = save.getClubById(home ? match.getHomeClubId() : match.getAwayClubId());
        Club other = save.getClubById(home ? match.getAwayClubId() : match.getHomeClubId());
        if (club == null) {
            return even();
        }
        TeamSheet sheet = home ? match.getHomeSheet() : match.getAwaySheet();
        if (sheet == null) {
            sheet = club.getTeamSheet();
        }
        TeamSheet otherSheet = home ? match.getAwaySheet() : match.getHomeSheet();
        if (otherSheet == null && other != null) {
            otherSheet = other.getTeamSheet();
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        // ER66-09b: the men on the pitch at the final whistle kick and keep goal (substitutes in, men taken off out)
        // FIX-ET-WATCH: and a man sent off is gone (he neither kicks nor keeps goal; a man goes in goal for a keeper)
        OnPitch on = withKeeper(onPitch(match, sheet, club.getId()), squad);
        Map<Long, Player> otherSquad = other != null ? TeamSheets.squadById(other) : null;
        double keeper = otherSheet != null && other != null
                ? keeperSkill(withKeeper(onPitch(match, otherSheet, other.getId()), otherSquad), otherSquad)
                : EVEN_SKILL;
        return side(takers(sheet, on, squad), keeper);
    }

    /** Puts the shoot-out on the match it followed (the tie's resolver reads it from there). */
    public static void record(Match match, Result r) {
        match.setShootout(r.home(), r.away());
        match.setShootoutKicks(r.encode());
    }

    /** The shoot-out after {@code match}, both sides from their sheets, on the match's own stream. */
    public static Result playAfter(SaveGame save, Match match, RandomSource root) {
        RandomSource stream = root.fork(STREAM + match.getId());
        return play(sideOf(save, match, true), sideOf(save, match, false), stream);
    }
}
