package com.rndmodgames.futtoboru.engine.team;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeChange;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.committee.CommitteeNight;
import com.rndmodgames.futtoboru.engine.committee.CommitteeSelection;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-01: the team sheets of the game. Every club has a standing sheet ({@link #standing}); every match gets a sheet
 * per side at kick-off ({@link #kickOff}), frozen on the {@link Match} and saved with it.
 * <ul>
 *   <li><b>The player's club</b> plays its standing sheet as he left it: men who left the club or are not fit drop
 *       out, and the committee fills empty places from the fit men left (the auto-pick, no dice), then names a
 *       captain if there is none. The standing sheet itself is not changed.</li>
 *   <li><b>An AI club</b> plays its identity (TAC-11, {@link AiTactics}: the eleven for its usual way of playing, a
 *       shape for the men available, a counter, a slow change after a poor run); one with no identity picks again
 *       for every match ({@link TeamSelector#bestSheet}: XI, shape, style, captain),
 *       with a small seeded form per man from {@code fork("teamsheet:" + match + ":" + club)}; the pick becomes its
 *       standing sheet. The same seed and squads give the same sheets, in any order of play.</li>
 *   <li>A club with fewer than eleven fit men plays short: the places it cannot fill stay empty (D7: no
 *       substitutes).</li>
 * </ul>
 */
public final class TeamSheets {

    private TeamSheets() {
    }

    /**
     * Whether a man can play today: a squad man who is not out injured (G-02 {@link Availability#isAvailable(Player)},
     * the one availability check; every path, AI pick, Auto-pick, editor and {@link #kickOff}, follows it).
     */
    public static boolean isAvailable(Player p) {
        return p != null && p.getId() != null && p.getPerson() != null && Availability.isAvailable(p);
    }

    /** The club's fit men, in squad order. */
    public static List<Player> available(Club club) {
        List<Player> out = new ArrayList<>();
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (isAvailable(p)) {
                    out.add(p);
                }
            }
        }
        return out;
    }

    /** The club's squad by player id. */
    public static Map<Long, Player> squadById(Club club) {
        Map<Long, Player> out = new LinkedHashMap<>();
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null) {
                    out.put(p.getId(), p);
                }
            }
        }
        return out;
    }

    /** @return true when {@code club} is the one the player manages in {@code game} */
    public static boolean isManaged(Club club, SaveGame game) {
        Club current = game != null ? game.getCurrentClub() : null;
        return club != null && current != null && club.getId() != null && club.getId().equals(current.getId());
    }

    /**
     * MGR-07b: true when the player's own sheet is the one his club plays: his club, unless the top post holds
     * selection on the day and that post is the man appointed over him (he refused it): then that man picks the side
     * as an AI club's top post does.
     */
    public static boolean playerPicks(Club club, SaveGame game, LocalDateTime day) {
        return isManaged(club, game) && !com.rndmodgames.futtoboru.engine.club.ClubPowers.overThePlayer(game, club,
                CommitteeSelection.POWER, day != null ? day.toLocalDate() : null);
    }

    /**
     * The club's standing sheet, made on first use (the committee's best sheet, no dice) and pruned of men who are
     * no longer in the squad.
     */
    public static TeamSheet standing(Club club) {
        TeamSheet sheet = club.getTeamSheet();
        if (sheet == null) {
            sheet = committeeSheet(club, available(club), null, null);
            sheet.markSelectorPick(); // FIX-SHEET-AUTO: the selector's pick until the player changes it
            sheet.markSelectorTactic(); // SHEET-ECS: and the way of playing the selector's
            club.setTeamSheet(sheet);
            return sheet;
        }
        if (sheet.getClubId() == null) {
            sheet.setClubId(club.getId());
        }
        pruneLeavers(sheet, club);
        return sheet;
    }

    /** Empties the places of men no longer in the squad; a selector's pick stays the selector's (FIX-SHEET-AUTO). */
    private static void pruneLeavers(TeamSheet sheet, Club club) {
        boolean selector = sheet.isSelectorPick();
        Map<Long, Player> squad = squadById(club);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id != null && !squad.containsKey(id)) {
                sheet.setPlayerId(s, null);
            }
        }
        if (selector) {
            sheet.markSelectorPick();
        }
    }

    /**
     * BUG-07b: the club's standing sheet for a screen that only looks (a squad list, a player card): the stored sheet
     * pruned of men who left, or, when none is stored yet, the committee's best sheet. Nothing is stored or
     * changed; the engine makes the standing sheet ({@link #standing}) at kick-off and in the signing paths.
     */
    public static TeamSheet peek(Club club) {
        TeamSheet stored = club.getTeamSheet();
        if (stored == null) {
            return committeeSheet(club, available(club), null, null);
        }
        TeamSheet sheet = stored.copy();
        if (sheet.getClubId() == null) {
            sheet.setClubId(club.getId());
        }
        pruneLeavers(sheet, club);
        return sheet;
    }

    /** Re-picks the standing sheet's eleven for its shape (the editor's Auto-pick); its selection mode, style and shape stay. */
    public static void autoPick(Club club) {
        TeamSheet sheet = standing(club);
        SelectionModes.fill(sheet, available(club), sheet.getSelectionMode());
        sheet.markSelectorPick(); // FIX-SHEET-AUTO: Auto-pick hands the eleven back to the selector
    }

    /**
     * XI-ROTATE: fills the player's club's standing sheet by {@code mode} (Best XI, rotation, rest the tired, by the
     * line) over its shape, and stamps the mode on it; style, shape and captain follow from the fill. The man he moves
     * in afterwards stays.
     */
    public static void applyMode(Club club, com.rndmodgames.futtoboru.data.SelectionMode mode) {
        TeamSheet sheet = standing(club);
        SelectionModes.fill(sheet, available(club), mode);
        sheet.markSelectorPick(); // FIX-SHEET-AUTO: the selector fills by this mode for every match
    }

    /**
     * FIX-QUOTA: the editor's Auto-pick for {@code match} (null: as {@link #autoPick(Club)}): never more foreigners
     * than the match's rule allows, nor a man its residency rule keeps out ({@code ForeignSheet}).
     */
    public static void autoPick(Club club, SaveGame game, Match match) {
        autoPick(club);
        com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.fitWithin(standing(club), club, game, match);
        standing(club).markSelectorPick();
    }

    /** FIX-QUOTA: {@link #applyMode(Club, com.rndmodgames.futtoboru.data.SelectionMode)} within the match's foreign rules. */
    public static void applyMode(Club club, com.rndmodgames.futtoboru.data.SelectionMode mode, SaveGame game,
            Match match) {
        applyMode(club, mode);
        com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.fitWithin(standing(club), club, game, match);
        standing(club).markSelectorPick();
    }

    /** FIX-QUOTA: {@link #bestSuggestion(Club)} within the foreign rules of {@code match} (null: no rule read). */
    public static TeamSheet bestSuggestion(Club club, SaveGame game, Match match) {
        TeamSheet suggestion = bestSuggestion(club);
        com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.fitWithin(suggestion, club, game, match);
        return suggestion;
    }

    /**
     * The sheet a side will play {@code match} with, as it stands now (the Match Preview): the frozen one once
     * played; for the player's club its standing sheet as it is (still editable); for an AI club the pick it makes
     * at kick-off (same seed, same pick while the squad does not change).
     */
    public static TeamSheet preview(Match match, Club club, boolean home, SaveGame game, RandomSource root) {
        TeamSheet frozen = home ? match.getHomeSheet() : match.getAwaySheet();
        if (frozen != null) {
            return frozen;
        }
        if (playerPicks(club, game, dayOf(match, game))) {
            selectorPick(match, club, game, root);
            return standing(club);
        }
        return aiPick(match, club, game, root);
    }

    /** FIX-SHEET-AUTO: who picks the player's eleven for the next match. */
    public enum PickedBy {
        /** the selection committee picks again for every match (the club's committee holds selection) */
        COMMITTEE,
        /** the trainer picks again for every match (the top post holds selection) */
        TRAINER,
        /** the player picked or kept this eleven: it stays as he left it */
        PLAYER
    }

    /** FIX-SHEET-AUTO: who picks {@code club}'s eleven on {@code day} (the player's standing sheet). */
    public static PickedBy pickedBy(Club club, SaveGame game, java.time.LocalDate day) {
        TeamSheet sheet = club != null ? club.getTeamSheet() : null;
        if (sheet != null && !sheet.isSelectorPick()) {
            return PickedBy.PLAYER;
        }
        return CommitteeSelection.committeeSelects(game, club, day) ? PickedBy.COMMITTEE : PickedBy.TRAINER;
    }

    /**
     * FIX-SHEET-AUTO (D31): while the player leaves his sheet alone, the club's own selector (the committee, or the
     * trainer where the top post picks) picks the eleven for {@code match} as an AI club's does: by the sheet's mode
     * over its shape, from the fit first-team men, with the same seeded day's form an AI selector sees. The pick
     * becomes the standing sheet (still the selector's). A sheet the player changed or kept is never touched.
     */
    public static AiTactics.Choice selectorPick(Match match, Club club, SaveGame game, RandomSource root) {
        if (match == null || club == null || club.getTeamSheet() == null || !club.getTeamSheet().isSelectorPick()) {
            return null;
        }
        TeamSheet sheet = standing(club);
        LocalDateTime on = dayOf(match, game);
        List<Player> fit = SecondEleven.firstTeamCandidates(club, on != null ? on.toLocalDate() : null);
        RandomSource rng = root != null ? root.fork("teamsheet:" + matchKey(match) + ":" + club.getId()) : null;
        Map<Long, Double> form = aiForm(club, fit, rng, match, game);
        // SHEET-ECS (D31): while the player has set neither the way of playing nor a selection mode, the trainer sets
        // the side as the club's AI self would (TAC-11 identity, shape for the men, roles, set pieces, book, marker)
        AiTactics.Choice choice = null;
        if (sheet.isSelectorTactic() && sheet.getSelectionMode() == com.rndmodgames.futtoboru.data.SelectionMode.BEST_XI
                && !fit.isEmpty()) {
            if (AiTactics.identity(club) == null) {
                AiTactics.ensure(club, game != null && game.getGameDate() != null ? game.getGameDate() : on,
                        com.rndmodgames.futtoboru.engine.tactics.ClubIdentities.loadDefault());
            }
            choice = AiTactics.choose(game, match, club, fit, form, rng);
        }
        if (choice != null) {
            sheet.adoptSelectorPick(choice.sheet());
        } else {
            SelectionModes.fill(sheet, fit, sheet.getSelectionMode(), SelectionModes::condition, form);
        }
        com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.fitWithin(sheet, club, game, match);
        sheet.markSelectorPick();
        if (choice != null) {
            sheet.markSelectorTactic();
        }
        return choice;
    }

    /**
     * The side's sheet at kick-off, frozen on the match (an already frozen sheet is kept). The player's club: its
     * standing sheet completed by the committee; an AI club: its pick for this match, which becomes its standing
     * sheet.
     */
    public static TeamSheet kickOff(Match match, Club club, boolean home, SaveGame game, RandomSource root) {
        TeamSheet frozen = home ? match.getHomeSheet() : match.getAwaySheet();
        if (frozen != null) {
            return frozen;
        }
        frozen = beforeCommittee(match, club, game, root, true);
        // D36-8a: the committee ratifies the eleven; when uneasy it may change one place (every club, D31)
        // MGR-06: only where the committee holds selection; it may also put in a favourite, and the secretary may
        // have stood firm on a man (an AI secretary decides here, by the same rule)
        CommitteeChange[] night = committeeChanges(match, club, home, frozen, game, root, true);
        CommitteeChange change = night[0];
        CommitteeChange favour = night[1];
        CommitteeNight.apply(frozen, change);
        CommitteeNight.apply(frozen, favour);
        // TRF-06: a man signed after the competition's transfer deadline may not play in it this season (every club)
        com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.enforce(frozen, match, club, game);
        // TRF-12: residency and foreigners per sheet (every club alike, D31; nothing read before a rule)
        com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.enforce(frozen, match, club, game);
        // SUB-01: the bench the era names (rules.substitutesNamed; none before 1965), frozen with the eleven
        Bench.freeze(frozen, match, club, game);
        com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.enforceBench(frozen, match, club, game);
        com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.enforceBench(frozen, match, club, game);
        // MATCH-05: under the 1891 laws the sheet names its penalty man: the one chosen when he plays, else the best
        // by attributes (every club by the same rule, D31); nothing is named before the laws have the kick
        LocalDateTime day = match.getMatchDateTime() != null ? match.getMatchDateTime()
                : game != null ? game.getGameDate() : null;
        if (day != null && com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.inForce(day.toLocalDate(), null)) {
            Player taker = com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.taker(frozen, squadById(club));
            frozen.setPenaltyTakerId(taker != null ? taker.getId() : null);
        }
        // ORD-FOG: an AI side's secretary gives the murk order by its long game and the forecast (every club by the
        // same rule, D31); the player's sheet keeps the order he gave on the match preview
        com.rndmodgames.futtoboru.engine.tactics.MurkOrders.giveAtKickOff(frozen, !playerPicks(club, game, day), root,
                match, home ? club : game != null ? game.getClubById(match.getHomeClubId()) : null);
        List<Long> outIds = new ArrayList<>(); // MOR-01a: who could not play today (read by Spirits on Monday)
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null && !isAvailable(p)) {
                    outIds.add(p.getId());
                }
            }
        }
        if (frozen != null) {
            java.util.List<Long> eleven = new ArrayList<>();
            for (int s = 0; s < com.rndmodgames.futtoboru.data.TeamShape.SLOTS; s++) {
                eleven.add(frozen.getPlayerId(s));
            }
            com.rndmodgames.futtoboru.engine.report.AiLedger.eleven(club, eleven);
        }
        if (home) {
            match.setHomeSheet(frozen);
            match.setHomeCommitteeChange(change);
            match.setHomeCommitteeFavour(favour);
            match.setHomeOutIds(outIds);
        } else {
            match.setAwaySheet(frozen);
            match.setAwayCommitteeChange(change);
            match.setAwayCommitteeFavour(favour);
            match.setAwayOutIds(outIds);
        }
        return frozen;
    }

    /** The change the committee makes to {@code frozen} for {@code match} (null for none), on its own stream. */
    private static CommitteeChange committeeChange(Match match, Club club, TeamSheet frozen, SaveGame game,
            RandomSource root) {
        return CommitteeNight.evaluate(club, frozen, dayOf(match, game), root, matchKey(match));
    }

    private static LocalDateTime dayOf(Match match, SaveGame game) {
        return match.getMatchDateTime() != null ? match.getMatchDateTime() : game != null ? game.getGameDate() : null;
    }

    /**
     * MGR-06: the committee's changes to {@code sheet} for {@code match}: [D36-8a's better man, the favourite], each
     * null for none. Nothing where the top post holds selection. A change on the man the secretary stood firm on is
     * dropped. {@code atKickOff}: an AI secretary decides now whether to stand firm on the favourite (and pays).
     */
    private static CommitteeChange[] committeeChanges(Match match, Club club, boolean home, TeamSheet sheet,
            SaveGame game, RandomSource root, boolean atKickOff) {
        LocalDateTime day = dayOf(match, game);
        if (!CommitteeSelection.committeeSelects(game, club, day != null ? day.toLocalDate() : null)) {
            return new CommitteeChange[2];
        }
        CommitteeChange change = committeeChange(match, club, sheet, game, root);
        java.util.Map<String, Double> rules = CommitteeSelection.rules();
        CommitteeChange favour = CommitteeSelection.favourChange(rules, club, sheet, day, root, matchKey(match),
                change, SecondEleven.chosenOn(club, day != null ? day.toLocalDate() : null));
        if (atKickOff && favour != null && !isManaged(club, game)
                && CommitteeSelection.stoodFirm(match, home) == null && CommitteeSelection.aiStandsFirm(rules, club,
                        sheet, favour, CommitteeSelection.standFirmCost(rules, club.getId(), matchKey(match), root))) {
            CommitteeSelection.standFirm(rules, match, club, favour.getOutPlayerId(), day, root);
        }
        Long firm = CommitteeSelection.stoodFirm(match, home);
        if (firm != null) {
            if (change != null && firm.equals(change.getOutPlayerId())) {
                change = null;
            }
            if (favour != null && firm.equals(favour.getOutPlayerId())) {
                favour = null;
            }
        }
        return new CommitteeChange[] { change, favour };
    }

    /**
     * MGR-06: the committee's changes (or those it would make at kick-off with the sheet as it stands now) for
     * {@code club}'s side of {@code match}: [better man, favourite], nulls for none. Nothing is stored or paid.
     */
    public static CommitteeChange[] committeeChangesFor(Match match, Club club, boolean home, SaveGame game,
            RandomSource root) {
        if (match == null || club == null) {
            return new CommitteeChange[2];
        }
        if ((home ? match.getHomeSheet() : match.getAwaySheet()) != null) {
            return home ? new CommitteeChange[] { match.getHomeCommitteeChange(), match.getHomeCommitteeFavour() }
                    : new CommitteeChange[] { match.getAwayCommitteeChange(), match.getAwayCommitteeFavour() };
        }
        TeamSheet pending = beforeCommittee(match, club, game, root, false);
        return committeeChanges(match, club, home, pending, game, root, false);
    }

    /**
     * D36-8b: the change the committee makes (or made) to {@code club}'s eleven for {@code match}: the stored one
     * once the sheet is frozen, otherwise the one it would make at kick-off with the sheet as it stands now (the same
     * stream, so the preview, the letter and the match agree). Nothing is stored. Null for none.
     */
    public static CommitteeChange committeeChangeFor(Match match, Club club, boolean home, SaveGame game,
            RandomSource root) {
        if (match == null || club == null) {
            return null;
        }
        if ((home ? match.getHomeSheet() : match.getAwaySheet()) != null) {
            return home ? match.getHomeCommitteeChange() : match.getAwayCommitteeChange();
        }
        return committeeChangesFor(match, club, home, game, root)[0];
    }

    /**
     * The eleven before the committee's night: the player's standing sheet completed from the fit men, or an AI
     * club's pick. {@code store}: an AI club's pick becomes its standing sheet (kick-off only).
     */
    private static TeamSheet beforeCommittee(Match match, Club club, SaveGame game, RandomSource root, boolean store) {
        TeamSheet frozen;
        if (playerPicks(club, game, dayOf(match, game))) {
            // FIX-SHEET-AUTO: an untouched sheet is picked for this match
            AiTactics.Choice trainer = selectorPick(match, club, game, root);
            if (store && trainer != null) {
                AiTactics.commit(club, trainer, dayOf(match, game)); // SHEET-ECS: as an AI club's (TAC-11)
            }
            frozen = standing(club).copy();
            // RES-01: the men on the player's second-eleven sheet that day are not the first eleven's
            LocalDateTime on = match.getMatchDateTime() != null ? match.getMatchDateTime()
                    : game != null ? game.getGameDate() : null;
            List<Player> fit = SecondEleven.firstTeamCandidates(club, on != null ? on.toLocalDate() : null);
            Map<Long, Player> fitById = new LinkedHashMap<>();
            for (Player p : fit) {
                fitById.put(p.getId(), p);
            }
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                Long id = frozen.getPlayerId(s);
                if (id != null && !fitById.containsKey(id)) {
                    frozen.setPlayerId(s, null);
                }
            }
            TeamSelector.fillEmpty(frozen, fit, null);
            // FIX-FR8: the first eleven comes first: places still empty while men on the second sheet are fit take
            // them (the second eleven is then picked from the men left), so a side with eleven fit men fields eleven
            TeamSelector.fillEmpty(frozen, available(club), null);
        } else {
            AiTactics.Choice choice = aiChoice(match, club, game, root);
            frozen = choice != null ? choice.sheet() : aiPick(match, club, game, root);
            if (store) {
                // TAC-11: the variant played is put in force; a slow change of passing game is kept
                AiTactics.commit(club, choice, match.getMatchDateTime() != null ? match.getMatchDateTime()
                        : game != null ? game.getGameDate() : null);
                TeamSheet kept = frozen.copy();
                kept.markSelectorPick(); // FIX-SHEET-AUTO: a man who takes the club over finds the selector's pick
                kept.markSelectorTactic(); // SHEET-ECS: and its way of playing
                club.setTeamSheet(kept);
            }
        }
        frozen.setClubId(club.getId());
        return frozen;
    }

    /** GP-10: the committee's form for the men, with a small preference for those pushing for a place. */
    static Map<Long, Double> aiForm(Club club, List<Player> fit, RandomSource rng, Match match, SaveGame game) {
        Map<Long, Double> form = TeamSelector.form(fit, rng);
        java.time.LocalDateTime when = match != null && match.getMatchDateTime() != null ? match.getMatchDateTime()
                : game != null ? game.getGameDate() : null;
        PushingForPlace.prefer(club, form, when != null ? when.toLocalDate() : null);
        return form;
    }

    /** An AI club's pick for {@code match}: seeded per match and club, independent of the order of play. */
    static TeamSheet aiPick(Match match, Club club, RandomSource root) {
        return aiPick(match, club, null, root);
    }

    /** An AI club's pick for {@code match} (TAC-11: its identity's way of playing, when it has one). */
    static TeamSheet aiPick(Match match, Club club, SaveGame game, RandomSource root) {
        AiTactics.Choice choice = aiChoice(match, club, game, root);
        if (choice != null) {
            return choice.sheet();
        }
        List<Player> fit = available(club);
        RandomSource rng = root != null ? root.fork("teamsheet:" + matchKey(match) + ":" + club.getId()) : null;
        return committeeSheet(club, fit, aiForm(club, fit, rng, match, game), match != null && match.getMatchDateTime() != null
                ? match.getMatchDateTime() : game != null ? game.getGameDate() : null);
    }

    /**
     * TAC65-04: the committee's best sheet ({@link TeamSelector#bestSheet(Long, List, Map, int, String)}) for the
     * season of {@code when} in the club's country: the shapes of the era only (no 2-3-5 on a 1965 sheet; before
     * 1958 the 1888 rule, unchanged). {@code when} null: the date of the game being played (none: 1888-89).
     */
    public static TeamSheet committeeSheet(Club club, List<Player> fit, Map<Long, Double> form, LocalDateTime when) {
        if (when == null) {
            SaveGame current = com.rndmodgames.futtoboru.engine.era.EraRules.currentGame();
            when = current != null ? current.getGameDate() : null;
        }
        int season = com.rndmodgames.futtoboru.engine.tactics.TacticContext.seasonOf(when);
        String country = club.getCountry() != null ? club.getCountry().getDataId() : null;
        return TeamSelector.bestSheet(club.getId(), fit, form, season, country);
    }

    /**
     * TAC-11: an AI club with an identity: its choice for {@code match} (shape for the men, a counter, a slow change
     * of passing game) on the same team-sheet stream; null for a club with none (the committee's old rule then).
     */
    static AiTactics.Choice aiChoice(Match match, Club club, SaveGame game, RandomSource root) {
        if (AiTactics.identity(club) == null) {
            return null;
        }
        List<Player> fit = available(club);
        RandomSource rng = root != null ? root.fork("teamsheet:" + matchKey(match) + ":" + club.getId()) : null;
        return AiTactics.choose(game, match, club, fit, aiForm(club, fit, rng, match, game), rng);
    }

    /** MGR-06: {@link #matchKey} for other packages (the stand-firm stream). */
    public static String matchKeyOf(Match match) {
        return matchKey(match);
    }

    /** The match's stream key, as {@code MatchSimulator} builds it. */
    static String matchKey(Match match) {
        return match.getId() != null ? String.valueOf(match.getId())
                : match.getHomeClubId() + "-" + match.getAwayClubId() + "@" + match.getMatchDateTime();
    }

    // ------------------------------------------------------------------------------------------------ warnings

    /**
     * BUG-02: why a squad man cannot play today ({@link Availability.Reason#AVAILABLE} when he can). The same rule
     * as {@link #isAvailable}: an injury record or a registration still pending.
     */
    public static Availability.Reason reasonOut(Player p) {
        if (p == null) {
            return Availability.Reason.AVAILABLE;
        }
        if (p.getRegistrationDue() != null) {
            return Availability.Reason.UNREGISTERED;
        }
        if (p.getSuspendedUntil() != null) {
            return Availability.Reason.SUSPENDED; // DIS-01
        }
        if (p.getFaBanUntil() != null) {
            return Availability.Reason.FA_SUSPENDED; // DIS-02
        }
        if (p.getAwayUntil() != null) {
            return Availability.Reason.AWAY; // MOR-02
        }
        if (p.isCallUpActive()) {
            return Availability.Reason.CALLED_UP; // CALL-UP
        }
        return p.getInjury() != null ? Availability.Reason.INJURED : Availability.Reason.AVAILABLE;
    }

    /** BUG-02: a man on the sheet who cannot play, in place {@code slot}. */
    public record Unavailable(int slot, Player player, Availability.Reason reason) {
    }

    /**
     * BUG-02: a man of the player's standing sheet who could not play, and the man the committee put in his place
     * at kick-off ({@code in} is null when nobody was left).
     */
    public record Swap(int slot, Player out, Availability.Reason reason, Player in) {
    }

    /**
     * BUG-02: the swaps the committee made at kick-off for {@code club}'s side of a played {@code match}: each place
     * of the club's standing sheet whose man was not fit and is not the man in the frozen sheet's place. Asked
     * before the match's own injuries are applied (the recorder), so the reasons are those of kick-off.
     */
    public static List<Swap> swaps(Match match, Club club) {
        return swaps(match, club, null);
    }

    /** TRF-06: {@link #swaps(Match, Club)}, also naming the men the transfer deadline barred from the match. */
    public static List<Swap> swaps(Match match, Club club, SaveGame game) {
        List<Swap> out = new ArrayList<>();
        if (match == null || club == null || club.getId() == null || club.getTeamSheet() == null) {
            return out;
        }
        boolean home = club.getId().equals(match.getHomeClubId());
        if (!home && !club.getId().equals(match.getAwayClubId())) {
            return out;
        }
        TeamSheet frozen = home ? match.getHomeSheet() : match.getAwaySheet();
        TeamSheet standing = club.getTeamSheet();
        if (frozen == null || frozen.getShape() != standing.getShape()) {
            return out;
        }
        Map<Long, Player> squad = squadById(club);
        java.util.Set<Long> barred = game != null
                ? com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.barredIds(game, club, match)
                : java.util.Collections.emptySet();
        // TRF-12: men the foreign rules kept out (residency, foreigners beyond the sheet's limit)
        java.util.Set<Long> foreign = game != null
                ? com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.barredIds(game, club, match)
                : java.util.Collections.emptySet();
        List<Integer> overQuota = game != null
                ? com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.overQuota(standing, club, game, match)
                : java.util.Collections.emptyList();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player was = standing.getPlayerId(s) != null ? squad.get(standing.getPlayerId(s)) : null;
            boolean deadline = was != null && isAvailable(was) && barred.contains(was.getId());
            boolean foreignOut = was != null && isAvailable(was) && !deadline
                    && (foreign.contains(was.getId()) || overQuota.contains(s));
            if (was == null || (isAvailable(was) && !deadline && !foreignOut)
                    || was.getId().equals(frozen.getPlayerId(s))) {
                continue;
            }
            Player in = frozen.getPlayerId(s) != null ? squad.get(frozen.getPlayerId(s)) : null;
            out.add(new Swap(s, was, deadline ? Availability.Reason.DEADLINE
                    : foreignOut ? Availability.Reason.FOREIGN : reasonOut(was), in));
        }
        return out;
    }

    /** BUG-02: the letter type of the kick-off swap letter. */
    public static final String MSG_SWAP = "TEAM_SHEET_SWAP";

    /**
     * BUG-02: the player's club's letter after a match in which the committee replaced men of his sheet who could not
     * play: one line per place naming both men. Null when nothing was swapped or {@code club} is not his.
     */
    public static Message swapLetter(SaveGame game, Match match, Club club) {
        if (game == null || !isManaged(club, game)) {
            return null;
        }
        List<Swap> swaps = swaps(match, club, game);
        if (swaps.isEmpty()) {
            return null;
        }
        Long opponentId = club.getId().equals(match.getHomeClubId()) ? match.getAwayClubId() : match.getHomeClubId();
        Club opponent = game.getClubById(opponentId);
        LocalDateTime day = match.getMatchDateTime() != null ? match.getMatchDateTime() : game.getGameDate();
        StringBuilder text = new StringBuilder();
        for (Swap s : swaps) {
            text.append(LanguageModLoader.format("team_sheet_unavailable_letter_line", nameOf(s.out()),
                    LanguageModLoader.getValue(s.reason().labelKey()),
                    s.in() != null ? nameOf(s.in()) : LanguageModLoader.getValue("preview_empty_place")))
                    .append("\n");
        }
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_SWAP);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("team_sheet_unavailable_letter_title",
                opponent != null ? opponent.getName() : "", day != null ? GameFormat.mediumDate(day.toLocalDate()) : ""));
        m.setPlainTextMessage(LetterTokens.tidy(text.toString()));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** D36-8b: the letter type of the committee night letter. */
    public static final String MSG_COMMITTEE_NIGHT = "COMMITTEE_NIGHT";

    /**
     * D36-8b: the sentence naming the change: "The committee prefer Ross at right back: Holmes was out of position."
     * {@code sheet} is the eleven the change was made on (the place's name comes from its shape).
     */
    public static String committeeNightLine(CommitteeChange change, Club club, TeamSheet sheet) {
        if (change == null || club == null) {
            return "";
        }
        Map<Long, Player> squad = squadById(club);
        Player out = squad.get(change.getOutPlayerId());
        Player in = squad.get(change.getInPlayerId());
        Position place = sheet != null ? sheet.position(change.getSlot()) : null;
        // MGR-06: a favourite's reason names the committee's bias ("they would rather a local man than Jones")
        String reasonKey = CommitteeSelection.isFavour(change) ? "committee_night_reason_" + change.getReason()
                : CommitteeChange.OUT_OF_POSITION.equals(change.getReason())
                ? "committee_night_reason_out_of_position" : "committee_night_reason_weaker";
        return LanguageModLoader.format("committee_night_line", in != null ? nameOf(in) : "",
                place != null ? com.rndmodgames.futtoboru.engine.positions.PlaceWords.slotNames( // POS-c
                        sheet.getShape().slots(), com.rndmodgames.futtoboru.engine.country.CountryContext.of(club),
                        com.rndmodgames.futtoboru.engine.positions.PlaceWords.today()).get(change.getSlot()) : "",
                LanguageModLoader.format(reasonKey, out != null ? nameOf(out) : "", in != null ? nameOf(in) : ""));
    }

    /**
     * D36-8b: the player's club's letter on the committee changing a place of its eleven at kick-off. Null when
     * nothing was changed or {@code club} is not his (an AI club gets no letter, D31).
     */
    public static Message committeeNightLetter(SaveGame game, Match match, Club club) {
        if (game == null || match == null || !isManaged(club, game)) {
            return null;
        }
        boolean home = club.getId().equals(match.getHomeClubId());
        CommitteeChange change = home ? match.getHomeCommitteeChange() : match.getAwayCommitteeChange();
        CommitteeChange favour = home ? match.getHomeCommitteeFavour() : match.getAwayCommitteeFavour();
        if (change == null && favour == null) {
            return null;
        }
        Long opponentId = home ? match.getAwayClubId() : match.getHomeClubId();
        Club opponent = game.getClubById(opponentId);
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_COMMITTEE_NIGHT);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("committee_night_title", opponent != null ? opponent.getName() : ""));
        TeamSheet played = home ? match.getHomeSheet() : match.getAwaySheet();
        StringBuilder text = new StringBuilder(committeeNightLine(change, club, played));
        if (favour != null) { // MGR-06: one why line per change
            text.append(text.length() > 0 ? " " : "").append(committeeNightLine(favour, club, played));
        }
        m.setPlainTextMessage(text.toString());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** "First Last" (the id when the man has no person). */
    public static String nameOf(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String first = p.getPerson().getName() == null ? "" : p.getPerson().getName();
        String last = p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname();
        return (first + " " + last).trim();
    }

    /**
     * What the editor warns about.
     *
     * @param filled        places with a man
     * @param fitMen        fit men in the squad
     * @param outOfPosition places whose man is not in his own position
     * @param noCaptain     nobody named captain
     * @param unavailable   BUG-02: men on the sheet who cannot play (hurt, not registered), by place
     */
    public record Check(int filled, int fitMen, List<Integer> outOfPosition, boolean noCaptain,
            List<Unavailable> unavailable) {

        /** @return true when the club has fewer fit men than places: it will play short */
        public boolean playsShort() {
            return fitMen < TeamShape.SLOTS;
        }

        /** @return true when places are empty although fit men are left (the committee fills them at kick-off) */
        public boolean hasEmptyPlaces() {
            return filled < Math.min(TeamShape.SLOTS, fitMen);
        }
    }

    /** Checks {@code sheet} against the club's squad. */
    public static Check check(TeamSheet sheet, Club club) {
        return check(sheet, club, null, null);
    }

    /**
     * TRF-06: {@link #check(TeamSheet, Club)} for {@code match} (the club's next match; null: no match read): a man
     * signed after its competition's transfer deadline is named as one who cannot play, and is not counted fit.
     */
    public static Check check(TeamSheet sheet, Club club, SaveGame game, Match match) {
        java.util.Set<Long> barred = game != null && match != null
                ? com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.barredIds(game, club, match)
                : java.util.Collections.emptySet();
        // TRF-12: men the foreign rules keep out of the match (residency, foreigners beyond the sheet's limit)
        java.util.Set<Long> foreign = game != null && match != null
                ? com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.barredIds(game, club, match)
                : java.util.Collections.emptySet();
        List<Integer> overQuota = game != null && match != null
                ? com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.overQuota(sheet, club, game, match)
                : java.util.Collections.emptyList();
        Map<Long, Player> squad = squadById(club);
        List<Integer> out = new ArrayList<>();
        List<Unavailable> unavailable = new ArrayList<>();
        int filled = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = sheet.getPlayerId(s) != null ? squad.get(sheet.getPlayerId(s)) : null;
            if (p == null) {
                continue;
            }
            filled++;
            if (!isAvailable(p)) {
                unavailable.add(new Unavailable(s, p, reasonOut(p)));
            } else if (barred.contains(p.getId())) {
                unavailable.add(new Unavailable(s, p, Availability.Reason.DEADLINE));
            } else if (foreign.contains(p.getId()) || overQuota.contains(s)) {
                unavailable.add(new Unavailable(s, p, Availability.Reason.FOREIGN));
            }
            if (TeamRatings.outOfPosition(p, sheet.position(s))) {
                out.add(s);
            }
        }
        boolean noCaptain = sheet.getCaptainId() == null || !sheet.isSelected(sheet.getCaptainId());
        int fit = 0;
        for (Player p : available(club)) {
            if (!barred.contains(p.getId()) && !foreign.contains(p.getId())) {
                fit++;
            }
        }
        return new Check(filled, fit, Collections.unmodifiableList(out), noCaptain,
                Collections.unmodifiableList(unavailable));
    }

    // ------------------------------------------------------------------------------------------ SHEET-01 helpers

    /**
     * SHEET-01: what changing to {@code suggestion} would do to {@code current}: the shape and style if they differ,
     * the men who would come in and go out of the eleven, and the men kept who would change place.
     */
    public record Change(TeamShape shapeFrom, TeamShape shapeTo, com.rndmodgames.futtoboru.data.ClubStyle styleFrom,
            com.rndmodgames.futtoboru.data.ClubStyle styleTo, List<Player> in, List<Player> out, int moved) {

        public boolean shapeChanges() {
            return shapeFrom != shapeTo;
        }

        public boolean styleChanges() {
            return styleFrom != styleTo;
        }

        /** @return true when accepting would change nothing */
        public boolean none() {
            return !shapeChanges() && !styleChanges() && in.isEmpty() && out.isEmpty() && moved == 0;
        }
    }

    /**
     * SHEET-01: the committee's best shape, style and eleven for the club's fit men: the very pick an AI club makes
     * ({@link TeamSelector#bestSheet}, without the day's form). Nothing is changed until {@link #accept}.
     */
    public static TeamSheet bestSuggestion(Club club) {
        return committeeSheet(club, available(club), null, null);
    }

    /** SHEET-01: what {@code suggestion} would change in {@code current} (men of {@code club}'s squad). */
    public static Change change(TeamSheet current, TeamSheet suggestion, Club club) {
        Map<Long, Player> squad = squadById(club);
        List<Player> in = new ArrayList<>();
        List<Player> out = new ArrayList<>();
        int moved = 0;
        for (Long id : suggestion.selectedIds()) {
            if (!current.isSelected(id)) {
                if (squad.get(id) != null) {
                    in.add(squad.get(id));
                }
            } else if (current.position(current.slotOf(id)) != suggestion.position(suggestion.slotOf(id))) {
                moved++;
            }
        }
        for (Long id : current.selectedIds()) {
            if (!suggestion.isSelected(id) && squad.get(id) != null) {
                out.add(squad.get(id));
            }
        }
        return new Change(current.getShape(), suggestion.getShape(), current.getStyle(), suggestion.getStyle(),
                Collections.unmodifiableList(in), Collections.unmodifiableList(out), moved);
    }

    /** SHEET-01: makes {@code sheet} (a suggestion) the club's standing sheet. */
    public static TeamSheet accept(Club club, TeamSheet sheet) {
        TeamSheet standing = sheet.copy();
        standing.setClubId(club.getId());
        standing.markPickedByHand(); // FIX-SHEET-AUTO: the player chose this eleven
        club.setTeamSheet(standing);
        return standing;
    }

    /**
     * SHEET-01: the eleven of the club's last played match, ready to accept, and the men of it who cannot play now
     * (left the club, hurt, unregistered): their places are left empty and the screen names them.
     *
     * @param sheet   the last match's sheet (shape, style, places, captain) without the men who cannot play; null
     *                when the club has played no match with a sheet yet
     * @param matchDay the day of that match
     * @param skipped the men left out, with why ({@link Availability.Reason#AVAILABLE} for a man who left the club)
     */
    public record SameEleven(TeamSheet sheet, LocalDateTime matchDay, List<Unavailable> skipped) {
    }

    /** SHEET-01: "Same eleven as last match" for {@code club}; nothing is changed until {@link #accept}. */
    public static SameEleven sameEleven(Club club) {
        Match last = null;
        TeamSheet played = null;
        if (club != null && club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                TeamSheet side = club.getId().equals(m.getHomeClubId()) ? m.getHomeSheet()
                        : club.getId().equals(m.getAwayClubId()) ? m.getAwaySheet() : null;
                if (side == null || m.getMatchDateTime() == null) {
                    continue;
                }
                if (last == null || m.getMatchDateTime().isAfter(last.getMatchDateTime())) {
                    last = m;
                    played = side;
                }
            }
        }
        if (played == null) {
            return new SameEleven(null, null, List.of());
        }
        TeamSheet sheet = played.copy();
        sheet.setClubId(club.getId());
        Map<Long, Player> squad = squadById(club);
        List<Unavailable> skipped = new ArrayList<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id == null) {
                continue;
            }
            Player p = squad.get(id);
            if (p == null) {
                sheet.setPlayerId(s, null);
                skipped.add(new Unavailable(s, null, Availability.Reason.AVAILABLE));
            } else if (!isAvailable(p)) {
                sheet.setPlayerId(s, null);
                skipped.add(new Unavailable(s, p, reasonOut(p)));
            }
        }
        if (sheet.getCaptainId() != null && !sheet.isSelected(sheet.getCaptainId())) {
            sheet.setCaptainId(null);
        }
        return new SameEleven(sheet, last.getMatchDateTime(), Collections.unmodifiableList(skipped));
    }
}
