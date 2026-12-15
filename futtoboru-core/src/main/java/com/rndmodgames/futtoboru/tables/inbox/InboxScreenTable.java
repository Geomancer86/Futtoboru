package com.rndmodgames.futtoboru.tables.inbox;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * Inbox Screen Table v2
 * 
 * Enhanced inbox system with message list, detail view, and category filtering.
 * 
 * @author Geomancer86
 */
public class InboxScreenTable extends VisTable {

    //
    Game game;
    SaveGame currentGame;
    private com.rndmodgames.futtoboru.menu.MainMenuManager menuManager = null;
    
    // Selected message
    private Message selectedMessage = null;
    /** U-21: true while the selected letter is open full width (the list and filters hidden, Back to list on top) */
    private boolean reading = false;
    
    // Current filter
    private InboxData.Tab tab = InboxData.Tab.ALL; // F-19: the open tab
    /** QOL-14: true while the Filed view is open (the filed letters instead of the tab's) */
    private boolean filedView = false;
    /** NP-02: the back-numbers page of the papers (instead of the tray); kept while the screen is rebuilt */
    private BackNumbersView backNumbers = null;
    /** DEL-01c: the secretary's-desk overview page (instead of the tray); kept while the screen is rebuilt */
    private DeskOverview desk = null;
    /** QOL-14: what is typed in the tray's search field */
    private String query = "";
    private final com.kotcrab.vis.ui.widget.VisTextField searchField = new com.kotcrab.vis.ui.widget.VisTextField();
    /** UXP-01: the kind filter beside the search (null: every kind) */
    private InboxData.Kind kindFilter = null;
    private final com.kotcrab.vis.ui.widget.VisSelectBox<String> kindBox = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
    private final VisLabel listCount = new WrapLabel("", UiTheme.style("label.small"));
    
    // Layout components
    private VisTable filtersTable = null;
    private VisTable messagesListTable = null;
    private VisScrollPane messagesScrollPane = null;
    private VisTable messageDetailTable = null;
    private VisScrollPane messageDetailScrollPane = null;
    
    // Date formatter
    private DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language
    
