package com.rndmodgames.futtoboru.engine.inbox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegateRecord;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.UnrestRequest;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.fans.SupportersPetitions;
import com.rndmodgames.futtoboru.engine.morale.UnrestRequests;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;

/**
 * DEL-01d (docs/design/INBOX_DELEGATION.md §10 item 10, "trust drift"): the secretary learns how good a delegate's
 * judgement is by what came of his answers. Each delegated letter is judged once, from facts the game already keeps,
 * when the outcome is plain:
 * <ul>
 * <li><b>Recruitment</b>: a man he took who signed and held a place (a regular), or who was released or never got a
 * game within the season;</li>
 * <li><b>Discipline</b>: the man offended again, or kept clean for a while;</li>
 * <li><b>Supporters' petitions</b>: their mood rose or fell after his answer;</li>
 * <li><b>A man's unrest</b>: mended or refused, the man stayed or left;</li>
 * <li><b>Trainer applicants</b>: the trainer he engaged and the eleven's results under him.</li>
 * </ul>
 * Friendlies and declined applicants leave nothing to judge. Each outcome joins the delegate's record for that kind
 * ({@link DelegateRecord}, newest kept); good outcomes narrow the secretary's view of his judging stars for it, poor
 * ones widen it and shift it down ({@link #drift}), and the Desk row says why in one line ({@link #why}). Every club's
 * delegated letters are judged (D31); only the player's desk shows it. All numbers are {@code placeholder} (D30).
 */
public final class DelegateTrust {

    // outcome codes (the bundle keys desk_trust_one_<code> / desk_trust_run_<code>)
    public static final String HELD = "held";
    public static final String DROPPED = "dropped";
    public static final String REFORMED = "reformed";
    public static final String REPEAT = "repeat";
    public static final String CALMED = "calmed";
    public static final String ANGERED = "angered";
    public static final String STAYED = "stayed";
    public static final String LEFT = "left";
    public static final String WON = "won";
    public static final String LOST = "lost";
    /** judged, but nothing to learn from (declined, out of time with no sign) */
    public static final String NONE = "none";

    static final Set<String> GOOD = Set.of(HELD, REFORMED, CALMED, STAYED, WON);
    static final Set<String> POOR = Set.of(DROPPED, REPEAT, ANGERED, LEFT, LOST);

    // placeholders (D30)
    /** outcomes kept per delegate and kind: about a season's worth of letters */
    static final int RECENT = 6;
    /** attribute points the view narrows per good outcome kept */
    static final float NARROW = 0.5f;
    /** attribute points the view widens per poor outcome kept */
    static final float WIDEN = 0.75f;
    /** attribute points the view shifts down per poor outcome kept beyond the good ones */
    static final float SHIFT = 0.5f;
    static final float MIN_HALF = 1f;
    static final float MAX_WIDEN = 3f;
    static final float MAX_SHIFT = 2f;
    /** appearances since his letter that make a man a regular */
    static final int REGULAR_APPS = 4;
    /** a man who signed but never held a place after this many days was a poor pick; nothing judged after it */
    static final int SEASON_DAYS = 240;
    /** a man kept clean this many days after the answer: it worked */
    static final int DISCIPLINE_DAYS = 60;
    /** the supporters' mood is read this many days after the answer */
    static final int PETITION_DAYS = 28;
    /** a man still at the club this many days after his unrest was answered stayed */
    static final int UNREST_DAYS = 90;
    /** matches under an engaged trainer before his results are read, and the share of points that is good */
    static final int TRAINER_MATCHES = 8;
    static final double TRAINER_GOOD = 0.5;

    private DelegateTrust() {
    }

    /** The drift of the secretary's view of one delegate for one kind: how much narrower (negative wider), how low. */
    public record Drift(int good, int poor, float halfChange, float shift) {
        public static final Drift NONE = new Drift(0, 0, 0f, 0f);
    }

    // ------------------------------------------------------------------------------------------------ keys

    /** @return the record key of a delegate: {@code p<id>} for a named man, else his office; null for none */
    public static String keyOf(Observer o) {
        if (o == null) {
            return null;
        }
        if (o.key() != null && o.key().startsWith("p")) { // as the letter's stamp names him
            try {
                return "p" + Long.valueOf(o.key().substring(1));
            } catch (NumberFormatException e) {
                // not a person's key: his office
            }
        }
        return InboxDelegate.roleOf(o);
    }

    /** @return the record key of the delegate who answered a letter, or null when none did */
    public static String keyOf(Message letter) {
        if (letter == null || !letter.wasDelegated()) {
            return null;
        }
        return letter.getHandledByPersonId() != null ? "p" + letter.getHandledByPersonId() : letter.getHandledByRole();
    }

    // ------------------------------------------------------------------------------------------------ the record

