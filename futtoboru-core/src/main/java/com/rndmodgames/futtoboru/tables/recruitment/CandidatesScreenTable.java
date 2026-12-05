package com.rndmodgames.futtoboru.tables.recruitment;

import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.widgets.PlayerLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-03: the candidate pools, read-only (name, age, origin, position, where he plays). Opens on the club's own region;
 * the region box shows the others (the Scottish pools are where the imports come from). R-04: the club's view of each
 * man (period words, or ranges behind the toggle); a click on a man opens his card (club view, each observer).
 * R-05: Add puts a man on the club's shortlist; the Shortlist button opens it. Signing is R-07.
 */
public class CandidatesScreenTable extends VisTable {

    private final Futtoboru game;
    private Club currentClub;
    /** the region shown, kept while the screen is reopened */
    private String regionId;
    private final VisTable rows = new VisTable(true);
    /** R-04: the man whose card is open (by player id), or null */
    private Long selected;
    /** PT-C04b: the man shown beside ours (by player id), or null */
    private Long comparing;
    /** PT-C04: the list opens with our pick first; the button flips to the pool's own order. PT-C04s: any column */
    private final ListControls<CandidateListData.Column> controls =
            ListControls.forCandidates(CandidateListData.Column.PICK);

    public CandidatesScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setCurrentClub(Club club) {
        if (club != currentClub) {
            regionId = null;
        }
        this.currentClub = club;
    }

