package com.rndmodgames.futtoboru.engine.committee;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeChange;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * MGR-06 (D73, docs/design/MANAGER_CAREER.md §3.1): selection by committee. Where the committee holds the
 * {@code select} power ({@link ClubPowers}), the secretary's eleven is a proposal: besides D36-8a's change for a
 * clearly better man ({@link CommitteeNight}), an uneasy committee may put in one of its favourites, judged by its
 * members' biases (their {@code StaffJudgement}: a local man, a Scot, a big strong man) and a seeded form per man,
 * so at most two places change (fewer as confidence rises). Each change has its why line. The secretary may
 * <b>stand firm</b> on one man per match: the committee gives way and its confidence in him falls by a seeded cost.
 * Where the top post holds {@code select}, the committee changes nothing. The player's club and every AI club go
 * through the same code (D31); an AI secretary stands firm when the favourite is the weaker man and he can afford
 * the cost. Numbers are {@code placeholder} (D30), read from {@code committee/rules.json} over these defaults.
 */
public final class CommitteeSelection {

    public static final String POWER = "select";

    public static final String FAVOUR_THRESHOLD = "favour-threshold";
    public static final String FAVOUR_RATE_BASE = "favour-rate-base";
    public static final String FAVOUR_RATE_PER_POINT = "favour-rate-per-point";
    public static final String FAVOUR_RATE_MAX = "favour-rate-max";
    public static final String FAVOUR_WEIGHT = "favour-weight";
    public static final String SIZE_MARGIN = "favour-size-margin";
    public static final String STAND_FIRM_COST = "stand-firm-cost";
    public static final String STAND_FIRM_SPREAD = "stand-firm-spread";
    public static final String AI_STAND_FIRM_FLOOR = "ai-stand-firm-floor";

    /** Reason prefix of a favourite's change: {@code favour_local}, {@code favour_scots}, {@code favour_size}. */
    public static final String FAVOUR = "favour_";

    private static final String SCOTLAND = "scotland";

    private CommitteeSelection() {
    }

    /** The code defaults (placeholders, D30). */
    public static Map<String, Double> defaults() {
        Map<String, Double> m = new HashMap<>();
        m.put(FAVOUR_THRESHOLD, 30.0);
        m.put(FAVOUR_RATE_BASE, 0.2);
        m.put(FAVOUR_RATE_PER_POINT, 0.02);
        m.put(FAVOUR_RATE_MAX, 0.6);
        m.put(FAVOUR_WEIGHT, 1.5);
        m.put(SIZE_MARGIN, 2.0);
        m.put(STAND_FIRM_COST, 3.0);
        m.put(STAND_FIRM_SPREAD, 3.0);
        m.put(AI_STAND_FIRM_FLOOR, 20.0);
        return m;
    }

    /** The committee-night rules of the loaded data with this rule's defaults under them. */
    public static Map<String, Double> rules() {
        Map<String, Double> m = defaults();
        m.putAll(CommitteeNight.rules());
        return m;
    }

    /** @return true when the club's committee holds selection on the day (false where the top post holds it) */
    public static boolean committeeSelects(SaveGame game, Club club, LocalDate day) {
        if (club == null) {
            return false;
        }
        if (day == null) {
            return true;
        }
        return !ClubPowers.decide(ClubPowers.roles(game), club, POWER, day).byTopPost();
    }

    /** The stream name of one club's favourite pick for one match. */
    public static String streamName(Long clubId, String matchKey) {
        return "committee-favour:" + clubId + ":" + matchKey;
    }