    /** @return the delegate's record for a kind, or null when nothing of his has been judged yet */
    public static DelegateRecord recordOf(SaveGame game, Long clubId, String delegate, String ruleId) {
        if (game == null || clubId == null || delegate == null || ruleId == null) {
            return null;
        }
        for (DelegateRecord r : game.getDelegateRecords()) {
            if (r != null && clubId.equals(r.getClubId()) && delegate.equals(r.getDelegate())
                    && ruleId.equals(r.getRuleId())) {
                return r;
            }
        }
        return null;
    }

    /** @return the newest outcomes of a delegate for a kind, oldest first (empty when none) */
    public static List<String> recent(SaveGame game, Long clubId, Observer man, String ruleId) {
        DelegateRecord r = recordOf(game, clubId, keyOf(man), ruleId);
        return r != null ? r.getRecent() : List.of();
    }

    /** Adds an outcome to the delegate's record for a kind (the oldest falls off past {@link #RECENT}). */
    public static void note(SaveGame game, Long clubId, String delegate, String ruleId, String outcome) {
        if (game == null || clubId == null || delegate == null || ruleId == null || outcome == null
                || NONE.equals(outcome)) {
            return;
        }
        DelegateRecord r = recordOf(game, clubId, delegate, ruleId);
        if (r == null) {
            r = new DelegateRecord(clubId, delegate, ruleId);
            game.getDelegateRecords().add(r);
        }
        r.getRecent().add(outcome);
        while (r.getRecent().size() > RECENT) {
            r.getRecent().remove(0);
        }
    }

    /** @return how the outcomes kept move the secretary's view of the man's judging for that kind */
    public static Drift drift(List<String> recent) {
        if (recent == null || recent.isEmpty()) {
            return Drift.NONE;
        }
        int good = 0;
        int poor = 0;
        for (String o : recent) {
            if (GOOD.contains(o)) {
                good++;
            } else if (POOR.contains(o)) {
                poor++;
            }
        }
        float change = NARROW * good - WIDEN * poor;
        float shift = Math.min(MAX_SHIFT, SHIFT * Math.max(0, poor - good));
        return new Drift(good, poor, change, shift);
    }

    /** @return a half width of the view after the drift, kept inside {@link #MIN_HALF} and the widest allowed */
    public static float half(float base, Drift d) {
        float h = base - (d != null ? d.halfChange() : 0f);
        return Math.max(MIN_HALF, Math.min(base + MAX_WIDEN, h));
    }

    /**
     * @return the Desk row's one-line "why" for the view (a {@link WhyLine} spec): his latest run of one outcome
     *         ("His last three signings all held their places"), else how many of his last answers turned out well,
     *         else his one outcome; null when nothing of his has been judged
     */
    public static String why(List<String> recent) {
        if (recent == null || recent.isEmpty()) {
            return null;
        }
        String last = recent.get(recent.size() - 1);
        int run = 0;
        for (int i = recent.size() - 1; i >= 0 && run < 3 && last.equals(recent.get(i)); i--) {
            run++;
        }
        if (run >= 2) {
            return WhyLine.of("desk_trust_run_" + last, WhyLine.word("desk_trust_n" + run));
        }
        if (recent.size() >= 2) {
            int good = 0;
            for (String o : recent) {
                if (GOOD.contains(o)) {
                    good++;
                }
            }
            return WhyLine.of("desk_trust_mixed", String.valueOf(good), String.valueOf(recent.size()));
        }
        return WhyLine.of("desk_trust_one_" + last);
    }

    // ------------------------------------------------------------------------------------------------ answering

    /** @return the men waiting in a recruitment letter before the delegate answers it (the men his answer settles) */
    static List<Long> offeredMen(SaveGame game, Message letter) {
        List<Long> out = new ArrayList<>();
        if (game == null || letter == null || letter.getId() == null) {
            return out;
        }
        for (ShortlistEntry e : Shortlists.ofLetter(game, letter.getId())) {
            if (ShortlistEntry.OFFERED.equals(e.getStatus()) && e.getPlayer() != null) {
                out.add(e.getPlayer());
            }
        }
        return out;
    }

    /** @return the fact a letter's answer is judged against later, read before the answer lands (or null) */
    static Integer markOf(SaveGame game, Message letter) {
        Club club = SupportersPetitions.ofLetter(game, letter);
        if (club == null) {
            return null;
        }
        return club.getSupporters() != null ? club.getSupporters().getMood()
                : com.rndmodgames.futtoboru.data.SupportersMood.EVEN;
    }

