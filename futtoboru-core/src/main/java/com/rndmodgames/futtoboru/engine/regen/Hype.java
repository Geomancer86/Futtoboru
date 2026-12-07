package com.rndmodgames.futtoboru.engine.regen;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.engine.season.Ceiling;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * RG-8 (D75, REGENS.md §5 and P3): hype is a perception. Each Monday every voice that has seen a young man reads his
 * <b>ceiling</b> the way Perception reads an attribute ({@code est = truth + lean + z * sigma}, the range
 * {@code est +- (HALF_WIDTH * sigma + |lean|)}), with the ceiling on the attribute scale ({@code 9 + 10 R}, the
 * RatingProfile key line) and {@code sigma} from the voice's judging skill and the minutes he has seen, widened by
 * {@link #CEILING_DOUBT} (a ceiling is harder to see than a present value). {@code z} is drawn once per voice and man
 * ({@code fork("hype:" + voice + ":" + man)}), so a sharp voice sits near the truth and a loose one inflates or
 * deflates, always inside its own range; the stars follow the range ({@link #stars}, PerceptionStars).
 *
 * <p>A voice whose perceived ceiling is high ({@link #CLAIM_MIN_R}) and who finds a famous profile close to the man's
 * <i>perceived</i> shape (RMS distance under {@link #SHAPE_MAX}, same position, a peak near the perceived ceiling) may
 * raise "the next X" (chance {@link #CLAIM_CHANCE} a week, own fork). He compares what he sees, so he may name another
 * man than the hidden template, or name one for a plain generated man. Voices: the club's own staff about its own men
 * ({@code own}), another club's staff about a man they have seen ({@code rival}), the country's paper ({@code press},
 * leans up) and the town's talk ({@code talk}, leans up more, sees little). Every club, the player's and the AI's,
 * goes through the same call (D31). Caps (§5): one own claim and one rival claim per club per season, three per paper,
 * one talk per town; a man carries at most two live claims, never two from one voice.
 *
 * <p>Each later Monday a live claim is re-read (the size narrows as the voice sees more) and its confidence grows
 * while he plays for his club ({@link #GROW}) and fades when he does not ({@link #FADE}, double when the voice no
 * longer rates him); at 0 the talk is gone ({@code fadedOn}). At 24, or once he stands at his ceiling, the claim is
 * settled: lived up to it when his R reached the compared man's peak ({@link #LIVED_TOLERANCE}). RG-9 prints, RG-10
 * spends it ({@link HypeEffects}). Every number is a placeholder (D30).
 */
public final class Hype {

    /** the youngest and oldest man talked about */
    public static final int YOUNGEST = 16; // placeholder (D30)
    public static final int OLDEST = 21; // placeholder (D30)
    /** the age a claim is settled at (REGENS.md §5) */
    public static final int SETTLE_AGE = 24;

    static final double CEILING_DOUBT = 1.5; // placeholder (D30)
    static final double CLAIM_MIN_R = 0.62; // placeholder (D30)
    static final double SHAPE_MAX = 3.0; // placeholder (D30)
    static final double PEAK_GAP = 0.15; // placeholder (D30)
    static final int FAME_MIN = 50; // placeholder (D30)
    static final double CLAIM_CHANCE = 0.15; // placeholder (D30)
    static final double START_CONFIDENCE = 0.5; // placeholder (D30)
    static final double GROW = 0.1; // placeholder (D30)
    static final double FADE = 0.05; // placeholder (D30)
    static final double GROWN_AT = 0.8; // placeholder (D30): RG-9, the talk is loud enough for the paper to say so
    static final double LIVED_TOLERANCE = 0.03; // placeholder (D30)
    static final double AT_PEAK = 0.005; // placeholder (D30)

    /** caps per season (REGENS.md §5) */
    static final int CAP_OWN = 1;
    static final int CAP_RIVAL = 1; // placeholder (D30)
    static final int CAP_PRESS = 3;
    static final int CAP_TALK = 1; // placeholder (D30)
    static final int MAX_LIVE = 2;

    /** the lean of each voice, attribute points (a club talks its own men up, a paper more, the town most) */
    static final double LEAN_OWN = 0.5; // placeholder (D30)
    static final double LEAN_RIVAL = 0.0; // placeholder (D30)
    static final double LEAN_PRESS = 1.0; // placeholder (D30)
    static final double LEAN_TALK = 1.5; // placeholder (D30)
    /** the paper's and the town's judging skill (3-23) and what they see of a man per first-team match */
    static final StaffJudgement PRESS_EYE = new StaffJudgement(9, 9, 8, 7, null, List.of()); // placeholder (D30)
    static final StaffJudgement TALK_EYE = new StaffJudgement(5, 5, 4, 4, null, List.of()); // placeholder (D30)
    static final float PRESS_MINUTES_PER_MATCH = 45f; // placeholder (D30)
    static final float TALK_MINUTES_PER_MATCH = 20f; // placeholder (D30)
    static final int MATCHES_COUNTED = 10; // placeholder (D30)
    /** RG-18: what the paper hears of a boy at school (or a lad in no club yet), in minutes a man would be seen */
    static final float BOY_MINUTES = 90f; // placeholder (D30)

    /** the R scale on the attribute scale (RatingProfile: key = 9 + 10 R) */
    public static final double KEY_BASE = 9.0;
    public static final double KEY_SPAN = 10.0;

    /** Perception's attribute ids (snake) in the profile shape's names (camel) */
    private static final Map<String, Attr> SHAPE_ATTR = new LinkedHashMap<>();

    static {
        for (Attr a : Perception.ATTRIBUTES) {
            SHAPE_ATTR.put(camel(a.id()), a);
        }
    }

    private Hype() {
    }

    // ------------------------------------------------------------------------------------------------ the voice

    /** One voice of hype: an observer (key, judgement), its kind, its club (null for a paper) and its lean. */
    public record Voice(Observers.Observer observer, String kind, Long clubId, double lean) {
        public String key() {
            return observer.key();
        }
    }

    /** @return a club's staff as voices of the given kind ({@code own} or {@code rival}) */
    public static List<Voice> staff(SaveGame game, Club club, String kind, RandomSource root) {
        List<Voice> out = new ArrayList<>();
        double lean = HypeClaim.BY_OWN.equals(kind) ? LEAN_OWN : LEAN_RIVAL;
        for (Observers.Observer o : Observers.of(game, club, root)) {
            out.add(new Voice(o, kind, club.getId(), lean));
        }
        return out;
    }

    /** @return the paper of a country (one per country) */
    public static Voice paper(String country) {
        String key = "paper:" + (country == null ? "world" : country);
        return new Voice(new Observers.Observer(key, HypeClaim.BY_PRESS, key, PRESS_EYE), HypeClaim.BY_PRESS, null,
                LEAN_PRESS);
    }

    /** @return the town's talk of a club */
    public static Voice talk(Club club) {
        String key = "talk:" + club.getId();
        return new Voice(new Observers.Observer(key, HypeClaim.BY_TALK, key, TALK_EYE), HypeClaim.BY_TALK, club.getId(),
                LEAN_TALK);
    }

    // ------------------------------------------------------------------------------------------------ the maths

    /** @return the voice's judging skill for a ceiling (keeper skill for a keeper, else the mean of the three) */
    static int skill(StaffJudgement j, boolean keeper) {
        if (keeper) {
            return j.getKeeper();
        }
        return Math.round((j.getPhysical() + j.getTechnical() + j.getMental()) / 3f);
    }

    /** @return the voice's fixed error on this man's ceiling, in [-1, 1] (a bell from three uniforms), its own fork */
    static double error(RandomSource root, String voiceKey, Long manId) {
        RandomSource r = root.fork("hype:" + voiceKey + ":" + manId);
        double sum = r.nextDouble() + r.nextDouble() + r.nextDouble();
        return (sum - 1.5) / 1.5;
    }

    /**
     * @return the voice's perceived ceiling of the man on the attribute scale ({@code 9 + 10 R}): a Perception range
     *         as wide as his doubt, holding the truth; unseen at no minutes or with no ceiling
     */
    public static Range perceivedCeiling(RandomSource root, Voice v, Player p, double minutes) {
        if (p == null || p.getCeiling() == null || minutes <= 0) {
            return Perception.UNSEEN;
        }
        boolean keeper = Perception.isKeeper(p);
        double sigma = Perception.sigma(skill(v.observer().judgement(), keeper), Perception.Group.TECHNICAL, keeper,
                minutes) * CEILING_DOUBT;
        float truth = (float) (KEY_BASE + KEY_SPAN * p.getCeiling());
        return Perception.range(truth, sigma, error(root, v.key(), p.getId()), v.lean());
    }

    /** @return an attribute-scale value on the R scale (three decimals, 0-1) */
    public static double toR(double attributeScale) {
        double r = (attributeScale - KEY_BASE) / KEY_SPAN;
        return Math.round(Math.max(0, Math.min(1, r)) * 1000) / 1000.0;
    }

    /** @return the claim's size as words + stars (D46): the voice's range read like a perceived attribute */
    public static PerceptionStars.Rating stars(HypeClaim c) {
        if (c == null || c.getSize() == null || c.getLo() == null || c.getHi() == null) {
            return PerceptionStars.NONE;
        }
        return PerceptionStars.of(Perception.seen((float) (KEY_BASE + KEY_SPAN * c.getLo()),
                (float) (KEY_BASE + KEY_SPAN * c.getHi()), (float) (KEY_BASE + KEY_SPAN * c.getSize())));
    }

    /** @return the man's shape as the voice sees it: perceived value less the perceived mean (seen attributes only) */
    static Map<String, Double> perceivedShape(RandomSource root, Voice v, Player p, double minutes) {
        Map<String, Double> values = new LinkedHashMap<>();
        double sum = 0;
        for (Map.Entry<String, Attr> e : SHAPE_ATTR.entrySet()) {
            Range r = Perception.perceive(root, v.observer(), p, e.getValue(), minutes, false, false);
            if (r.seen()) {
                values.put(e.getKey(), (double) r.centre());
                sum += r.centre();
            }
        }
        if (values.isEmpty()) {
            return values;
        }
        double mean = sum / values.size();
        values.replaceAll((k, x) -> x - mean);
        return values;
    }

    /** @return RMS distance of two shapes over the attributes both hold; infinite when none */
    static double distance(Map<String, Double> seen, Map<String, Double> shape) {
        double sum = 0;
        int n = 0;
        for (Map.Entry<String, Double> e : seen.entrySet()) {
            Double t = shape.get(e.getKey());
            if (t != null) {
                double d = e.getValue() - t;
                sum += d * d;
                n++;
            }
        }
        return n == 0 ? Double.POSITIVE_INFINITY : Math.sqrt(sum / n);
    }

    /**
     * @return the famous profile closest to what the voice sees (same position, peak near his perceived ceiling,
     *         distance under {@link #SHAPE_MAX}), or null; ties go to the first in pool order
     */
    static RegenProfile likeness(SaveGame game, Player p, Map<String, Double> seen, double perceivedR, int season) {
        if (game.getRegenProfiles() == null || seen.isEmpty()) {
            return null;
        }
        String pos = p.getPosition() != null ? p.getPosition().name() : null;
        RegenProfile best = null;
        double bestD = SHAPE_MAX;
        for (RegenProfile t : game.getRegenProfiles()) {
            if (t.getLabel() == null || t.getFame() == null || t.getFame() < FAME_MIN || t.getPeakR() == null
                    || Math.abs(t.getPeakR() - perceivedR) > PEAK_GAP
                    || (t.getEra() != null && t.getEra() > season)
                    || (pos != null && t.getPosition() != null && !pos.equals(t.getPosition()))) {
                continue;
            }
            double d = distance(seen, t.getShape());
            if (d < bestD) {
                bestD = d;
                best = t;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------------ the week

    /** RG-7b: the World "Press hype" control (REGENS.md §7, default On; an older save reads On). */
    public static boolean enabled(SaveGame game) {
        return game != null && WorldOptions.hype(game);
    }

    /**
     * RG-7b, REGENS.md §7 "per league detail": Full/Quick = everything; Squads = regens with ceiling, no hype unless
     * the man moves to a playable level (his club's level then builds); Scores/Names/Off simulate no men.
     */
    public static boolean levelAllows(Detail detail) {
        return detail != null && detail.canBePlayable();
    }

    /** RG-7b: true when the club's league level may carry hype (a club with no league and no country is not gated). */
    static boolean speaksAbout(SaveGame game, Club club) {
        if (club.getCountry() == null && Leagues.of(game, club) == null) {
            return true;
        }
        return levelAllows(LeagueDetail.of(game, club).detail());
    }

    /** Hype is off: every live claim loses ground each Monday and fades at 0; nothing new is raised. */
    static void fadeAll(SaveGame game, LocalDate day) {
        for (HypeClaim c : game.getHypeClaims()) {
            if (!c.live()) {
                continue;
            }
            double conf = (c.getConfidence() == null ? START_CONFIDENCE : c.getConfidence()) - 2 * FADE;
            conf = Math.round(Math.max(0, conf) * 1000) / 1000.0;
            c.setConfidence(conf);
            if (conf <= 0) {
                c.setFadedOn(day);
            }
        }
    }

    /** Mondays: every live claim re-read, grown, faded or settled; then every voice may raise new ones. */
    public static void weekly(SaveGame game, LocalDateTime today, RandomSource root) {
        if (game != null && today != null && today.getDayOfWeek() == DayOfWeek.MONDAY && !enabled(game)) {
            fadeAll(game, today.toLocalDate());
            HypeEffects.weekly(game); // RG-10: off, the talk holds no fame and lifts no ask
            return;
        }
        if (!enabled(game) || today == null || root == null || today.getDayOfWeek() != DayOfWeek.MONDAY
                || game.getAllClubs() == null) {
            return;
        }
        LocalDate day = today.toLocalDate();
        Map<Long, Club> clubOf = new HashMap<>();
        Map<Long, Player> byId = new HashMap<>();
        List<Club> clubs = ContractManager.uniqueClubs(game);
        for (Club club : clubs) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null) {
                    clubOf.put(p.getId(), club);
                    byId.put(p.getId(), p);
                }
            }
        }
        // RG-18: a boy of the youth list, a candidate of the pools or a free man is a subject too (the same id for life)
        for (Boy b : game.getBoys()) {
            if (b != null && b.getPlayer() != null && b.getPlayer().getId() != null) {
                byId.putIfAbsent(b.getPlayer().getId(), b.getPlayer());
            }
        }
        for (Map.Entry<Long, Player> e : Shortlists.men(game).entrySet()) {
            byId.putIfAbsent(e.getKey(), e.getValue());
        }
        Map<Long, ClubJudges> judges = new HashMap<>();
        settleAndFade(game, day, root, byId, clubOf, judges);
        raise(game, day, root, clubs, judges);
        HypeEffects.weekly(game); // RG-10: fame and wage ask follow the claims
    }

    /** Re-reads every live claim (see the class comment). */
    static void settleAndFade(SaveGame game, LocalDate day, RandomSource root, Map<Long, Player> byId,
            Map<Long, Club> clubOf, Map<Long, ClubJudges> judges) {
        Map<Long, Club> clubsById = clubsById(game); // FIX-B14-STALL: one look-up table, not a sorted club list per claim
        for (HypeClaim c : game.getHypeClaims()) {
            if (!c.live()) {
                continue;
            }
            Player p = byId.get(c.getSubject());
            if (p == null || p.getPerson() == null || p.getPerson().isRetired()) {
                c.setFadedOn(day); // gone from the game's clubs: the talk stops
                continue;
            }
            Club club = clubOf.get(p.getId());
            int age = age(p.getPerson(), day);
            double now = Ceiling.currentR(p);
            if (age >= SETTLE_AGE || (p.getCeiling() != null && now >= p.getCeiling() - AT_PEAK)) {
                RegenProfile t = profile(game, c.getComparedTo());
                double peak = t != null && t.getPeakR() != null ? t.getPeakR() : 1.0;
                c.setSettled(true);
                c.setSettledOn(day);
                c.setLivedUp(now >= peak - LIVED_TOLERANCE);
                continue;
            }
            Voice v = voiceOf(game, c, club, root, clubsById);
            double minutes = v == null ? 0 : minutes(game, v, p, club, judges, root, clubsById);
            Range r = v == null ? Perception.UNSEEN : perceivedCeiling(root, v, p, minutes);
            boolean stillRates = r.seen() && toR(r.centre()) >= CLAIM_MIN_R;
            if (r.seen()) {
                c.setSize(toR(r.centre()));
                c.setLo(toR(r.lo()));
                c.setHi(toR(r.hi()));
            }
            double conf = c.getConfidence() == null ? START_CONFIDENCE : c.getConfidence();
            if (club == null && stillRates) {
                // RG-18: a boy at school or a lad in no club plays no first-team match: the talk neither grows nor fades
                conf += 0;
            } else if (playedLastWeek(club, p, day) && stillRates) {
                conf += GROW;
            } else {
                conf -= stillRates ? FADE : 2 * FADE;
            }
            conf = Math.round(Math.max(0, Math.min(1, conf)) * 1000) / 1000.0;
            c.setConfidence(conf);
            if (conf >= GROWN_AT && c.getGrownOn() == null) {
                c.setGrownOn(day);
            }
            if (conf <= 0) {
                c.setFadedOn(day);
            }
        }
    }

    /**
     * The voices raise new claims, club by club (the player's and the AI's alike), then the papers. FIX-B14-STALL (D31):
     * every rival club's staff weigh every other club's young men, so a 1965 world of a few hundred clubs asks
     * {@link #consider} millions of times a Monday: the young men of each club, the clubs by id and the claims by man
     * and by voice owner are worked out once ({@link Week}), and each voice's seeded chance is drawn before its
     * perception. Same claims, same order.
     */
    static void raise(SaveGame game, LocalDate day, RandomSource root, List<Club> clubs, Map<Long, ClubJudges> judges) {
        int season = ContractCalendar.seasonOf(day);
        Week week = new Week(game, clubs, season);
        Map<String, Voice> papers = new LinkedHashMap<>();
        Map<Club, List<Player>> youngOf = new java.util.IdentityHashMap<>();
        for (Club club : clubs) {
            youngOf.put(club, young(game, club, day));
        }
        for (Club club : clubs) {
            List<Player> young = youngOf.get(club);
            String country = club.getCountry() != null ? club.getCountry().getDataId() : null;
            papers.computeIfAbsent(country == null ? "world" : country, Hype::paper);
            if (young.isEmpty()) {
                continue;
            }
            for (Voice v : staff(game, club, HypeClaim.BY_OWN, root)) {
                for (Player p : young) {
                    consider(game, day, season, root, v, p, club, judges, week);
                }
            }
            Voice talk = talk(club);
            for (Player p : young) {
                consider(game, day, season, root, talk, p, club, judges, week);
            }
        }
        // rivals: another club's staff about young men they have seen
        for (Club rival : clubs) {
            List<Voice> voices = staff(game, rival, HypeClaim.BY_RIVAL, root);
            if (voices.isEmpty()) {
                continue;
            }
            for (Club club : clubs) {
                if (club == rival) {
                    continue;
                }
                for (Player p : youngOf.get(club)) {
                    for (Voice v : voices) {
                        consider(game, day, season, root, v, p, club, judges, week);
                    }
                }
            }
        }
        for (Club club : clubs) {
            String country = club.getCountry() != null ? club.getCountry().getDataId() : "world";
            Voice paper = papers.get(country);
            for (Player p : youngOf.get(club)) {
                consider(game, day, season, root, paper, p, club, judges, week);
            }
        }
        raiseAboutBoys(game, day, season, root, clubs, papers, judges, week);
    }

    /**
     * RG-18: the paper of a boy's country may hear of him at school, as of any young man (one {@link #consider}, the
     * same caps, chance, perception and likeness; the paper sees {@link #BOY_MINUTES} of him). Only boys of a country
     * with a club of a Full or Quick league are talked about (the Squads rule, {@link #levelAllows}). One look-up per
     * club for the countries, then one pass over the boys: O(clubs + boys), never clubs squared times boys.
     */
    static void raiseAboutBoys(SaveGame game, LocalDate day, int season, RandomSource root, List<Club> clubs,
            Map<String, Voice> papers, Map<Long, ClubJudges> judges, Week week) {
        if (game.getBoys().isEmpty()) {
            return;
        }
        java.util.Set<String> speaking = new java.util.HashSet<>();
        for (Club club : clubs) {
            if (speaksAbout(game, club)) {
                speaking.add(club.getCountry() != null ? club.getCountry().getDataId() : "world");
            }
        }
        for (Boy b : game.getBoys()) {
            if (b == null || b.getPlayer() == null || b.getPlayer().getId() == null
                    || b.getPlayer().getCeiling() == null) {
                continue;
            }
            String country = b.getHomeCountry() != null ? b.getHomeCountry() : "world";
            Voice paper = speaking.contains(country) ? papers.get(country) : null;
            if (paper != null) {
                consider(game, day, season, root, paper, b.getPlayer(), null, judges, week);
            }
        }
    }

    /**
     * FIX-B14-STALL: one Monday's look-ups for {@link #raise}: the clubs by id, and this season's claims by man and by
     * (kind, owner), kept current as claims are raised; {@link Week#roomFor} is {@link Hype#roomFor} over them.
     */
    static final class Week {
        final Map<Long, Club> clubsById = new HashMap<>();
        private final Map<Long, List<HypeClaim>> bySubject = new HashMap<>();
        private final Map<String, Integer> byOwner = new HashMap<>();
        private final int season;

        Week(SaveGame game, List<Club> clubs, int season) {
            this.season = season;
            for (Club c : clubs) {
                if (c != null && c.getId() != null) {
                    clubsById.putIfAbsent(c.getId(), c);
                }
            }
            for (HypeClaim c : game.getHypeClaims()) {
                add(c);
            }
        }

        void add(HypeClaim c) {
            if (c.getSubject() != null) {
                bySubject.computeIfAbsent(c.getSubject(), k -> new ArrayList<>()).add(c);
            }
            if (Integer.valueOf(season).equals(c.getSeason()) && c.getByKind() != null) {
                byOwner.merge(ownerKey(c.getByKind(), c.getBy(), c.getClubId()), 1, Integer::sum);
            }
        }

        /** the rule of {@link Hype#roomFor(SaveGame, Voice, Player, int)} */
        boolean roomFor(Voice v, Player p) {
            int live = 0;
            for (HypeClaim c : bySubject.getOrDefault(p.getId(), List.of())) {
                if (c.live()) {
                    live++;
                }
                if (v.key().equals(c.getBy()) && (c.live() || Integer.valueOf(season).equals(c.getSeason()))) {
                    return false; // never two from one voice, nor raised again the season it died
                }
            }
            if (live >= MAX_LIVE) {
                return false;
            }
            return byOwner.getOrDefault(ownerKey(v.kind(), v.key(), v.clubId()), 0) < cap(v.kind());
        }

        /** {@link Hype#sameOwner}: the paper by its key, any other voice by its club */
        private static String ownerKey(String kind, String by, Long clubId) {
            return HypeClaim.BY_PRESS.equals(kind) ? kind + "|p|" + by : kind + "|c|" + clubId;
        }
    }

    /**
     * One voice, one man: raise "the next X" when every rule allows it. FIX-B14-STALL: the cheap tests first (the
     * caps, then the voice's seeded chance), the perception after; every draw is its own named fork, so the order
     * changes no claim.
     */
    static HypeClaim consider(SaveGame game, LocalDate day, int season, RandomSource root, Voice v, Player p, Club club,
            Map<Long, ClubJudges> judges, Week week) {
        if (v == null || p == null || p.getId() == null || !week.roomFor(v, p)) {
            return null;
        }
        if (root.fork("hype:raise:" + v.key() + ":" + p.getId() + ":" + day).nextDouble() >= CLAIM_CHANCE) {
            return null;
        }
        double minutes = minutes(game, v, p, club, judges, root, week.clubsById);
        Range r = perceivedCeiling(root, v, p, minutes);
        if (!r.seen()) {
            return null;
        }
        double perceivedR = toR(r.centre());
        if (perceivedR < CLAIM_MIN_R) {
            return null;
        }
        RegenProfile t = likeness(game, p, perceivedShape(root, v, p, minutes), perceivedR, season);
        if (t == null) {
            return null;
        }
        HypeClaim c = new HypeClaim();
        c.setSubject(p.getId());
        c.setKind(HypeClaim.NEXT);
        c.setComparedTo(t.getId());
        c.setComparedLabel(t.getLabel());
        c.setBy(v.key());
        c.setByKind(v.kind());
        if (!HypeClaim.BY_PRESS.equals(v.kind()) && !HypeClaim.BY_TALK.equals(v.kind())) {
            c.setByName(v.observer().name());
            c.setByRole(v.observer().role());
        }
        c.setClubId(HypeClaim.BY_PRESS.equals(v.kind()) ? null : v.clubId());
        c.setDate(day);
        c.setSeason(season);
        c.setSize(perceivedR);
        c.setLo(toR(r.lo()));
        c.setHi(toR(r.hi()));
        c.setConfidence(START_CONFIDENCE);
        game.getHypeClaims().add(c);
        return c;
    }

    /** @return true when the caps (REGENS.md §5) leave room for this voice to talk about this man */
    static boolean roomFor(SaveGame game, Voice v, Player p, int season) {
        int live = 0;
        int byVoiceOwner = 0;
        for (HypeClaim c : game.getHypeClaims()) {
            if (p.getId().equals(c.getSubject())) {
                if (c.live()) {
                    live++;
                }
                if (v.key().equals(c.getBy()) && (c.live() || Integer.valueOf(season).equals(c.getSeason()))) {
                    return false; // never two from one voice, nor raised again the season it died
                }
            }
            if (Integer.valueOf(season).equals(c.getSeason()) && v.kind().equals(c.getByKind())
                    && sameOwner(v, c)) {
                byVoiceOwner++;
            }
        }
        if (live >= MAX_LIVE) {
            return false;
        }
        return byVoiceOwner < cap(v.kind());
    }

    private static boolean sameOwner(Voice v, HypeClaim c) {
        if (HypeClaim.BY_PRESS.equals(v.kind())) {
            return v.key().equals(c.getBy());
        }
        return v.clubId() != null && v.clubId().equals(c.getClubId());
    }

    static int cap(String kind) {
        switch (kind) {
        case HypeClaim.BY_OWN:
            return CAP_OWN;
        case HypeClaim.BY_RIVAL:
            return CAP_RIVAL;
        case HypeClaim.BY_PRESS:
            return CAP_PRESS;
        default:
            return CAP_TALK;
        }
    }

    /** @return the minutes the voice has seen of the man: staff through ClubJudges, the paper and town by his matches */
    static double minutes(SaveGame game, Voice v, Player p, Club club, Map<Long, ClubJudges> judges, RandomSource root) {
        return minutes(game, v, p, club, judges, root, null);
    }

    /** the same, the voice's club found in {@code clubsById} when given (FIX-B14-STALL), else among the game's */
    static double minutes(SaveGame game, Voice v, Player p, Club club, Map<Long, ClubJudges> judges, RandomSource root,
            Map<Long, Club> clubsById) {
        if (HypeClaim.BY_PRESS.equals(v.kind()) && club == null) {
            return BOY_MINUTES; // RG-18: a boy at school, or a lad in no club: the paper hears of him by report
        }
        if (HypeClaim.BY_PRESS.equals(v.kind()) || HypeClaim.BY_TALK.equals(v.kind())) {
            int n = Math.min(MATCHES_COUNTED, appearances(club, p));
            return n * (HypeClaim.BY_PRESS.equals(v.kind()) ? PRESS_MINUTES_PER_MATCH : TALK_MINUTES_PER_MATCH);
        }
        Club owner = clubsById != null ? (v.clubId() == null ? null : clubsById.get(v.clubId()))
                : clubById(game, v.clubId());
        if (owner == null) {
            return 0;
        }
        ClubJudges j = judges.computeIfAbsent(owner.getId(), id -> ClubJudges.of(game, owner, root));
        return j.minutes(v.observer(), p);
    }

    /**
     * D31: how a club reads a claim: through its own judges when they have seen the man (their best-skilled
     * observer's perceived ceiling, R scale range as a Perception range on the attribute scale), else the claim as
     * said. The player's screens and the AI's interest (RG-10) read the same call.
     */
    public static Range reading(SaveGame game, Club club, HypeClaim c, RandomSource root) {
        Player p = player(game, c.getSubject());
        if (club != null && p != null) {
            Map<Long, ClubJudges> judges = new HashMap<>();
            Club home = clubOfPlayer(game, p);
            Voice best = null;
            double bestMinutes = 0;
            for (Voice v : staff(game, club, HypeClaim.BY_RIVAL, root)) {
                double m = minutes(game, v, p, home, judges, root);
                if (m > 0 && (best == null || skill(v.observer().judgement(), Perception.isKeeper(p))
                        > skill(best.observer().judgement(), Perception.isKeeper(p)))) {
                    best = v;
                    bestMinutes = m;
                }
            }
            if (best != null) {
                Voice own = new Voice(best.observer(), best.kind(), club.getId(), 0.0);
                return perceivedCeiling(root, own, p, bestMinutes);
            }
        }
        if (c.getSize() == null || c.getLo() == null || c.getHi() == null) {
            return Perception.UNSEEN;
        }
        return Perception.seen((float) (KEY_BASE + KEY_SPAN * c.getLo()), (float) (KEY_BASE + KEY_SPAN * c.getHi()),
                (float) (KEY_BASE + KEY_SPAN * c.getSize()));
    }

    /** @return the claims a club can hear: public ones and its own staff's */
    public static List<HypeClaim> heardBy(SaveGame game, Club club) {
        List<HypeClaim> out = new ArrayList<>();
        for (HypeClaim c : game.getHypeClaims()) {
            if (c.isPublic() || (club != null && club.getId() != null && club.getId().equals(c.getClubId()))) {
                out.add(c);
            }
        }
        return out;
    }

    /** @return the live claims about a man */
    public static List<HypeClaim> about(SaveGame game, Long playerId) {
        List<HypeClaim> out = new ArrayList<>();
        for (HypeClaim c : game.getHypeClaims()) {
            if (c.live() && playerId != null && playerId.equals(c.getSubject())) {
                out.add(c);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static Voice voiceOf(SaveGame game, HypeClaim c, Club subjectClub, RandomSource root,
            Map<Long, Club> clubsById) {
        String kind = c.getByKind();
        if (HypeClaim.BY_PRESS.equals(kind)) {
            return paper(c.getBy().substring("paper:".length()));
        }
        Club owner = c.getClubId() == null ? null : clubsById.get(c.getClubId());
        if (owner == null) {
            return null;
        }
        if (HypeClaim.BY_TALK.equals(kind)) {
            return talk(owner);
        }
        for (Voice v : staff(game, owner, kind, root)) {
            if (v.key().equals(c.getBy())) {
                return v;
            }
        }
        return null; // the man who said it has left the club: nobody keeps it up
    }

    static List<Player> young(SaveGame game, Club club, LocalDate day) {
        List<Player> out = new ArrayList<>();
        if (club.getPlayers() == null || !speaksAbout(game, club)) {
            return out;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && p.getPerson() != null && p.getPerson().getBirthDate() != null
                    && p.getCeiling() != null) {
                int a = age(p.getPerson(), day);
                if (a >= YOUNGEST && a <= OLDEST) {
                    out.add(p);
                }
            }
        }
        return out;
    }

    static int age(Person person, LocalDate day) {
        if (person.getBirthDate() == null) {
            return 0;
        }
        return (int) ChronoUnit.YEARS.between(person.getBirthDate().toLocalDate(), day);
    }

    /** @return his first-team matches for the club this season (the last {@link #MATCHES_COUNTED} are enough) */
    static int appearances(Club club, Player p) {
        int n = 0;
        if (club == null || club.getPlayedMatches() == null) {
            return 0;
        }
        for (Match m : club.getPlayedMatches()) {
            if (picked(club, m, p)) {
                n++;
            }
        }
        return n;
    }

    static boolean playedLastWeek(Club club, Player p, LocalDate day) {
        if (club == null || club.getPlayedMatches() == null) {
            return false;
        }
        LocalDateTime from = day.minusDays(7).atStartOfDay();
        LocalDateTime to = day.atStartOfDay();
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchDateTime() != null && !m.getMatchDateTime().isBefore(from)
                    && m.getMatchDateTime().isBefore(to) && picked(club, m, p)) {
                return true;
            }
        }
        return false;
    }

    private static boolean picked(Club club, Match m, Player p) {
        if (m == null || club.getId() == null || !Boolean.TRUE.equals(m.getIsPlayed())) {
            return false;
        }
        TeamSheet sheet = club.getId().equals(m.getHomeClubId()) ? m.getHomeSheet()
                : club.getId().equals(m.getAwayClubId()) ? m.getAwaySheet() : null;
        return sheet != null && sheet.selectedIds().contains(p.getId());
    }

    static RegenProfile profile(SaveGame game, String id) {
        if (game.getRegenProfiles() == null || id == null) {
            return null;
        }
        for (RegenProfile r : game.getRegenProfiles()) {
            if (id.equals(r.getId())) {
                return r;
            }
        }
        return null;
    }

    /** FIX-B14-STALL: the game's clubs by id (the first of each id in id order, as {@link #clubById} finds it) */
    static Map<Long, Club> clubsById(SaveGame game) {
        Map<Long, Club> out = new HashMap<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getId() != null) {
                out.putIfAbsent(c.getId(), c);
            }
        }
        return out;
    }

    private static Club clubById(SaveGame game, Long id) {
        if (id == null) {
            return null;
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (id.equals(c.getId())) {
                return c;
            }
        }
        return null;
    }

    private static Player player(SaveGame game, Long id) {
        if (id != null) {
            for (Boy b : game.getBoys()) {
                if (b != null && b.getPlayer() != null && id.equals(b.getPlayer().getId())) {
                    return b.getPlayer();
                }
            }
            Player lad = Shortlists.men(game).get(id);
            if (lad != null) {
                return lad;
            }
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            for (Player p : club.getPlayers()) {
                if (p != null && id != null && id.equals(p.getId())) {
                    return p;
                }
            }
        }
        return null;
    }

    private static Club clubOfPlayer(SaveGame game, Player p) {
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers().contains(p)) {
                return club;
            }
        }
        return null;
    }

    private static String camel(String snake) {
        StringBuilder b = new StringBuilder();
        boolean up = false;
        for (char ch : snake.toCharArray()) {
            if (ch == '_') {
                up = true;
            } else {
                b.append(up ? Character.toUpperCase(ch) : ch);
                up = false;
            }
        }
        return b.toString();
    }
}
