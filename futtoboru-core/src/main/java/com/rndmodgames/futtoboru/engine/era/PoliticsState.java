package com.rndmodgames.futtoboru.engine.era;

import java.io.Serializable;
import java.util.Map;
import java.util.TreeMap;

/**
 * ASM-10 (D89, AUTHORITY_POLITICS 11): the authority politics of a world that the presidency needs, kept on the save
 * ({@code game.politics}, save v17). Null in an older save and in a career whose player never stood for a presidency:
 * {@link #of} makes it on the first write. The keys name bodies and offices by their data ids, never by a literal
 * (D80). The ASM-05..09 keys in {@code game.getBlocs()} stay where they are and load as before.
 * <ul>
 * <li>{@code candidacies}: {@code body/office/electionDay} = the platform's need, or {@link #DECLINED}</li>
 * <li>{@code presidencies}: {@code body/office} = the day the player took the chair</li>
 * <li>{@code agenda}: {@code body/office/season/slot} = the question the president put on that meeting</li>
 * <li>{@code motions}: {@code body/office/season/question} = {@code putDay|member votes|AI president's cast|slot}</li>
 * <li>{@code outcomes}: {@code body/office/season/question} = {@code option|yes|no|abstain|caster}</li>
 * <li>{@code casts}: {@code body/office/season/question} = the player-president's casting vote</li>
 * <li>{@code visionAnswers}: {@code body/question} = the player-president's answer (a or b) to the vision questionnaire (ASM-12)</li>
 * <li>{@code visions}: {@code body/player} or {@code body/ai:name} = the stated vision's axes, comma separated (ASM-12)</li>
 * <li>{@code formats}: ASM-17 {@code competition/fromYear} = a passed format row ({@link FormatProposal.Proposal#encode})</li>
 * <li>{@code proposals}: ASM-17 {@code body/competition/fromYear} = {@code passed|failed|day|yes|no|row} (the minutes)</li>
 * <li>{@code sent}: the letters sent once ({@code invite/...}, {@code agenda/...}, {@code casting/...})</li>
 * <li>ASM-15 {@code advisors}: {@code side/body/portfolio} = {@code personId|name|skill|law|ethic|wage|since} (side
 * {@code player} or {@code ai}); {@code advisorPaid}: {@code side/body} = the wages paid so far (null in older saves)</li>
 * <li>ASM-22 {@code temptations}: {@code body/who/yyyy-MM} = {@code kindId|portfolio|offerDay|status|statusDay} (status
 * {@code open}, {@code accepted}, {@code declined} or {@code lapsed}; who {@code player} or {@code ai:name});
 * {@code exposure}: {@code body/who/channel} = the exposure points; {@code exposureDue}: {@code body/who/dueDay/kindId}
 * = {@code acceptDay|channel|exposure} (an accepted favour waiting to return); {@code exposed}: {@code body/who/day/channel}
 * = {@code kindId|late or check|acceptDay} (what came out, the hook of ASM-23); {@code advisorMoods}: {@code side/body/portfolio}
 * = the man's mood (null in older saves)</li>
 * <li>ASM-23 {@code consequences}: {@code body/who/day/ruleId} = {@code kind|untilDay|detail} (what the exposure brought
 * down: a removal, a suspension, a strike, a club's bankruptcy step, a case that ended a career; null in older saves)</li>
 * </ul>
 */
