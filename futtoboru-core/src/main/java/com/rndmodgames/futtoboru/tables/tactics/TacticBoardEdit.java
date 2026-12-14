package com.rndmodgames.futtoboru.tables.tactics;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.positions.PlaceWords;
import com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet;
import com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-02 (D90): the rules side of the editable tactics board. Every move writes the club's team sheet
 * ({@link TeamSheet#setPlayerId}, the call the team sheet editor makes) after the legality the team sheet already has:
 * a man who cannot play ({@link TeamSheets#reasonOut}), the transfer deadline ({@link TransferDeadline}) and the foreign
 * rules ({@link ForeignSheet#refusal}), for the club's next match. A refusal leaves the sheet as it was and gives the
 * why line. Undo restores the last ten sheets (eleven, captain, bench).
 */
public final class TacticBoardEdit implements TacticBoardPanel.Controller {

    private static final int UNDO_DEPTH = 10;

    /** REV65-11: {@code offsets} the tactic's discs off their spots ([slot] = {depth, lateral}) before the move */
    private record Snapshot(TeamShape shape, List<Long> eleven, Long captain, List<Long> bench, double[][] offsets) {
    }

    private final Club club;
    private final Supplier<TeamSheet> sheet;
    private final Supplier<Tactic> tactic;
    private final SaveGame save;
    private final boolean managed;
    private final Deque<Snapshot> undo = new ArrayDeque<>();
    private String lastDone = "";

    /**
     * @param sheet  the sheet the board shows (the standing sheet)
     * @param tactic the tactic whose shape the board draws
     * @param managed true when the player picks the eleven (false: the committee does; the board only shows it)
     */
    public TacticBoardEdit(Club club, Supplier<TeamSheet> sheet, Supplier<Tactic> tactic, SaveGame save,
            boolean managed) {
        this.club = club;
        this.sheet = sheet;
        this.tactic = tactic;
        this.save = save;
        this.managed = managed;
    }

    private com.rndmodgames.futtoboru.engine.random.RandomSource root;

    /** TB-09: the dice stream the club's views of the opponent's men are read with (the screen's game stream) */
    public TacticBoardEdit withRandom(com.rndmodgames.futtoboru.engine.random.RandomSource random) {
        this.root = random;
        return this;
    }

    @Override
    public TacticBoard.Opposition opposition() {
        return TacticBoardModel.opposition(save, club, root);
    }

    /** true when this edit was made for {@code c} and {@code g} (the screen makes a new one otherwise) */
    public boolean isFor(Club c, SaveGame g) {
        return club == c && save == g;
    }

    private LocalDate day() {
        return save != null && save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
    }

    private Match match() {
        return save != null && save.getGameDate() != null && club != null
                ? com.rndmodgames.futtoboru.tables.main.HomeDashboard.nextMatch(club, save.getGameDate()) : null;
    }

    private boolean sameShape() {
        TeamSheet s = sheet.get();
        return s != null && s.getShape() == tactic.get().getShape();
    }

    @Override
    public TacticBoardPanel.Content content() {
        TeamSheet s = sheet.get();
        Map<Long, Player> squad = TeamSheets.squadById(club);
        List<Player> men = new ArrayList<>(squad.values());
        men.sort(Comparator.comparing((Player p) -> !TeamSheets.isAvailable(p))
                .thenComparing(TeamSheets::nameOf).thenComparing(Player::getId));
        List<TacticBoardPanel.Man> rows = new ArrayList<>();
        for (Player p : men) {
            boolean in = s != null && s.isSelected(p.getId());
            Availability.Reason why = TeamSheets.reasonOut(p);
            String pos = p.getPosition() != null ? " (" + PlaceWords.abbreviation(p, club, day()) + ")" : "";
            String label = TeamSheets.nameOf(p) + pos;
            if (why != Availability.Reason.AVAILABLE) {
                label += " - " + LanguageModLoader.getValue(why.labelKey());
            } else if (in) {
                label += " - " + LanguageModLoader.getValue("tac_board_in_xi");
            }
            // UXP-10: his fitness and form in words, for the hover of his row
            label += " (" + LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.team.ConditionWords.of(p).key())
                    + ", " + com.rndmodgames.futtoboru.engine.morale.SpiritsWords.word(p) + ")";
            rows.add(new TacticBoardPanel.Man(p.getId(), label, in,
                    why != Availability.Reason.AVAILABLE ? LanguageModLoader.getValue(why.labelKey()) : null,
                    TeamSheets.nameOf(p)));
        }
        String readOnly = !managed ? LanguageModLoader.getValue("tac_board_readonly_committee")
                : !sameShape() ? LanguageModLoader.getValue("tac_board_readonly_shape") : null;
        TacticBoard.Model model = TacticBoardModel.of(tactic.get(), s, club, day());
        return new TacticBoardPanel.Content(model.withOverlay(overlayOf(tactic.get(), model)), rows,
                readOnly == null, readOnly);
    }

    /** TACUI-DRAW: what the steps the era offers mean on the pitch (nothing for a step it does not offer) */
    private com.rndmodgames.futtoboru.ui.TacticOverlay overlayOf(Tactic t, TacticBoard.Model model) {
        return com.rndmodgames.futtoboru.ui.TacticOverlay.of(t,
                com.rndmodgames.futtoboru.engine.tactics.TacticSteps.offered(
                        com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.loadDefault(), season(), country(),
                        com.rndmodgames.futtoboru.engine.tactics.TacticEra.anachronism(save)),
                model.slots());
    }

    // ------------------------------------------------------------------------------------------- the inspector

    private static final String CORNER = "corner", FREE_KICK = "freekick", LONG_THROW = "longthrow",
            PENALTY = "penalty";

    private int season() {
        return com.rndmodgames.futtoboru.engine.tactics.TacticContext.seasonOf(
                save != null ? save.getGameDate() : null);
    }

    private String country() {
        return club.getCountry() == null ? null : club.getCountry().getDataId();
    }

    /** the sheet as the board shows it: the standing sheet, moved to the shape being edited when they differ */
    private TeamSheet shown() {
        TeamSheet s = sheet.get();
        if (s != null && s.getShape() != tactic.get().getShape()) {
            s = s.copy();
            s.reshape(tactic.get().getShape());
        }
        return s;
    }

    @Override
    public TacticBoardPanel.Inspect inspect(int slot) {
        Tactic t = tactic.get();
        TeamSheet s = shown();
        LocalDate day = day();
        Position position = t.getShape().slot(slot);
        String placeWord = LanguageModLoader.getValue(PlaceWords
                .slots(t.getShape().slots(), com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), day)
                .get(slot).labelKey(day));
        // the role and its duties in words (RoleCatalogue, dated)
        RoleCatalogue roles = RoleCatalogue.loadDefault();
        RoleCatalogue.Role role = t.getRole(slot) == null ? null : roles.role(t.getRole(slot));
        String roleLine;
        String duties;
        if (role != null) {
            roleLine = LanguageModLoader.format("tb_inspect_role", LanguageModLoader.getValue(role.labelKey()));
            duties = LanguageModLoader.format("tac_m_does_why", LanguageModLoader.getValue(role.doesKey()),
                    LanguageModLoader.getValue(role.whyKey()));
        } else {
            roleLine = LanguageModLoader.format("tb_inspect_role", LanguageModLoader.getValue("tac_m_role_own"));
            duties = LanguageModLoader.getValue(roles.offered(position, season(), country()).isEmpty()
                    ? "tac_m_role_none" : "tac_m_role_own_does");
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Long id = s == null ? null : s.getPlayerId(slot);
        Player man = id == null ? null : squad.get(id);
        String manLine = man == null ? LanguageModLoader.getValue("tac_board_no_man")
                : LanguageModLoader.format("tb_inspect_man", TeamSheets.nameOf(man));
        // his individual orders: the set-piece takers, where the era's book has them
        List<TacticBoardPanel.Order> orders = new ArrayList<>();
        String ordersNote = null;
        if (man != null) {
            boolean open = com.rndmodgames.futtoboru.engine.tactics.TacticWords.modern(season(), country());
            String closed = closed();
            String grey = !open ? "x" : closed;
            SetPieceTakers named = sheet.get() == null || sheet.get().getSetPieceTakers() == null ? new SetPieceTakers()
                    : sheet.get().getSetPieceTakers();
            orders.add(order(CORNER, "tac_m_taker_corner", id.equals(named.getCornerTakerId()), grey));
            orders.add(order(FREE_KICK, "tac_m_taker_freekick", id.equals(named.getFreeKickTakerId()), grey));
            orders.add(order(LONG_THROW, "tac_m_taker_longthrow", id.equals(named.getLongThrowTakerId()), grey));
            orders.add(order(PENALTY, "tac_m_taker_penalty",
                    sheet.get() != null && id.equals(sheet.get().getPenaltyTakerId()), grey));
            ordersNote = !open
                    ? LanguageModLoader.format("tb_inspect_orders_from", TacticBoardInspector.modernFrom())
                    : closed;
        }
        // the best men for this place, by the squad depth chart's own fit; only men who may play there
        List<Player> men = new ArrayList<>(squad.values());
        List<TacticBoardPanel.Candidate> best = new ArrayList<>();
        for (TacticBoardInspector.Fit f : TacticBoardInspector.best(men, position,
                p -> !p.getId().equals(id) && refusal(p, slot) == null)) {
            int at = -1;
            for (int i = 0; s != null && i < TeamShape.SLOTS; i++) {
                if (f.man().getId().equals(s.getPlayerId(i))) {
                    at = i;
                }
            }
            String note = at < 0 ? null : LanguageModLoader.format("tb_inspect_plays",
                    LanguageModLoader.getValue(PlaceWords.slots(t.getShape().slots(),
                            com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), day).get(at)
                            .labelKey(day)));
            best.add(new TacticBoardPanel.Candidate(f.man().getId(), TeamSheets.nameOf(f.man()),
                    TacticBoardInspector.word(f.value()), TacticBoardInspector.stars(f.value()), at, note));
        }
        // committee years (D90 Q5): the committee's own pick beside the player's choice
        String committee = null;
        if (day != null && com.rndmodgames.futtoboru.engine.committee.CommitteeSelection.committeeSelects(save, club,
                day)) {
            TeamSheet pick = com.rndmodgames.futtoboru.engine.team.TeamSelector.pick(club.getId(), t.getShape(),
                    com.rndmodgames.futtoboru.data.ClubStyle.COMBINATION, TeamSheets.available(club), null);
            Long pid = pick.getPlayerId(slot);
            Player picked = pid == null ? null : squad.get(pid);
            committee = LanguageModLoader.format("tb_inspect_committee",
                    picked == null ? LanguageModLoader.getValue("tac_board_no_man") : TeamSheets.nameOf(picked));
        }
        // REV65-11: where his disc stands against its spot, and what that gives and costs, in words
        String offset = null;
        boolean moved = t.hasOffset(slot);
        if (slot > 0) {
            RoleCatalogue bounds = RoleCatalogue.loadDefault();
            offset = moved ? TacticBoardInspector.offsetLine(TacticBoardModel.engineShape(t.getShape()).slot(slot)
                    .lateral(), t.offsetDepth(slot), t.offsetLateral(slot), bounds.offsetDepthBound(),
                    bounds.offsetLateralBound()) : closed() == null ? LanguageModLoader.getValue("tb_offset_home") : null;
        }
        return new TacticBoardPanel.Inspect(slot, placeWord, roleLine, duties, manLine, orders, ordersNote, best,
                committee, offset, moved && offset != null);
    }

    // ------------------------------------------------------------------------- REV65-11: the disc off its spot

    @Override
    public boolean movesDiscs() {
        return true;
    }

    @Override
    public String nudge(int slot, double depth, double lateral) {
        String closed = closed();
        if (closed != null) {
            return closed;
        }
        if (slot <= 0 || slot >= TeamShape.SLOTS) {
            return LanguageModLoader.getValue("tb_offset_keeper");
        }
        Tactic t = tactic.get();
        RoleCatalogue bounds = RoleCatalogue.loadDefault();
        double d = TacticBoardInspector.clampOffset(t.offsetDepth(slot) + depth, bounds.offsetDepthBound());
        double l = TacticBoardInspector.clampOffset(t.offsetLateral(slot) + lateral, bounds.offsetLateralBound());
        // and on the pitch as the match plays it (a forward on the front line goes no further up)
        com.rndmodgames.futtoboru.match.ecs.body.Shape.Slot spot = TacticBoardModel.engineShape(t.getShape()).slot(slot);
        d = TacticBoardInspector.clampOffset(d, Math.max(0, Math.min(Math.abs(d),
                d > 0 ? 1 - spot.depth() : spot.depth() - 0.02)));
        l = TacticBoardInspector.clampOffset(l, Math.max(0, Math.min(Math.abs(l), l > 0
                ? com.rndmodgames.futtoboru.match.ecs.body.Shape.OFFSET_LATERAL_MAX - spot.lateral()
                : spot.lateral() + com.rndmodgames.futtoboru.match.ecs.body.Shape.OFFSET_LATERAL_MAX)));
        if (d == t.offsetDepth(slot) && l == t.offsetLateral(slot)) {
            return LanguageModLoader.getValue(depth == 0 && lateral == 0 ? "tb_offset_still" : "tb_offset_edge");
        }
        remember();
        writeOffset(t, slot, d, l);
        String line = TacticBoardInspector.offsetLine(TacticBoardModel.engineShape(t.getShape()).slot(slot).lateral(),
                d, l, bounds.offsetDepthBound(), bounds.offsetLateralBound());
        lastDone = line == null ? LanguageModLoader.format("tb_offset_back", place(slot))
                : LanguageModLoader.format("tb_offset_done", place(slot), line);
        return null;
    }

    @Override
    public String resetOffset(int slot) {
        String closed = closed();
        if (closed != null) {
            return closed;
        }
        Tactic t = tactic.get();
        if (!t.hasOffset(slot)) {
            return LanguageModLoader.getValue("tb_offset_still");
        }
        remember();
        writeOffset(t, slot, 0, 0);
        lastDone = LanguageModLoader.format("tb_offset_back", place(slot));
        return null;
    }

    /**
     * Writes a disc's offset on the tactic the board draws. On the team sheet screens that is the sheet's own tactic
     * (a sheet with none takes it first, so the offset is kept) and the library tactic in force follows it, so the
     * next sync from the library ({@code TacticLibrary.followSheet}) keeps the disc where the player left it. On the
     * tactics screen it is the copy being edited, saved with the rest.
     */
    private void writeOffset(Tactic t, int slot, double depth, double lateral) {
        t.setOffset(slot, depth, lateral);
        TeamSheet s = sheet.get();
        boolean sheetOwn = s != null && s.hasTactic() && s.getTactic() == t;
        if (s != null && !s.hasTactic() && tactic.get() != t && s.getShape() == t.getShape()) {
            s.applyTactic(t); // the board drew the sheet's plain tactic (a fresh one): the sheet carries it from now
            sheetOwn = true;
        }
        if (sheetOwn && club != null) {
            Tactic inForce = com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.active(club);
            if (inForce != null && inForce != t && inForce.getShape() == t.getShape()
                    && java.util.Objects.equals(inForce.getId(), t.getId())) {
                inForce.setOffset(slot, depth, lateral);
            }
        }
    }

    private static TacticBoardPanel.Order order(String id, String labelKey, boolean on, String greyedWhy) {
        return new TacticBoardPanel.Order(id, LanguageModLoader.getValue(labelKey), on, greyedWhy);
    }

    @Override
    public String toggleOrder(int slot, String orderId) {
        String closed = closed();
        if (closed != null) {
            return closed;
        }
        TeamSheet s = sheet.get();
        Long id = s == null ? null : s.getPlayerId(slot);
        if (id == null) {
            return LanguageModLoader.getValue("tac_board_empty_place");
        }
        SetPieceTakers named = s.getSetPieceTakers() == null ? new SetPieceTakers() : s.getSetPieceTakers().copy();
        switch (orderId) {
        case CORNER -> named.setCornerTakerId(id.equals(named.getCornerTakerId()) ? null : id);
        case FREE_KICK -> named.setFreeKickTakerId(id.equals(named.getFreeKickTakerId()) ? null : id);
        case LONG_THROW -> named.setLongThrowTakerId(id.equals(named.getLongThrowTakerId()) ? null : id);
        case PENALTY -> s.setPenaltyTakerId(id.equals(s.getPenaltyTakerId()) ? null : id);
        default -> {
            return null;
        }
        }
        s.setSetPieceTakers(named);
        return null;
    }

    // --------------------------------------------------------------------------------------------- the moves

    /** why {@code p} may not take place {@code slot} (null: he may); a man already in the eleven is not asked again */
    private String refusal(Player p, int slot) {
        TeamSheet s = sheet.get();
        if (s.isSelected(p.getId())) {
            return null; // already on the sheet: only moved
        }
        if (!TeamSheets.isAvailable(p)) {
            return LanguageModLoader.format("tac_board_refused_out", TeamSheets.nameOf(p),
                    LanguageModLoader.getValue(TeamSheets.reasonOut(p).labelKey()));
        }
        Match m = match();
        if (save != null && m != null) {
            if (TransferDeadline.barredIds(save, club, m).contains(p.getId())) {
                return TransferDeadline.whyLine(p, TransferDeadline.deadlineOf(m, save));
            }
            if (ForeignSheet.barredIds(save, club, m).contains(p.getId())) {
                return ForeignSheet.whyLine(p, club, save, m);
            }
            return ForeignSheet.refusal(s, club, save, m, slot, p);
        }
        return null;
    }

    private String closed() {
        if (!managed) {
            return LanguageModLoader.getValue("tac_board_readonly_committee");
        }
        return sameShape() ? null : LanguageModLoader.getValue("tac_board_readonly_shape");
    }

    @Override
    public String place(long man, int slot) {
        String closed = closed();
        if (closed != null) {
            return closed;
        }
        Player p = TeamSheets.squadById(club).get(man);
        if (p == null) {
            return LanguageModLoader.getValue("tac_board_no_such_man");
        }
        String why = refusal(p, slot);
        if (why != null) {
            return why;
        }
        TeamSheet s = sheet.get();
        remember();
        String before = nameAt(slot);
        s.setPlayerId(slot, man);
        lastDone = before == null ? LanguageModLoader.format("tac_board_moved", TeamSheets.nameOf(p), place(slot))
                : LanguageModLoader.format("tac_board_replaced", TeamSheets.nameOf(p), place(slot), before);
        return null;
    }

    @Override
    public String swap(int a, int b) {
        String closed = closed();
        if (closed != null) {
            return closed;
        }
        TeamSheet s = sheet.get();
        if (a == b || s.getPlayerId(a) == null) {
            return null;
        }
        Player p = TeamSheets.squadById(club).get(s.getPlayerId(a));
        Long other = s.getPlayerId(b);
        Player q = other == null ? null : TeamSheets.squadById(club).get(other);
        // the foreign limit counts the sheet as it will be: place b for p, place a for q (both men are on the sheet)
        Match m = match();
        if (save != null && m != null) {
            String why = p == null ? null : ForeignSheet.refusal(s, club, save, m, b, p);
            if (why == null && q != null) {
                why = ForeignSheet.refusal(s, club, save, m, a, q);
            }
            if (why != null) {
                return why;
            }
        }
        remember();
        s.setPlayerId(b, s.getPlayerId(a));
        lastDone = q == null ? LanguageModLoader.format("tac_board_moved", TeamSheets.nameOf(p), place(b))
                : LanguageModLoader.format("tac_board_swapped", TeamSheets.nameOf(p), TeamSheets.nameOf(q));
        return null;
    }

    @Override
    public String remove(int slot) {
        String closed = closed();
        if (closed != null) {
            return closed;
        }
        TeamSheet s = sheet.get();
        Long id = s.getPlayerId(slot);
        if (id == null) {
            return null;
        }
        Player p = TeamSheets.squadById(club).get(id);
        remember();
        s.setPlayerId(slot, null);
        lastDone = LanguageModLoader.format("tac_board_removed", p == null ? "" : TeamSheets.nameOf(p));
        return null;
    }

    private String nameAt(int slot) {
        Long id = sheet.get().getPlayerId(slot);
        Player p = id == null ? null : TeamSheets.squadById(club).get(id);
        return p == null ? null : TeamSheets.nameOf(p);
    }

    private String place(int slot) {
        List<com.rndmodgames.futtoboru.engine.positions.Place> places = PlaceWords.slots(
                sheet.get().getShape().slots(), com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), day());
        return LanguageModLoader.getValue(places.get(slot).labelKey(day()));
    }

    @Override
    public String lastDone() {
        return lastDone;
    }

    // ------------------------------------------------------------------------------------------------- undo

    private void remember() {
        TeamSheet s = sheet.get();
        if (s == null) {
            return;
        }
        List<Long> eleven = new ArrayList<>();
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            eleven.add(s.getPlayerId(i));
        }
        Tactic t = tactic.get();
        double[][] offsets = new double[TeamShape.SLOTS][];
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            offsets[i] = new double[] {t.offsetDepth(i), t.offsetLateral(i)};
        }
        undo.push(new Snapshot(s.getShape(), eleven, s.getCaptainId(), s.getBench(), offsets));
        while (undo.size() > UNDO_DEPTH) {
            undo.removeLast();
        }
    }

    @Override
    public boolean canUndo() {
        TeamSheet s = sheet.get();
        return !undo.isEmpty() && s != null && undo.peek().shape() == s.getShape();
    }

    @Override
    public String undo() {
        if (!canUndo()) {
            return LanguageModLoader.getValue("tac_board_nothing_to_undo");
        }
        Snapshot shot = undo.pop();
        TeamSheet s = sheet.get();
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            s.setPlayerId(i, null);
        }
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            if (shot.eleven().get(i) != null) {
                s.setPlayerId(i, shot.eleven().get(i));
            }
        }
        s.setCaptainId(shot.captain());
        s.setBench(shot.bench());
        Tactic t = tactic.get();
        if (t.getShape() == shot.shape()) { // REV65-11: the discs back where they stood
            for (int i = 0; i < TeamShape.SLOTS; i++) {
                if (t.offsetDepth(i) != shot.offsets()[i][0] || t.offsetLateral(i) != shot.offsets()[i][1]) {
                    writeOffset(t, i, shot.offsets()[i][0], shot.offsets()[i][1]);
                }
            }
        }
        return LanguageModLoader.getValue("tac_board_undone");
    }
}