    public void updateDynamicComponents() {
        this.clear();
        SaveGame save = game.getSession().getGame();
        RecruitmentData data = game.getSession().database().getRecruitmentData();
        if (currentClub == null || save == null || data == null || data.getPools().isEmpty()) {
            this.add(new WrapLabel(text("finances_no_club"))).pad(UiTheme.space("lg"));
            return;
        }
        // BUG-07a: the screen only reads; the posts and pools are set up when the career is built (JobManager)
        List<PoolRegion> regions = new ArrayList<>(data.getPools().values());
        if (regionId == null || !data.getPools().containsKey(regionId)) {
            PoolRegion own = CandidatePools.regionOf(currentClub);
            regionId = own != null ? own.dataId() : regions.get(0).dataId();
        }
        PoolRegion region = data.getPools().get(regionId);

        VisLabel title = new WrapLabel(LanguageModLoader.format("candidates_title", region.name()));
        title.setFontScale(UiTheme.fontScale("heading"));
        this.add(title).left().row();

        VisLabel hint = new WrapLabel(text("candidates_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        this.add(hint).left().width(UiTheme.size("text.wrap")).row();
        VisLabel pickHint = new WrapLabel(text("candidates_pick_hint"));
        pickHint.setWrap(true);
        pickHint.setColor(UiTheme.color("text.muted"));
        this.add(pickHint).left().width(UiTheme.size("text.wrap")).row();
        // QOL-CANDIDATES-HELP: what this is, our pick and the next step (filled once the rows are built)
        VisTable help = new VisTable(true);
        this.add(help).left().padBottom(UiTheme.space("sm")).row();

        VisTable top = new VisTable(true);
        top.add(new WrapLabel(text("candidates_region"))).left();
        VisSelectBox<String> box = new VisSelectBox<>();
        Array<String> names = new Array<>();
        for (PoolRegion r : regions) {
            names.add(r.name());
        }
        box.setItems(names);
        box.setSelected(region.name());
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int i = box.getSelectedIndex();
                if (i >= 0 && i < regions.size() && !regions.get(i).dataId().equals(regionId)) {
                    regionId = regions.get(i).dataId();
                    updateDynamicComponents();
                }
            }
        });
        top.add(box).left();
        List<Candidate> men = CandidatePools.inRegion(save, regionId);
        VisLabel count = new WrapLabel(GameFormat.plural("candidates_count", men.size()));
        count.setColor(UiTheme.color("text.secondary"));
        top.add(count).left();
        top.add(PerceptionCard.toggle(game.getSession(), this::updateDynamicComponents)).left()
                .padLeft(UiTheme.space("lg"));
        // R-05: the club's shortlist
        VisTextButton shortlist = new VisTextButton(LanguageModLoader.format("candidates_shortlist",
                Shortlists.listed(save, currentClub).size()));
        shortlist.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (game.getGameEngine() != null && game.getGameEngine().getMainMenuManager() != null) {
                    game.getGameEngine().getMainMenuManager().setActiveMainScreen(GameScreenId.SHORTLIST);
                }
            }
        });
        top.add(shortlist).left().padLeft(UiTheme.space("lg"));
        VisTextButton order = new VisTextButton(controls.column() == null ? text("candidates_sort_pool")
                : controls.column() == CandidateListData.Column.PICK ? text("candidates_sort_rec")
                        : text("candidates_sort_by"));
        order.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                controls.setColumn(controls.column() == CandidateListData.Column.PICK ? null
                        : CandidateListData.Column.PICK);
                updateDynamicComponents();
            }
        });
        top.add(order).left().padLeft(UiTheme.space("lg"));
        this.add(top).left().row();
        this.add(controls.filterBar(this::updateDynamicComponents)).left().row();

        VisTable content = new VisTable(true);
        Candidate open = null;
        for (Candidate c : men) {
            if (c.getPlayer() != null && selected != null && selected.equals(c.getPlayer().getId())) {
                open = c;
            }
        }
        if (open != null && open.getPlayer().getPerson() != null) {
            Person person = open.getPlayer().getPerson();
            content.add(PerceptionCard.card(game.getSession(), person.getName() + " " + person.getLastname(),
                    open.getPlayer(), Perception.report(save, open.getPlayer(), open, game.random()),
                    this::updateDynamicComponents)).left().padBottom(UiTheme.space("lg")).row();
        }
        for (Candidate c : men) {
            if (c.getPlayer() != null && comparing != null && comparing.equals(c.getPlayer().getId())) {
                VisTable cmp = CompareCard.card(game, save, currentClub, c.getPlayer(), () -> {
                    comparing = null;
                    updateDynamicComponents();
                });
                if (cmp != null) {
                    content.add(cmp).left().padBottom(UiTheme.space("lg")).row();
                }
            }
        }
        buildRows(save, men);
        help.add(CandidateHelp.panel(verdictRows)).left();
        content.add(rows).left().top();
        UiFit.fit(content); // QOL2-U2: the columns shrink to the viewport, never outside it
        VisScrollPane scroll = UiScroll.vertical(content);
        UiFit.open(scroll);
        this.add(scroll).grow().row();
        scroll.invalidateHierarchy(); // PT-E05: the content was refilled, the pane measures it again
        scroll.layout();
        this.align(Align.top);
    }

    /** One man of the list with the staff's verdict. */
    record Row(Candidate c, Perception.Report report, CandidateOpinions.Verdict v, ShortlistEntry entry,
            List<CandidateOpinions.Judge> judges, boolean favoured) {
    }

    /** QOL-CANDIDATES-HELP: the verdicts of the last build, for the help block */
    private List<Row> verdictRows = new ArrayList<>();

    private void buildRows(SaveGame save, List<Candidate> men) {
        rows.clear();
        verdictRows = new ArrayList<>();
        String[] headers = { "candidates_col_rec", "candidates_col_name", "candidates_col_age",
                "candidates_col_position", "candidates_col_trainer", "candidates_col_committee",
                "candidates_col_tip", "shortlist_col_action" };
        CandidateListData.Column[] sorts = { CandidateListData.Column.PICK, CandidateListData.Column.NAME,
                CandidateListData.Column.AGE, CandidateListData.Column.POSITION, CandidateListData.Column.TRAINER,
                CandidateListData.Column.COMMITTEE, CandidateListData.Column.TIP, null };
        for (int h = 0; h < headers.length; h++) {
            // U-20: the in-game dress styles the header row (small, dim) and right-aligns the age over its numbers
            // PT-C04s: a click on a heading sorts by it, a second click reverses
            rows.add(controls.heading(headers[h], sorts[h], this::updateDynamicComponents)).left();
        }
        rows.row();
        if (men.isEmpty()) {
            rows.add(new WrapLabel(text("candidates_empty"))).colspan(headers.length).left();
            return;
        }
        LocalDateTime today = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        List<CandidateListData.Item<Row>> items = new ArrayList<>();
        verdictRows = verdicts(game, currentClub, save, men, today);
        Row pick = CandidateHelp.pick(verdictRows);
        for (Row r : verdictRows) {
            Person who = r.c().getPlayer().getPerson();
            items.add(new CandidateListData.Item<>(r, who.getName() + " " + who.getLastname(),
                    who.getBirthDate() != null ? CandidatePools.age(who, today) : 0, r.c().getPlayer().getPosition(),
                    r.v().trainer().level(), r.v().score(), r.v().committee().wage().ordinal(),
                    r.v().tipped(), r.c().getPlaysFor(), 0, r.favoured()));
        }
        List<Row> list = new ArrayList<>();
        for (CandidateListData.Item<Row> i : CandidateListData.apply(items, controls.column(),
                controls.descending(), controls.filter())) {
            list.add(i.ref());
        }
        if (list.isEmpty() && controls.filtering()) {
            rows.add(new WrapLabel(text("candidates_filter_none"))).colspan(headers.length).left();
            return;
        }
        for (Row r : list) {
            Candidate c = r.c();
            Player p = c.getPlayer();
            Person person = p.getPerson();
            CandidateOpinions.Verdict v = r.v();
            VisTable rec = new VisTable();
            if (v.recommended()) {
                VisLabel mark = new WrapLabel(text("candidates_recommended"));
                mark.setColor(UiTheme.color("state.positive"));
                rec.add(mark).left().row();
            }
            if (r == pick) {
                VisLabel best = new WrapLabel(text("candidates_best"));
                best.setColor(UiTheme.color("accent"));
                rec.add(best).left();
            }
            rows.add(rec).left().top().minWidth(UiTheme.size("col.label"));
            // name, with where he comes from and plays on a dim line under it
            VisTable who = new VisTable();
            // QOL-PLAYERLINK: the name opens his detail page; a small "Report" button opens the inline report
            VisLabel name = PlayerLink.to(game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager(),
                    p, person.getName() + " " + person.getLastname());
            if (p.getId() != null && p.getId().equals(selected)) {
                name.setColor(UiTheme.color("accent"));
            }
            VisTextButton report = new VisTextButton(text("candidates_report"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(report, "tip_ux_candidates_report");
            report.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    selected = p.getId() != null && p.getId().equals(selected) ? null : p.getId();
                    updateDynamicComponents();
                }
            });
            VisTable nameLine = new VisTable();
            nameLine.add(name).left().padRight(UiTheme.space("sm"));
            nameLine.add(report).left();
            who.add(nameLine).left().row();
            String plays = c.getPlaysFor() != null ? c.getPlaysFor() : text("candidates_no_club");
            VisLabel where = new WrapLabel(origin(c, person) + " - " + plays);
            where.setWrap(true);
            where.setColor(UiTheme.color("text.secondary"));
            who.add(where).left().width(UiTheme.size("col.wide")).row();
            // REC-READ: why he is in the list and the next step (Add, then watch, try, offer from the Shortlist)
            boolean onList = r.entry() != null && r.entry().isListed();
            RecruitmentSteps.Next next = RecruitmentSteps.next(RecruitmentSteps.state(save, currentClub, p, onList, today));
            VisLabel step = new WrapLabel(RecruitmentSteps.line(
                    RecruitmentSteps.whyCandidateKey(v.recommended(), r.favoured(), v.tipped()), next));
            step.setWrap(true);
            step.setName("rec-read-step");
            step.setColor(UiTheme.color("text.secondary"));
            who.add(step).left().width(UiTheme.size("col.wide")).row();
            rows.add(who).left().top().minWidth(UiTheme.size("col.wide"));
            rows.add(new WrapLabel(person.getBirthDate() != null ? String.valueOf(CandidatePools.age(person, today)) : "-"))
                    .left().top();
            rows.add(new WrapLabel(p.getPosition() != null ? text(p.getPosition().labelKey()) : text("position_unknown")))
                    .left().top();
            // PT-C04: what the trainer thinks (level, how sure, period words)
            // PT1-04: his level in strong type, then how sure and his words, then the word and stars per area (as
            // precise as the trainer's own view), then each judge
            VisTable trainer = new VisTable();
            if (v.trainer().seen()) {
                boolean keeperMan = p.getPosition() == Position.GOALKEEPER;
                // D46: the level in strong type with its stars, as sure as the trainer's own view
                VisTable level = new VisTable();
                level.add(PerceptionCard.strong(CandidateSourcesText.trainerLevel(v.trainer()))).left()
                        .padRight(UiTheme.space("xs"));
                level.add(PerceptionCard.stars(CandidateSourcesText.levelStars(
                        CandidateOpinions.trainerRanges(r.report()), keeperMan))).left();
                trainer.add(level).left().row();
                VisLabel detail = Cards.dim(CandidateSourcesText.trainerDetail(v.trainer(), r.report().consensus(), p));
                detail.setWrap(true);
                trainer.add(detail).left().width(UiTheme.size("col.candidate.trainer")).row();
                boolean keeper = p.getPosition() == Position.GOALKEEPER;
                trainer.add(PerceptionCard.areas(CandidateOpinions.trainerRanges(r.report()), keeper, false)).left()
                        .padTop(UiTheme.space("xxs")).row();
            } else {
                VisLabel unseen = new WrapLabel(CandidateSourcesText.trainerLevel(v.trainer()));
                unseen.setColor(UiTheme.color("text.muted"));
                trainer.add(unseen).left().row();
            }
            // D46: each judge's words, his stars under them (as sure as his own view)
            for (CandidateOpinions.Judge j : r.judges()) {
                VisLabel said = new WrapLabel(CandidateSourcesText.judgeLine(j));
                said.setWrap(true);
                trainer.add(said).left().width(UiTheme.size("col.candidate.trainer")).padTop(UiTheme.space("xxs")).row();
                trainer.add(PerceptionCard.stars(CandidateSourcesText.judgeStars(j))).left().row();
            }
            String doubt = CandidateSourcesText.disagreeLine(r.judges());
            if (!doubt.isEmpty()) {
                VisLabel said = new WrapLabel(doubt);
                said.setWrap(true);
                trainer.add(said).left().width(UiTheme.size("col.candidate.trainer")).row();
            }
            rows.add(trainer).left().top().width(UiTheme.size("col.candidate.trainer"));
            // what the committee favours
            VisLabel committee = new WrapLabel(CandidateSourcesText.committeeLine(v.committee())
                    + (r.favoured() ? "\n" + text("opinion_favours") : ""));
            committee.setWrap(true);
            if (v.committee().wage() == CandidateOpinions.Wage.OVER) {
                committee.setColor(UiTheme.color("state.warning"));
            }
            // TEST-01: narrower committee column and the actions stacked (the row ran 50 px past a 1280x720 window)
            rows.add(committee).left().top().width(UiTheme.size("col.label"));
            // R-05: who tipped him
            ShortlistEntry entry = r.entry();
            VisLabel tip = new WrapLabel(v.tipped() ? CandidateSourcesText.suggestedBy(entry)
                    : text("candidates_no_tip"));
            tip.setWrap(true);
            rows.add(tip).left().top().width(UiTheme.size("col.long"));
            // R-05: on the shortlist, or Add; PT-C04b: Compare
            VisTable actions = new VisTable(true);
            if (entry != null && entry.isListed()) {
                VisLabel listed = new WrapLabel(text("candidates_listed"));
                listed.setColor(UiTheme.color("text.secondary"));
                actions.add(listed).left();
            } else {
                VisTextButton add = new VisTextButton(text("candidates_add"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(add, "tip_ux_candidates_add");
                add.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        Shortlists.add(save, currentClub, p, today);
                        updateDynamicComponents();
                    }
                });
                actions.add(add).left();
            }
            actions.row();
            actions.add(TrialControl.build(game, save, currentClub, p, today, this::updateDynamicComponents)).left();
            actions.row();
            actions.add(CompareCard.button(() -> {
                comparing = p.getId() != null && p.getId().equals(comparing) ? null : p.getId();
                updateDynamicComponents();
            })).left();
            UiFit.pinRight(rows.add(actions).top());
            rows.row();
        }
    }

    /** PT-C04: the trainer's and committee's view of every man, and the recommended picks. */
    static List<Row> verdicts(Futtoboru game, Club currentClub, SaveGame save, List<Candidate> men,
            LocalDateTime today) {
        int season = CandidatePools.poolSeason(save, today.toLocalDate());
        ContractBand band = ContractManager.bandOf(save, currentClub, season);
        int bandMax = band != null && band.getSeasonWageMax() != null ? ContractBand.shillings(band.getSeasonWageMax())
                : 0;
        PoolRegion own = CandidatePools.regionOf(currentClub);
        List<Row> out = new ArrayList<>();
        for (Candidate c : men) {
            Player p = c.getPlayer();
            if (p == null || p.getPerson() == null) {
                continue;
            }
            Perception.Report report = Perception.report(save, p, c, game.random());
            boolean keeper = p.getPosition() == Position.GOALKEEPER;
            CandidateOpinions.Opinion trainer = CandidateOpinions.trainer(report, keeper);
            int wanted = Signings.wantedShillings(save, currentClub, p, today.toLocalDate(), game.random());
            CandidateOpinions.Favour favour = new CandidateOpinions.Favour(CandidateOpinions.wage(wanted, bandMax),
                    own != null && own.dataId().equals(c.getRegion()),
                    CandidateOpinions.reputationBand(p.getPerson().getReputation()));
            ShortlistEntry entry = Shortlists.entry(save, currentClub.getId(), p.getId());
            boolean tipped = entry != null && entry.getSuggestedBy() != null;
            out.add(new Row(c, report, new CandidateOpinions.Verdict(trainer, favour, tipped,
                    CandidateOpinions.score(trainer, favour, tipped), false), entry,
                    CandidateOpinions.judges(report, keeper), false));
        }
        double[] scores = new double[out.size()];
        int[] levels = new int[out.size()];
        for (int i = 0; i < out.size(); i++) {
            scores[i] = out.get(i).v().score();
            levels[i] = out.get(i).v().trainer().level();
        }
        for (int i : CandidateOpinions.recommended(scores, levels)) {
            Row r = out.get(i);
            CandidateOpinions.Verdict v = r.v();
            out.set(i, new Row(r.c(), r.report(), new CandidateOpinions.Verdict(v.trainer(), v.committee(),
                    v.tipped(), v.score(), true), r.entry(), r.judges(), false));
        }
        boolean[] eligible = new boolean[out.size()];
        for (int i = 0; i < out.size(); i++) {
            eligible[i] = out.get(i).v().trainer().seen()
                    && out.get(i).v().committee().wage() != CandidateOpinions.Wage.OVER;
        }
        int fav = CandidateOpinions.favoured(scores, eligible);
        if (fav >= 0) {
            Row r = out.get(fav);
            out.set(fav, new Row(r.c(), r.report(), r.v(), r.entry(), r.judges(), true));
        }
        return out;
    }

    /** "Ireland, came over aged 6 (Mill hand)": birth country, arrival, backstory. */
    static String origin(Candidate c, Person person) {
        String country = person.getCountry() != null ? person.getCountry().getCommonName() : "-";
        String born = c.getArrivedAge() != null
                ? LanguageModLoader.format("candidates_came_over", country, c.getArrivedAge())
                : country;
        if (c.getOrigin() == null) {
            return born;
        }
        return LanguageModLoader.format("candidates_origin_line", born, text(originKey(c.getOrigin())));
    }

    /** @return the bundle key of an origin backstory ({@code gentleman-amateur} -> {@code origin_gentleman_amateur}) */
    public static String originKey(String originId) {
        return "origin_" + originId.replace('-', '_');
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
