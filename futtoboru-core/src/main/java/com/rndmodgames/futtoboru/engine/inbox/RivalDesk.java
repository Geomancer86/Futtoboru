package com.rndmodgames.futtoboru.engine.inbox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.temporal.Climate;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DEL-RIV (docs/design/INBOX_DELEGATION.md §10 item 9, "rival-club desks"): a rival club's desk as the player's
 * secretary sees it, a scouting surface. For each kind of letter an AI club actually hands on (recruitment, friendly
 * invitations: the others it answers at once), who answers it there (its standing policy, else the data default role,
 * as {@link InboxDelegate#resolvePolicyOrDefault} routes it; the club's secretary when that man is missing), and that
 * man's eye for it in words + stars (D46) through a range that is wider the less the secretary knows the club (meetings
 * on the field, the same recruiting district). Plus what the desk has been doing lately, from the facts the game keeps:
 * the season's registrations and the men its desk put on its list ({@link ShortlistEntry#getListedBy()}).
 *
 * <p>Reads only: no draw, no change. All numbers are {@code placeholder} (D30).
 */
public final class RivalDesk {

    /** the kinds of letter an AI club's desk hands on; the rest (discipline, petitions...) it answers at once */
    static final Set<String> AI_KINDS = Set.of("recruitment", "friendly-invitation");

    // placeholders (D30)
    /** the secretary's view of a rival's man, attribute points either side: a club he knows well, one he does not */
    static final float NEAR_HALF = 3.5f;
    static final float FAR_HALF = 7f;
    /** knowledge points: one per meeting on the field (up to this many), and this many for the same district */
    static final int MEETINGS_CAP = 4;
    static final int SAME_REGION = 2;
    static final int KNOW_MAX = MEETINGS_CAP + SAME_REGION;
    /** knowledge at or above which the secretary knows a club well, or a little */
    static final int KNOW_WELL = 4;
    static final int KNOW_SOME = 2;

    private RivalDesk() {
    }

    /**
     * One kind of letter at a rival's desk.
     *
     * @param ruleId  the delegation rule ({@code recruitment}, {@code friendly-invitation})
     * @param man     who answers it there, null when no one the secretary can name (no secretary on the books)
     * @param role    his office: {@link Observers#TRAINER}, {@link Observers#COMMITTEE} or {@link Observers#SECRETARY}
     * @param eye     his eye for that kind as the player's secretary sees it (NONE when there is no man)
     * @param wordKey the band word of that eye ({@code perceive_band_*})
     */
    public record Row(String ruleId, String categoryKey, Observer man, String role, PerceptionStars.Rating eye,
            String wordKey) {
    }

    /**
     * A rival's desk.
     *
     * @param knowledge how well the player's secretary knows the club, 0..{@link #KNOW_MAX}
     * @param recent    what the desk did lately, {@link WhyLine} specs (never empty)
     */
    public record View(int knowledge, String knowledgeKey, List<Row> rows, List<String> recent) {
    }

    /** @return the desk of {@code club} as the player's secretary sees it; an empty view for a null club */
    public static View of(SaveGame game, Club club, RandomSource root) {
        List<Row> rows = new ArrayList<>();
        if (game == null || club == null || club.getId() == null) {
            return new View(0, knowledgeKey(0), rows, new ArrayList<>());
        }
        int known = knowledge(game, club);
        List<Observer> observers = Observers.of(game, club, root);
        for (DataRecord rule : DelegationCatalog.rules()) {
            String id = DelegationCatalog.idOf(rule);
            if (!AI_KINDS.contains(id) || !Boolean.TRUE.equals(rule.bool("delegable", false))) {
                continue;
            }
            Observer man = deskMan(game, club, rule, observers);
            PerceptionStars.Rating eye = eye(man, id, known);
            rows.add(new Row(id, DeskRows.categoryKey(rule.str("key")), man, man != null ? man.role() : null, eye,
                    Perception.bandKey(range(man, id, known))));
        }
        return new View(known, knowledgeKey(known), rows, recent(game, club));
    }

    // ------------------------------------------------------------------------------------------- who answers

    /**
     * @return the man who answers this kind of letter at {@code club}: its own standing policy, else the data default
     *         role, resolved to a live man of the eligible offices; when the office is empty, the club's secretary
     */
    static Observer deskMan(SaveGame game, Club club, DataRecord rule, List<Observer> observers) {
        String scope = rule.str("scope");
        String key = rule.str("key");
        DelegationPolicy policy = InboxDelegate.policyFor(game, club, scope, key);
        if (policy == null && rule.str("default") != null) {
            policy = new DelegationPolicy(club.getId(), scope, key, rule.str("default"), null, null);
        }
        if (policy != null) {
            List<Observer> eligible = new ArrayList<>();
            for (Observer o : observers) {
                String role = InboxDelegate.roleOf(o);
                if (role != null && rule.strs("eligible").contains(role)) {
                    eligible.add(o);
                }
            }
            Observer man = DeskRows.resolve(policy, eligible);
            if (man != null) {
                return man;
            }
        }
        for (Observer o : observers) {
            if (Observers.SECRETARY.equals(o.role())) {
                return o; // nobody to hand it to: the club's secretary answers it himself
            }
        }
        return null;
    }

    /**
     * DEL-RIV: the record key of the man who answers an AI club's recruitment letters now (stamped on the men its desk
     * lists, {@link ShortlistEntry#setListedBy}), or null when it cannot be told. Draws nothing.
     */
    public static String recruiterKey(SaveGame game, Club club) {
        if (game == null || club == null || club.getId() == null) {
            return null;
        }
        for (DataRecord rule : DelegationCatalog.rules()) {
            if ("recruitment".equals(DelegationCatalog.idOf(rule))) {
                return keyOf(deskMan(game, club, rule, Observers.of(game, club, null)));
            }
        }
        return null;
    }

    /** @return the record key {@link #recruiterKey} would stamp for this man */
    static String keyOf(Observer man) {
        if (man == null) {
            return null;
        }
        return Observers.SECRETARY.equals(man.role()) ? Observers.SECRETARY : DelegateTrust.keyOf(man);
    }

    // ------------------------------------------------------------------------------------------- his eye

    /**
     * @return how well the player's secretary knows {@code club}, 0..{@link #KNOW_MAX}: a point per league or cup
     *         meeting of the two clubs (up to {@link #MEETINGS_CAP}), {@link #SAME_REGION} for the same recruiting
     *         district. The player's own club is known through and through.
     */
    public static int knowledge(SaveGame game, Club club) {
        Club mine = game != null ? game.getCurrentClub() : null;
        if (club == null || mine == null || mine.getId() == null) {
            return 0;
        }
        if (mine.getId().equals(club.getId())) {
            return KNOW_MAX;
        }
        int meetings = 0;
        if (club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m != null && (mine.getId().equals(m.getHomeClubId()) || mine.getId().equals(m.getAwayClubId()))
                        && Boolean.TRUE.equals(m.getIsPlayed())) {
                    meetings++;
                }
            }
        }
        int k = Math.min(MEETINGS_CAP, meetings);
        PoolRegion theirs = region(club);
        PoolRegion ours = region(mine);
        if (theirs != null && ours != null && theirs.dataId().equals(ours.dataId())) {
            k += SAME_REGION;
        }
        return Math.min(KNOW_MAX, k);
    }

    private static PoolRegion region(Club club) {
        try {
            return CandidatePools.regionOf(club);
        } catch (RuntimeException e) {
            return null; // no recruitment data loaded (a bare test)
        }
    }

    /** @return the bundle key of how well the secretary knows a club */
    static String knowledgeKey(int knowledge) {
        return knowledge >= KNOW_WELL ? "club_desk_known_well"
                : knowledge >= KNOW_SOME ? "club_desk_known_some" : "club_desk_known_little";
    }

    /** @return the half width of the secretary's view of a rival's man at this knowledge (narrower = known better) */
    static float half(int knowledge) {
        int k = Math.max(0, Math.min(KNOW_MAX, knowledge));
        return FAR_HALF - (FAR_HALF - NEAR_HALF) * k / KNOW_MAX;
    }

    /** @return a rival man's eye for one kind of letter as the secretary sees it, in stars; NONE for no man */
    public static PerceptionStars.Rating eye(Observer man, String ruleId, int knowledge) {
        Perception.Range r = range(man, ruleId, knowledge);
        return r.seen() ? PerceptionStars.of(r) : PerceptionStars.NONE;
    }

    /** the range behind {@link #eye}: the eye that kind's scorer reads (as {@link DeskRows#judging}), the width ours */
    static Perception.Range range(Observer man, String ruleId, int knowledge) {
        StaffJudgement j = man != null ? man.judgement() : null;
        if (j == null) {
            return Perception.UNSEEN;
        }
        float centre = switch (ruleId == null ? "" : ruleId) {
            case "friendly-invitation" -> j.getMental();
            case "trainer-applicants" -> j.getPhysical();
            default -> (j.getPhysical() + j.getTechnical() + j.getMental() + j.getKeeper()) / 4f;
        };
        float half = half(knowledge);
        float lo = Math.max(Perception.MIN, centre - half);
        float hi = Math.min(Perception.MAX, centre + half);
        return Perception.seen(lo, hi, centre);
    }

    // ------------------------------------------------------------------------------------------- lately

    /** @return the first day of the quarter {@code day} falls in (Dec-Feb, Mar-May...; ARG-PLAY-2b: {@link Climate}) */
    static LocalDate quarterStart(LocalDate day) {
        return Climate.quarterStart(day);
    }

    /** @return the season word of a quarter's start month in England ({@code winter}, {@code spring}...) */
    static String seasonOf(LocalDate start) {
        return seasonOf(start, null);
    }

    /**
     * ARG-PLAY-2b: the season word of a quarter's start month in the club's country (December-February is the
     * summer in Argentina)
     */
    static String seasonOf(LocalDate start, String countryDataId) {
        return Climate.seasonWord(start, countryDataId);
    }

    /**
     * @return what the desk did lately, as {@link WhyLine} specs: the men it signed this quarter (else last quarter),
     *         by line and district when they share one ("Signed two half-backs from Lancashire this winter."), and how
     *         many men its desk's man has put on the list this quarter; "nothing heard" when there is neither
     */
    public static List<String> recent(SaveGame game, Club club) {
        List<String> out = new ArrayList<>();
        LocalDateTime now = game != null ? game.getGameDate() : null;
        if (now == null || club == null || club.getId() == null) {
            return out;
        }
        LocalDate today = now.toLocalDate();
        LocalDate start = quarterStart(today);
        String signed = signedLine(game, club, start, today.plusDays(1), "this");
        if (signed == null) {
            LocalDate before = start.minusMonths(3);
            signed = signedLine(game, club, before, start, "last");
        }
        if (signed != null) {
            out.add(signed);
        }
        String listed = listedLine(game, club, start, now);
        if (listed != null) {
            out.add(listed);
        }
        if (out.isEmpty()) {
            out.add(WhyLine.of("club_desk_recent_none"));
        }
        return out;
    }

    /** the men registered for the club on [from, to), or null when none */
    static String signedLine(SaveGame game, Club club, LocalDate from, LocalDate to, String when) {
        Map<Long, Player> men = new LinkedHashMap<>();
        for (Registration r : game.getRegistrations()) {
            if (r == null || !club.getId().equals(r.getClub()) || r.getSigned() == null || r.getPlayer() == null) {
                continue;
            }
            LocalDate d = r.getSigned().toLocalDate();
            if (d.isBefore(from) || !d.isBefore(to) || men.containsKey(r.getPlayer())) {
                continue;
            }
            men.put(r.getPlayer(), manOf(game, club, r.getPlayer()));
        }
        if (men.isEmpty()) {
            return null;
        }
        // their line, when they share one; their district, when every one known shares one
        Position.Line line = null;
        boolean oneLine = true;
        String region = null;
        boolean oneRegion = true;
        for (Map.Entry<Long, Player> e : men.entrySet()) {
            Player p = e.getValue();
            Position.Line l = p != null && p.getPosition() != null ? p.getPosition().getLine() : null;
            if (l == null || (line != null && line != l)) {
                oneLine = false;
            }
            line = l != null ? l : line;
            ShortlistEntry se = Shortlists.entry(game, club.getId(), e.getKey());
            String reg = se != null ? se.getRegion() : null;
            if (reg == null || (region != null && !region.equals(reg))) {
                oneRegion = false;
            }
            region = reg != null ? reg : region;
        }
        int n = men.size();
        String noun = "club_desk_men_" + (oneLine && line != null ? line.name().toLowerCase() : "any")
                + (n == 1 ? "_one" : "_many");
        String count = n == 1 ? WhyLine.word("club_desk_a") : n <= 12 ? WhyLine.word("report_num_" + n)
                : String.valueOf(n);
        String season = WhyLine.word("club_desk_when_" + when + "_" + seasonOf(from, Climate.countryOf(club)));
        String regionName = oneRegion ? regionName(region) : null;
        return regionName != null
                ? WhyLine.of("club_desk_recent_signed_from", count, WhyLine.word(noun), regionName, season)
                : WhyLine.of("club_desk_recent_signed", count, WhyLine.word(noun), season);
    }

    /** the men the desk's man put on the club's list since {@code from}, or null when none */
    static String listedLine(SaveGame game, Club club, LocalDate from, LocalDateTime now) {
        int n = 0;
        String by = null;
        for (ShortlistEntry e : game.getShortlist()) {
            if (e == null || !club.getId().equals(e.getClub()) || e.getListedBy() == null || e.getSince() == null
                    || e.getSince().toLocalDate().isBefore(from) || e.getSince().isAfter(now)) {
                continue;
            }
            n++;
            by = e.getListedBy();
        }
        if (n == 0) {
            return null;
        }
        String office = by.startsWith("p") ? "club_desk_listed_by_trainer"
                : Observers.SECRETARY.equals(by) ? "club_desk_listed_by_secretary"
                        : "club_desk_listed_by_committee";
        String count = n <= 12 ? WhyLine.word("report_num_" + n) : String.valueOf(n);
        return WhyLine.of(n == 1 ? "club_desk_recent_listed_one" : "club_desk_recent_listed", WhyLine.word(office),
                count);
    }

    private static Player manOf(SaveGame game, Club club, Long id) {
        for (Player p : club.getPlayers()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return Shortlists.man(game, id);
    }

    private static String regionName(String id) {
        if (id == null || DatabaseLoader.getInstance() == null
                || DatabaseLoader.getInstance().getRecruitmentData() == null) {
            return null;
        }
        PoolRegion r = DatabaseLoader.getInstance().getRecruitmentData().getPools().get(id);
        return r != null ? r.name() : null;
    }
}
