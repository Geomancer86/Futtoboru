package com.rndmodgames.futtoboru.tables.authority;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;

/**
 * MC-05 (D58 rail 5): the governing bodies as a tree, from the data alone: an authority's parent, country and the
 * competitions whose authority it is. Nothing here names a country or a body; one authority today, any number
 * tomorrow. No UI, so it is tested headless.
 */
public final class AuthorityDirectory {

    /**
     * One row of the tree.
     *
     * @param authority    the body
     * @param depth        0 for a body with no parent (the law-makers), 1 for the bodies under it...
     * @param competitions the competitions it runs, leagues and cups, top level first
     */
    public record Entry(Authority authority, int depth, List<Competition> competitions) {
    }

    private AuthorityDirectory() {
    }

    /**
     * @return every authority once, parents before the bodies under them; the bodies of one parent in country, level and
     *         name order. A body whose parent is not in the list (or a cycle) stands at the top.
     */
    public static List<Entry> hierarchy(List<Authority> authorities, List<Competition> competitions,
            java.time.LocalDate day) {
        return hierarchy(alive(authorities, day), competitions);
    }

    /** FIX-REV3-ARG (REV3-12): the bodies not dissolved before {@code day} (all of them for a null day) */
    public static List<Authority> alive(List<Authority> authorities, java.time.LocalDate day) {
        if (authorities == null || day == null
                || com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance() == null) {
            return authorities;
        }
        List<Authority> out = new ArrayList<>();
        for (Authority a : authorities) {
            java.time.LocalDate end = a == null ? null : com.rndmodgames.futtoboru.system.DatabaseLoader
                    .getInstance().getAuthorityDissolved(a.getDataId());
            if (end == null || day.isBefore(end)) {
                out.add(a);
            }
        }
        return out;
    }

    public static List<Entry> hierarchy(List<Authority> authorities, List<Competition> competitions) {
        List<Entry> out = new ArrayList<>();
        if (authorities == null) {
            return out;
        }
        List<Authority> all = new ArrayList<>();
        for (Authority a : authorities) {
            if (a != null) {
                all.add(a);
            }
        }
        Set<Authority> placed = new HashSet<>();
        List<Authority> roots = new ArrayList<>();
        for (Authority a : all) {
            if (a.getParent() == null || !all.contains(a.getParent())) {
                roots.add(a);
            }
        }
        roots.sort(ORDER);
        for (Authority root : roots) {
            add(out, root, 0, all, competitions, placed);
        }
        // whatever a cycle kept out of the tree still shows
        for (Authority a : all) {
            if (!placed.contains(a)) {
                add(out, a, 0, all, competitions, placed);
            }
        }
        return out;
    }

    private static void add(List<Entry> out, Authority authority, int depth, List<Authority> all,
            List<Competition> competitions, Set<Authority> placed) {
        if (!placed.add(authority)) {
            return;
        }
        out.add(new Entry(authority, depth, runBy(authority, competitions)));
        for (Authority child : childrenOf(authority, all)) {
            add(out, child, depth + 1, all, competitions, placed);
        }
    }

    /** @return the bodies directly under {@code authority}, in country, level and name order */
    public static List<Authority> childrenOf(Authority authority, List<Authority> all) {
        List<Authority> out = new ArrayList<>();
        if (authority != null && all != null) {
            for (Authority a : all) {
                if (a != null && a.getParent() == authority) {
                    out.add(a);
                }
            }
        }
        out.sort(ORDER);
        return out;
    }

    /** @return the competitions {@code authority} runs, by level then name (a competition has the authority's id) */
    public static List<Competition> runBy(Authority authority, List<Competition> competitions) {
        List<Competition> out = new ArrayList<>();
        if (authority != null && authority.getId() != null && competitions != null) {
            for (Competition c : competitions) {
                if (c != null && authority.getId().equals(c.getAuthorityId())) {
                    out.add(c);
                }
            }
        }
        out.sort(Comparator.comparing((Competition c) -> c.getLevel() == null ? Integer.MAX_VALUE : c.getLevel())
                .thenComparing(c -> c.getName() == null ? "" : c.getName()));
        return out;
    }

    /** @return the country's name for sorting and display, "" without a country */
    public static String countryName(Country country) {
        return country == null || country.getCommonName() == null ? "" : country.getCommonName();
    }

    private static final Comparator<Authority> ORDER = Comparator
            .comparing((Authority a) -> countryName(a.getCountry()))
            .thenComparing(a -> a.getLevel() == null ? Integer.MAX_VALUE : a.getLevel())
            .thenComparing(a -> a.getName() == null ? "" : a.getName());
}