    /**
     * Keeps on the letter what its answer will be judged by: the men his answer settled (recruitment; the undo puts
     * back only these) or the trainer he engaged, and the mark read before the answer.
     */
    static void kept(SaveGame game, Club club, Message letter, InboxDelegate.Choice choice, List<Long> offered,
            Integer mark) {
        String id = ruleIdOf(letter);
        List<Long> men = new ArrayList<>();
        if ("recruitment".equals(id) && offered != null) {
            men.addAll(offered);
        } else if ("trainer-applicants".equals(id) && choice != null
                && InboxDelegate.OPT_ENGAGE.equals(choice.optionId()) && choice.order() != null) {
            for (Long man : choice.order()) {
                Person p = personById(game, man);
                if (p != null && club.getId().equals(p.getCurrentClubId())) {
                    men.add(man);
                    break;
                }
            }
        }
        letter.setHandledMen(men.isEmpty() ? null : men);
        letter.setHandledMark(mark);
        letter.setHandledVerdict(null);
    }

    // ------------------------------------------------------------------------------------------------ the day step

    /**
     * The day step (after the delegates answered the day's letters): each delegated letter not yet judged whose
     * outcome is now plain is judged once, and the outcome joins its delegate's record.
     *
     * @return how many letters were judged
     */
    public static int daily(SaveGame game, LocalDate today) {
        if (game == null || today == null || game.getAllMessages() == null) {
            return 0;
        }
        int judged = 0;
        Club player = game.getCurrentClub();
        for (Message m : new ArrayList<>(game.getAllMessages())) {
            if (m == null || !m.wasDelegated() || m.getHandledVerdict() != null || m.getHandledOn() == null) {
                continue;
            }
            Long owner = InboxDelegate.ownerClubOf(game, m);
            if (owner == null && player != null) {
                owner = player.getId();
            }
            Club club = owner != null ? game.getClubById(owner) : null;
            if (club == null) {
                continue;
            }
            String outcome = judge(game, club, m, today);
            if (outcome == null) {
                continue;
            }
            m.setHandledVerdict(outcome);
            note(game, club.getId(), keyOf(m), ruleIdOf(m), outcome);
            judged++;
            if (!NONE.equals(outcome)) {
                Log.info(Log.ENGINE_GAME, "DelegateTrust", "\"" + m.getTitle() + "\" by the " + keyOf(m)
                        + " turned out " + outcome);
            }
        }
        return judged;
    }

    /**
     * CAREER-04a: the outcome of an answered letter (delegated, or answered by the secretary himself with its
     * {@code handledOn} and {@code handledMen} kept by {@code CraftLearning}), or null while it is not plain yet.
     */
    public static String judgeAnswer(SaveGame game, Club club, Message letter, LocalDate today) {
        if (game == null || club == null || letter == null || letter.getHandledOn() == null || today == null) {
            return null;
        }
        return judge(game, club, letter, today);
    }

    /** @return true for an outcome to learn from (good or poor), false for none or not yet */
    public static boolean telling(String outcome) {
        return outcome != null && (GOOD.contains(outcome) || POOR.contains(outcome));
    }

    /** @return the outcome of a delegated letter's answer, or null while it is not plain yet */
    static String judge(SaveGame game, Club club, Message letter, LocalDate today) {
        LocalDateTime since = letter.getHandledOn();
        long days = ChronoUnit.DAYS.between(since.toLocalDate(), today);
        return switch (ruleIdOf(letter)) {
            case "recruitment" -> recruitment(game, club, letter, since, days);
            case "discipline" -> discipline(game, club, letter, since, days);
            case "supporters-petition" -> petition(club, letter, days);
            case "player-unrest" -> unrest(game, club, letter, days);
            case "trainer-applicants" -> trainer(club, letter, since, days);
            default -> NONE; // friendlies: nothing to learn
        };
    }

    /** the men he took: one held a place (a regular) or one was released / never got a game; the tally decides */
    static String recruitment(SaveGame game, Club club, Message letter, LocalDateTime since, long days) {
        List<Long> men = letter.getHandledMen();
        if (men == null || men.isEmpty()) {
            return NONE;
        }
        int held = 0;
        int dropped = 0;
        for (Long id : men) {
            Player p = playerById(game, club, id);
            Person person = p != null ? p.getPerson() : null;
            if (person == null) {
                continue;
            }
            if (club.getId().equals(person.getCurrentClubId())) {
                int apps = appearances(club, id, since);
                if (apps >= REGULAR_APPS) {
                    held++;
                } else if (days >= SEASON_DAYS) {
                    dropped++; // signed, but never held a place all season
                }
            } else if (club.getId().equals(person.getPreviousClubId())) {
                dropped++; // signed and released within the season
            }
        }
        if (held + dropped == 0) {
            return days >= SEASON_DAYS ? NONE : null;
        }
        return held >= dropped ? HELD : DROPPED;
    }