public final class PoliticsState implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the candidacy value of a declined invitation */
    public static final String DECLINED = "-";
    /** ASM-12: the key of the player's stated vision in {@code visions} */
    public static final String PLAYER = "player";
    /** ASM-12: the key prefix of an AI president's vision in {@code visions} */
    public static final String AI_PREFIX = "ai:";

    private TreeMap<String, String> candidacies = new TreeMap<>();
    private TreeMap<String, String> presidencies = new TreeMap<>();
    private TreeMap<String, String> agenda = new TreeMap<>();
    private TreeMap<String, String> motions = new TreeMap<>();
    private TreeMap<String, String> outcomes = new TreeMap<>();
    private TreeMap<String, String> casts = new TreeMap<>();
    private TreeMap<String, String> sent = new TreeMap<>();
    private TreeMap<String, String> advisors = new TreeMap<>();
    private TreeMap<String, String> advisorPaid = new TreeMap<>();
    /** ASM-12: null in a save written before it; read through the accessors */
    private TreeMap<String, String> visionAnswers = new TreeMap<>();
    private TreeMap<String, String> visions = new TreeMap<>();
    /** ASM-14: {@code body/who} = mandate points 0..100; {@code body/who/season/question} = {@code day|delta|axis|decision}; null in an older save */
    private TreeMap<String, String> mandates = new TreeMap<>();
    /** ASM-17: absent in an older save (loads null, the accessors make it) */
    private TreeMap<String, String> formats = new TreeMap<>();
    private TreeMap<String, String> proposals = new TreeMap<>();
    /** ASM-18: {@code body/competition/fromYear} = {@code measure=forecast:before:actual;...} (actual empty until the season is played); null in an older save */
    private TreeMap<String, String> forecasts = new TreeMap<>();
    /** ASM-22: the exposure ledger; null in an older save (the accessors make it) */
    private TreeMap<String, String> temptations = new TreeMap<>();
    private TreeMap<String, String> exposure = new TreeMap<>();
    private TreeMap<String, String> exposureDue = new TreeMap<>();
    private TreeMap<String, String> exposed = new TreeMap<>();
    private TreeMap<String, String> advisorMoods = new TreeMap<>();
    /** ASM-23: what the exposure brought down; null in an older save (the accessor makes it) */
    private TreeMap<String, String> consequences = new TreeMap<>();
    /** ASM-24: the clean tools offered and adopted; null in an older save (the accessor makes it) */
    private TreeMap<String, String> cleanTools = new TreeMap<>();
    /** ASMR-05: what each authority has spent from its own books (clean tools), in engine pence; null in an older save */
    private TreeMap<String, String> authorityBooks = new TreeMap<>();

    /** For the save codec. */
    public PoliticsState() {
    }

    /** @return the game's state, made on first use (never null for a non-null game) */
    public static PoliticsState of(com.rndmodgames.futtoboru.system.SaveGame game) {
        PoliticsState s = game.getPolitics();
        if (s == null) {
            s = new PoliticsState();
            game.setPolitics(s);
        }
        return s;
    }

    /** @return the game's state, or an empty one that is not kept (reads never create it) */
    public static PoliticsState read(com.rndmodgames.futtoboru.system.SaveGame game) {
        PoliticsState s = game == null ? null : game.getPolitics();
        return s == null ? new PoliticsState() : s;
    }

    private static TreeMap<String, String> safe(TreeMap<String, String> m) {
        return m == null ? new TreeMap<>() : m;
    }

    public Map<String, String> candidacies() {
        return candidacies = safe(candidacies);
    }

    public Map<String, String> presidencies() {
        return presidencies = safe(presidencies);
    }

    public Map<String, String> agenda() {
        return agenda = safe(agenda);
    }

    public Map<String, String> motions() {
        return motions = safe(motions);
    }

    public Map<String, String> outcomes() {
        return outcomes = safe(outcomes);
    }

    public Map<String, String> casts() {
        return casts = safe(casts);
    }

    public Map<String, String> sent() {
        return sent = safe(sent);
    }

    /** ASM-15: the advisors hired, {@code side/body/portfolio} = the man as {@link Advisors.Advisor#encode} */
    public Map<String, String> advisors() {
        return advisors = safe(advisors);
    }

    /** ASM-15: the wages paid so far, {@code side/body} = the amount (whole money) */
    public Map<String, String> advisorPaid() {
        return advisorPaid = safe(advisorPaid);
    }

    public Map<String, String> visionAnswers() {
        return visionAnswers = safe(visionAnswers);
    }

    public Map<String, String> visions() {
        return visions = safe(visions);
    }

    public TreeMap<String, String> mandates() {
        return mandates = safe(mandates);
    }

    public Map<String, String> formats() {
        return formats = safe(formats);
    }

    public Map<String, String> forecasts() {
        return forecasts = safe(forecasts);
    }

    public Map<String, String> proposals() {
        return proposals = safe(proposals);
    }

    /** ASM-22: the temptations offered, by body, president and month */
    public TreeMap<String, String> temptations() {
        return temptations = safe(temptations);
    }

    /** ASM-22: the exposure points per body, president and risk channel */
    public TreeMap<String, String> exposure() {
        return exposure = safe(exposure);
    }

    /** ASM-22: the accepted favours waiting to return */
    public TreeMap<String, String> exposureDue() {
        return exposureDue = safe(exposureDue);
    }

    /** ASM-22: what came out (the hook of ASM-23's consequences) */
    public TreeMap<String, String> exposed() {
        return exposed = safe(exposed);
    }

    /** ASM-22: the advisors' moods, {@code side/body/portfolio} = a whole number (0 when absent) */
    public TreeMap<String, String> advisorMoods() {
        return advisorMoods = safe(advisorMoods);
    }

    /** ASM-23: the consequences, {@code body/who/day/ruleId} = {@code kind|untilDay|detail} (until and detail may be empty) */
    public TreeMap<String, String> consequences() {
        return consequences = safe(consequences);
    }

    /** ASM-24: {@code body/who/toolId} = {@code status|offerDay|statusDay|paidDay} (status open, adopted, declined, lapsed) */
    public TreeMap<String, String> cleanTools() {
        return cleanTools = safe(cleanTools);
    }

    /** ASMR-05: body id = engine pence the authority has spent from its own books so far (a number as text) */
    public TreeMap<String, String> authorityBooks() {
        return authorityBooks = safe(authorityBooks);
    }
}
