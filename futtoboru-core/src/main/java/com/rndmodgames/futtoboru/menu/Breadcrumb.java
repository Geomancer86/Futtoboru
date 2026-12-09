package com.rndmodgames.futtoboru.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.menu.NavigationHistory.Entry;

/**
 * UX-01: the trail under the top bar: the last few pages of the {@link NavigationHistory} by readable title ("Home >
 * Squad > J. Goodall > Preston North End"). No UI code, so it is tested headless; {@code BreadcrumbBar} draws it.
 */
public final class Breadcrumb {

    /** the most pages shown; older ones fold into a leading "..." that goes one page back past the window */
    public static final int MAX_CRUMBS = 4;

    /**
     * One crumb.
     *
     * @param index   the history index it returns to (for the "..." crumb: the page just before the window)
     * @param label   the readable title
     * @param current true for the page shown now (not clickable)
     * @param folded  true for the leading "..." crumb standing for the older pages
     */
    public record Crumb(int index, String label, boolean current, boolean folded) {
    }

    /** screens whose title is not their menu entry's label: the key of their own word (the subject, when any, wins) */
    static final Map<GameScreenId, String> OWN_TITLE = Map.ofEntries(
            Map.entry(GameScreenId.MATCH_PREVIEW, "crumb_match_preview"),
            Map.entry(GameScreenId.MATCH_RESULT, "crumb_match_result"),
            Map.entry(GameScreenId.PLAYER_DETAIL, "crumb_player"),
            Map.entry(GameScreenId.CLUB_DETAIL, "crumb_club"),
            Map.entry(GameScreenId.LEAGUE_DETAIL, "crumb_league"),
            Map.entry(GameScreenId.CUP_DETAIL, "crumb_cup"),
            Map.entry(GameScreenId.CUP_PLAYOFFS, "crumb_playoffs"),
            Map.entry(GameScreenId.WORLD_CUP, "crumb_world_cup"),
            Map.entry(GameScreenId.NATIONAL_POOL, "crumb_national_pool"),
            Map.entry(GameScreenId.NATIONAL_MATCH, "crumb_national_match"),
            Map.entry(GameScreenId.NATIONAL_HISTORY, "crumb_nat_history"),
            Map.entry(GameScreenId.COUNTRY, "crumb_country"),
            Map.entry(GameScreenId.TACTICS, "crumb_tactics"),
            Map.entry(GameScreenId.SEASON_PAGE, "crumb_season"),
            Map.entry(GameScreenId.RETAINED_LIST, "crumb_retained_list"),
            Map.entry(GameScreenId.ANNUAL_MEETING, "crumb_annual_meeting"),
            Map.entry(GameScreenId.SIGNING_PROPOSAL, "crumb_signing_proposal"),
            Map.entry(GameScreenId.LEAGUE_DRAW, "crumb_draw"),
            Map.entry(GameScreenId.CUP_DRAW, "crumb_draw"),
            Map.entry(GameScreenId.JOB_OFFER, "crumb_job_offers"),
            Map.entry(GameScreenId.NEGOTIATION, "crumb_negotiation"),
            Map.entry(GameScreenId.AUTHORITIES, "crumb_authorities"));

    private Breadcrumb() {
    }

    /** @return the bundle key of the title of {@code screen} when it has no subject (never null) */
    public static String titleKey(GameScreenId screen) {
        String own = OWN_TITLE.get(screen);
        if (own != null) {
            return own;
        }
        GameScreenId entry = MenuEntries.entryScreenFor(screen);
        for (MenuEntries.MenuEntry e : MenuEntries.ALL) {
            if (e.screen() == entry) {
                return e.labelKey();
            }
        }
        return "crumb_page";
    }

    /**
     * @param entries the history, oldest first
     * @param title   the readable title of a page (its subject's name, else its screen's word)
     * @param max     the most crumbs to show, the leading "..." not counted
     * @return the crumbs to draw, oldest first; empty when the history is empty
     */
    public static List<Crumb> crumbs(List<Entry> entries, Function<Entry, String> title, int max) {
        List<Crumb> out = new ArrayList<>();
        if (entries.isEmpty()) {
            return out;
        }
        // QOL2-U6: no two crumbs in a row with one title (a cup page and its bracket, "My Applications" twice): the
        // later page stands for both, so the last crumb is always the page shown
        List<Integer> kept = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            String t = title.apply(entries.get(i));
            if (!kept.isEmpty() && java.util.Objects.equals(titles.get(titles.size() - 1), t)) {
                kept.set(kept.size() - 1, i);
                continue;
            }
            kept.add(i);
            titles.add(t);
        }
        int n = kept.size();
        int from = Math.max(0, n - max);
        if (from > 0) {
            out.add(new Crumb(kept.get(from - 1), "...", false, true));
        }
        for (int i = from; i < n; i++) {
            out.add(new Crumb(kept.get(i), titles.get(i), i == n - 1, false));
        }
        return out;
    }
}
