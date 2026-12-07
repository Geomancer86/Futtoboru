package com.rndmodgames.futtoboru.engine.recruitment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCT-03 (D31): what one club's own judges make of a man, for the decisions its committee takes without the player
 * (AI offers, the close-season retained list and signings, a rival's approach). The player sees men only through
 * {@link Perception}; these decisions go through the same ranges, drawn by the same named forks
 * ({@code perceive:<observer>:<man>:<attribute>}), so a club misjudges exactly as the player can. No new draw.
 *
 * <p>Minutes seen per observer: the stored exposure ({@link Perception#minutes}: watch trips, "heard of", and the
 * player's club's opponents), plus, from the club's own played matches, the men of its own eleven and (for a club the
 * player does not run, whose opponents are not stored) the other eleven, for the judges who were there
 * ({@link Perception#present}); and the trainer and the secretary see every man of their own club at practice
 * ({@link #PRACTICE_MINUTES}).
 *
 * <p>The ability is {@link com.rndmodgames.futtoboru.engine.contracts.ContractTerms#ability}'s mean over the same
 * attributes, on the estimates; a man nobody has seen counts as {@link CandidateOpinions#UNSEEN_ABILITY}.
 */
public final class ClubJudges {

    /** what the trainer and the secretary see of a man of their own club at practice (placeholder, D30) */
    public static final float PRACTICE_MINUTES = Perception.MATCH_MINUTES;

    /** the attributes of {@code ContractTerms.ability}: outfield men */
    public static final List<String> OUTFIELD = List.of("acceleration", "speed", "stamina", "strength", "passing", "kicking",
            "dribbling", "tackling", "heading", "positioning", "teamwork", "determination");
    /** the attributes of {@code ContractTerms.ability}: goalkeepers */
    public static final List<String> KEEPER = List.of("shot_stopping", "area_control", "punching", "hand_to_hand",
            "rushing_out", "area_positioning", "concentration", "courage");

    /** FUT-03 IQ-05: the midfield and the forwards are also judged on Football sense (backs and keepers are not) */
    public static List<String> idsFor(Player p) {
        if (Perception.isKeeper(p)) {
            return KEEPER;
        }
        Position.Line line = p.getPosition() != null ? p.getPosition().getLine() : null;
        return line == Position.Line.HALF || line == Position.Line.FORWARD ? OUTFIELD_SENSE : OUTFIELD;
    }

    /** {@link #OUTFIELD} plus Football sense, for halves and forwards */
    static final List<String> OUTFIELD_SENSE = List.of("acceleration", "speed", "stamina", "strength", "passing",
            "kicking", "dribbling", "tackling", "heading", "positioning", "teamwork", "determination", "footballIq");

    private final SaveGame game;
    private final Club club;
    private final RandomSource root;
    private final List<Observers.Observer> observers;
    /** observer key -> man id -> minutes seen in the club's own played matches */
    private final Map<String, Map<Long, Float>> matchMinutes = new HashMap<>();
    private final Map<Long, Double> trainerAbility = new HashMap<>();
    private final Map<Long, Double> clubAbility = new HashMap<>();

    private ClubJudges(SaveGame game, Club club, RandomSource root) {
        this.game = game;
        this.club = club;
        this.root = root;
        this.observers = Observers.of(game, club, root);
        boolean human = Shortlists.isHuman(game, club);
        if (game == null || club.getId() == null || club.getPlayedMatches() == null) {
            return;
        }
        for (Match m : club.getPlayedMatches()) {
            boolean home = club.getId().equals(m.getHomeClubId());
            boolean away = club.getId().equals(m.getAwayClubId());
            if ((!home && !away) || !Boolean.TRUE.equals(m.getIsPlayed())) {
                continue;
            }
            TeamSheet own = home ? m.getHomeSheet() : m.getAwaySheet();
            TeamSheet other = home ? m.getAwaySheet() : m.getHomeSheet();
            List<Long> ids = new ArrayList<>();
            if (own != null) {
                ids.addAll(own.selectedIds());
            }
            if (!human && other != null) {
                ids.addAll(other.selectedIds()); // the player's club has these in its stored exposure already
            }
            for (String key : Perception.present(game, club, home, own)) {
                Map<Long, Float> seen = matchMinutes.computeIfAbsent(key, k -> new HashMap<>());
                for (Long id : ids) {
                    if (id != null) {
                        seen.merge(id, Perception.MATCH_MINUTES, Float::sum);
                    }
                }
            }
        }
    }

    /** @return the judges of this club, reading its played matches once (keep it for one decision) */
    public static ClubJudges of(SaveGame game, Club club, RandomSource root) {
        return new ClubJudges(game, club, root);
    }

    public List<Observers.Observer> observers() {
        return observers;
    }

    private Candidate candidateOf(Player p) {
        return game != null ? Perception.candidateOf(game, p) : null;
    }

    private boolean ownMan(Player p) {
        for (Player q : club.getPlayers()) {
            if (q == p || (q != null && q.getId() != null && q.getId().equals(p.getId()))) {
                return true;
            }
        }
        return false;
    }

    /** @return the minutes this observer of the club has seen of the man */
    public float minutes(Observers.Observer o, Player p) {
        return minutes(o, p, candidateOf(p), ownMan(p));
    }

    private float minutes(Observers.Observer o, Player p, Candidate candidate, boolean own) {
        float m = Perception.minutes(game, o, p, candidate);
        Map<Long, Float> seen = matchMinutes.get(o.key());
        if (seen != null && p.getId() != null) {
            m += seen.getOrDefault(p.getId(), 0f);
        }
        if (own && (Observers.TRAINER.equals(o.role()) || Observers.SECRETARY.equals(o.role()))) {
            m += PRACTICE_MINUTES;
        }
        return m;
    }

    /** @return true when this observer has seen the man for a whole match or more (no need to send him) */
    public boolean hasSeen(Observers.Observer o, Player p) {
        return minutes(o, p) >= WatchTrips.MINUTES;
    }

    /**
     * @param trainerFirst true: the trainer's own view when he has seen the man (as the player's Candidates list
     *                     reads him, {@link CandidateOpinions#trainer}); false: the club view (the committee's)
     * @return per attribute the club's estimate of the man
     */
    public Map<Attr, Range> view(Player p, boolean trainerFirst) {
        Candidate candidate = candidateOf(p);
        boolean own = ownMan(p);
        String region = candidate != null ? candidate.getRegion()
                : game != null ? Perception.regionOfPlayer(game, p) : null;
        Person person = p.getPerson();
        boolean scot = person != null && person.getCountry() != null
                && Perception.SCOTLAND.equals(person.getCountry().getDataId());
        List<Map<Attr, Range>> views = new ArrayList<>();
        List<Float> minutes = new ArrayList<>();
        for (Observers.Observer o : observers) {
            float m = minutes(o, p, candidate, own);
            List<String> network = o.judgement().getNetwork();
            boolean local = region != null && !network.isEmpty() && region.equals(network.get(0));
            Map<Attr, Range> ranges = new LinkedHashMap<>();
            for (Attr a : Perception.ATTRIBUTES) {
                ranges.put(a, Perception.perceive(root, o, p, a, m + Perception.focusMinutes(game, o, p, a), local, scot));
            }
            if (trainerFirst && Observers.TRAINER.equals(o.role()) && m > 0) {
                return ranges;
            }
            views.add(ranges);
            minutes.add(m);
        }
        Map<Attr, Range> consensus = new LinkedHashMap<>();
        for (Attr a : Perception.ATTRIBUTES) {
            List<Range> rs = new ArrayList<>();
            List<Double> ws = new ArrayList<>();
            for (int i = 0; i < views.size(); i++) {
                rs.add(views.get(i).get(a));
                ws.add((double) Perception.skill(observers.get(i).judgement(), a.group()) * minutes.get(i));
            }
            consensus.put(a, Perception.consensus(rs, ws));
        }
        return consensus;
    }

    /**
     * RET-02c (D46): the trainer's (else the club's) view of the man as one range over the attributes of his ability,
     * for a quality word and stars: the mean bounds and estimate of those seen, so a poor trainer's range is wide
     * (vaguer stars), never a wrong number. Unseen when none was seen. Reads the ranges only (no new draw).
     */
    public Range quality(Player p) {
        if (p == null) {
            return Perception.UNSEEN;
        }
        Map<Attr, Range> ranges = view(p, true);
        List<String> ids = idsFor(p);
        double lo = 0;
        double hi = 0;
        double centre = 0;
        int n = 0;
        for (Map.Entry<Attr, Range> e : ranges.entrySet()) {
            Range r = e.getValue();
            if (ids.contains(e.getKey().id()) && r != null && r.seen()) {
                lo += r.lo();
                hi += r.hi();
                centre += r.centre();
                n++;
            }
        }
        if (n == 0) {
            return Perception.UNSEEN;
        }
        float l = (float) (lo / n);
        float h = (float) (hi / n);
        return new Range(l, h, Math.max(l, Math.min(h, (float) (centre / n))), true);
    }

    /** @return the trainer's (else the club's) estimate of the man on the 0-1 ability scale, for signings */
    public double ability(Player p) {
        if (p == null) {
            return 0;
        }
        return p.getId() == null ? ability(view(p, true), p)
                : trainerAbility.computeIfAbsent(p.getId(), id -> ability(view(p, true), p));
    }

    /** @return the club's (the committee's) estimate of the man on the 0-1 ability scale, for retentions */
    public double clubAbility(Player p) {
        if (p == null) {
            return 0;
        }
        return p.getId() == null ? ability(view(p, false), p)
                : clubAbility.computeIfAbsent(p.getId(), id -> ability(view(p, false), p));
    }

    /** @return {@code ContractTerms.ability} over the estimates; a man nobody has seen counts as unseen ability */
    static double ability(Map<Attr, Range> ranges, Player p) {
        List<String> ids = idsFor(p);
        double sum = 0;
        for (String id : ids) {
            Range r = null;
            for (Map.Entry<Attr, Range> e : ranges.entrySet()) {
                if (e.getKey().id().equals(id)) {
                    r = e.getValue();
                }
            }
            sum += r != null && r.seen() ? r.centre() : CandidateOpinions.UNSEEN_ABILITY;
        }
        double mean = sum / ids.size();
        return Math.max(0, Math.min(1, (mean - 3) / 20.0));
    }
}
