package com.rndmodgames.futtoboru.engine.tactics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.AiModern;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * TAC66-30 (TACTICS_MODERN.md 10.2, 10.3): the "Play like..." picker of the modern tactics sheet. The famous sides of
 * {@code tactics/modern_identities.json} (the identities the AI already reads) as presets for the player: a list of
 * sides and spans, which of them the game date and the player's country open (dated data, D80: no country or year in
 * this class), and {@link #apply} that sets the side's shape, instructions and roles on a tactic the player then
 * edits as usual. {@link #suit} says in words and stars how well the squad's men suit the side. All placeholders (D30).
 */
public final class PlayLike {

    /** Why an entry can or cannot be picked today. */
    public enum State {
        AVAILABLE, FUTURE, ENDED, OTHER_COUNTRY, NOT_IN_GAME
    }

    /** What the game knows of a club of a row: its name and country data id (null when the club is not in the game). */
    public record ClubInfo(String name, String country) {
    }

    /** One side and span: the club, its years, whether it can be picked and the words that say why. */
    public record Entry(String clubId, String clubName, LocalDate from, LocalDate until, State state,
            AiLeanings.Identity identity, boolean sourced) {

        public boolean available() {
            return state == State.AVAILABLE;
        }

        public String id() {
            return clubId + "@" + from;
        }
    }

    private PlayLike() {
    }

    /**
     * Every side of {@code leanings} with its state on {@code today} for a player in {@code country}: spans of one club
     * that overlap are one entry. Available ones first (by name), then the others (by name).
     *
     * @param club the game's knowledge of a club id (null: not in the game)
     */
    public static List<Entry> entries(AiLeanings leanings, LocalDate today, String country,
            Function<String, ClubInfo> club) {
        return entries(leanings, today, country, club, false);
    }

    /**
     * NAT-IDENT: as above; {@code national} picks the national sides' rows (the player manages a national side) instead
     * of the clubs' (a side's {@link ClubInfo} is its name and country).
     */
    public static List<Entry> entries(AiLeanings leanings, LocalDate today, String country,
            Function<String, ClubInfo> club, boolean national) {
        List<Entry> out = new ArrayList<>();
        for (String id : leanings.clubIds()) {
            if (leanings.isSide(id) != national) {
                continue;
            }
            List<AiLeanings.Row> rows = new ArrayList<>(leanings.rows(id));
            rows.sort(Comparator.comparing(AiLeanings.Row::from));
            LocalDate from = null, until = null;
            boolean anySourced = false;
            List<LocalDate[]> spans = new ArrayList<>();
            List<Boolean> sourced = new ArrayList<>();
            for (AiLeanings.Row r : rows) {
                if (from != null && !r.from().isAfter(until)) {
                    if (r.until().isAfter(until)) {
                        until = r.until();
                    }
                    anySourced |= !"L".equals(r.sourceTag());
                    continue;
                }
                if (from != null) {
                    spans.add(new LocalDate[] { from, until });
                    sourced.add(anySourced);
                }
                from = r.from();
                until = r.until();
                anySourced = !"L".equals(r.sourceTag());
            }
            if (from != null) {
                spans.add(new LocalDate[] { from, until });
                sourced.add(anySourced);
            }
            ClubInfo info = club == null ? null : club.apply(id);
            for (int i = 0; i < spans.size(); i++) {
                LocalDate f = spans.get(i)[0], u = spans.get(i)[1];
                State state;
                if (info == null) {
                    state = State.NOT_IN_GAME;
                } else if (country == null || !country.equals(info.country())) {
                    state = State.OTHER_COUNTRY;
                } else if (today.isBefore(f)) {
                    state = State.FUTURE;
                } else if (today.isAfter(u)) {
                    state = State.ENDED;
                } else {
                    state = State.AVAILABLE;
                }
                out.add(new Entry(id, info != null && info.name() != null ? info.name() : readable(id), f, u, state,
                        state == State.AVAILABLE ? leanings.identity(id, today) : null, sourced.get(i)));
            }
        }
        out.sort(Comparator.comparing((Entry e) -> !e.available()).thenComparing(Entry::clubName)
                .thenComparing(Entry::from));
        return out;
    }

    /** The ECS/instant-result-ready tactic after {@link #apply} is {@code tactic} itself; this is what was set. */
    public record Applied(boolean shape, int steps, List<Integer> roleSlots) {
    }

    /**
     * Sets the side's way of playing on {@code tactic}: its instructions and roles are cleared first, then the shape
     * (when the identity prints one), each step the season and country have opened, and the roles the side is known
     * for, each given to the man of {@code sheet} whose skills fit best in a slot the role fits (the first fitting
     * slot without a sheet). Steps no engine plays ({@code needsEngine}) are left out. The player edits it from here.
     */
    public static Applied apply(Tactic tactic, AiLeanings.Identity identity, TeamSheet sheet, Map<Long, Player> squad,
            int season, String country, TacticCatalogue catalogue) {
        List<Integer> slots = new ArrayList<>();
        if (tactic == null || identity == null) {
            return new Applied(false, 0, slots);
        }
        for (TacticCatalogue.Setting s : catalogue.settings()) {
            if (!TacticCatalogue.SHAPE.equals(s.id())) {
                tactic.setStep(s.id(), null);
            }
        }
        for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
            tactic.setRole(slot, null);
        }
        boolean shaped = false;
        if (identity.shape() != null) {
            TacticCatalogue.Step step = catalogue.shapeStep(identity.shape());
            if (step != null && step.allowedIn(season, country) && !step.needsEngine()) {
                tactic.setShape(identity.shape());
                shaped = true;
            }
        }
        int steps = 0;
        for (Map.Entry<String, String> e : identity.settings().entrySet()) {
            TacticCatalogue.Step step = catalogue.step(e.getKey(), e.getValue());
            if (step != null && step.allowedIn(season, country) && !step.needsEngine()) {
                TacticSheetView.choose(tactic, step, catalogue);
                steps++;
            }
        }
        RoleCatalogue roles = RoleCatalogue.loadDefault();
        TeamShape shape = tactic.getShape();
        for (String id : identity.roles()) {
            RoleCatalogue.Role role = roles.role(id);
            if (role == null || !role.allowedIn(season, country)) {
                continue;
            }
            int best = -1;
            double bestScore = -1;
            for (int slot = 1; slot < TeamShape.SLOTS; slot++) {
                if (tactic.getRole(slot) != null || !role.fits(shape.slot(slot))) {
                    continue;
                }
                Player p = player(sheet, squad, slot);
                double score = p == null ? 0 : AiModern.skill(p, skills(id));
                if (score > bestScore + 1e-9) {
                    bestScore = score;
                    best = slot;
                }
            }
            if (best > 0) {
                tactic.setRole(best, id);
                slots.add(best);
            }
        }
        return new Applied(shaped, steps, slots);
    }

    private static Player player(TeamSheet sheet, Map<Long, Player> squad, int slot) {
        Long id = sheet == null ? null : sheet.getPlayerId(slot);
        return id == null || squad == null ? null : squad.get(id);
    }

    private static List<String> skills(String role) {
        for (AiLeanings.RoleRule r : AiLeanings.loadDefault().roleRules()) {
            if (r.role().equals(role)) {
                return r.skills();
            }
        }
        return List.of("footballIq", "passing");
    }

    /**
     * How well the squad suits the side: the mean mark of the passing game's Fit and of the men in the side's roles
     * ({@code tac_fit_*} words, {@link TacticSheetView#FIT_CUTS} stars). {@code applied} is the tactic after
     * {@link #apply}. No men on the sheet: {@code tac_fit_none}.
     */
    public static TacticSheetView.Rated suit(Club club, TeamSheet sheet, Tactic applied, TacticCatalogue catalogue) {
        TacticSheetView.Rated fit = TacticSheetView.fit(club, sheet, applied, catalogue);
        if (!fit.stars().seen()) {
            return fit;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        double sum = fit.value();
        int n = 1;
        for (int slot = 1; slot < TeamShape.SLOTS; slot++) {
            String role = applied.getRole(slot);
            Player p = role == null ? null : player(sheet, squad, slot);
            if (p != null) {
                sum += AiModern.skill(p, skills(role));
                n++;
            }
        }
        double mark = sum / n;
        int band = PerceptionStars.band(mark, TacticSheetView.FIT_CUTS);
        return new TacticSheetView.Rated("tac_fit_" + band, PerceptionStars.onScale(mark, TacticSheetView.FIT_CUTS),
                mark);
    }

    /** REV65-R3: a club the game does not hold is named from its id ("derby-county" reads "Derby County"), never as the raw id */
    static String readable(String id) {
        StringBuilder sb = new StringBuilder();
        for (String w : id.split("-")) {
            if (!w.isEmpty()) {
                sb.append(sb.length() > 0 ? " " : "").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return sb.toString();
    }
}
