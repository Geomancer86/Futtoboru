package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-18 NAT-FRIENDLIES (D88): the player's national manager offers a friendly or a tour match. The offer must fall
 * inside a dated {@code friendly}/{@code tour} window of his own body, against a side whose body has such a window open
 * that day and which exists on that date, within the window's {@code maxMatches}, and follows the body's
 * {@code friendlyRule} (body-arranges: the body does it, the manager cannot; manager-proposes; committee-approves: more
 * notice). The opponent's body then answers from the side's standing and the distance (placeholder numbers, D30; a
 * pure function of the game seed and the offer). An accepted match joins the fixtures {@link CallUps} calls men up for
 * and {@link InternationalPlay} plays; the AI sides arrange theirs through {@link AiWindows}.
 */
public final class NationalFriendlies {

    /** The answer to an offer. {@code reason} is a language-key suffix ({@code nat18_reason_*}). */
    public record Reply(boolean accepted, String reason, CallUps.Fixture fixture) {
    }

    public static final String R_ACCEPTED = "accepted";
    public static final String R_NO_POST = "no_post";
    public static final String R_BODY_ARRANGES = "body_arranges";
    public static final String R_NO_WINDOW = "no_window";
    public static final String R_NOTICE = "notice";
    public static final String R_NO_SIDE = "no_side";
    public static final String R_THEIR_WINDOW = "their_window";
    public static final String R_BUSY = "busy";
    public static final String R_LIMIT = "limit";
    public static final String R_DECLINED = "declined";
    /** FIX-NATREV-B (NATREV-01): a tour stays in one region; a side may not travel to a match just before its tournament; legs need days between them */
    public static final String R_REGION = "region";
    public static final String R_TOURNAMENT = "tournament";
    public static final String R_TRAVEL = "travel";
    /** NAT-17: the body's budget for the year has no room for the trip */
    public static final String R_BUDGET = "budget";

    public static final String RULE_BODY = "body-arranges";
    public static final String RULE_COMMITTEE = "committee-approves";

    /** Placeholder (D30): extra days of notice a committee needs on top of {@link CallUps#NOTICE_DAYS}. */
    static final int COMMITTEE_EXTRA_DAYS = 14;
    /** Placeholder (D30): the chance of a yes at middling standing, same continent. */
    static final double BASE_ACCEPT = 0.75;
    static final double PER_BAND = 0.08;
    static final double FAR_PENALTY = 0.35;
    static final double HOSTING_BONUS = 0.1;

    private NationalFriendlies() {
    }

    /** The sides the player could offer to on {@code date}: those with a friendly/tour window open and in existence. */
    public static List<String> opponents(SaveGame game, LocalDate date) {
        AwayWindows w = AwayWindows.current();
        String mine = NationalJob.country(game);
        List<String> out = new ArrayList<>();
        if (mine == null || w.national() == null || date == null) {
            return out;
        }
        for (String country : w.windowCountries()) {
            if (!country.equals(mine) && window(w, country, date) != null && exists(country, date)) {
                out.add(country);
            }
        }
        return out;
    }

    /** Days ahead the desk offers to arrange matches for. */
    public static final int HORIZON_DAYS = 120;

    /** The days from {@code today} (with the notice the body's rule asks) the player's body has a window open. */
    public static List<LocalDate> days(SaveGame game, LocalDate today) {
        AwayWindows w = AwayWindows.current();
        String mine = NationalJob.country(game);
        List<LocalDate> out = new ArrayList<>();
        if (mine == null || today == null || w.national() == null) {
            return out;
        }
        for (int i = CallUps.NOTICE_DAYS; i <= HORIZON_DAYS; i++) {
            LocalDate d = today.plusDays(i);
            if (offerable(game, w, mine, d)) {
                out.add(d);
            }
        }
        return out;
    }

    /**
     * NATARG-15: the one rule for "a window is open": the player's body has a window on {@code d}, does not arrange the
     * friendlies itself, and a side exists to offer to. The Arrange card ({@link #days}) and the desk's line share it.
     */
    static boolean offerable(SaveGame game, AwayWindows w, String mine, LocalDate d) {
        NationalData.Window ours = window(w, mine, d);
        NationalData.Posts rule = ours == null ? null : w.national().posts(ours.body(), d);
        return ours != null && (rule == null || !RULE_BODY.equals(rule.friendlyRule())) && !opponents(game, d).isEmpty();
    }

    /** The offer on the loaded data. */
    public static Reply offer(SaveGame game, LocalDate today, LocalDate date, String opponent, boolean home) {
        return offer(game, today, date, opponent, home, AwayWindows.current(), NationalFriendlies::exists,
                NationalFriendlies::continent);
    }

