package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDate;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.committee.ComisionElections;
import com.rndmodgames.futtoboru.engine.era.BlocVote;
import com.rndmodgames.futtoboru.engine.era.ClubBoardElection;
import com.rndmodgames.futtoboru.engine.era.Needs;
import com.rndmodgames.futtoboru.engine.era.OfficeHolders;
import com.rndmodgames.futtoboru.engine.grounds.LimitedCompanies;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-08b (D89, D46): the club's election on the Committee screen. The next election's date, the three socios blocs and
 * how each leans as words + stars (the forecast of ASM-05), the platform the player would stand on, and the action to
 * stand (or withdraw), or the why line when he cannot. Lobbying and promises are reached from the Authorities page.
 */
public class ClubElectionCard {

    public static final String STAND_BUTTON = "club-election-stand";
    public static final String WITHDRAW_BUTTON = "club-election-withdraw";
    public static final String WHY = "club-election-why";

    private final SaveGame game;
    private final Club club;
    private final RandomSource rng;
    private final Runnable rebuild;
    private String focus = Needs.DIMS.get(0);

    public ClubElectionCard(SaveGame game, Club club, RandomSource rng, Runnable rebuild) {
        this.game = game;
        this.club = club;
        this.rng = rng;
        this.rebuild = rebuild;
    }

    boolean isFor(SaveGame g, Club c) {
        return g == game && c == club;
    }

    /** true when the card has something to say at this club: it elects, or it is a company (with the why) */
    public static boolean shown(SaveGame game, Club club) {
        return ClubBoardElection.elects(game, club) || ComisionElections.enabled(game) && LimitedCompanies.isCompany(club);
    }

    /** the key of the line saying why the player cannot stand, or null when he can */
    public static String whyNot(SaveGame game, Club club) {
        if (!ClubBoardElection.elects(game, club)) {
            return LimitedCompanies.isCompany(club) ? "asm_club_why_company" : "asm_club_why_none";
        }
        if (ClubBoardElection.standing(game, club) != null) {
            return "asm_club_why_standing";
        }
        if (ClubBoardElection.next(game, club) == null) {
            return "asm_club_why_president";
        }
        if (game.getGameDate() == null || ComisionElections.nextDate(club, game.getGameDate().toLocalDate()) == null) {
            return "asm_club_why_nodate";
        }
        return null;
    }

    public VisTable build() {
        VisTable card = Cards.card();
        float wide = UiTheme.size("text.wrap.narrow");
        Cards.section(card, LanguageModLoader.getValue("asm_club_heading"), 2);
        String why = whyNot(game, club);
        if (!ClubBoardElection.elects(game, club)) {
            line(card, LanguageModLoader.getValue(why), WHY, wide);
            return card;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        LocalDate when = ComisionElections.nextDate(club, today);
        String office = ClubBoardElection.held(game, club);
        if (!ClubBoardElection.NONE.equals(office)) {
            line(card, LanguageModLoader.format("asm_club_held", LanguageModLoader.getValue(postKey(office))), null, wide);
        }
        String[] st = ClubBoardElection.standing(game, club);
        String next = ClubBoardElection.next(game, club);
        if (when != null) {
            line(card, LanguageModLoader.format("asm_club_next", GameFormat.mediumDate(when)), null, wide);
        }
        if (st != null) {
            line(card, LanguageModLoader.format("asm_club_you_stand", LanguageModLoader.getValue(postKey(st[0])),
                    OfficeHolders.word("asm_need_", st[1])), null, wide);
            focus = st[1];
        } else if (next != null) {
            line(card, LanguageModLoader.format("asm_club_can_stand", LanguageModLoader.getValue(postKey(next))), null, wide);
        }
        // the platform: the need he would put first
        if (next != null && st == null) {
            VisSelectBox<String> box = new VisSelectBox<>();
            String[] names = new String[Needs.DIMS.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = OfficeHolders.word("asm_need_", Needs.DIMS.get(i));
            }
            box.setItems(names);
            box.setSelectedIndex(Math.max(0, Needs.DIMS.indexOf(focus)));
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    focus = Needs.DIMS.get(box.getSelectedIndex());
                    rebuild.run();
                }
            });
            VisTable pick = new VisTable();
            pick.add(new WrapLabel(LanguageModLoader.getValue("asm_club_platform"))).left().padRight(UiTheme.space("xs"));
            pick.add(box).left();
            card.add(pick).colspan(2).left().row();
        }
        // how each bloc leans (words + stars): the forecast of ASM-05, with his platform when he has one
        if (when != null) {
            List<BlocVote.Option> options = ClubBoardElection.options(club, when, rng,
                    st != null ? st[1] : next != null ? focus : null);
            for (BlocVote.Stance s : BlocVote.stances(ClubBoardElection.groups(game, club), options)) {
                line(card, BlocVote.forecastText(s, options, Needs.knowledge(game, s.group().id(), today)), null, wide);
            }
        }
        if (st != null) {
            VisTextButton w = new VisTextButton(LanguageModLoader.getValue("asm_club_withdraw"));
            w.setName(WITHDRAW_BUTTON);
            w.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    ClubBoardElection.withdraw(game);
                    rebuild.run();
                }
            });
            card.add(w).colspan(2).left().row();
        } else {
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(
                    ClubBoardElection.PRESIDENT.equals(next) ? "asm_club_stand_president" : "asm_club_stand_board"));
            b.setName(STAND_BUTTON);
            b.setDisabled(why != null);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!b.isDisabled() && ClubBoardElection.stand(game, focus)) {
                        rebuild.run();
                    }
                }
            });
            card.add(b).colspan(2).left().row();
            if (why != null) {
                line(card, LanguageModLoader.getValue(why), WHY, wide);
            }
        }
        line(card, LanguageModLoader.getValue("asm_club_lobby_hint"), null, wide);
        return card;
    }

    private static String postKey(String office) {
        return ClubBoardElection.BOARD.equals(office) ? "asm_club_office_board" : "asm_club_office_president";
    }

    private static void line(VisTable card, String text, String name, float wide) {
        VisLabel l = Cards.prose(text, "text.primary");
        if (name != null) {
            l.setName(name);
        }
        card.add(l).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
    }
}
