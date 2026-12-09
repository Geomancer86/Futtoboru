package com.rndmodgames.futtoboru.engine.inbox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * DELEG-01 (docs/design/INBOX_DELEGATION.md §5): one chooser, one method, reused for the "Hand to…" picker, the
 * standing policy and (later) the AI path. A delegate does not roll dice: he weighs the same options the player would,
 * scoring each with the <b>same words and 1-5 stars</b> ({@link PerceptionStars}) the player reads everywhere, through
 * <b>his own</b> eyes (his {@link StaffJudgement} shapes the pick and the confidence), and takes the best, ties broken
 * by the stable option id. No new draw, no new hidden number (D46).
 *
 * <p>December slice: two scorers whose star-scorer already exists — <b>Recruitment</b> (a candidate letter's men, via
 * {@link ClubJudges#quality}) and <b>Friendly invitations</b> (the opponent's strength on a star scale). Only the
 * player's delegation is routed here this month; the existing AI paths ({@link FriendlyArranger}, recruitment AI) are
 * left as they are (brief; design §11.5).
 *
 * <p>DEL-01a adds <b>Discipline</b> ({@link DisciplineScorer}: a man's conduct, drink, missed training, weighed with an
 * FA commission pending from DIS-02) and <b>Supporters' petitions</b> ({@link PetitionScorer}), both through the
 * delegate's own eyes ({@link DelegateEyes}) so a poor judge picks worse. AI clubs get no such letters (DIS-01 and the
 * petitions answer an AI club's case at once), so these two run for the player's desk only.
 *
 * <p>DEL-01b adds <b>a man's own unrest</b> ({@link UnrestScorer}, MOR-02 letters: mend / refuse / list / release by
 * his worth as the delegate sees him) and <b>trainer applicants</b> ({@link TrainerApplicantScorer}, TRN-01: engage the
 * best by the delegate's own eye on each man's craft, or decline them all). AI clubs answer both at once without a
 * letter ({@code UnrestRequests.settle}, {@code TrainerHiring.aiChoose}), so these too serve the player's desk.
 */
public final class InboxDelegate {

    /** recruitment options */
    public static final String OPT_ADD = "add";
    public static final String OPT_IGNORE = "ignore";
    /** friendly options */
    public static final String OPT_ACCEPT = "accept";
    public static final String OPT_DECLINE = "decline";

    /** Recruitment: a man whose quality stars reach this (half stars, 2..10) clears the band and is worth adding. */
    static final int ADD_MIN_HALVES = 6; // three stars (placeholder, D30)
    /** Friendly strength cuts: the four cuts between the five strength words (attribute scale; placeholder, D30). */
    static final double[] STRENGTH_CUTS = { 8.5, 10.5, 12.5, 14.5 };
    /** Friendly confidence: the widest and narrowest half-band a delegate's judgement gives (attribute points). */
    static final double WIDEST = 6.0;
    static final double NARROWEST = 0.5;

    /** DEL-01a: discipline options (the three buttons of a discipline letter) */
    public static final String OPT_PARDON = "pardon";
    public static final String OPT_FINE = "fine";
    public static final String OPT_LEAVE_OUT = "leave_out";
    /** DEL-01a: supporters' petition options */
    public static final String OPT_HEAR = "hear";
    public static final String OPT_PROMISE = "promise";
    public static final String OPT_STAND = "stand";
    /** DEL-01b: a man's unrest options (mend = better terms or a promised place, by his complaint) */
    public static final String OPT_MEND = "mend";
    public static final String OPT_REFUSE = "refuse";
    public static final String OPT_LIST = "list";
    public static final String OPT_RELEASE = "release";
    /** DEL-01b: trainer applicants (engage the best of them; or {@link #OPT_DECLINE} them all) */
    public static final String OPT_ENGAGE = "engage";
    /** DELEG-EXT: the committee's answer to a signing proposal (engage the men the club can afford; or hold off) */
    public static final String OPT_SIGN = "sign";
    public static final String OPT_HOLD = "hold";

    private static final List<OptionScorer> SCORERS = List.of(new RecruitmentScorer(), new FriendlyScorer(),
            new DisciplineScorer(), new PetitionScorer(), new UnrestScorer(), new TrainerApplicantScorer(),
            new ContractScorer(), new CouncilScorer(), new DeskAnswerScorer());

    private InboxDelegate() {
    }

    /**
     * A delegate's pick: the option, its rating in words+stars from his view, the bundle key of the chosen option, and
     * (DEL-01a) his one-line reason as a stored spec ({@link WhyLine}), null when the scorer gives none, and (DEL-01b)
     * the men in his order when the answer picks among men (trainer applicants), empty otherwise.
     */
    public record Choice(String optionId, PerceptionStars.Rating score, String whyKey, String why, List<Long> order) {
        public Choice(String optionId, PerceptionStars.Rating score, String whyKey) {
            this(optionId, score, whyKey, null, List.of());
        }

        public Choice(String optionId, PerceptionStars.Rating score, String whyKey, String why) {
            this(optionId, score, whyKey, why, List.of());
        }
    }

    /**
     * DEL-01c: one option the delegate weighed, for the "Why he chose" expander: its words (a {@link WhyLine} spec),
     * its rating in stars from his view ({@link PerceptionStars#NONE} when the option carries no stars) and whether he
     * took it. Stored on the letter language-free ({@link #encode}), so it reads in the language of the day.
     */
    public record Weighed(String spec, PerceptionStars.Rating rating, boolean chosen) {

        /** @return the stored form: {@code chosen~lo~hi~spec} (lo = -1 when the option has no stars) */
        public String encode() {
            boolean seen = rating != null && rating.seen();
            return (chosen ? "1" : "0") + "~" + (seen ? rating.lo() : -1) + "~" + (seen ? rating.hi() : -1) + "~"
                    + (spec == null ? "" : spec);
        }

        /** @return the option of a stored form, or null when it cannot be read */
        public static Weighed decode(String stored) {
            if (stored == null) {
                return null;
            }
            String[] p = stored.split("~", 4);
            if (p.length < 4) {
                return null;
            }
            try {
                int lo = Integer.parseInt(p[1]);
                int hi = Integer.parseInt(p[2]);
                PerceptionStars.Rating r = lo < 0 ? PerceptionStars.NONE : new PerceptionStars.Rating(true, lo, hi);
                return new Weighed(p[3], r, "1".equals(p[0]));
            } catch (NumberFormatException e) {
                return null;
            }
        }

        /** @return the option in words, in the language of the day */
        public String text() {
            return WhyLine.text(spec);
        }
    }

    /** One category's scorer: enumerates the letter's options and rates each from the delegate's view (design §5). */
    interface OptionScorer {
        boolean handles(SaveGame game, Message letter);

        Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root);

        /**
         * Applies the chosen answer by the same engine call the human button makes (design §5 "Applying").
         * {@code messages} delivers the follow-up letter that call writes (null in tests: none is delivered).
         */
        void apply(SaveGame game, Club club, Message letter, Choice choice, RandomSource root,
                MessageManager messages);

        /**
         * DELEG-02: the club this letter belongs to (whose secretary's desk it sits on), so one day step can route
         * every club's letters through the one chooser (D31). The player's club for his inbox; for an AI club's letter,
         * that club. Null when it cannot be told.
         */
        Long ownerClubId(SaveGame game, Message letter);

        /**
         * DEL-01c: every option he weighed for this letter, in the scorer's order, each in words + stars from his view
         * and marked when it is his {@code choice}. Read before the answer is applied (the letter's men and options
         * are still open); draws nothing (the same ranges {@link #choose} reads). Default: his pick alone.
         */
        default List<Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root,
                Choice choice) {
            List<Weighed> out = new ArrayList<>();
            if (choice != null) {
                out.add(new Weighed(WhyLine.of(choice.whyKey()), choice.score(), true));
            }
            return out;
        }
    }

    // ------------------------------------------------------------------------------------------- public API

    /** @return the scorer for this letter, or null when nothing can be delegated */
    static OptionScorer scorerFor(SaveGame game, Message letter) {
        for (OptionScorer s : SCORERS) {
            if (s.handles(game, letter)) {
                return s;
            }
        }
        return null;
    }

    /** @return true when this letter has a registered chooser (so the delegate controls are offered) */
    public static boolean canDelegate(SaveGame game, Message letter) {
        return letter != null && DelegationCatalog.isDelegable(letter) && scorerFor(game, letter) != null;
    }

    /** @return the club whose desk this letter sits on (its scorer decides), or null when it cannot be told */
    public static Long ownerClubOf(SaveGame game, Message letter) {
        OptionScorer s = scorerFor(game, letter);
        return s == null ? null : s.ownerClubId(game, letter);
    }

    /** @return the eligible delegates for this letter (the club's observers whose role the data allows), in order */
    public static List<Observer> eligibleDelegates(SaveGame game, Club club, Message letter, RandomSource root) {
        List<Observer> out = new ArrayList<>();
        List<String> roles = DelegationCatalog.eligibleRoles(letter);
        if (roles.isEmpty()) {
            return out;
        }
        for (Observer o : Observers.of(game, club, root)) {
            String role = roleOf(o);
            if (role != null && roles.contains(role)) {
                out.add(o);
            }
        }
        // MGR-07: the man the club appointed at a step up the ladder answers the desks moved to him
        Observer deskMan = com.rndmodgames.futtoboru.engine.club.Handover.deskMan(game, club);
        if (deskMan != null && roles.contains(roleOf(deskMan))) {
            out.add(deskMan);
        }
        return out;
    }

    /**
     * DEL-01c: every option the delegate would weigh for this letter, in words + stars, his pick marked (the "Why he
     * chose" list before or without answering); empty when it cannot be delegated.
     */
    public static List<Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
        OptionScorer s = scorerFor(game, letter);
        if (s == null || delegate == null || club == null) {
            return new ArrayList<>();
        }
        return s.weigh(game, club, delegate, letter, root, s.choose(game, club, delegate, letter, root));
    }

    /** DEL-01c: the options a delegate weighed on an answered letter, as stored on it (empty when none) */
    public static List<Weighed> weighedOf(Message letter) {
        List<Weighed> out = new ArrayList<>();
        if (letter == null || letter.getHandledWeighed() == null) {
            return out;
        }
        for (String stored : letter.getHandledWeighed()) {
            Weighed w = Weighed.decode(stored);
            if (w != null) {
                out.add(w);
            }
        }
        return out;
    }

    /** @return the delegate's pick for this letter, or null when it cannot be delegated */
    public static Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
        OptionScorer s = scorerFor(game, letter);
        if (s == null || delegate == null || club == null) {
            return null;
        }
        return s.choose(game, club, delegate, letter, root);
    }

    /**
     * "Delegate this one": the delegate chooses, his answer is applied by the same engine call the player's button
     * makes, the letter is stamped (§6.2) and marked read. Immediate, on the UI thread or in the day step.
     *
     * @return his pick, or null when nothing could be done
     */
    public static Choice handleNow(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
        return handleNow(game, club, delegate, letter, root, null);
    }

    /** DEL-01a: as {@link #handleNow(SaveGame, Club, Observer, Message, RandomSource)}, delivering the follow-up. */
    public static Choice handleNow(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root,
            MessageManager messages) {
        OptionScorer s = scorerFor(game, letter);
        if (s == null || delegate == null || club == null) {
            return null;
        }
        Choice c = s.choose(game, club, delegate, letter, root);
        List<Weighed> weighed = s.weigh(game, club, delegate, letter, root, c); // DEL-01c: before the answer lands
        List<Long> offered = DelegateTrust.offeredMen(game, letter); // DEL-01d: the men his answer settles
        Integer mark = DelegateTrust.markOf(game, letter); // DEL-01d: what his answer is judged against later
        s.apply(game, club, letter, c, root, messages);
        stamp(letter, delegate, c);
        DelegateTrust.kept(game, club, letter, c, offered, mark);
        letter.setHandledOn(game.getGameDate());
        List<String> stored = new ArrayList<>();
        for (Weighed w : weighed) {
            stored.add(w.encode());
        }
        letter.setHandledWeighed(stored.isEmpty() ? null : stored);
        letter.setIsRead(true);
        Log.info(Log.ENGINE_GAME, "InboxDelegate", delegate.name() + " (" + delegate.role() + ") answered \""
                + letter.getTitle() + "\": " + c.optionId());
        return c;
    }

    // ------------------------------------------------------------------------------------------- standing policy

    /** @return the most specific enabled policy of {@code club} for this letter (message-type over category), or null */
    public static DelegationPolicy resolvePolicy(SaveGame game, Club club, Message letter) {
        if (game == null || club == null || club.getId() == null || letter == null) {
            return null;
        }
        DelegationPolicy best = null;
        for (DelegationPolicy p : game.getDelegationPolicies()) {
            if (p == null || !p.isEnabled() || !club.getId().equals(p.getClubId()) || !covers(p, letter)) {
                continue;
            }
            if (best == null || p.moreSpecificThan(best)) {
                best = p;
            }
        }
        return best;
    }

    /**
     * DELEG-02 (design §6.3, §8): the policy that governs this letter for {@code club} — its own standing policy, or,
     * for an <b>AI club with none</b>, the data default role from {@code inbox/delegation.json} (so AI clubs run their
     * desks with no player setup, D31). The <b>player</b> gets no default: delegating is his to opt into, so without a
     * standing policy his letter stays in the tray.
     *
     * @return the governing policy (real or the synthesised AI default), or null when the club keeps the letter
     */
    public static DelegationPolicy resolvePolicyOrDefault(SaveGame game, Club club, Message letter) {
        DelegationPolicy explicit = resolvePolicy(game, club, letter);
        if (explicit != null) {
            return explicit;
        }
        if (game == null || club == null || club.getId() == null || !DelegationCatalog.isDelegable(letter)) {
            return null;
        }
        Club player = game.getCurrentClub();
        if (player != null && player.getId() != null && player.getId().equals(club.getId())) {
            return null; // the player opts in by hand; no silent default for his own desk
        }
        String role = DelegationCatalog.defaultRole(letter);
        com.rndmodgames.futtoboru.system.data.DataRecord rule = DelegationCatalog.ruleFor(letter);
        if (role == null || rule == null) {
            return null;
        }
        return new DelegationPolicy(club.getId(), rule.str("scope"), rule.str("key"), role, null, game.getGameDate());
    }

    /** @return true when {@code policy} covers {@code letter} (its message-type, or its category) */
    static boolean covers(DelegationPolicy policy, Message letter) {
        if (DelegationPolicy.SCOPE_MESSAGE_TYPE.equals(policy.getScope())) {
            return policy.getKey() != null && policy.getKey().equals(letter.getMessageType());
        }
        if (DelegationPolicy.SCOPE_CATEGORY.equals(policy.getScope())) {
            if (letter.getCategory() == null || !letter.getCategory().name().equals(policy.getKey())) {
                return false;
            }
            // DEL-01b: a letter with its own message-type rule (the trainer applicants sit in RECRUITMENT) is not
            // swept up by the category's standing policy; it has its own
            com.rndmodgames.futtoboru.system.data.DataRecord rule = DelegationCatalog.ruleFor(letter);
            return rule == null || !DelegationPolicy.SCOPE_MESSAGE_TYPE.equals(rule.str("scope"));
        }
        return false;
    }

    /**
     * @return the live delegate a policy names: the named man if still an eligible observer, else the role's man, else
     *         null (the policy has lapsed; the letter stays in the tray for the player)
     */
    public static Observer resolveDelegate(SaveGame game, Club club, DelegationPolicy policy, Message letter,
            RandomSource root) {
        List<Observer> eligible = eligibleDelegates(game, club, letter, root);
        if (policy.getPersonId() != null) {
            String key = "p" + policy.getPersonId();
            for (Observer o : eligible) {
                if (key.equals(o.key())) {
                    return o;
                }
            }
        }
        return firstOfRole(eligible, policy.getRole());
    }

    /**
     * DELEG-01/DELEG-02 (design §6.3): the day step. Every club's standing policies answer its matching letters
     * awaiting a reply the day they arrive, by the same chooser the "delegate this one" button uses, so a delegated and
     * a hand reply are identical (no new draw). Runs after {@code messages.replyMarks}, over
     * {@link com.rndmodgames.futtoboru.engine.contracts.ContractManager#uniqueClubs} order — the player's club and the
     * AI clubs alike, on the one path (D31). The player answers by his own standing policy; an AI club with none falls
     * back to the data default role ({@link #resolvePolicyOrDefault}). A letter is only ever touched by the club whose
     * desk it belongs to ({@link #ownerClubOf}), so the shared inbox is not cross-answered.
     *
     * @return how many letters were auto-handled
     */
    public static int applyStandingPolicies(SaveGame game, LocalDate today, RandomSource root) {
        return applyStandingPolicies(game, today, root, null);
    }

    /** DEL-01a: the day step with the game's {@link MessageManager}, so a delegated answer's follow-up arrives. */
    public static int applyStandingPolicies(SaveGame game, LocalDate today, RandomSource root,
            MessageManager messages) {
        if (game == null || today == null || game.getAllMessages() == null) {
            return 0;
        }
        Club player = game.getCurrentClub();
        Long playerId = player != null ? player.getId() : null;
        List<Message> letters = new ArrayList<>(game.getAllMessages());
        int handled = 0;
        for (Club club : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            if (club == null || club.getId() == null) {
                continue;
            }
            for (Message m : letters) {
                if (m == null || !ReplyMarks.awaiting(game, m, today) || !canDelegate(game, m)
                        || Boolean.TRUE.equals(m.getDelegationTakenBack())) {
                    continue; // DEL-01c: a letter the secretary took back is his to answer
                }
                Long owner = ownerClubOf(game, m);
                if (owner == null) {
                    owner = playerId; // a letter in the inbox with no readable owner is the player's desk
                }
                if (owner == null || !owner.equals(club.getId())) {
                    continue;
                }
                DelegationPolicy p = resolvePolicyOrDefault(game, club, m);
                if (p == null || DeskPreset.keepsForSecretary(p, m)) {
                    continue; // DESK-PRESET: a preset leaves anything URGENT on the secretary's desk
                }
                Observer d = resolveDelegate(game, club, p, m, root);
                if (d == null) {
                    Log.info(Log.ENGINE_GAME, "InboxDelegate", "policy for \"" + m.getTitle()
                            + "\" has no live delegate; left for the secretary");
                    continue;
                }
                handleNow(game, club, d, m, root, messages);
                m.setHandledByPolicy(Boolean.TRUE); // CAREER-04a: the secretary learns less of a desk he handed over
                handled++;
            }
        }
        if (handled > 0) {
            Log.info(Log.ENGINE_GAME, "InboxDelegate", handled + " letters auto-handled by standing policy");
        }
        return handled;
    }

    // ------------------------------------------------------------------------------------------- policy edits

    /**
     * DELEG-01: sets (or replaces) a standing policy for {@code club} on a scope+key, delegating to {@code delegate}.
     * Stored by role and, when the delegate is a person (the trainer), by his id too, so it follows him or his office.
     */
    public static void setPolicy(SaveGame game, Club club, String scope, String key, Observer delegate,
            LocalDateTime now) {
        if (game == null || club == null || club.getId() == null || scope == null || key == null
                || delegate == null) {
            return;
        }
        clearPolicy(game, club, scope, key);
        Long personId = delegate.key() != null && delegate.key().startsWith("p")
                ? parseLong(delegate.key().substring(1)) : null;
        game.getDelegationPolicies().add(new DelegationPolicy(club.getId(), scope, key, roleOf(delegate), personId,
                now));
    }

    /** DELEG-01: the same, deriving the scope and key from the letter's data rule (§8). */
    public static void setPolicy(SaveGame game, Club club, Message letter, Observer delegate, LocalDateTime now) {
        com.rndmodgames.futtoboru.system.data.DataRecord rule = DelegationCatalog.ruleFor(letter);
        if (rule != null) {
            setPolicy(game, club, rule.str("scope"), rule.str("key"), delegate, now);
        }
    }

    /** DELEG-01: revokes every policy of {@code club} for a scope+key (the category returns to the player). */
    public static void clearPolicy(SaveGame game, Club club, String scope, String key) {
        if (game == null || club == null || club.getId() == null) {
            return;
        }
        game.getDelegationPolicies().removeIf(p -> p != null && club.getId().equals(p.getClubId())
                && scope.equals(p.getScope()) && key.equals(p.getKey()));
    }

    /** @return the enabled policy of {@code club} for a scope+key, or null */
    public static DelegationPolicy policyFor(SaveGame game, Club club, String scope, String key) {
        if (game == null || club == null || club.getId() == null) {
            return null;
        }
        for (DelegationPolicy p : game.getDelegationPolicies()) {
            if (p != null && p.isEnabled() && club.getId().equals(p.getClubId()) && scope.equals(p.getScope())
                    && key.equals(p.getKey())) {
                return p;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------- helpers

    /** @return {@link DelegationPolicy#ROLE_TRAINER}/{@code ROLE_COMMITTEE} for a delegable observer, else null */
    public static String roleOf(Observer o) {
        if (o == null) {
            return null;
        }
        if (Observers.TRAINER.equals(o.role())) {
            return DelegationPolicy.ROLE_TRAINER;
        }
        if (Observers.COMMITTEE.equals(o.role())) {
            return DelegationPolicy.ROLE_COMMITTEE;
        }
        return null; // the secretary is the player; the captain is not an office (design §4)
    }

    private static Observer firstOfRole(List<Observer> eligible, String role) {
        for (Observer o : eligible) {
            if (role != null && role.equals(roleOf(o))) {
                return o;
            }
        }
        return null;
    }

    private static void stamp(Message letter, Observer delegate, Choice choice) {
        Long personId = delegate.key() != null && delegate.key().startsWith("p")
                ? parseLong(delegate.key().substring(1)) : null;
        letter.setHandledByPersonId(personId);
        letter.setHandledByRole(roleOf(delegate));
        letter.setHandledChoiceKey(choice != null ? choice.whyKey() : null);
        letter.setHandledWhy(choice != null ? choice.why() : null);
    }

    private static Long parseLong(String s) {
        try {
            return Long.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** @return the better of two ratings (higher stars; a seen rating beats an unseen one) */
    static PerceptionStars.Rating better(PerceptionStars.Rating a, PerceptionStars.Rating b) {
        if (a == null || !a.seen()) {
            return b;
        }
        if (b == null || !b.seen()) {
            return a;
        }
        return (b.lo() + b.hi()) > (a.lo() + a.hi()) ? b : a;
    }

    /** @return true when a quality rating clears the add band (worth a place on the list) */
    static boolean clears(PerceptionStars.Rating r) {
        return r != null && r.seen() && (r.lo() + r.hi()) / 2.0 >= ADD_MIN_HALVES;
    }

    // ------------------------------------------------------------------------------------------- scorers

    /** Recruitment (design §5): a candidate letter's men — Add to shortlist / Ignore, by the delegate's quality stars. */
    static final class RecruitmentScorer implements OptionScorer {
        @Override
        public boolean handles(SaveGame game, Message letter) {
            if (game == null || letter == null || letter.getId() == null
                    || letter.getCategory() != com.rndmodgames.futtoboru.data.MessageCategory.RECRUITMENT) {
                return false;
            }
            for (ShortlistEntry e : Shortlists.ofLetter(game, letter.getId())) {
                if (ShortlistEntry.OFFERED.equals(e.getStatus())) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
            ClubJudges judges = ClubJudges.of(game, club, root);
            PerceptionStars.Rating best = PerceptionStars.NONE;
            boolean anyAdd = false;
            for (ShortlistEntry e : Shortlists.ofLetter(game, letter.getId())) {
                if (!ShortlistEntry.OFFERED.equals(e.getStatus())) {
                    continue;
                }
                Player p = Shortlists.man(game, e.getPlayer());
                if (p == null) {
                    continue;
                }
                PerceptionStars.Rating r = PerceptionStars.of(judges.quality(p));
                if (clears(r)) {
                    anyAdd = true;
                }
                best = better(best, r);
            }
            return anyAdd ? new Choice(OPT_ADD, best, "inbox_deleg_choice_add")
                    : new Choice(OPT_IGNORE, best, "inbox_deleg_choice_ignore");
        }

        /** DEL-01c: each man of the letter, his stars as the delegate sees him, and what he did with him */
        @Override
        public List<Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root,
                Choice choice) {
            List<Weighed> out = new ArrayList<>();
            ClubJudges judges = ClubJudges.of(game, club, root);
            for (ShortlistEntry e : Shortlists.ofLetter(game, letter.getId())) {
                if (!ShortlistEntry.OFFERED.equals(e.getStatus())) {
                    continue;
                }
                Player p = Shortlists.man(game, e.getPlayer());
                if (p == null) {
                    continue;
                }
                PerceptionStars.Rating r = PerceptionStars.of(judges.quality(p));
                boolean add = clears(r);
                out.add(new Weighed(WhyLine.of("inbox_deleg_weigh_man",
                        com.rndmodgames.futtoboru.engine.team.TeamSheets.nameOf(p),
                        WhyLine.word(add ? "inbox_deleg_choice_add" : "inbox_deleg_choice_ignore")), r, add));
            }
            return out;
        }

        @Override
        public void apply(SaveGame game, Club club, Message letter, Choice choice, RandomSource root,
                MessageManager messages) {
            ClubJudges judges = ClubJudges.of(game, club, root);
            LocalDateTime now = game.getGameDate();
            for (ShortlistEntry e : Shortlists.ofLetter(game, letter.getId())) {
                if (!ShortlistEntry.OFFERED.equals(e.getStatus())) {
                    continue;
                }
                Player p = Shortlists.man(game, e.getPlayer());
                PerceptionStars.Rating r = p == null ? PerceptionStars.NONE
                        : PerceptionStars.of(judges.quality(p));
                if (clears(r)) {
                    Shortlists.accept(e, now);
                } else {
                    Shortlists.ignore(e);
                }
            }
        }

        @Override
        public Long ownerClubId(SaveGame game, Message letter) {
            if (game == null || letter == null || letter.getId() == null) {
                return null;
            }
            for (ShortlistEntry e : Shortlists.ofLetter(game, letter.getId())) {
                if (e != null && e.getClub() != null) {
                    return e.getClub(); // the club the candidate reached — its desk the letter sits on
                }
            }
            return null;
        }
    }

    /**
     * DELEG-EXT: the committee's answer to a signing proposal (a {@code SIGNING_PROPOSAL} letter, BUG-12): engage the
     * recommended men the club can afford within its means and the era wage cap, hold off when none fit. The men struck
     * are decided by {@link com.rndmodgames.futtoboru.engine.contracts.ContractManager#unaffordable} (no draw); the
     * rating in words + stars is how the delegate rates the men he would bring in (his {@link ClubJudges#quality}).
     * Only the player's club gets such a letter (AI clubs fill their squads at the rollover), so it serves his desk.
     */
    static final class ContractScorer implements OptionScorer {

        @Override
        public boolean handles(SaveGame game, Message letter) {
            if (game == null || letter == null
                    || !com.rndmodgames.futtoboru.engine.contracts.ContractManager.MESSAGE_SIGNING_PROPOSAL
                            .equals(letter.getMessageType())) {
                return false;
            }
            return proposalFor(game, ownerClubId(game, letter)) != null;
        }

        @Override
        public Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
            com.rndmodgames.futtoboru.data.SigningProposal proposal = proposalFor(game, club.getId());
            if (proposal == null) {
                return new Choice(OPT_HOLD, PerceptionStars.NONE, "inbox_deleg_choice_hold");
            }
            java.util.Set<Long> struck = struck(game, club, proposal);
            ClubJudges judges = ClubJudges.of(game, club, root);
            PerceptionStars.Rating best = PerceptionStars.NONE;
            boolean anySign = false;
            for (Long id : proposal.getPlayers()) {
                if (struck.contains(id)) {
                    continue;
                }
                Player p = Shortlists.man(game, id);
                if (p == null) {
                    continue;
                }
                anySign = true;
                best = better(best, PerceptionStars.of(judges.quality(p)));
            }
            return anySign ? new Choice(OPT_SIGN, best, "inbox_deleg_choice_sign")
                    : new Choice(OPT_HOLD, best, "inbox_deleg_choice_hold");
        }

        /** DEL-01c: each recommended man, his stars as the delegate sees him, and whether the club can afford him */
        @Override
        public List<Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root,
                Choice choice) {
            List<Weighed> out = new ArrayList<>();
            com.rndmodgames.futtoboru.data.SigningProposal proposal = proposalFor(game, club.getId());
            if (proposal == null) {
                return out;
            }
            java.util.Set<Long> struck = struck(game, club, proposal);
            ClubJudges judges = ClubJudges.of(game, club, root);
            for (Long id : proposal.getPlayers()) {
                Player p = Shortlists.man(game, id);
                if (p == null) {
                    continue;
                }
                boolean sign = !struck.contains(id);
                out.add(new Weighed(WhyLine.of("inbox_deleg_weigh_man",
                        com.rndmodgames.futtoboru.engine.team.TeamSheets.nameOf(p),
                        WhyLine.word(sign ? "inbox_deleg_choice_sign" : "inbox_deleg_choice_hold")),
                        PerceptionStars.of(judges.quality(p)), sign));
            }
            return out;
        }

        @Override
        public void apply(SaveGame game, Club club, Message letter, Choice choice, RandomSource root,
                MessageManager messages) {
            com.rndmodgames.futtoboru.data.SigningProposal proposal = proposalFor(game, club.getId());
            if (proposal == null) {
                return;
            }
            java.util.Set<Long> struck = OPT_HOLD.equals(choice.optionId())
                    ? new java.util.LinkedHashSet<>(proposal.getPlayers()) // hold off: strike them all
                    : struck(game, club, proposal);
            com.rndmodgames.futtoboru.engine.contracts.ContractManager.signProposed(game, struck, root);
        }

        @Override
        public Long ownerClubId(SaveGame game, Message letter) {
            return letter != null && letter.getActionData() instanceof Number
                    ? ((Number) letter.getActionData()).longValue() : null;
        }

        private static java.util.Set<Long> struck(SaveGame game, Club club,
                com.rndmodgames.futtoboru.data.SigningProposal proposal) {
            LocalDate day = game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
            return com.rndmodgames.futtoboru.engine.contracts.ContractManager.unaffordable(game, club, proposal, day);
        }

        /** @return the pending signing proposal when it belongs to {@code clubId}, else null */
        private static com.rndmodgames.futtoboru.data.SigningProposal proposalFor(SaveGame game, Long clubId) {
            com.rndmodgames.futtoboru.data.SigningProposal p = game != null ? game.getProposedSignings() : null;
            return p != null && clubId != null && clubId.equals(p.getClub()) ? p : null;
        }
    }

    /** Friendly invitation (design §5): Accept / Decline, by the opponent's strength stars vs. calendar room. */
    static final class FriendlyScorer implements OptionScorer {
        @Override
        public boolean handles(SaveGame game, Message letter) {
            return game != null && letter != null
                    && FriendlyArranger.MESSAGE_INVITATION.equals(letter.getMessageType())
                    && letter.getActionData() instanceof Number;
        }

        @Override
        public Choice choose(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root) {
            long matchId = ((Number) letter.getActionData()).longValue();
            Match match = matchOf(game, matchId);
            Club opponent = proposerOf(game, matchId);
            PerceptionStars.Rating strength = opponentStrength(opponent, delegate);
            LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
            boolean open = match != null && match.getMatchDateTime() != null && today != null
                    && match.getMatchDateTime().toLocalDate().isAfter(today);
            boolean room = match != null && !congested(club, match);
            boolean accept = open && room;
            return accept ? new Choice(OPT_ACCEPT, strength, "inbox_deleg_choice_accept")
                    : new Choice(OPT_DECLINE, strength, "inbox_deleg_choice_decline");
        }

        /**
         * DEL-01c: Accept (the opponent's strength as he sees it: what the fixture is worth) and Decline (whether the
         * day is free; no stars: a calendar is not judged)
         */
        @Override
        public List<Weighed> weigh(SaveGame game, Club club, Observer delegate, Message letter, RandomSource root,
                Choice choice) {
            List<Weighed> out = new ArrayList<>();
            long matchId = ((Number) letter.getActionData()).longValue();
            Match match = matchOf(game, matchId);
            boolean accepted = choice != null && OPT_ACCEPT.equals(choice.optionId());
            PerceptionStars.Rating strength = opponentStrength(proposerOf(game, matchId), delegate);
            out.add(new Weighed(WhyLine.of("inbox_deleg_weigh_accept"), strength, accepted));
            boolean busy = match != null && match.getMatchDateTime() != null && congested(club, match);
            out.add(new Weighed(WhyLine.of(busy ? "inbox_deleg_weigh_decline_busy" : "inbox_deleg_weigh_decline_free"),
                    PerceptionStars.NONE, !accepted));
            return out;
        }

        @Override
        public void apply(SaveGame game, Club club, Message letter, Choice choice, RandomSource root,
                MessageManager messages) {
            long matchId = ((Number) letter.getActionData()).longValue();
            // DELEG-02: settle for the invited club itself (the player's or an AI club's), not always the current club
            FriendlyArranger.answerInvitation(game, club, matchId, OPT_ACCEPT.equals(choice.optionId()));
        }

        @Override
        public Long ownerClubId(SaveGame game, Message letter) {
            if (game == null || letter == null || !(letter.getActionData() instanceof Number)) {
                return null;
            }
            long matchId = ((Number) letter.getActionData()).longValue();
            Club proposer = proposerOf(game, matchId);
            Match match = matchOf(game, matchId);
            if (proposer == null || proposer.getId() == null || match == null) {
                return null;
            }
            // the invited club (the desk the letter sits on) is the side of the match that is not the proposer
            if (proposer.getId().equals(match.getHomeClubId())) {
                return match.getAwayClubId();
            }
            if (proposer.getId().equals(match.getAwayClubId())) {
                return match.getHomeClubId();
            }
            return null;
        }

        /** The delegate's view of the opponent's strength: centred on its mean ability, as wide as his judgement. */
        private PerceptionStars.Rating opponentStrength(Club opponent, Observer delegate) {
            if (opponent == null || opponent.getPlayers() == null || opponent.getPlayers().isEmpty()) {
                return PerceptionStars.NONE;
            }
            double sum = 0;
            int n = 0;
            for (Player p : opponent.getPlayers()) {
                if (p != null) {
                    sum += ContractTerms.ability(p); // 0..1
                    n++;
                }
            }
            if (n == 0) {
                return PerceptionStars.NONE;
            }
            float centre = (float) (Perception.MIN + (sum / n) * (Perception.MAX - Perception.MIN));
            int mental = delegate != null && delegate.judgement() != null ? delegate.judgement().getMental()
                    : StaffJudgement.MIN;
            double t = (mental - StaffJudgement.MIN) / (double) (StaffJudgement.MAX - StaffJudgement.MIN);
            float half = (float) (WIDEST + t * (NARROWEST - WIDEST)); // a poor judge: wide; a shrewd one: narrow
            Perception.Range r = Perception.seen(centre - half, centre + half, centre);
            return PerceptionStars.onScale(r, STRENGTH_CUTS);
        }

        private static boolean congested(Club club, Match friendly) {
            LocalDate day = friendly.getMatchDateTime().toLocalDate();
            if (club.getScheduledMatches() == null) {
                return false;
            }
            for (Match m : club.getScheduledMatches()) {
                if (m == null || m == friendly || Boolean.TRUE.equals(m.getIsPlayed())
                        || m.getMatchDateTime() == null) {
                    continue;
                }
                if (m.getMatchDateTime().toLocalDate().equals(day)
                        && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))) {
                    return true;
                }
            }
            return false;
        }

        private static Match matchOf(SaveGame game, long matchId) {
            for (Club c : game.getAllClubs()) {
                if (c == null || c.getProposedMatches() == null) {
                    continue;
                }
                for (Match m : c.getProposedMatches()) {
                    if (m != null && m.getId() != null && m.getId() == matchId) {
                        return m;
                    }
                }
            }
            return null;
        }

        private static Club proposerOf(SaveGame game, long matchId) {
            for (Club c : game.getAllClubs()) {
                if (c == null || c.getProposedMatches() == null) {
                    continue;
                }
                for (Match m : c.getProposedMatches()) {
                    if (m != null && m.getId() != null && m.getId() == matchId) {
                        return c;
                    }
                }
            }
            return null;
        }
    }
}