    static Reply offer(SaveGame game, LocalDate today, LocalDate date, String opponent, boolean home, AwayWindows windows,
            BiPredicate<String, LocalDate> exists, Function<String, String> continent) {
        String mine = NationalJob.country(game);
        if (mine == null) {
            return no(R_NO_POST);
        }
        NationalData national = windows.national();
        NationalData.Window ours = national == null ? null : window(windows, mine, date);
        if (ours == null) {
            return no(R_NO_WINDOW);
        }
        NationalData.Posts rule = national.posts(ours.body(), date);
        String friendlyRule = rule == null ? null : rule.friendlyRule();
        if (RULE_BODY.equals(friendlyRule)) {
            return no(R_BODY_ARRANGES);
        }
        int notice = CallUps.NOTICE_DAYS + (RULE_COMMITTEE.equals(friendlyRule) ? COMMITTEE_EXTRA_DAYS : 0);
        if (today == null || date.isBefore(today.plusDays(notice))) {
            return no(R_NOTICE);
        }
        if (opponent == null || opponent.equals(mine) || !exists.test(opponent, date)) {
            return no(R_NO_SIDE);
        }
        NationalData.Window theirs = window(windows, opponent, date);
        if (theirs == null) {
            return no(R_THEIR_WINDOW);
        }
        List<CallUps.Fixture> known = new ArrayList<>(CallUps.current());
        known.addAll(game.getArrangedFriendlies());
        for (CallUps.Fixture f : known) {
            if (f.date().equals(date) && (involves(f, mine) || involves(f, opponent))) {
                return no(R_BUSY);
            }
        }
        boolean tourKind = AiWindows.KIND_TOUR.equals(ours.kind());
        boolean sameRegion = sameRegion(windows, mine, opponent, date);
        if (tourKind && !sameRegion) {
            return no(R_REGION);
        }
        String traveller = tourKind || !home ? mine : opponent;
        NationalData.Window tw = traveller.equals(mine) ? ours : theirs;
        if (AiWindows.frozen(windows, known, traveller, date, tw)) {
            return no(R_TOURNAMENT);
        }
        int gap = sameRegion ? AiWindows.nearGap(tw) : AiWindows.farGap(tw);
        for (String side : new String[] { mine, opponent }) {
            int need = side.equals(traveller) ? gap : AiWindows.nearGap(side.equals(mine) ? ours : theirs);
            for (CallUps.Fixture f : around(game, known, date, gap)) {
                if (involves(f, side) && !f.date().equals(date) && Math.abs(f.date().toEpochDay() - date.toEpochDay()) < need) {
                    return no(R_TRAVEL);
                }
            }
        }
        if (arrangedIn(game, mine, ours) >= Math.max(1, ours.maxMatches())
                || arrangedIn(game, opponent, theirs) >= Math.max(1, theirs.maxMatches())) {
            return no(R_LIMIT);
        }
        boolean far = !String.valueOf(continent.apply(mine)).equals(String.valueOf(continent.apply(opponent)));
        boolean tour = AiWindows.KIND_TOUR.equals(ours.kind());
        NationalData.Posts budget = today == null ? null : national.posts(ours.body(), today);
        CallUps.Fixture planned = new CallUps.Fixture("arr-" + date + "-" + (home ? mine : opponent) + "-v-"
                + (home ? opponent : mine), date, home ? mine : opponent, home ? opponent : mine, "", "");
        double trip = budget == null || (home && !tour) ? 0
                : tour && !far ? budget.travelFar() * NationalBudget.party(mine, planned) / NationalBudget.RATE_PARTY
                        : NationalBudget.tripCost(budget, mine, opponent, planned); // NATARG-17: the cost matchCosts books
        if (trip > 0 && !NationalBudget.canAfford(game, budget, mine, today, trip)) {
            return no(R_BUDGET);
        }
        NationalManagers.Post post = NationalManagers.post(game, mine);
        int band = post == null ? 3 : Math.min(5, Math.max(1, post.confidence() / 20 + 1));
        double p = BASE_ACCEPT + PER_BAND * (band - 3) - (far && !tour ? FAR_PENALTY : 0) + (home ? 0 : HOSTING_BONUS);
        RandomSource r = RandomSource.seeded(game.getSeed() == null ? 0L : game.getSeed())
                .fork("nat-friendly:" + mine + ":" + opponent + ":" + date);
        if (r.nextDouble() >= p) {
            return no(R_DECLINED);
        }
        String h = home ? mine : opponent;
        String a = home ? opponent : mine;
        CallUps.Fixture f = new CallUps.Fixture("arr-" + date + "-" + h + "-v-" + a, date, h, a, CallUps.groundOf(h),
                tour ? AiWindows.KIND_TOUR : AiWindows.KIND_FRIENDLY);
        game.getArrangedFriendlies().add(f);
        NationalBudget.charge(game, budget, mine, today, NationalBudget.TRAVEL, opponent, trip);
        return new Reply(true, R_ACCEPTED, f);
    }

    /** The known fixtures plus the AI's near {@code date}, so a leg keeps its days from both. */
    private static List<CallUps.Fixture> around(SaveGame game, List<CallUps.Fixture> known, LocalDate date, int gap) {
        List<CallUps.Fixture> all = new ArrayList<>(known);
        all.addAll(AiWindows.upcoming(game, date.minusDays(gap), 2 * gap, known));
        return all;
    }

    private static boolean sameRegion(AwayWindows windows, String a, String b, LocalDate day) {
        String ra = windows.region(a, day);
        String rb = windows.region(b, day);
        return ra == null || rb == null || ra.equals(rb);
    }

    private static Reply no(String reason) {
        return new Reply(false, reason, null);
    }

    private static boolean involves(CallUps.Fixture f, String country) {
        return country.equals(f.home()) || country.equals(f.away());
    }

    private static int arrangedIn(SaveGame game, String country, NationalData.Window w) {
        int n = 0;
        for (CallUps.Fixture f : game.getArrangedFriendlies()) {
            if (involves(f, country) && !f.date().isBefore(w.from()) && (w.until() == null || f.date().isBefore(w.until()))) {
                n++;
            }
        }
        return n;
    }

    /** The first friendly/tour window of any body of {@code country} open on {@code day}, or null. */
    static NationalData.Window window(AwayWindows windows, String country, LocalDate day) {
        return windows.friendlyWindow(country, day);
    }

    private static boolean exists(String country, LocalDate day) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country c = db == null ? null : db.getCountryByDataId(country);
        return c == null || c.existsOn(day);
    }

    static String continent(String country) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country c = db == null ? null : db.getCountryByDataId(country);
        return c == null || c.getContinent() == null ? null : c.getContinent().getDataId();
    }
}
