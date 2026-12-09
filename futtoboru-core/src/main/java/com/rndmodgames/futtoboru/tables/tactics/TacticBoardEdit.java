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
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.positions.PlaceWords;
import com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet;
import com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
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

    private record Snapshot(TeamShape shape, List<Long> eleven, Long captain, List<Long> bench) {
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
            rows.add(new TacticBoardPanel.Man(p.getId(), label, in,
                    why != Availability.Reason.AVAILABLE ? LanguageModLoader.getValue(why.labelKey()) : null));
        }
        String readOnly = !managed ? LanguageModLoader.getValue("tac_board_readonly_committee")
                : !sameShape() ? LanguageModLoader.getValue("tac_board_readonly_shape") : null;
        return new TacticBoardPanel.Content(TacticBoardModel.of(tactic.get(), s, club, day()), rows, readOnly == null,
                readOnly);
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
        List<Long> eleven = new ArrayList<>();
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            eleven.add(s.getPlayerId(i));
        }
        undo.push(new Snapshot(s.getShape(), eleven, s.getCaptainId(), s.getBench()));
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
        return LanguageModLoader.getValue("tac_board_undone");
    }
}
