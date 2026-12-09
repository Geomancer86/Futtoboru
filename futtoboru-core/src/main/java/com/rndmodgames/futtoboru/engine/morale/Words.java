package com.rndmodgames.futtoboru.engine.morale;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.WordPromise;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MOR-04: a word with a man. The secretary may praise him, warn him, or promise him a place in the eleven for N
 * matches; one word per man per week ({@link #WEEK_DAYS}). Each word moves his spirits once (placeholders, D30:
 * {@link Spirits#shift}); a promise is a line of the minute book ({@link SaveGame#getPromises}) and is settled by
 * {@link #daily}: kept when he is picked (or was unfit) in each of the N matches after it, broken the first time he is
 * fit and left out, which costs spirits and, for the player's club, a letter. AI secretaries speak to their lowest man
 * on Mondays through the same {@link #speak}, and warn a man whose conduct or form is poor (D31, AIP-04). No draws, so no random stream; nothing here reaches a result.
 */
public final class Words {

    public static final String PRAISE = "praise";
    public static final String WARN = "warn";
    public static final String PROMISE = "promise";
    public static final String MSG_BROKEN = "PROMISE_BROKEN";

    /** One word per man per this many days. */
    public static final int WEEK_DAYS = 7;
    /** The matches a promised place runs for when the secretary does not choose. */
    public static final int DEFAULT_MATCHES = 3;

    /** Spirits changes (placeholders, D30). */
    static final double PRAISE_GAIN = 4.0;
    static final double WARN_SHIFT = -2.0;
    static final double PROMISE_GAIN = 5.0;
    static final double KEPT_GAIN = 3.0;
    static final double BROKEN_LOSS = -10.0;
    /** An AI secretary speaks to a man whose spirits are under this. */
    static final double AI_BELOW = 50.0;

    private Words() {
    }

    /** @return the bundle key of why no word can be had with him now, or null when one can */
    public static String whyNot(SaveGame game, Club club, Player man, LocalDateTime now) {
        if (club == null || man == null || man.getId() == null || club.getPlayers() == null
                || !club.getPlayers().contains(man)) {
            return "word_not_ours";
        }
        if (man.getLastWordOn() != null && now != null
                && man.getLastWordOn().plusDays(WEEK_DAYS).isAfter(now)) {
            return "word_too_soon";
        }
        return null;
    }

    /** @return the bundle key of why a place cannot be promised him now (beyond {@link #whyNot}), or null */
    public static String whyNotPromise(SaveGame game, Club club, Player man, LocalDateTime now) {
        String why = whyNot(game, club, man, now);
        if (why != null) {
            return why;
        }
        return openPromise(game, man) != null ? "word_already_promised" : null;
    }

    /** @return his open promise, or null */
    public static WordPromise openPromise(SaveGame game, Player man) {
        for (WordPromise p : game.getPromises()) {
            if (p != null && p.isOpen() && man.getId().equals(p.getPlayerId())) {
                return p;
            }
        }
        return null;
    }

    /** @return the promises of this club, newest first (the minute book) */
    public static List<WordPromise> minuteBook(SaveGame game, Club club) {
        List<WordPromise> out = new ArrayList<>();
        for (WordPromise p : game.getPromises()) {
            if (p != null && club != null && club.getId() != null && club.getId().equals(p.getClubId())) {
                out.add(0, p);
            }
        }
        return out;
    }

    /**
     * The one function every secretary speaks through (player's and AI's, D31).
     *
     * @param kind {@link #PRAISE}, {@link #WARN} or {@link #PROMISE}
     * @return null when the word was spoken, else the bundle key of why not
     */
    public static String speak(SaveGame game, Club club, Player man, String kind, int matches, LocalDateTime now) {
        String why = PROMISE.equals(kind) ? whyNotPromise(game, club, man, now) : whyNot(game, club, man, now);
        if (why != null) {
            return why;
        }
        double delta;
        if (PRAISE.equals(kind)) {
            delta = PRAISE_GAIN;
        } else if (WARN.equals(kind)) {
            delta = WARN_SHIFT;
        } else {
            delta = PROMISE_GAIN;
            WordPromise p = new WordPromise();
            p.setId(nextId(game));
            p.setClubId(club.getId());
            p.setPlayerId(man.getId());
            p.setGivenOn(now);
            p.setMatches(Math.max(1, matches));
            p.setState(WordPromise.OPEN);
            game.getPromises().add(p);
        }
        Spirits.shift(man, delta);
        man.setLastWordOn(now);
        return null;
    }

    private static long nextId(SaveGame game) {
        long max = 0;
        for (WordPromise p : game.getPromises()) {
            if (p != null && p.getId() != null && p.getId() > max) {
                max = p.getId();
            }
        }
        return max + 1;
    }

    /** Every day: settle the open promises of every club. */
    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        if (game == null || today == null) {
            return;
        }
        boolean any = false;
        for (WordPromise p : game.getPromises()) {
            if (p != null && p.isOpen()) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            for (WordPromise p : new ArrayList<>(game.getPromises())) {
                if (p != null && p.isOpen() && club.getId() != null && club.getId().equals(p.getClubId())) {
                    settle(game, club, p, today, messages);
                }
            }
        }
    }

    static void settle(SaveGame game, Club club, WordPromise p, LocalDateTime today, MessageManager messages) {
        Player man = null;
        if (club.getPlayers() != null) {
            for (Player q : club.getPlayers()) {
                if (q != null && q.getId() != null && q.getId().equals(p.getPlayerId())) {
                    man = q;
                    break;
                }
            }
        }
        if (man == null) {
            close(p, WordPromise.VOID, today);
            return;
        }
        List<Match> after = new ArrayList<>();
        if (club.getPlayedMatches() != null && p.getGivenOn() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m != null && m.getMatchDateTime() != null && m.getMatchDateTime().isAfter(p.getGivenOn())) {
                    after.add(m);
                }
            }
        }
        after.sort((a, b) -> a.getMatchDateTime().compareTo(b.getMatchDateTime()));
        int seen = 0;
        for (Match m : after) {
            if (seen >= p.getMatches()) {
                break;
            }
            boolean home = club.getId().equals(m.getHomeClubId());
            TeamSheet sheet = home ? m.getHomeSheet() : m.getAwaySheet();
            if (sheet == null) {
                continue;
            }
            seen++;
            if (sheet.slotOf(man.getId()) < 0) {
                List<Long> out = home ? m.getHomeOutIds() : m.getAwayOutIds();
                boolean fit = out != null ? !out.contains(man.getId()) : Availability.isAvailable(man);
                if (fit) {
                    close(p, WordPromise.BROKEN, today);
                    com.rndmodgames.futtoboru.engine.career.DressingRoom.promise(
                            com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.secretaryOf(game, club), false,
                            today.toLocalDate());
                    Spirits.shift(man, BROKEN_LOSS);
                    if (messages != null && TeamSheets.isManaged(club, game)) {
                        messages.deliverMessage(brokenLetter(man, p, today));
                    }
                    return;
                }
            }
        }
        if (seen >= p.getMatches()) {
            close(p, WordPromise.KEPT, today);
            com.rndmodgames.futtoboru.engine.career.DressingRoom.promise(
                    com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.secretaryOf(game, club), true,
                    today.toLocalDate());
            Spirits.shift(man, KEPT_GAIN);
        }
    }

    private static void close(WordPromise p, String state, LocalDateTime today) {
        p.setState(state);
        p.setClosedOn(today);
    }

    private static Message brokenLetter(Player man, WordPromise p, LocalDateTime today) {
        String name = TeamSheets.nameOf(man);
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_BROKEN);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("word_broken_title", name));
        m.setPlainTextMessage(LanguageModLoader.format("word_broken_text", name, p.getMatches(),
                com.rndmodgames.localization.GameFormat.mediumDate(p.getGivenOn().toLocalDate())));
        m.setMessageTime(today);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /**
     * Mondays: each AI secretary has a word with his lowest man when he is under {@link #AI_BELOW}: a promise of a
     * place when the man is in the standing eleven now, else a word of praise (D31, the same {@link #speak}). Then
     * (AIP-04) a warning to the man {@link #aiWarnTarget} names, through the same {@link #speak}.
     *
     * @return the words spoken
     */
    public static int aiWeekly(SaveGame game, LocalDateTime today) {
        if (game == null || today == null || today.getDayOfWeek() != DayOfWeek.MONDAY) {
            return 0;
        }
        int spoken = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers() == null || TeamSheets.isManaged(club, game)) {
                continue;
            }
            Player low = SpiritsWords.lowest(club.getPlayers());
            if (low == null || Spirits.of(low) >= AI_BELOW) {
                continue;
            }
            boolean picked = TeamSheets.peek(club).slotOf(low.getId()) >= 0;
            if (speak(game, club, low, picked ? PROMISE : PRAISE, DEFAULT_MATCHES, today) == null) {
                spoken++;
            }
        }
        // AIP-04: then a warning to the man whose conduct or form calls for one (a later pass, so the words above
        // and their order stay as they were)
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers() == null || TeamSheets.isManaged(club, game)) {
                continue;
            }
            Player warn = aiWarnTarget(game, club, today);
            if (warn != null && speak(game, club, warn, WARN, DEFAULT_MATCHES, today) == null) {
                spoken++;
            }
        }
        return spoken;
    }

    /** AIP-04: an offence (absence, late at training, drink) this many days back still earns a warning (D30). */
    static final int AI_WARN_CONDUCT_DAYS = 14;
    /** AIP-04: his last rated matches read for form (D30). */
    static final int AI_WARN_FORM_MATCHES = 3;
    /** AIP-04: an average rating under this over those matches is poor form (D30). */
    static final double AI_WARN_FORM_BELOW = 5.5;

    /**
     * AIP-04: the man an AI secretary warns this week, or null. First a man with an offence of this club in the last
     * {@link #AI_WARN_CONDUCT_DAYS} days (discipline: drink; idleness: absence or late at training), the latest
     * offence first; else the man in the poorest form, an average under {@link #AI_WARN_FORM_BELOW} over his last
     * {@link #AI_WARN_FORM_MATCHES} rated matches, when his spirits are not already low ({@link #AI_BELOW}: a low man
     * gets the kind word, not the warning). A man the week's word has already reached is passed over. No draws.
     */
    static Player aiWarnTarget(SaveGame game, Club club, LocalDateTime today) {
        if (club == null || club.getId() == null || club.getPlayers() == null || today == null) {
            return null;
        }
        Player conduct = null;
        LocalDateTime latest = null;
        for (com.rndmodgames.futtoboru.data.DisciplineCase c : game.getDisciplineCases()) {
            if (c == null || c.getOffenceDate() == null || !club.getId().equals(c.getClubId())
                    || c.getOffenceDate().isAfter(today)
                    || c.getOffenceDate().plusDays(AI_WARN_CONDUCT_DAYS).isBefore(today)) {
                continue;
            }
            Player man = memberOf(club, c.getPlayerId());
            if (man == null || whyNot(game, club, man, today) != null) {
                continue;
            }
            if (latest == null || c.getOffenceDate().isAfter(latest)) {
                latest = c.getOffenceDate();
                conduct = man;
            }
        }
        if (conduct != null) {
            return conduct;
        }
        Player worst = null;
        double worstForm = AI_WARN_FORM_BELOW;
        for (Player p : club.getPlayers()) {
            if (p == null || p.getId() == null || Spirits.of(p) < AI_BELOW || whyNot(game, club, p, today) != null) {
                continue;
            }
            double form = recentForm(club, p.getId(), today);
            if (form > 0 && form < worstForm) {
                worstForm = form;
                worst = p;
            }
        }
        return worst;
    }

    /**
     * AIP-04: his average rating over his last {@link #AI_WARN_FORM_MATCHES} rated matches played before {@code today},
     * or 0 when he has fewer than that.
     */
    static double recentForm(Club club, Long playerId, LocalDateTime today) {
        if (club.getPlayedMatches() == null) {
            return 0;
        }
        List<Match> played = new ArrayList<>();
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchDateTime() != null && !m.getMatchDateTime().isAfter(today)) {
                played.add(m);
            }
        }
        played.sort((a, b) -> b.getMatchDateTime().compareTo(a.getMatchDateTime()));
        double sum = 0;
        int n = 0;
        for (Match m : played) {
            boolean home = club.getId().equals(m.getHomeClubId());
            double r = com.rndmodgames.futtoboru.engine.report.MatchRatings.ratingOf(m, home, playerId);
            if (r > 0) {
                sum += r;
                if (++n >= AI_WARN_FORM_MATCHES) {
                    break;
                }
            }
        }
        return n < AI_WARN_FORM_MATCHES ? 0 : sum / n;
    }

    private static Player memberOf(Club club, Long playerId) {
        if (playerId == null) {
            return null;
        }
        for (Player q : club.getPlayers()) {
            if (q != null && playerId.equals(q.getId())) {
                return q;
            }
        }
        return null;
    }

    /** @return days since his last word, or -1 when never (for tests and screens) */
    public static long daysSinceWord(Player man, LocalDateTime now) {
        return man.getLastWordOn() == null ? -1 : ChronoUnit.DAYS.between(man.getLastWordOn(), now);
    }

    /** The placeholder spirits changes by kind, for the confirm text. */
    public static Map<String, Double> effects() {
        return Map.of(PRAISE, PRAISE_GAIN, WARN, WARN_SHIFT, PROMISE, PROMISE_GAIN);
    }
}