    /** the man offended again after the answer, or kept clean long enough */
    static String discipline(SaveGame game, Club club, Message letter, LocalDateTime since, long days) {
        DisciplineCase c = DisciplineCases.ofLetter(game, letter);
        if (c == null || c.getPlayerId() == null) {
            return NONE;
        }
        for (DisciplineCase other : game.getDisciplineCases()) {
            if (other != null && other != c && c.getPlayerId().equals(other.getPlayerId())
                    && club.getId().equals(other.getClubId()) && other.getOffenceDate() != null
                    && other.getOffenceDate().isAfter(since)) {
                return REPEAT;
            }
        }
        if (DisciplineCases.playerOf(game, c) == null) {
            return NONE; // he left the club: nothing to read
        }
        return days >= DISCIPLINE_DAYS ? REFORMED : null;
    }

    /** the supporters' mood some weeks after the answer against the mood when he answered */
    static String petition(Club club, Message letter, long days) {
        if (days < PETITION_DAYS) {
            return null;
        }
        Integer before = letter.getHandledMark();
        if (before == null) {
            return NONE;
        }
        int now = club.getSupporters() != null ? club.getSupporters().getMood()
                : com.rndmodgames.futtoboru.data.SupportersMood.EVEN;
        return now > before ? CALMED : now < before ? ANGERED : NONE;
    }

    /** mended or refused: the man stayed or left (a man listed or released was meant to go: nothing to read) */
    static String unrest(SaveGame game, Club club, Message letter, long days) {
        UnrestRequest r = UnrestRequests.ofLetter(game, letter);
        if (r == null || r.getPlayerId() == null || UnrestRequests.Answer.LIST.name().equals(r.getAnswer())
                || UnrestRequests.Answer.RELEASE.name().equals(r.getAnswer())) {
            return NONE;
        }
        if (UnrestRequests.playerOf(game, r) == null) {
            return LEFT;
        }
        return days >= UNREST_DAYS ? STAYED : null;
    }

    /** the eleven's share of the points in the first matches under the trainer he engaged */
    static String trainer(Club club, Message letter, LocalDateTime since, long days) {
        if (letter.getHandledMen() == null || letter.getHandledMen().isEmpty()) {
            return NONE; // he declined them all
        }
        int played = 0;
        int points = 0;
        if (club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null
                        || !m.getMatchDateTime().isAfter(since)
                        || Integer.valueOf(Match.FRIENDLY_MATCH).equals(m.getMatchType())
                        || m.getHomeGoals() == null || m.getAwayGoals() == null) {
                    continue;
                }
                boolean home = club.getId().equals(m.getHomeClubId());
                int own = home ? m.getHomeGoals() : m.getAwayGoals();
                int their = home ? m.getAwayGoals() : m.getHomeGoals();
                points += own > their ? 2 : own == their ? 1 : 0;
                played++;
            }
        }
        if (played < TRAINER_MATCHES) {
            return days >= SEASON_DAYS ? NONE : null;
        }
        return points >= TRAINER_GOOD * 2 * played ? WON : LOST;
    }

    // ------------------------------------------------------------------------------------------------ lookups

    static String ruleIdOf(Message letter) {
        DataRecord rule = DelegationCatalog.ruleFor(letter);
        return rule != null ? DelegationCatalog.idOf(rule) : "";
    }

    /** @return the club's played matches since a day in which the man was on the club's sheet */
    static int appearances(Club club, Long playerId, LocalDateTime since) {
        int n = 0;
        if (club.getPlayedMatches() == null) {
            return 0;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchDateTime() == null || !m.getMatchDateTime().isAfter(since)) {
                continue;
            }
            TeamSheet own = club.getId().equals(m.getHomeClubId()) ? m.getHomeSheet() : m.getAwaySheet();
            if (own != null && own.selectedIds().contains(playerId)) {
                n++;
            }
        }
        return n;
    }

    /** @return the man of a player id: at the club, at any club, free or in the pools; null when he is gone */
    static Player playerById(SaveGame game, Club club, Long id) {
        if (id == null) {
            return null;
        }
        Player p = among(club.getPlayers(), id);
        if (p != null) {
            return p;
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            p = c != null ? among(c.getPlayers(), id) : null;
            if (p != null) {
                return p;
            }
        }
        p = among(game.getFreeAgents(), id);
        if (p != null) {
            return p;
        }
        for (Candidate c : game.getCandidates()) {
            if (c != null && c.getPlayer() != null && id.equals(c.getPlayer().getId())) {
                return c.getPlayer();
            }
        }
        return among(game.getAllPlayers(), id);
    }

    private static Player among(List<Player> players, Long id) {
        if (players == null) {
            return null;
        }
        for (Player p : players) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    private static Person personById(SaveGame game, Long id) {
        if (id == null || game.getAllPersons() == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }
}