    /** @return the bias most of the committee men share (ties by {@link StaffJudgement#BIASES} order), or null */
    public static String majorityBias(ClubCommittee committee) {
        if (committee == null) {
            return null;
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (CommitteeMember m : committee.getMembers()) {
            StaffJudgement j = m != null ? m.getJudgement() : null;
            if (j != null && j.getBias() != null) {
                counts.merge(j.getBias(), 1, Integer::sum);
            }
        }
        String best = null;
        int most = 0;
        for (String b : StaffJudgement.BIASES) {
            int n = counts.getOrDefault(b, 0);
            if (n > most) {
                most = n;
                best = b;
            }
        }
        return best;
    }

    /** @return the share (0..1) of committee men with the bias */
    static double share(ClubCommittee committee, String bias) {
        int all = 0;
        int with = 0;
        for (CommitteeMember m : committee.getMembers()) {
            StaffJudgement j = m != null ? m.getJudgement() : null;
            if (j != null) {
                all++;
                with += bias.equals(j.getBias()) ? 1 : 0;
            }
        }
        return all == 0 ? 0 : (double) with / all;
    }

    /**
     * @return true when the committee's bias favours {@code p} over {@code named}: a man of the club's own country
     *         (local), a Scot at a club outside Scotland, a bigger man (strength and heading) by the size margin
     */
    static boolean favours(String bias, Player p, Player named, Club club, double sizeMargin) {
        if (bias == null || p == null || named == null) {
            return false;
        }
        switch (bias) {
        case StaffJudgement.BIAS_LOCAL:
            return isLocal(p, club) && !isLocal(named, club);
        case StaffJudgement.BIAS_SCOTS:
            return isScot(p, club) && !isScot(named, club);
        case StaffJudgement.BIAS_SIZE:
            return size(p) >= size(named) + sizeMargin;
        default:
            return false;
        }
    }

    private static String countryOf(Player p) {
        return p.getPerson() != null && p.getPerson().getCountry() != null ? p.getPerson().getCountry().getDataId()
                : null;
    }

    private static boolean isLocal(Player p, Club club) {
        String c = countryOf(p);
        return c != null && club.getCountry() != null && c.equals(club.getCountry().getDataId());
    }

    private static boolean isScot(Player p, Club club) {
        return SCOTLAND.equals(countryOf(p)) && (club.getCountry() == null
                || !SCOTLAND.equals(club.getCountry().getDataId()));
    }

    private static double size(Player p) {
        float s = p.getStrength() != null ? p.getStrength() : 0f;
        float h = p.getHeading() != null ? p.getHeading() : 0f;
        return (s + h) / 2.0;
    }

    /**
     * The favourite the committee puts in for {@code match} on {@code sheet} (after D36-8a's {@code night} change,
     * whose place and man it leaves alone), or null. Gates: a committee with a shared bias, confidence under the
     * favour threshold, not in the first month of a post or of the season, a draw on {@link #streamName}. The place
     * is the one where the committee's view (rating x seeded form, plus its bias weight) gains most by a favourite
     * over a man who is not one; the captain's place is never changed.
     */
    public static CommitteeChange favourChange(Map<String, Double> rules, Club club, TeamSheet sheet,
            LocalDateTime day, RandomSource random, String matchKey, CommitteeChange night, Set<Long> kept) {
        ClubCommittee committee = club != null ? club.getCommittee() : null;
        if (committee == null || sheet == null || random == null) {
            return null;
        }
        String bias = majorityBias(committee);
        if (bias == null) {
            return null;
        }
        double threshold = rules.get(FAVOUR_THRESHOLD);
        int confidence = committee.getConfidence();
        if (confidence >= threshold) {
            return null;
        }
        LocalDateTime since = committee.getSecretarySince();
        if (since != null && day != null
                && day.isBefore(since.plusDays(rules.get(CommitteeNight.NEW_POST_DAYS).longValue()))) {
            return null;
        }
        if (day != null && day.toLocalDate().isBefore(CommitteeManager.openingOfPlayedSeason(day)
                .plusDays(rules.get(CommitteeNight.NEW_SEASON_DAYS).longValue()))) {
            return null;
        }
        RandomSource rng = random.fork(streamName(club.getId(), matchKey));
        double rate = Math.min(rules.get(FAVOUR_RATE_MAX),
                rules.get(FAVOUR_RATE_BASE) + rules.get(FAVOUR_RATE_PER_POINT) * (threshold - confidence));
        if (rng.nextDouble() >= rate) {
            return null;
        }
        return bestFavour(club, sheet, bias, rules.get(FAVOUR_WEIGHT) * share(committee, bias),
                rules.get(SIZE_MARGIN), night, kept, TeamSelector.form(TeamSheets.available(club), rng.fork("form")));
    }

    /** The best favourite's place (see {@link #favourChange}); {@code form} null = 1 for everybody. */
    static CommitteeChange bestFavour(Club club, TeamSheet sheet, String bias, double weight, double sizeMargin,
            CommitteeChange night, Set<Long> kept, Map<Long, Double> form) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        List<Player> fit = new ArrayList<>(TeamSheets.available(club));
        fit.removeIf(p -> kept != null && kept.contains(p.getId())
                || night != null && p.getId().equals(night.getInPlayerId()));
        double bestGain = 0;
        CommitteeChange best = null;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            if (night != null && night.getSlot() == s) {
                continue;
            }
            Long id = sheet.getPlayerId(s);
            Player named = id != null ? squad.get(id) : null;
            if (named == null || id.equals(sheet.getCaptainId())) {
                continue;
            }
            Position place = sheet.position(s);
            double was = view(named, place, form);
            for (Player p : fit) {
                if (sheet.isSelected(p.getId()) || !favours(bias, p, named, club, sizeMargin)) {
                    continue;
                }
                double gain = view(p, place, form) + weight - was;
                if (gain > bestGain + 1e-9) {
                    bestGain = gain;
                    best = new CommitteeChange(s, id, p.getId(), FAVOUR + bias);
                }
            }
        }
        return best;
    }

    private static double view(Player p, Position place, Map<Long, Double> form) {
        double f = form != null ? form.getOrDefault(p.getId(), 1.0) : 1.0;
        return TeamRatings.inSlot(p, place) * f;
    }

    /** @return true for a favourite's change (MGR-06), false for D36-8a's better man */
    public static boolean isFavour(CommitteeChange change) {
        return change != null && change.getReason() != null && change.getReason().startsWith(FAVOUR);
    }

    // ------------------------------------------------------------------------------------------ stand firm

    /** The stream of one club's stand-firm cost for one match. */
    public static String standFirmStream(Long clubId, String matchKey) {
        return "stand-firm:" + clubId + ":" + matchKey;
    }

    /** @return the confidence standing firm costs (cost plus a seeded 0..spread), the same for every club */
    public static int standFirmCost(Map<String, Double> rules, Long clubId, String matchKey, RandomSource root) {
        int base = rules.get(STAND_FIRM_COST).intValue();
        int spread = rules.get(STAND_FIRM_SPREAD).intValue();
        return base + (root != null && spread > 0
                ? root.fork(standFirmStream(clubId, matchKey)).nextInt(spread + 1) : 0);
    }

    /** @return the man the side's secretary stood firm on for the match, or null */
    public static Long stoodFirm(Match match, boolean home) {
        return match == null ? null : home ? match.getHomeStoodFirmId() : match.getAwayStoodFirmId();
    }

    /**
     * The secretary stands firm on {@code playerId} for {@code match}: the committee gives way on that man, its
     * confidence falls by the seeded cost, and a mover names why on the Committee screen. Once per side per match.
     *
     * @return the confidence spent, or 0 when nothing was done (already stood firm, no committee, played)
     */
    public static int standFirm(Map<String, Double> rules, Match match, Club club, Long playerId, LocalDateTime day,
            RandomSource root) {
        if (match == null || club == null || club.getCommittee() == null || playerId == null) {
            return 0;
        }
        boolean home = club.getId().equals(match.getHomeClubId());
        if ((home ? match.getHomeSheet() : match.getAwaySheet()) != null || stoodFirm(match, home) != null) {
            return 0;
        }
        if (home) {
            match.setHomeStoodFirmId(playerId);
        } else {
            match.setAwayStoodFirmId(playerId);
        }
        int cost = standFirmCost(rules, club.getId(), TeamSheets.matchKeyOf(match), root);
        ClubCommittee c = club.getCommittee();
        c.setConfidence(Math.max(0, c.getConfidence() - cost));
        Player man = TeamSheets.squadById(club).get(playerId);
        List<CommitteeMover> mover = new ArrayList<>();
        mover.add(new CommitteeMover(day, "stood_firm", cost, man != null ? TeamSheets.nameOf(man) : "", ""));
        c.addMovers(mover);
        return cost;
    }

    /**
     * An AI secretary's choice on a favourite (D31): he stands firm when the favourite is the weaker man in the place
     * and the committee's confidence stays at or above the floor after the cost.
     */
    public static boolean aiStandsFirm(Map<String, Double> rules, Club club, TeamSheet sheet, CommitteeChange change,
            int cost) {
        if (club == null || club.getCommittee() == null || sheet == null || !isFavour(change)) {
            return false;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Position place = sheet.position(change.getSlot());
        double out = TeamRatings.inSlot(squad.get(change.getOutPlayerId()), place);
        double in = TeamRatings.inSlot(squad.get(change.getInPlayerId()), place);
        return out > in && club.getCommittee().getConfidence() - cost >= rules.get(AI_STAND_FIRM_FLOOR);
    }
}
