package com.rndmodgames.futtoboru.tables.main;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Knowledge;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.main.FindData.Entry;
import com.rndmodgames.futtoboru.tables.main.FindData.Figure;
import com.rndmodgames.futtoboru.tables.main.FindData.Kind;
import com.rndmodgames.futtoboru.tables.main.FindData.Man;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * QOL-11 / LINK-05: one Find box in the top bar for men, people (staff, the secretary), clubs, competitions
 * (leagues and cups), letters and the secretary's notes. Type a word: a list drops
 * under the box (at most {@link FindData#MAX_HITS}); click a line, or press Enter for the first, to open it. The key
 * {@code /} puts the cursor in the box, Esc empties it. The data work is {@link FindData}.
 */
public class FindBox extends VisTable {

    private final Futtoboru game;
    private final Stage stage;
    private final Supplier<MainMenuManager> menu;
    private final VisTextField field = new VisTextField();
    private final VisTable popup = new VisTable();
    private List<Entry<Runnable>> entries = new ArrayList<>();

    public FindBox(Futtoboru game, Stage stage, Supplier<MainMenuManager> menu) {
        this.game = game;
        this.stage = stage;
        this.menu = menu;
        field.setMessageText(LanguageModLoader.getValue("find_hint"));
        field.setTextFieldFilter((f, c) -> c != '/');
        field.setTextFieldListener((f, c) -> {
            if (c == '\r' || c == '\n') {
                openFirst();
            } else {
                refresh();
            }
        });
        field.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Keys.ESCAPE) {
                    emptyBox();
                    return true;
                }
                return false;
            }
        });
        add(field).prefWidth(UiTheme.size("col.wide")).minWidth(UiTheme.size("col.value")); // PT1-03: narrower at 1280x720; PT-FIX-SQUASH: narrower still on a match day
        // a touch outside the box and its list closes the list
        stage.addCaptureListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                Actor target = event.getTarget();
                if (popup.getStage() != null && target != null && !target.isDescendantOf(popup)
                        && !target.isDescendantOf(field)) {
                    close();
                }
                return false;
            }
        });
    }

    /** The key {@code /}: the cursor into the box, the word list built fresh. */
    public void focus() {
        entries = gather();
        stage.setKeyboardFocus(field);
        field.selectAll();
    }

    private void emptyBox() {
        field.setText("");
        close();
        stage.setKeyboardFocus(null);
    }

    private void close() {
        popup.remove();
    }

    private void openFirst() {
        List<Entry<Runnable>> hits = FindData.search(entries, field.getText());
        if (!hits.isEmpty()) {
            open(hits.get(0));
        }
    }

    private void open(Entry<Runnable> hit) {
        emptyBox();
        hit.ref().run();
    }

    private void refresh() {
        if (entries.isEmpty()) {
            entries = gather();
        }
        String query = field.getText();
        close();
        if (FindData.fold(query).isEmpty()) {
            return;
        }
        List<Entry<Runnable>> hits = FindData.search(entries, query);
        VisTable list = new VisTable(true);
        list.defaults().left();
        if (hits.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("find_none"));
            none.setColor(UiTheme.color("text.muted"));
            list.add(none);
        }
        for (Entry<Runnable> hit : hits) {
            VisLabel kind = new WrapLabel(LanguageModLoader.getValue(kindKey(hit.kind())));
            kind.setColor(UiTheme.color("text.muted"));
            list.add(kind).width(UiTheme.size("col.short")).padRight(UiTheme.space("sm"));
            LinkLabel link = new LinkLabel(hit.label());
            link.setListener(url -> open(hit));
            list.add(link).left();
            VisLabel detail = new WrapLabel(hit.detail() == null ? "" : hit.detail());
            detail.setColor(UiTheme.color("text.secondary"));
            list.add(detail).left().padLeft(UiTheme.space("sm"));
            list.row();
        }
        popup.clear();
        popup.add(Cards.wrap(list));
        popup.pack();
        Vector2 at = field.localToStageCoordinates(new Vector2(0, 0));
        popup.setPosition(Math.min(at.x, stage.getWidth() - popup.getWidth()), at.y - popup.getHeight());
        stage.addActor(popup);
    }

    private static String kindKey(Kind kind) {
        return switch (kind) {
            case MAN -> "find_kind_man";
            case PERSON -> "find_kind_person";
            case CLUB -> "find_kind_club";
            case COMPETITION -> "find_kind_competition";
            case LETTER -> "find_kind_letter";
            case NOTE -> "find_kind_note";
        };
    }

    // ------------------------------------------------------------------------------------------- the words

    /**
     * Everything findable now: men the club knows of (and noted ones), the staff persons it knows (LINK-05), every
     * club, every competition (leagues and cups), the inbox's letters. Never an unknown man.
     */
    private List<Entry<Runnable>> gather() {
        SaveGame save = game.getSession().getGame();
        List<Entry<Runnable>> out = new ArrayList<>();
        if (save == null) {
            return out;
        }
        Set<Long> known = knownMen(save);
        List<Man<Runnable>> men = new ArrayList<>();
        for (Player p : save.getAllPlayers()) {
            if (p == null || p.getPerson() == null || p.getId() == null) {
                continue;
            }
            Club club = p.getPerson().getCurrentClubId() == null ? null
                    : save.getClubById(p.getPerson().getCurrentClubId());
            String name = ((p.getPerson().getName() == null ? "" : p.getPerson().getName()) + " "
                    + (p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname())).trim();
            men.add(new Man<>(name, club == null ? "" : club.getName(), known.contains(p.getId()),
                    save.getPlayerNote(p.getId()), () -> {
                        MainMenuManager m = menu.get();
                        if (m != null) {
                            m.setSelectedPlayer(p);
                            m.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                        }
                    }));
        }
        out.addAll(FindData.men(men));
        out.addAll(FindData.persons(knownPersons(save)));
        for (Club c : save.getAllClubs()) {
            if (c != null && c.getName() != null) {
                out.add(new Entry<>(Kind.CLUB, c.getName(), "", c.getName(), () -> {
                    MainMenuManager m = menu.get();
                    if (m != null) {
                        m.setSelectedClubForDetail(c);
                        m.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                    }
                }));
            }
        }
        // LINK-05: the competitions (leagues and cups), public knowledge, open through the menu routing
        if (save.getMainAuthority() != null && save.getMainAuthority().getLeagues() != null) {
            for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(save)) {
                if (league != null && league.getName() != null) {
                    out.add(new Entry<>(Kind.COMPETITION, league.getName(), "", league.getName(), () -> {
                        MainMenuManager m = menu.get();
                        if (m != null) {
                            EntityLink.openLeague(m, league);
                        }
                    }));
                }
            }
        }
        if (save.getAllCups() != null) {
            for (Competition cup : save.getAllCups()) {
                if (cup != null && cup.getName() != null) {
                    out.add(new Entry<>(Kind.COMPETITION, cup.getName(), "", cup.getName(), () -> {
                        MainMenuManager m = menu.get();
                        if (m != null) {
                            EntityLink.openCup(m, cup);
                        }
                    }));
                }
            }
        }
        MainMenuManager m0 = menu.get();
        if (m0 != null && m0.getInboxScreenTable() != null) {
            for (Message letter : m0.getInboxScreenTable().findable()) {
                String title = letter.getTitle() == null ? "" : letter.getTitle();
                String date = letter.getMessageTime() == null ? ""
                        : GameFormat.date(letter.getMessageTime().toLocalDate(), GameFormat.MEDIUM);
                out.add(new Entry<>(Kind.LETTER, title, date, title, () -> {
                    MainMenuManager m = menu.get();
                    if (m != null) {
                        m.setActiveMainScreen(GameScreenId.INBOX);
                        m.getInboxScreenTable().openLetter(letter);
                    }
                }));
            }
        }
        return out;
    }

    /** The men the club knows of: its own squad, its shortlist and anyone its observers have watched. */
    private static Set<Long> knownMen(SaveGame save) {
        Set<Long> known = new HashSet<>();
        Club mine = save.getCurrentClub();
        if (mine != null) {
            for (Player p : mine.getPlayers()) {
                if (p != null && p.getId() != null) {
                    known.add(p.getId());
                }
            }
            for (ShortlistEntry e : Shortlists.listed(save, mine)) {
                known.add(e.getPlayer());
            }
        }
        for (Knowledge k : save.getKnowledge()) {
            if (k.getMinutes() > 0f) {
                known.add(k.getPlayer());
            }
        }
        return known;
    }

    /**
     * LINK-05: the real {@code Person} objects the player has come across and may look up: the owner (his own
     * secretary persona) and the staff of his own club (the trainer, and any other staff posts). These are the men the
     * Committee and Training screens already show him; a person he has never met (another club's staff, an undiscovered
     * man) is never listed, so Find leaks nothing. Players and candidates are men, handled by {@link #knownMen}.
     */
    private List<Figure<Runnable>> knownPersons(SaveGame save) {
        List<Figure<Runnable>> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        Person owner = save.getOwner();
        if (owner != null && owner.getId() != null && seen.add(owner.getId())) {
            out.add(figure(save, owner));
        }
        Club mine = save.getCurrentClub();
        if (mine != null && mine.getStaff() != null) {
            for (Long personId : mine.getStaff().values()) {
                if (personId == null || !seen.add(personId)) {
                    continue;
                }
                Person staff = personById(save, personId);
                if (staff != null) {
                    out.add(figure(save, staff));
                }
            }
        }
        return out;
    }

    /** A {@link Figure} for a known person: his name, his club as the second line, opening his generic person page. */
    private Figure<Runnable> figure(SaveGame save, Person person) {
        String name = ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getLastname() == null ? "" : person.getLastname())).trim();
        Club club = person.getCurrentClubId() == null ? null : save.getClubById(person.getCurrentClubId());
        return new Figure<>(name, club == null ? "" : club.getName(), true, () -> {
            MainMenuManager m = menu.get();
            if (m != null) {
                EntityLink.openPerson(m, person);
            }
        });
    }

    private static Person personById(SaveGame save, Long id) {
        if (id == null || save.getAllPersons() == null) {
            return null;
        }
        for (Person p : save.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }
}