    public InboxScreenTable(Game parent) {
        
        // auto margins
        super(true);
        
        //
        this.game = parent;
        this.currentGame = ((Futtoboru)game).getSession().getGame();
        
        // Initialize layout components
        filtersTable = new VisTable(true);
        messagesListTable = new VisTable(true);
        messageDetailTable = new VisTable(true);
        
        // Wrap in scroll panes
        messagesScrollPane = UiScroll.vertical(messagesListTable);
        messagesScrollPane.setFadeScrollBars(false);
        messagesScrollPane.setScrollingDisabled(true, false); // U-12: rows fit the column (long titles end in "..."), dates stay visible
        
        // U-21: the letter on a page of a readable width, centred in the content area (its one scroll)
        VisTable letterPage = new VisTable();
        letterPage.top();
        letterPage.add(messageDetailTable).growX().top().maxWidth(UiTheme.size("inbox.letter.w") * (com.rndmodgames.futtoboru.ui.UiScale.isWide() ? 4f / 3f : 1f)
                        + (com.rndmodgames.futtoboru.ui.UiScale.isWide() ? UiTheme.size("inbox.side.w") + UiTheme.space("md") : 0f))
                .pad(UiTheme.space("xs"));
        messageDetailScrollPane = UiScroll.vertical(letterPage);
        messageDetailScrollPane.setFadeScrollBars(false);
        
        // QOL-14: the tray's search field filters the shown list as the secretary types (only the list is rebuilt,
        // so the field keeps the keyboard)
        searchField.setName("inbox-search");
        searchField.setMessageText(LanguageModLoader.getValue("inbox_search_hint"));
        searchField.setTextFieldListener((field, c) -> {
            query = field.getText();
            refreshList();
        });
        listCount.setColor(UiTheme.color("text.secondary"));
        // UXP-01: every kind, then letters, wires, papers and circulars
        kindBox.setName("inbox-kind");
        String[] kinds = new String[InboxData.Kind.values().length + 1];
        kinds[0] = LanguageModLoader.getValue("inbox_kind_all");
        kinds[InboxData.Kind.LETTER.ordinal() + 1] = LanguageModLoader.getValue("inbox_kind_letter");
        kinds[InboxData.Kind.TELEGRAM.ordinal() + 1] = LanguageModLoader.getValue("inbox_kind_telegram");
        kinds[InboxData.Kind.NEWSPAPER.ordinal() + 1] = LanguageModLoader.getValue("inbox_kind_newspaper");
        kinds[InboxData.Kind.CIRCULAR.ordinal() + 1] = LanguageModLoader.getValue("inbox_kind_circular");
        kindBox.setItems(kinds);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(kindBox, "tip_inbox_kind");
        kindBox.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                int at = kindBox.getSelectedIndex();
                kindFilter = at <= 0 ? null : InboxData.Kind.values()[at - 1];
                refreshList();
            }
        });

        // Load screen
        updateDynamicComponents();
    }
    
    public void setMenuManager(com.rndmodgames.futtoboru.menu.MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** U-21: back to the message list (the menu's Inbox entry); the last letter stays highlighted in the list */
    public void showList() {
        reading = false;
    }

    /** U-21: true while a letter is open full width */
    public boolean isReading() {
        return reading && selectedMessage != null;
    }

    /** U-21: opens {@code message} full width and marks it read */
    void open(Message message) {
        backNumbers = null; // NP-02
        desk = null; // DEL-01c
        selectedMessage = message;
        reading = message != null;
        if (message != null && (message.getIsRead() == null || !message.getIsRead())) {
            message.setIsRead(true);
        }
        messageDetailScrollPane.setScrollY(0f);
        updateDynamicComponents();
    }

    /** QOL-11: the letters the inbox lists (delivered, not deleted, relevant to the player's club) */
    public List<Message> findable() {
        List<Message> out = new ArrayList<>();
        if (currentGame == null || currentGame.getAllMessages() == null) {
            return out;
        }
        for (Message m : currentGame.getAllMessages()) {
            if (m != null && !m.isScheduled() && (m.getIsDeleted() == null || !m.getIsDeleted())
                    && isMessageRelevantToPlayer(m)) {
                out.add(m);
            }
        }
        return out;
    }

    /** QOL-14: types {@code text} into the tray's search field (what a key press in it does) */
    public void setSearch(String text) {
        searchField.setText(text == null ? "" : text);
        query = searchField.getText();
        refreshList();
    }

    /** UXP-01: picks a kind in the kind filter (null: every kind) */
    public void setKind(InboxData.Kind kind) {
        kindBox.setSelectedIndex(kind == null ? 0 : kind.ordinal() + 1);
        kindFilter = kind;
        refreshList();
    }

    /** QOL-14: opens (true) or closes (false) the Filed view */
    public void showFiled(boolean filed) {
        backNumbers = null; // NP-02
        desk = null; // DEL-01c
        filedView = filed;
        reading = false;
        updateDynamicComponents();
    }

    /** NP-02: opens (true) or closes (false) the back-numbers page of the papers */
    public void showBackNumbers(boolean show) {
        reading = false;
        filedView = false;
        desk = null; // DEL-01c
        backNumbers = !show ? null : backNumbers != null ? backNumbers : new BackNumbersView(currentGame,
                com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance() == null
                        ? com.rndmodgames.futtoboru.engine.messages.Press.none()
                        : com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getPress());
        updateDynamicComponents();
    }

    /** DEL-01c: opens (true) or closes (false) the secretary's-desk overview */
    public void showDesk(boolean show) {
        reading = false;
        filedView = false;
        backNumbers = null;
        desk = show ? new DeskOverview(currentGame, ((Futtoboru) game).random()) : null;
        updateDynamicComponents();
    }

    /** DEL-01c: true while the desk overview is open */
    public boolean isDeskView() {
        return desk != null;
    }

    /** NP-02: true while the back-numbers page is open */
    public boolean isBackNumbersView() {
        return backNumbers != null;
    }

    /** QOL-14: true while the Filed view is open */
    public boolean isFiledView() {
        return filedView;
    }

    /** QOL-14: the letters the list shows now (the tab or the Filed view, narrowed by the search) */
    public List<Message> shownLetters() {
        return getFilteredMessages();
    }

    /** QOL-11: opens one letter full width (call after the Inbox is the active screen) */
    public void openLetter(Message message) {
        open(message);
    }

    /** U-20 polish: the theme of the rows (null: VisUI's toggle buttons) */
    private com.rndmodgames.futtoboru.ui.shell.ShellSkin skin;

    public void setSkin(com.rndmodgames.futtoboru.ui.shell.ShellSkin skin) {
        this.skin = skin;
    }

    /** a selectable row: the theme's list row (flat, the accent bar when checked), or VisUI's toggle */
    private Button rowButton(boolean checked) {
        Button.ButtonStyle style = skin != null ? skin.listRowStyle
                : com.kotcrab.vis.ui.VisUI.getSkin().get("toggle",
                        com.kotcrab.vis.ui.widget.VisTextButton.VisTextButtonStyle.class);
        Button row = new Button(style);
        row.setProgrammaticChangeEvents(false);
        row.setChecked(checked);
        return row;
    }

    /** a label in a token colour (labels inside a button keep the colour they are given) */
    /** the title without its own date in brackets: the date column says it (QOL2-U5) */
    private static String ownTitle(Message message) {
        return GameFormat.withoutOwnDate(message.getTitle(),
                message.getMessageTime() == null ? null : message.getMessageTime().toLocalDate());
    }

    private static VisLabel label(String text, String colorToken, boolean small) {
        VisLabel label = small ? new WrapLabel(text, UiTheme.style("label.small")) : new WrapLabel(text);
        label.setColor(UiTheme.color(colorToken));
        return label;
    }

    /**
     * Select a message by message type (e.g., "LEAGUE_DRAW")
     * This is used when navigating from the main button to show a specific message
     * 
     * @param messageType The message type to select (e.g., "LEAGUE_DRAW")
     */
    public void selectMessageByType(String messageType) {
        if (messageType == null || currentGame == null || currentGame.getAllMessages() == null) {
            return;
        }

        // Find the first unread message of this type
        for (Message message : currentGame.getAllMessages()) {
            if (message != null && 
                message.getMessageType() != null && 
                message.getMessageType().equals(messageType) &&
                (message.getIsRead() == null || !message.getIsRead()) &&
                (message.getIsDeleted() == null || !message.getIsDeleted()) &&
                isMessageRelevantToPlayer(message)) {
                
                // U-21: the letter opens full width (it is not marked read until the player opens it)
                selectedMessage = message;
                reading = true;
                messageDetailScrollPane.setScrollY(0f);
                updateDynamicComponents();
                return;
            }
        }
    }

    /** BUG-01: opens {@code message} full width (the letter that stopped a "Continue to next event" run). */
    public void selectMessage(Message message) {
        if (message == null) {
            return;
        }
        selectedMessage = message;
        reading = true;
        messageDetailScrollPane.setScrollY(0f);
        updateDynamicComponents();
    }

    /**
     * Update inbox display with current messages
     */
    public void updateDynamicComponents() {
        
        // Refresh currentGame reference to avoid stale references
        this.currentGame = ((Futtoboru)game).getSession().getGame();
        
        // keep the list where it was scrolled to (a click on a row rebuilds the screen)
        float keptScrollY = messagesScrollPane.getScrollY();

        // Clear all tables
        this.clear();
        filtersTable.clear();
        messagesListTable.clear();
        messageDetailTable.clear();
        
        // Get messages to display
        List<Message> messagesToDisplay = getFilteredMessages();
        
        // ========================================
        // LEFT PANEL: Filters
        // ========================================
        // U-20 polish: the filters as a list of selectable rows (the name left, the unread count right), not boxed buttons
        filtersTable.top().left();
        filtersTable.defaults().growX().left();
        filtersTable.add(label(LanguageModLoader.getValue("inbox_filters"), "text.secondary", true))
                .padBottom(UiTheme.space("xs")).row();

        // F-19: the tabs, each with its unread count, then "Mark all read"
        java.util.Map<InboxData.Tab, Integer> unread = InboxData.unreadCounts(relevantMessages());
        unread.put(InboxData.Tab.TO_ANSWER, toAnswer().size()); // DESK-01b: read or not, until answered
        for (InboxData.Tab t : InboxData.Tab.values()) {
            int n = unread.get(t);
            boolean on = !filedView && backNumbers == null && desk == null && tab == t;
            Button tabButton = rowButton(on);
            tabButton.add(label(LanguageModLoader.getValue(t.key), on ? "selection" : "text.primary", false))
                    .left().growX();
            if (n > 0) {
                tabButton.add(label(String.valueOf(n), "text.secondary", true)).right().padLeft(UiTheme.space("xs"));
            }
            tabButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    tab = t;
                    filedView = false; // QOL-14: a tab is the tray again
                    backNumbers = null; // NP-02
                    desk = null; // DEL-01c
                    updateDynamicComponents();
                }
            });
            filtersTable.add(tabButton).padBottom(UiTheme.space("xxs")).row();
        }
        // QOL-14: the Filed view, a toggle under the tabs (its count is of the filed letters)
        int filedCount = InboxData.filed(relevantMessages()).size();
        Button filedButton = rowButton(filedView);
        filedButton.setName("inbox-filed");
        filedButton.add(label(LanguageModLoader.getValue("inbox_filed"), filedView ? "selection" : "text.primary", false))
                .left().growX();
        if (filedCount > 0) {
            filedButton.add(label(String.valueOf(filedCount), "text.secondary", true)).right().padLeft(UiTheme.space("xs"));
        }
        filedButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                showFiled(!filedView);
            }
        });
        filtersTable.add().height(UiTheme.space("xs")).row();
        filtersTable.add(filedButton).padBottom(UiTheme.space("xxs")).row();
        // NP-02: the back numbers of the papers, a toggle under the Filed view
        boolean backOn = backNumbers != null;
        Button backButton = rowButton(backOn);
        backButton.setName("inbox-back-numbers");
        backButton.add(label(LanguageModLoader.getValue("paper_back_title"), backOn ? "selection" : "text.primary", false))
                .left().growX();
        backButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                showBackNumbers(!isBackNumbersView());
            }
        });
        filtersTable.add(backButton).padBottom(UiTheme.space("xxs")).row();
        // DEL-01c: the secretary's desk, who answers which letters (a toggle under the back numbers)
        boolean deskOn = desk != null;
        Button deskButton = rowButton(deskOn);
        deskButton.setName("inbox-desk");
        deskButton.add(label(LanguageModLoader.getValue("desk_view_tab"), deskOn ? "selection" : "text.primary", false))
                .left().growX();
        deskButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                showDesk(!isDeskView());
            }
        });
        filtersTable.add(deskButton).padBottom(UiTheme.space("xxs")).row();

        filtersTable.add().height(UiTheme.space("sm")).row();
        VisTextButton markAll = new VisTextButton(LanguageModLoader.getValue("inbox_mark_all_read"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(markAll, "tip_ux_inbox_mark_all");
        markAll.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                int n = InboxData.markAllRead(relevantMessages(), tab);
                updateDynamicComponents();
            }
        });
        if (!filedView) { // QOL-14: filed letters are read already
            filtersTable.add(markAll).fill(false, false).left().row();
        }

        // ========================================
        // MIDDLE PANEL: Message List
        // ========================================
        fillList(messagesToDisplay);

        // NP-02: the back-numbers page takes the content area, the filters stay (DEL-01c: so does the desk)
        if (backNumbers != null || desk != null) {
            messageDetailTable.top().left();
            messageDetailTable.defaults().left();
            messageDetailTable.add(backNumbers != null ? backNumbers : desk).growX().minWidth(UiTheme.space("none"))
                    .prefWidth(UiTheme.space("none"));
            this.row();
            this.add(filtersTable).width(UiTheme.size("inbox.filters.w")).fillY().top();
            this.add(messageDetailScrollPane).grow().top().minWidth(UiTheme.space("none"))
                    .prefWidth(UiTheme.space("none"));
            return;
        }

        // U-21: a selected letter opens full width in the content area, with Back to list (the side-by-side pane was
        // too narrow to read); the list and its filters come back with Back to list or the menu's Inbox
        if (isReading()) {
            messageDetailTable.top().left();
            messageDetailTable.defaults().left();
            displayMessageDetail(selectedMessage);
            this.row();
            this.add(readingBar(messagesToDisplay)).growX().padBottom(UiTheme.space("xs"));
            this.row();
            this.add(messageDetailScrollPane).grow();
            return;
        }

        // ========================================
        // LAYOUT: filters | list (the list takes the rest of the width)
        // ========================================
        // U-20 polish: the list's title over its scroll pane (it stays when the list scrolls)
        VisTable listColumn = new VisTable();
        // QOL-14: the search field over the list, then the list's title
        listColumn.add(searchField).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs"))
                .padLeft(UiTheme.space("xs"));
        listColumn.add(kindBox).padBottom(UiTheme.space("xs")).padLeft(UiTheme.space("xs"));
        listColumn.row();
        listColumn.add(listCount).left().colspan(2).padBottom(UiTheme.space("xs")).padLeft(UiTheme.space("xs"));
        listColumn.row();
        listColumn.add(messagesScrollPane).grow().colspan(2);

        this.row();
        this.add(filtersTable).width(UiTheme.size("inbox.filters.w")).fillY().top();
        // pref width 0: the list asks for no width of its own (its rows' full titles made the screen wider than the
        // content area), grow then gives it exactly what the filters leave
        this.add(listColumn).grow().fillY().top().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));

        messagesScrollPane.layout();
        messagesScrollPane.setScrollY(keptScrollY);
        messagesScrollPane.updateVisualScroll();
    }
    
    /** QOL-14: the list's rows and its title for {@code shown}; an empty list says why it is empty */
    private void fillList(List<Message> shown) {
        messagesListTable.clear();
        messagesListTable.top().left();
        messagesListTable.defaults().growX().left();
        String title = filedView ? LanguageModLoader.format("inbox_filed_title", shown.size())
                : InboxData.listTitle(shown);
        listCount.setText(title);
        if (shown.isEmpty()) {
            boolean searching = !com.rndmodgames.futtoboru.tables.main.FindData.fold(query).isEmpty();
            String empty = searching ? LanguageModLoader.format("inbox_search_none", query.trim())
                    : kindFilter != null ? LanguageModLoader.getValue("inbox_kind_none")
                    : filedView ? LanguageModLoader.getValue("inbox_filed_empty")
                    : tab == InboxData.Tab.TO_ANSWER ? LanguageModLoader.getValue("inbox_empty_to_answer")
                    : tab == InboxData.Tab.ALL ? LanguageModLoader.getValue("inbox_empty_tray")
                    : LanguageModLoader.getValue("inbox_empty_tab");
            VisLabel none = label(empty, "text.muted", false);
            none.setName("inbox-empty");
            none.setWrap(true);
            messagesListTable.add(none).pad(UiTheme.space("sm")).minWidth(UiTheme.space("none")).row();
        } else {
            for (Message message : shown) { // already in InboxData order
                addMessageToList(message);
            }
        }
    }

    /** QOL-14: the list again after a key in the search field (the field, the filters and the scroll stay) */
    private void refreshList() {
        if (isReading()) {
            return;
        }
        fillList(getFilteredMessages());
        messagesScrollPane.setScrollY(0f);
    }

    /** QOL-14: File away (disabled with the reason while the letter wants an answer), or Put back for a filed one */
    private VisTextButton fileButton(Message message) {
        boolean filed = InboxData.isFiled(message);
        String text = filed ? LanguageModLoader.getValue("inbox_unfile") : LanguageModLoader.getValue("inbox_file_away");
        VisTextButton button = new VisTextButton(text);
        button.setName(filed ? "inbox-unfile" : "inbox-file-away");
        if (!filed && !InboxData.canFile(currentGame, message, today())) {
            button.setDisabled(true);
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, "inbox_file_needs_reply");
        }
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (button.isDisabled()) {
                    return;
                }
                if (filed) {
                    InboxData.unfile(message);
                } else {
                    InboxData.file(currentGame, message, today());
                }
                showList();
                updateDynamicComponents();
                if (menuManager != null) {
                    menuManager.refreshInboxBadge();
                }
            }
        });
        return button;
    }

    private java.time.LocalDate today() {
        return currentGame != null && currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null;
    }

    /** UXP-13: names of the buttons to the previous and next letter that waits for an answer */
    static final String PREV_UNANSWERED = "inbox-prev-unanswered";
    static final String NEXT_UNANSWERED = "inbox-next-unanswered";

    /** U-21: Back to list, the letter's place in the list, Previous / Next */
    private VisTable readingBar(List<Message> shown) {
        VisTable bar = new VisTable(true);
        VisTextButton back = new VisTextButton(LanguageModLoader.getValue("inbox_back_to_list"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(back, "tip_ux_inbox_back");
        back.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                showList();
                updateDynamicComponents();
            }
        });
        bar.add(back).left();
        bar.add().expandX();
        int at = shown.indexOf(selectedMessage);
        if (at >= 0) {
            bar.add(label(LanguageModLoader.format("inbox_position", at + 1, shown.size()), "text.secondary", true))
                    .right().padRight(UiTheme.space("sm"));
        }
        bar.add(stepButton("inbox_previous_letter", neighbour(shown, at, -1))).right();
        bar.add(stepButton("inbox_next_letter", neighbour(shown, at, 1))).right();
        // UXP-13: the nearest letter before and after this one that still wants an answer
        VisTextButton prevAsk = stepButton("inbox_previous_unanswered",
                InboxData.unansweredNeighbour(currentGame, shown, at, -1, today()));
        prevAsk.setName(PREV_UNANSWERED);
        VisTextButton nextAsk = stepButton("inbox_next_unanswered",
                InboxData.unansweredNeighbour(currentGame, shown, at, 1, today()));
        nextAsk.setName(NEXT_UNANSWERED);
        bar.add(prevAsk).right().padLeft(UiTheme.space("sm"));
        bar.add(nextAsk).right();
        return bar;
    }

    /** the message {@code step} rows from {@code at} in the shown list, or null at either end (or when not in it) */
    static Message neighbour(List<Message> shown, int at, int step) {
        int to = at + step;
        return at >= 0 && to >= 0 && to < shown.size() ? shown.get(to) : null;
    }

    private VisTextButton stepButton(String key, Message target) {
        VisTextButton button = new VisTextButton(LanguageModLoader.getValue(key));
        button.setDisabled(target == null);
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (target != null) {
                    open(target);
                }
            }
        });
        return button;
    }

    /**
     * Add a message to the message list
     */
    private void addMessageToList(Message message) {
        // U-20 polish: a selectable row (the theme's list row), not a boxed centred button tinted by hand
        boolean unread = message.getIsRead() == null || !message.getIsRead();
        Button messageRow = rowButton(message == selectedMessage);

        // Unread indicator: the accent dot (its space kept when read)
        if (unread && skin != null && !skin.isStock()) {
            messageRow.add(skin.dot()).width(UiTheme.size("inbox.dot.w"));
        } else {
            messageRow.add(label(unread ? "\u25cf" : "", "indicator.unread", true)).width(UiTheme.size("inbox.dot.w"));
        }

        // Priority marker
        boolean urgent = message.getPriority() == com.rndmodgames.futtoboru.data.MessagePriority.URGENT;
        messageRow.add(label(urgent ? LanguageModLoader.getValue("inbox_priority_marker") : "", "state.critical", false))
                .width(UiTheme.size("inbox.dot.w"));

        // Subject: left, cut with "..." when long; the text colour when unread, dim when read
        String titleText = message.getTitle() != null ? ownTitle(message) : LanguageModLoader.getValue("inbox_no_title");
        VisLabel subject = label(titleText, message == selectedMessage ? "selection"
                : unread ? "text.unread" : "text.read", false);
        subject.setEllipsis(true);
        // min AND pref width 0: the row then asks for no more than the list's width (a Label's widths are its whole
        // text, which pushed the date off the row); growX hands the subject what is left, cut with "..."
        messageRow.add(subject).left().growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));
        // UXP-01: a letter that waits on an answer says so in the row
        if (currentGame != null && currentGame.getGameDate() != null && com.rndmodgames.futtoboru.engine.messages
                .ReplyMarks.awaiting(currentGame, message, today())) {
            messageRow.add(label(LanguageModLoader.getValue("inbox_row_answer"), "state.warning", true))
                    .padLeft(UiTheme.space("xs"));
        }

        // RES-01: from 1600 design pixels the list has room for the sender (it did not fit at 1280x720)
        if (com.rndmodgames.futtoboru.ui.UiScale.isWide()) {
            VisLabel from = label(MessageView.senderName(message), "text.secondary", true);
            from.setEllipsis(true);
            messageRow.add(from).width(UiTheme.size("inbox.sender.w") * 1.5f).minWidth(UiTheme.space("none"))
                    .padLeft(UiTheme.space("xs"));
        }

        // Date
        String dateStr = LanguageModLoader.getValue("inbox_no_date");
        if (tab == InboxData.Tab.TO_ANSWER && message.getReplyBy() != null) {
            dateStr = GameFormat.mediumDate(message.getReplyBy().toLocalDate()); // DESK-01b: the date due
        } else if (message.getMessageTime() != null) {
            dateStr = message.getMessageTime().format(dateFormatter);
        }
        VisLabel date = label(dateStr, "text.secondary", true);
        date.setAlignment(com.badlogic.gdx.utils.Align.right);
        messageRow.add(date).width(UiTheme.size("inbox.date.w")).padLeft(UiTheme.space("xs"));

        // U-20 final: no sender column in the list (it did not fit at 1280x720; the letter shows its sender)

        messageRow.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                open(message); // U-21: full width, marked read
            }
        });

        messagesListTable.add(messageRow).padBottom(UiTheme.space("xxs")).row();
    }

    /** G-13: Accept / Decline buttons of a friendly invitation, or a line saying it is no longer open. */
    private VisTable invitationActions(Message message) {
        VisTable actions = new VisTable();
        FriendlyArranger arranger = new FriendlyArranger((Futtoboru) game);
        Long matchId = ((Number) message.getActionData()).longValue();
        if (!arranger.isOpenInvitation(matchId)) {
            actions.add(new WrapLabel(LanguageModLoader.getValue("friendly_invitation_closed"))).left();
            return actions;
        }
        for (boolean accept : new boolean[] { true, false }) {
            VisTextButton button = new VisTextButton(LanguageModLoader.getValue(
                    accept ? "friendly_invitation_accept" : "friendly_invitation_decline"));
            button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    FriendlyArranger.Reason reason = arranger.answerInvitation(matchId, accept);
                    message.setIsRead(true);
                    actions.clearChildren();
                    String text = reason != FriendlyArranger.Reason.NONE ? LanguageModLoader.getValue(reason.key)
                            : LanguageModLoader.getValue(accept ? "friendly_invitation_accepted"
                                    : "friendly_invitation_declined");
                    actions.add(new WrapLabel(text)).left();
                }
            });
            button.setName(accept ? "invitation-accept" : "invitation-decline");
            actions.add(LetterNotes.choice(button, LanguageModLoader.getValue(accept ? "friendly_invitation_accept_note"
                    : "friendly_invitation_decline_note"), UiTheme.size("text.wrap.narrow") / 2f)).top().padRight(UiTheme.space("xs"));
        }
        com.rndmodgames.futtoboru.tables.schedule.FixtureLetterActions.addTo(actions, currentGame, matchId,
                () -> displayMessageDetail(message)); // FC-01b
        return actions;
    }

    /**
     * Helper method to set selected league from message actionData if navigating to draw screen
     * Tries multiple methods: actionData (Long ID), title extraction, content extraction
     */
    private void setSelectedLeagueFromMessageIfNeeded(Message message) {
        if (message == null || menuManager == null) {
            return;
        }
        
        // Check if navigating to draw screen
        if (message.getActionScreen() != null && 
            message.getActionScreen() == GameScreenId.LEAGUE_DRAW) {
            
            com.rndmodgames.futtoboru.data.League league = null;
            
            // Method 1: Try to get league from actionData (preferred method)
            if (message.getActionData() instanceof Long) {
                Long leagueId = (Long) message.getActionData();

                if (currentGame != null && currentGame.getMainAuthority() != null &&
                    currentGame.getMainAuthority().getLeagues() != null) {
                    for (com.rndmodgames.futtoboru.data.League l : com.rndmodgames.futtoboru.engine.season.Leagues.all(currentGame)) {
                        if (l != null && l.getId() != null && l.getId().equals(leagueId)) {
                            league = l;
                            break;
                        }
                    }
                }
            }
            
            // Method 2: Extract league name from message title (fallback)
            // Title format: "League Fixture Draw - {League Name}"
            if (league == null && message.getTitle() != null) {
                String title = message.getTitle();
                if (title.contains(" - ")) {
                    String leagueName = title.substring(title.lastIndexOf(" - ") + 3).trim();

                    if (currentGame != null && currentGame.getMainAuthority() != null && 
                        currentGame.getMainAuthority().getLeagues() != null) {
                        for (com.rndmodgames.futtoboru.data.League l : com.rndmodgames.futtoboru.engine.season.Leagues.all(currentGame)) {
                            if (l != null && l.getName() != null && l.getName().equals(leagueName)) {
                                league = l;
                                break;
                            }
                        }
                        
                        // If exact match failed, try partial match
                        if (league == null) {
                            for (com.rndmodgames.futtoboru.data.League l : com.rndmodgames.futtoboru.engine.season.Leagues.all(currentGame)) {
                                if (l != null && l.getName() != null && l.getName().contains(leagueName)) {
                                    league = l;
                                    break;
                                }
                            }
                        }
                    }
                }
            }
            
            // Method 3: Try to extract from message content as last resort
            if (league == null && message.getPlainTextMessage() != null) {
                String content = message.getPlainTextMessage();
                // Content format: "The fixture draw for the {League Name} is ready..."
                if (content.contains("fixture draw for the ")) {
                    int startIdx = content.indexOf("fixture draw for the ") + "fixture draw for the ".length();
                    int endIdx = content.indexOf(" is", startIdx);
                    if (endIdx > startIdx) {
                        String leagueName = content.substring(startIdx, endIdx).trim();

                        if (currentGame != null && currentGame.getMainAuthority() != null && 
                            currentGame.getMainAuthority().getLeagues() != null) {
                            for (com.rndmodgames.futtoboru.data.League l : com.rndmodgames.futtoboru.engine.season.Leagues.all(currentGame)) {
                                if (l != null && l.getName() != null && l.getName().equals(leagueName)) {
                                    league = l;
                                    break;
                                }
                            }
                        }
                    }
                }
            }
            
            // Set the league if found
            if (league != null) {
                menuManager.setSelectedLeague(league);
            }
        }
    }
    
    /**
     * Display message detail in right panel
     */
    /** The category's label (inbox filter button and badge). */
    private static String categoryName(MessageCategory category) {
        switch (category) {
        case LEAGUE:
            return LanguageModLoader.getValue("inbox_category_league");
        case CUP:
            return LanguageModLoader.getValue("inbox_category_cup");
        case AUTHORITY:
            return LanguageModLoader.getValue("inbox_category_authority");
        case MATCH:
            return LanguageModLoader.getValue("inbox_category_match");
        case JOB:
            return LanguageModLoader.getValue("inbox_category_job");
        case RECRUITMENT:
            return LanguageModLoader.getValue("inbox_category_recruitment");
        default:
            return LanguageModLoader.getValue("inbox_category_system");
        }
    }

    private static String priorityName(com.rndmodgames.futtoboru.data.MessagePriority priority) {
        switch (priority) {
        case URGENT:
            return LanguageModLoader.getValue("inbox_priority_urgent");
        case LOW:
            return LanguageModLoader.getValue("inbox_priority_low");
        default:
            return LanguageModLoader.getValue("inbox_priority_normal");
        }
    }

    /** POL-26: the reply button last pressed in a letter's reply box (its words) and that letter's id */
    private String pressedChoice;
    private Long pressedChoiceLetter;

    /**
     * POL-26: the words of the answer to show in place of the reply buttons, or null while the letter is still to
     * answer (or was settled some other way: then its own builders say so). The button pressed in the box is kept
     * on the letter once the letter counts as answered, so it reads the same when opened again and after a save.
     */
    String settleAnswer(Message message) {
        if (message.getAnsweredChoice() != null && !message.getAnsweredChoice().isBlank()) {
            return message.getAnsweredChoice();
        }
        if (pressedChoice == null || pressedChoiceLetter == null || !pressedChoiceLetter.equals(message.getId())
                || currentGame == null || !Boolean.TRUE.equals(message.getNeedsReply())
                || !com.rndmodgames.futtoboru.engine.messages.ReplyMarks.answered(currentGame, message)) {
            return null;
        }
        message.setAnsweredChoice(pressedChoice);
        pressedChoice = null;
        pressedChoiceLetter = null;
        return message.getAnsweredChoice();
    }

    /**
     * POL-26: watches the reply box's buttons. Before a button's own action runs (capture phase) the button's words are
     * kept; after it ran (the last listener) a letter that now counts as answered shows "Answered: ..." where the
     * buttons were, with no redraw of the list and no reopening.
     */
    private void watchReplyButtons(VisTable box, com.badlogic.gdx.scenes.scene2d.Group from, Message message) {
        for (com.badlogic.gdx.scenes.scene2d.Actor child : from.getChildren()) {
            if (child instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton button) {
                button.addCaptureListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                        pressedChoice = button.getText().toString();
                        pressedChoiceLetter = message.getId();
                    }
                });
                button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                        String answer = settleAnswer(message);
                        if (answer != null && box.getStage() != null) {
                            box.clear();
                            box.add(answeredLine(answer)).left().pad(UiTheme.space("xs"));
                            box.invalidateHierarchy();
                        }
                    }
                });
            } else if (child instanceof com.badlogic.gdx.scenes.scene2d.Group group) {
                watchReplyButtons(box, group, message);
            }
        }
    }

    /** GP-16: the letter that took its kind's one-time help line, and the line's bundle key (kept while it is open) */
    private Long helpLetter;
    private String helpKey;

    /** GP-16: the bundle key of the help line this letter carries, or null (not the first of its kind, or no help) */
    private String helpKeyFor(Message message) {
        if (message.getId() != null && message.getId().equals(helpLetter)) {
            return helpKey; // redrawn after an answer: the line stays on the letter that took it
        }
        com.rndmodgames.futtoboru.system.data.GameData data = ((Futtoboru) game).getSession().database() != null
                ? ((Futtoboru) game).getSession().database().getGameData() : null;
        String key = com.rndmodgames.futtoboru.engine.messages.LetterHelp.take(data, currentGame, message);
        if (key != null) {
            helpLetter = message.getId();
            helpKey = key;
        }
        return key;
    }

    /** GP-16: "A word from the desk: ..." on the letter's paper tone, small type */
    VisLabel helpLine(String key) {
        VisLabel line = label(LanguageModLoader.getValue("letter_help_label") + ": " + LanguageModLoader.getValue(key),
                "text.secondary", true);
        line.setName("letter-help");
        line.setWrap(true);
        return line;
    }

    private VisLabel answeredLine(String answer) {
        VisLabel line = label(LanguageModLoader.format("inbox_answered", answer), "text.secondary", true);
        line.setName("answered-line");
        return line;
    }

    private void displayMessageDetail(Message message) {
        messageDetailTable.clear();
        
        // U-21: one small line of facts over the letter (category in its colour, date, priority), then the title
        // (a newspaper's title is its masthead), then the letter on its paper
        VisTable facts = new VisTable();
        if (message.getCategory() != null) {
            VisLabel categoryLabel = label(categoryName(message.getCategory()), "text.secondary", true);
            categoryLabel.setColor(getCategoryColor(message.getCategory()));
            facts.add(categoryLabel).left().padRight(UiTheme.space("md"));
        }
        if (message.getMessageTime() != null) {
            facts.add(label(message.getMessageTime().format(dateFormatter), "text.secondary", true)).left()
                    .padRight(UiTheme.space("md"));
        }
        if (message.getPriority() != null) {
            facts.add(label(LanguageModLoader.format("inbox_priority", priorityName(message.getPriority())),
                    "text.secondary", true)).left();
        }
        messageDetailTable.add(facts).left().row();
        if (!NewspaperView.isPaper(message)) {
            VisLabel titleLabel = new WrapLabel(message.getTitle() != null ? message.getTitle()
                    : LanguageModLoader.getValue("inbox_no_title"));
            titleLabel.setFontScale(UiTheme.fontScale("subheading"));
            titleLabel.setWrap(true);
            messageDetailTable.add(titleLabel).growX().padTop(UiTheme.space("xs")).row();
        }
        // UXP-13: why you got this, and the day to answer by with the days left
        messageDetailTable.add(LetterContext.header(currentGame, message, MessageView.senderName(message),
                message.getCategory() != null ? categoryName(message.getCategory()) : "", today())).growX()
                .padTop(UiTheme.space("xxs")).row();
        messageDetailTable.add().height(UiTheme.space("xs")).row();
        // UXP-01: the one obvious action sits above the letter (the answers' jump, or the "open" button of a digest)
        VisTable topSlot = new VisTable();
        messageDetailTable.add(topSlot).left().growX().row();
        if (NewspaperView.isPaper(message)) {
            messageDetailTable.add(NewspaperView.of(message, currentGame)).growX().pad(UiTheme.space("xs")).row(); // F-09
        } else {
            String dateText = message.getMessageTime() != null ? message.getMessageTime().format(dateFormatter) : "";
            VisTable paper = MessageView.of(message, InboxData.kindOf(message), dateText, MessageView.via(menuManager), currentGame);
            boolean wide = com.rndmodgames.futtoboru.ui.UiScale.isWide();
            float sideW = UiTheme.size("inbox.side.w");
            VisTable side = LetterContext.side(currentGame, message, MessageView.via(menuManager), today(), sideW);
            if (side == null) {
                messageDetailTable.add(paper).growX().pad(UiTheme.space("xs")).row(); // F-19: letter, telegram or circular
            } else if (wide) { // UXP-13: the prose with a column of related facts beside it
                VisTable both = new VisTable();
                both.add(paper).growX().top();
                both.add(side).width(sideW).top().padLeft(UiTheme.space("md"));
                messageDetailTable.add(both).growX().pad(UiTheme.space("xs")).row();
            } else { // collapsed: the facts under the letter
                messageDetailTable.add(paper).growX().pad(UiTheme.space("xs")).row();
                messageDetailTable.add(side).growX().pad(UiTheme.space("xs")).row();
            }
        }

        // DESK-01b: a letter awaiting an answer says by when: in the header now (UXP-13)

        // GP-16: the first letter of a kind this career carries its one-time help line (it stays while that letter is open)
        String helpKey = helpKeyFor(message);
        if (helpKey != null) {
            messageDetailTable.add(helpLine(helpKey)).growX().pad(UiTheme.space("xs")).row();
        }

        // POL-26: the reply buttons of the letter sit in one box, so an answered letter can show its answer in their place
        VisTable replyBox = new VisTable();
        replyBox.left();
        replyBox.columnDefaults(0).expandX();
        // R-05: a recruitment letter's men (Add to shortlist / Ignore, an agent's Pay / Ignore)
        if (message.getCategory() == MessageCategory.RECRUITMENT) {
            VisTable actions = com.rndmodgames.futtoboru.tables.recruitment.RecruitmentLetterActions.of(currentGame,
                    message, ((Futtoboru) game).random(), () -> displayMessageDetail(message));
            if (actions != null) {
                replyBox.add(actions).left().pad(UiTheme.space("xs")).row();
            }
        }

        // UXP-13: the desk's shortlist, approved inside the letter
        VisTable briefPick = BriefLetterActions.of(currentGame, message, ((Futtoboru) game).random(),
                UiTheme.size("text.wrap"), () -> displayMessageDetail(message));
        if (briefPick != null) {
            replyBox.add(briefPick).left().pad(UiTheme.space("xs")).row();
        }

        // DIS-01: a discipline case (Accept his apology / Fine him / Leave him out)
        VisTable discipline = com.rndmodgames.futtoboru.tables.discipline.DisciplineLetterActions.of(currentGame,
                message, ((Futtoboru) game).getGameEngine().getMessageManager(), () -> displayMessageDetail(message));
        if (discipline != null) {
            replyBox.add(discipline).left().pad(UiTheme.space("xs")).row();
        }
        // VH-6a: a rumour of a man's drinking (Have a word / Set the trainer to watch him / Let it be)
        VisTable rumour = com.rndmodgames.futtoboru.tables.discipline.DrinkRumourActions.of(currentGame, message,
                ((Futtoboru) game).getGameEngine().getMessageManager(), () -> displayMessageDetail(message));
        if (rumour != null) {
            replyBox.add(rumour).left().pad(UiTheme.space("xs")).row();
        }
        // WEATHER-01: a frozen or waterlogged ground on a home match day (Play / Ask the referee to inspect / Call it off)
        VisTable groundCall = com.rndmodgames.futtoboru.tables.match.GroundCallActions.of(currentGame, message,
                ((Futtoboru) game).getGameEngine().getMessageManager(), ((Futtoboru) game).random(),
                () -> displayMessageDetail(message));
        if (groundCall != null) {
            replyBox.add(groundCall).left().pad(UiTheme.space("xs")).row();
        }
        // MED-01: the injury letter's treatments (sponge and rest / bone-setter / play him through it)
        VisTable treatment = com.rndmodgames.futtoboru.tables.injuries.TreatmentLetterActions.of(currentGame, message,
                ((Futtoboru) game).getGameEngine().getMessageManager(), () -> displayMessageDetail(message));
        if (treatment != null) {
            replyBox.add(treatment).left().pad(UiTheme.space("xs")).row();
        }
        // MOR-02: an unhappy man's request (Release him / Better terms / Promise a place / List him / Refuse)
        VisTable unrest = com.rndmodgames.futtoboru.tables.morale.UnrestLetterActions.of(currentGame, message,
                ((Futtoboru) game).getGameEngine().getMessageManager(), () -> displayMessageDetail(message));
        if (unrest != null) {
            replyBox.add(unrest).left().pad(UiTheme.space("xs")).row();
        }
        // TRF-17: a man's claim for new terms after the maximum wage went (Accept / Negotiate / Refuse)
        VisTable wageClaim = com.rndmodgames.futtoboru.tables.contracts.WageClaimLetterActions.of(currentGame, message,
                ((Futtoboru) game).getGameEngine().getMessageManager(), ((Futtoboru) game).random(),
                () -> displayMessageDetail(message));
        if (wageClaim != null) {
            replyBox.add(wageClaim).left().growX().pad(UiTheme.space("xs")).row();
        }
        // DEL-01a: a supporters' petition (Receive their deputation / Promise new men / Stand by the men)
        VisTable petition = PetitionLetterActions.of(currentGame, message,
                ((Futtoboru) game).getGameEngine().getMessageManager(), () -> displayMessageDetail(message));
        if (petition != null) {
            replyBox.add(petition).left().pad(UiTheme.space("xs")).row();
        }
        // POL-DARKGATE: a stopped match's gate (Keep it / Hand it back / Pass-out checks for the replay)
        VisTable darkGate = DarkGateLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (darkGate != null) {
            replyBox.add(darkGate).left().growX().pad(UiTheme.space("xs")).row();
        }
        // DEPTH-PRESS: the committee's tabled motion (Support / Oppose / Amend) and the reporter's letter
        VisTable tabledPress = TabledPressLetterActions.of(currentGame, message,
                ((Futtoboru) game).getGameEngine().getMessageManager(), () -> displayMessageDetail(message));
        if (tabledPress != null) {
            replyBox.add(tabledPress).left().pad(UiTheme.space("xs")).row();
        }
        // ECO-ARG-B: the socios' works proposal (Accept / A smaller sum / Keep it in the bank)
        VisTable works = WorksLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (works != null) {
            replyBox.add(works).left().pad(UiTheme.space("xs")).row();
        }
        // PAR-RESCUE: in debt over its means: a members' appeal / ask the men to take less / do nothing
        VisTable debtRescue = DebtRescueActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (debtRescue != null) {
            replyBox.add(debtRescue).left().pad(UiTheme.space("xs")).row();
        }
        // GP-09a: the chairman's ask (Do it / Plead my case / Refuse)
        VisTable boardAsk = BoardAskActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (boardAsk != null) {
            replyBox.add(boardAsk).left().pad(UiTheme.space("xs")).row();
        }
        // NAT-22: ask the selectors to spare a called-up man; the answer to an AI club's ask
        VisTable spare = SpareActions.of(currentGame, message,
                ((Futtoboru) game).getGameEngine().getMessageManager(), () -> displayMessageDetail(message));
        if (spare != null) {
            replyBox.add(spare).left().pad(UiTheme.space("xs")).row();
        }
        // NATARG-14: a friendly offered to the player's national side (Accept / Decline)
        VisTable friendlyOffer = FriendlyInviteActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (friendlyOffer != null) {
            replyBox.add(friendlyOffer).left().pad(UiTheme.space("xs")).row();
        }
        // W-13: the club delegate's letter before a League AGM / FA meeting (For / Against / Abstain, table a motion)
        VisTable delegate = DelegateLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (delegate != null) {
            replyBox.add(delegate).left().pad(UiTheme.space("xs")).row();
        }
        // GB-2: the League management committee: Stand / Decline, and the committee's questions
        VisTable committee = CommitteeLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (committee != null) {
            replyBox.add(committee).left().pad(UiTheme.space("xs")).row();
        }
        // VOTE-91: the spring 1891 penalty-kick letter (For / Against, the why line) and its result
        VisTable penaltyVote = PenaltyVoteActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (penaltyVote != null) {
            replyBox.add(penaltyVote).left().pad(UiTheme.space("xs")).row();
        }
        // ELECT-92: the 1892 expansion campaign (canvass acts with why lines and likely votes; the League's ballot)
        VisTable expansion = ExpansionCampaignActions.of(currentGame, message,
                () -> ((Futtoboru) game).getGameEngine().getAuthorityManager().getReElectionManager()
                        .campaignField(currentGame.getGameDate().toLocalDate()),
                () -> displayMessageDetail(message));
        if (expansion != null) {
            replyBox.add(expansion).left().pad(UiTheme.space("xs")).row();
        }
        // RE-01: the canvass before the re-election vote
        if (com.rndmodgames.futtoboru.engine.season.ReElectionManager.MSG_CANVASS.equals(message.getMessageType())) {
            VisTable canvass = CanvassActions.of(currentGame, () -> displayMessageDetail(message));
            if (canvass != null) {
                replyBox.add(canvass).left().pad(UiTheme.space("xs")).row();
            }
        }

        // ER66-07: a voting member's ballot before the annual meeting (back a club / leave it to the committee)
        VisTable ballot = BallotLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (ballot != null) {
            replyBox.add(ballot).left().growX().pad(UiTheme.space("xs")).row();
        }

        // ALL-01b: the invitation to found the Football Alliance (Join / Decline)
        VisTable alliance = AllianceLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (alliance != null) {
            replyBox.add(alliance).left().pad(UiTheme.space("xs")).row();
        }

        // ALL-01d: "Apply to the League?" (Apply / Not this year), a League loser's "Seek a place" in the Alliance
        VisTable application = ApplicationLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (application != null) {
            replyBox.add(application).left().pad(UiTheme.space("xs")).row();
        }

        // MGR-07: the committee's handover letter (Accept the post / Decline)
        VisTable handover = HandoverLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (handover != null) {
            replyBox.add(handover).left().growX().pad(UiTheme.space("xs")).row();
        }

        // SUCC-05: a marriage proposed (Marry her / Not yet / Not for me)
        VisTable family = FamilyLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (family != null) {
            replyBox.add(family).left().growX().pad(UiTheme.space("xs")).row();
        }

        // SUCC-11: the doctor's letter (Hand over early)
        VisTable doctor = DoctorLetterActions.of(currentGame, message, () -> displayMessageDetail(message), () -> {
            if (menuManager != null && menuManager.getTopMenu() != null) {
                menuManager.getTopMenu().openSuccessionChoice();
            }
        });
        if (doctor != null) {
            replyBox.add(doctor).left().growX().pad(UiTheme.space("xs")).row();
        }

        // ER66-08: the creditors' letter when the player's club faces the winding-up (Pay the price / Let it go)
        VisTable rescue = ClubRescueActions.of(currentGame, ((Futtoboru) game).getGameEngine().era(), message,
                ((Futtoboru) game).getClubStaffManager(), () -> displayMessageDetail(message));
        if (rescue != null) {
            replyBox.add(rescue).left().growX().pad(UiTheme.space("xs")).row();
        }

        // MGR-12: a comision directiva's election (the opposition's strength; the margin, confidence, why, paper)
        VisTable election = ComisionElectionCard.of(currentGame, message);
        if (election != null) {
            replyBox.add(election).left().pad(UiTheme.space("xs")).row();
        }

        // CONT-15: a continental entry letter (competition, why, field) or draw letter (the opponent's card)
        VisTable continental = ContinentalLetterCard.of(currentGame, message);
        if (continental != null) {
            replyBox.add(continental).left().pad(UiTheme.space("xs")).row();
        }

        // CHARITY-01: a local charity cup's invitation (Accept / Decline)
        VisTable charity = CharityLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (charity != null) {
            replyBox.add(charity).left().pad(UiTheme.space("xs")).row();
        }

        // START65-12: a cup the club may decline (Enter / Decline)
        VisTable optIn = CupOptInLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (optIn != null) {
            replyBox.add(optIn).left().pad(UiTheme.space("xs")).row();
        }

        // ASM-08c: a president's choice after his own comision's vote (Stay / Hand the side over)
        VisTable presidentChoice = PresidentChoiceLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (presidentChoice != null) {
            replyBox.add(presidentChoice).left().pad(UiTheme.space("xs")).row();
        }

        // TS-02a: the August trial match (Hold / Decline, then the trialists and their sides)
        VisTable trialMatch = TrialMatchLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (trialMatch != null) {
            replyBox.add(trialMatch).left().growX().pad(UiTheme.space("xs")).row();
        }

        // CONT-13: the travel choice before a continental away leg (fly the day before / two days before)
        VisTable airTravel = AirTravelLetterActions.of(currentGame, message, () -> displayMessageDetail(message));
        if (airTravel != null) {
            replyBox.add(airTravel).left().growX().pad(UiTheme.space("xs")).row();
        }

        // G-13: an AI club's invitation to a friendly (Accept / Decline)
        if (FriendlyArranger.MESSAGE_INVITATION.equals(message.getMessageType())
                && message.getActionData() instanceof Number) {
            replyBox.add(invitationActions(message)).left().pad(UiTheme.space("xs")).row();
        }
        // POL-26: answered in place
        String answer = settleAnswer(message);
        if (answer != null) {
            messageDetailTable.add(answeredLine(answer)).left().pad(UiTheme.space("xs")).row();
        } else if (replyBox.hasChildren()) {
            watchReplyButtons(replyBox, replyBox, message);
            messageDetailTable.add(replyBox).left().growX().row();
            // UXP-01: a letter that asks something says so on top, with a jump to its answers (long letters)
            topSlot.add(label(LanguageModLoader.getValue("inbox_answer_wanted"), "state.warning", false)).left()
                    .padRight(UiTheme.space("sm"));
            VisTextButton jump = new VisTextButton(LanguageModLoader.getValue("inbox_answer_jump"),
                    UiTheme.style("button.primary"));
            jump.setName("inbox-jump");
            jump.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    messageDetailScrollPane.layout();
                    com.badlogic.gdx.math.Vector2 at = replyBox.localToAscendantCoordinates(
                            messageDetailScrollPane.getActor(), new com.badlogic.gdx.math.Vector2(0, 0));
                    messageDetailScrollPane.scrollTo(at.x, at.y, replyBox.getWidth(), replyBox.getHeight());
                }
            });
            topSlot.add(jump).left();
        }

        // DELEG-01: "Hand to…" picker + "handle all from now on", and the answered-thread stamp line
        VisTable delegation = InboxDelegationActions.of(currentGame, message, ((Futtoboru) game).random(),
                ((Futtoboru) game).getGameEngine().getMessageManager(), () -> displayMessageDetail(message));
        if (delegation != null) {
            messageDetailTable.add(delegation).left().pad(UiTheme.space("xs")).row();
        }

        // Action button (if applicable)
        if (message.getActionScreen() != null) {
            boolean answerPending = answer == null && replyBox.hasChildren();
            VisTable actionAt = answerPending ? messageDetailTable : topSlot; // UXP-01
            if (answerPending) {
                messageDetailTable.add().height(UiTheme.space("sm")).row();
            }
            
            String buttonText = LanguageModLoader.getValue("inbox_view_draw");
            if (message.getMessageType() != null && message.getMessageType().equals("LEAGUE_DRAW")) {
                buttonText = LanguageModLoader.getValue("inbox_view_league_draw");
            } else if ("MATCH_RESULT".equals(message.getMessageType())) {
                buttonText = LanguageModLoader.getValue("inbox_read_report"); // G-03
            } else if (com.rndmodgames.futtoboru.engine.recruitment.ScotchProfessors.MSG_POINTER
                    .equals(message.getMessageType())) {
                buttonText = LanguageModLoader.getValue("scotpro2_letter_button"); // SCOT-PRO2
            } else if (com.rndmodgames.futtoboru.engine.preseason.Preseason.buttonKey(message.getMessageType()) != null) {
                buttonText = LanguageModLoader.getValue(
                        com.rndmodgames.futtoboru.engine.preseason.Preseason.buttonKey(message.getMessageType())); // FS-01
            } else {
                buttonText = LanguageModLoader.getValue("inbox_view_related");
            }
            
            VisTextButton actionButton = answerPending ? new VisTextButton(buttonText)
                    : new VisTextButton(buttonText, UiTheme.style("button.primary"));
            actionButton.setName("inbox-action");
            actionButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                // POLISH-01: a click (keyboard and disabled state too), as the other buttons
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    actionHandler.accept(message);
                }
            });
            actionAt.add(actionButton).left().pad(UiTheme.space("xs")).row();

            // FS-01: the first-day letter has a second button, to the club's information
            if (com.rndmodgames.futtoboru.engine.preseason.Preseason.MSG_WELCOME.equals(message.getMessageType())) {
                VisTextButton clubButton = new VisTextButton(LanguageModLoader.getValue("preseason_button_welcome_club"));
                clubButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                        if (menuManager != null) {
                            menuManager.setActiveMainScreen(GameScreenId.CLUB_INFO);
                        }
                    }
                });
                actionAt.add(clubButton).left().pad(UiTheme.space("xs")).row();
            }
        }
        
        // Mark as read/unread button
        messageDetailTable.add().height(UiTheme.space("sm")).row();
        VisTextButton readButton = new VisTextButton(
            (message.getIsRead() != null && message.getIsRead()) ? LanguageModLoader.getValue("inbox_mark_unread") : LanguageModLoader.getValue("inbox_mark_read")
        );
        readButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() { // NP-03: a click, as the other buttons
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                // Toggle read status
                boolean currentReadStatus = (message.getIsRead() != null && message.getIsRead());
                message.setIsRead(!currentReadStatus);
                updateDynamicComponents();
            }
        });
        VisTable letterButtons = new VisTable();
        letterButtons.add(readButton).padRight(UiTheme.space("xs"));
        letterButtons.add(fileButton(message)); // QOL-14
        messageDetailTable.add(letterButtons).left().pad(UiTheme.space("xs")).row();
    }
    
    /**
     * Get filtered messages based on current filter
     */
    private List<Message> getFilteredMessages() {
        List<Message> base;
        if (filedView) {
            base = InboxData.filed(relevantMessages()); // QOL-14
        } else if (tab == InboxData.Tab.TO_ANSWER) {
            base = toAnswer(); // DESK-01b
        } else {
            base = InboxData.filter(relevantMessages(), tab);
        }
        if (!filedView && tab != InboxData.Tab.TO_ANSWER) { // UXP-01: the letters asking an answer first
            base = InboxData.answersFirst(currentGame, base, today());
        }
        return InboxData.search(InboxData.ofKind(base, kindFilter), query); // QOL-14, UXP-01
    }

    /** DESK-01b: the letters awaiting an answer, the one due first on top. */
    private List<Message> toAnswer() {
        return InboxData.toAnswer(currentGame, relevantMessages(),
                currentGame != null && currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null);
    }

    /** Every live message that concerns the player (all tabs). */
    private List<Message> relevantMessages() {
        if (currentGame == null) {
            return new ArrayList<>();
        }

        if (currentGame.getAllMessages() == null) {
            return new ArrayList<>();
        }

        List<Message> allMessages = currentGame.getAllMessages();

        List<Message> filtered = new ArrayList<>();
        
        for (Message message : allMessages) {
            if (message == null) {
                continue;
            }
            if (message.getIsDeleted() != null && message.getIsDeleted()) {
                continue;
            }
            
            // Filter by player's club (only show messages relevant to player)
            if (!isMessageRelevantToPlayer(message)) {
                continue; // Skip messages not relevant to player
            }
            
            filtered.add(message);
        }

        return filtered;
    }
    
    /**
     * Check if message is relevant to the player
     * 
     * Messages are relevant if:
     * - They are system messages (category SYSTEM)
     * - They are league-wide announcements (LEAGUE_CREATION, FIXTURE_RELEASE)
     * - They are for the player's current club (if player has a club)
     * - They are for the player's owner (job offers, etc.)
     */
    private boolean isMessageRelevantToPlayer(Message message) {
        if (currentGame == null || message == null) {
            return false;
        }
        
        // System messages are always relevant
        if (message.getCategory() == MessageCategory.SYSTEM) {
            return true;
        }
        
        // League-wide messages (creation, fixture release, draw) are relevant to all
        if (message.getMessageType() != null) {
            if (message.getMessageType().equals("LEAGUE_CREATION") || 
                message.getMessageType().equals("FIXTURE_RELEASE") ||
                message.getMessageType().equals("LEAGUE_DRAW")) {
                return true;
            }
        }
        
        // Get player's current club
        com.rndmodgames.futtoboru.data.Club playerClub = currentGame.getCurrentClub();
        
        // If player has no club, only show system messages and league-wide messages
        if (playerClub == null) {
            // For unemployed players, show system messages and job-related messages
            return message.getCategory() == MessageCategory.SYSTEM || 
                   message.getCategory() == MessageCategory.JOB;
        }
        
        // Check if message is for player's club
        // Messages with actionData containing club ID, or messages with specific club context
        if (message.getActionData() != null) {
            // If actionData is a Long (club ID), check if it matches player's club
            if (message.getActionData() instanceof Long) {
                Long clubId = (Long) message.getActionData();
                if (playerClub.getId() != null && playerClub.getId().equals(clubId)) {
                    return true;
                }
            }
        }
        
        // League welcome messages: check if message content mentions player's club
        // This is a simple check - in the future, we should store club ID in message
        if (message.getMessageType() != null && message.getMessageType().equals("LEAGUE_WELCOME")) {
            // Check if message content contains player's club name
            if (message.getPlainTextMessage() != null && playerClub.getName() != null) {
                if (message.getPlainTextMessage().contains(playerClub.getName())) {
                    return true;
                }
            }
        }
        
        // Authority and league-wide messages are relevant
        if (message.getCategory() == MessageCategory.AUTHORITY || 
            message.getCategory() == MessageCategory.LEAGUE) {
            // Check if it's a league-wide message (not club-specific)
            if (message.getMessageType() == null || 
                message.getMessageType().equals("LEAGUE_CREATION") ||
                message.getMessageType().equals("FIXTURE_RELEASE")) {
                return true;
            }
            // LEAGUE_WELCOME messages are club-specific, so they should have been handled above
            // If we get here and it's a LEAGUE_WELCOME, it means it's not for this player's club
            if (message.getMessageType() != null && message.getMessageType().equals("LEAGUE_WELCOME")) {
                return false; // LEAGUE_WELCOME is club-specific, not league-wide
            }
        }
        
        // Match messages: check if they involve player's club
        if (message.getCategory() == MessageCategory.MATCH) {
            // Match messages should be relevant if they involve player's club
            // For now, show all match messages (we'll refine this later)
            return true;
        }
        
        // Job messages are always relevant
        if (message.getCategory() == MessageCategory.JOB) {
            return true;
        }
        
        // Default: show message if we can't determine relevance
        // This is safer than hiding potentially important messages
        return true;
    }
    
    /**
     * Get color for message category
     */
    private com.badlogic.gdx.graphics.Color getCategoryColor(MessageCategory category) {
        if (category == null) {
            return UiTheme.color("text.primary");
        }
        
        switch (category) {
            case LEAGUE:
                return UiTheme.color("category.league");
            case CUP:
                return UiTheme.color("category.cup");
            case AUTHORITY:
                return UiTheme.color("category.authority");
            case MATCH:
                return UiTheme.color("category.match");
            case JOB:
                return UiTheme.color("category.job");
            case RECRUITMENT:
                return UiTheme.color("category.recruitment");
            case SYSTEM:
            default:
                return UiTheme.color("category.system");
        }
    }

    /** What the letter's action button does: go to the screen the letter links to (POLISH-01: a test may swap it). */
    private java.util.function.Consumer<Message> actionHandler = this::openAction;

    void setActionHandler(java.util.function.Consumer<Message> handler) {
        this.actionHandler = handler != null ? handler : this::openAction;
    }

    /** Opens the screen a letter links to (its action screen). */
    void openAction(Message message) {
        // Navigate to action screen
        if (message.getActionScreen() != null) {
            // Handle LEAGUE_DRAW messages specifically
            if (message.getMessageType() != null && message.getMessageType().equals("LEAGUE_DRAW")) {
                // Use the helper method to set selected league (handles actionData, title, and content extraction)
                setSelectedLeagueFromMessageIfNeeded(message);

                // Navigate to draw screen
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(message.getActionScreen());
                }
            } else if ("MATCH_RESULT".equals(message.getMessageType())) {
                // G-03: the report of this message's match (actionData = match id)
                if (menuManager != null && message.getActionData() instanceof Number) {
                    menuManager.showMatchResult(menuManager.findPlayedMatch(
                            ((Number) message.getActionData()).longValue()));
                }
            } else if (com.rndmodgames.futtoboru.engine.recruitment.ScotchProfessors.MSG_POINTER
                    .equals(message.getMessageType())) {
                if (menuManager != null) { // SCOT-PRO2: Candidates on the Scottish region the letter names
                    menuManager.openCandidatesOn(message.getActionData() instanceof String
                            ? (String) message.getActionData() : null);
                }
            } else if (com.rndmodgames.futtoboru.engine.preseason.Preseason
                    .opensTeamSheet(message.getMessageType())) {
                if (menuManager != null) {
                    menuManager.openTeamSheet(); // RET-02a: straight to the Team Sheet tab
                }
            } else {
                // Generic action for other message types
                if (menuManager != null) {
                    setSelectedLeagueFromMessageIfNeeded(message);
                    menuManager.setActiveMainScreen(message.getActionScreen());
                }
            }
        }
    }
}
