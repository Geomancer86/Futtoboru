package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDateTime;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-09: the coaching staff on the Training page. Each post open at the club today (ladder.json, by date) shows its
 * man in words and stars (exact: he is seen at work), or that it is vacant with the advert; the applicants arrive in
 * words with stars as unsure as the secretary's eye, each with Engage (the committee votes, or the top post decides
 * where he holds {@code staff}). A post before its date is not listed; with none open, one line says the trainer
 * does their work.
 */
final class StaffPostsCard {

    /** the section's actor name (tests) */
    static final String NAME = "staff-posts";

    private StaffPostsCard() {
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** @param owner the page (its stage for the spend confirmation); {@code refresh} rebuilds it */
    static void add(VisTable page, SaveGame game, Club club, Actor owner, Runnable refresh) {
        header(page, text("staff_posts_heading"));
        VisTable body = new VisTable(true); // its own two columns: the section fits by itself (headless test)
        body.setName(NAME);
        body.top().left();
        page.add(body).colspan(2).left();
        page.row();
        List<String> posts = StaffPosts.offeredPosts(game, club);
        if (posts.isEmpty()) {
            wrap(body, text("staff_posts_none"));
            return;
        }
        LocalDateTime today = game.getGameDate();
        for (String post : posts) {
            String label = StaffPosts.label(game, club, post);
            Person man = StaffPosts.holderOf(game, club, post);
            VisLabel name = Cards.dim(label);
            name.setWrap(true);
            body.add(name).left().top().width(UiTheme.size("col.wide"));
            if (man != null) {
                VisTable value = new VisTable(true);
                value.add(new WrapLabel(fullName(man))).left().padRight(UiTheme.space("sm"));
                value.add(PerceptionCard.verdict(text(StaffPosts.skillKey(man, post)),
                        StaffPosts.stars(game, club, man, post), null, false)).left();
                body.add(value).left().expandX();
                body.row();
                continue;
            }
            body.add(new WrapLabel(text("staff_posts_vacant"))).left().expandX();
            body.row();
            wrap(body, text(whyKey(post))); // MGR65-DESK: what the empty post costs the club
            TrainerSearch search = TrainerHiring.searchOf(game, club, post);
            if (search == null || search.getAdvertised() == null) {
                advertise(body, game, club, post, label, owner, refresh, today);
            } else if (!search.isApplicantsIn()) {
                wrap(body, LanguageModLoader.format("staff_posts_applicants_due",
                        GameFormat.mediumDate(search.getApplicantsDue().toLocalDate())));
            } else {
                applicants(body, game, club, post, search, refresh, today);
            }
        }
    }

    private static void applicants(VisTable body, SaveGame game, Club club, String post, TrainerSearch search,
            Runnable refresh, LocalDateTime today) {
        if (search.getEngaged() != null) {
            Person man = byId(game, search.getEngaged());
            wrap(body, LanguageModLoader.format("staff_posts_engaged_line",
                    man != null ? fullName(man) : "?",
                    GameFormat.mediumDate(search.getStartsOn().toLocalDate()),
                    Money.format(Shortlists.pounds(search.getEngagedPence()))));
            return;
        }
        for (int i = 0; i < search.getApplicants().size(); i++) {
            Long id = search.getApplicants().get(i);
            Person man = byId(game, id);
            if (man == null) {
                continue;
            }
            String words = StaffPosts.describe(game, man, post, search.getAsks().get(i));
            if (search.getVoted().contains(id)) {
                words = words + " " + text("training_trainer_voted_down_mark");
            }
            VisTable line = new VisTable(true);
            VisLabel label = new WrapLabel(words);
            label.setWrap(true);
            line.add(label).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            line.add(PerceptionCard.stars(StaffPosts.stars(game, club, man, post))).left();
            VisTextButton engage = new VisTextButton(text("training_trainer_engage"));
            engage.setDisabled(search.getVoted().contains(id));
            engage.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!engage.isDisabled()) {
                        TrainerHiring.engage(game, club, post, id, today);
                        refresh.run();
                    }
                }
            });
            line.add(engage).left();
            body.add(line).colspan(2).left();
            body.row();
        }
    }

    private static void advertise(VisTable body, SaveGame game, Club club, String post, String label, Actor owner,
            Runnable refresh, LocalDateTime today) {
        VisTextButton advertise = new VisTextButton(LanguageModLoader.format("staff_posts_advertise", label,
                Money.format(Shortlists.pounds(TrainerHiring.advertPence(game, today.toLocalDate())))));
        String whyNot = SpendConfirm.whyNot(club, TrainerHiring.advertPence(game, today.toLocalDate()));
        advertise.setDisabled(whyNot != null);
        advertise.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!advertise.isDisabled()) {
                    SpendConfirm.spend(owner.getStage(), club, TrainerHiring.advertPence(game, today.toLocalDate()), () -> {
                        TrainerHiring.advertise(game, club, post, today);
                        refresh.run();
                    });
                }
            }
        });
        body.add(advertise).colspan(2).left();
        body.row();
    }

    /** MGR65-DESK: the language key of the line saying what an empty post costs ({@code staff_posts_why_chief_scout}) */
    static String whyKey(String post) {
        return "staff_posts_why_" + post.replace('-', '_');
    }

    private static Person byId(SaveGame game, Long id) {
        for (Person p : game.getAllPersons()) {
            if (p != null && id != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    private static void wrap(VisTable body, String value) {
        VisLabel label = new WrapLabel(value);
        label.setWrap(true);
        body.add(label).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        body.row();
    }

    private static void header(VisTable body, String title) {
        body.addSeparator().colspan(2).padTop(UiTheme.space("sm")).padBottom(UiTheme.space("xs"));
        body.row();
        VisLabel header = new WrapLabel(title);
        header.setFontScale(UiTheme.fontScale("subheading"));
        header.setColor(UiTheme.color("text.heading"));
        body.add(header).colspan(2).left();
        body.row();
    }

    /** a man's full name ("" parts skipped) */
    private static String fullName(Person man) {
        return ((man.getName() != null ? man.getName() : "") + " "
                + (man.getLastname() != null ? man.getLastname() : "")).trim();
    }
}
