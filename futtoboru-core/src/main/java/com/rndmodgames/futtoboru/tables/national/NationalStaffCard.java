package com.rndmodgames.futtoboru.tables.national;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.internationals.NationalStaff;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-16 (D88): the national staff on the desk: one card per post the side's body has on the day
 * ({@link NationalStaff#slots}, from {@code posts.json}), each with its holder, his wage (the Association's), his
 * skill in words and stars (D46) and, for a vacancy, a short list with a Hire button (the {@code StaffHire} way).
 * Rebuilt by {@link NationalDeskScreenTable}; the open lists are kept here between rebuilds.
 */
final class NationalStaffCard {

    static final String CARD_NAME = "nat-staff-card";
    static final String SLOT_NAME = "nat-staff-slot-";
    static final String SHOW_NAME = "nat-staff-show-";
    static final String CANDIDATE_NAME = "nat-staff-man-";
    static final String HIRE_NAME = "nat-staff-hire-";
    static final String NONE_NAME = "nat-staff-none";

    private final Set<String> open = new HashSet<>();
    private String answer;

    /** @return the staff card for {@code country}; the page is rebuilt through {@code rebuild} after a click */
    VisTable build(SaveGame save, String country, RandomSource root, Runnable rebuild) {
        VisTable card = new VisTable(true);
        card.setName(CARD_NAME);
        card.top().left();
        card.add(com.rndmodgames.futtoboru.tables.competitions.CompetitionUi
                .heading(LanguageModLoader.getValue("nat_staff_heading"))).growX().left().row();
        float wide = UiTheme.size("text.wrap");
        LocalDateTime now = save.getGameDate();
        NationalData.Posts row = NationalStaff.rowToday(country, now.toLocalDate());
        List<NationalStaff.Slot> slots = NationalStaff.slots(save, row, country);
        if (slots.isEmpty()) {
            VisTable none = new VisTable(true);
            none.setName(NONE_NAME);
            none.add(Cards.prose(LanguageModLoader.getValue("nat_staff_none"), "text.secondary")).left().width(wide)
                    .minWidth(WrapLabel.narrowest());
            card.add(none).left().padLeft(UiTheme.space("md")).row();
            return card;
        }
        if (answer != null) {
            card.add(Cards.prose(answer, "state.warning")).left().width(wide).minWidth(WrapLabel.narrowest())
                    .padLeft(UiTheme.space("md")).row();
        }
        for (NationalStaff.Slot slot : slots) {
            String key = slot.role() + "-" + slot.index();
            VisTable post = Cards.card();
            post.setName(SLOT_NAME + key);
            post.add(Cards.heading(LanguageModLoader.getValue(roleKey(slot.role())), "subheading")).left()
                    .row();
            Person man = NationalStaff.holder(save, slot);
            if (man != null) {
                String club = NationalStaff.postOf(slot.role());
                String words = LanguageModLoader.getValue(skillKey(man, club));
                VisTable who = new VisTable(true);
                who.add(Cards.prose(TrainerHiring.fullName(man), "text.primary")).left();
                who.add(PerceptionCard.verdict(words, NationalStaff.stars(man, club), null, false)).left();
                post.add(who).left().row();
                post.add(Cards.prose(LanguageModLoader.format("nat_staff_holder", TrainerHiring.fullName(man),
                        slot.since() == null ? "" : GameFormat.mediumDate(slot.since()),
                        Money.format(Shortlists.pounds(slot.weekPence()))), "text.secondary")).left().width(wide)
                        .minWidth(WrapLabel.narrowest()).row();
            } else {
                post.add(Cards.prose(LanguageModLoader.getValue("nat_staff_vacant"), "state.warning")).left()
                        .width(wide).minWidth(WrapLabel.narrowest()).row();
            }
            post.add(Cards.prose(LanguageModLoader.getValue(effectKey(slot.role())), "text.secondary"))
                    .left().width(wide).minWidth(WrapLabel.narrowest()).row();
            if (man == null) {
                shortlist(post, save, row, country, slot, key, now, root, wide, rebuild);
            }
            card.add(post).left().padLeft(UiTheme.space("md")).padTop(UiTheme.space("xs")).row();
        }
        return card;
    }

    private static String roleKey(String role) {
        return switch (role) {
        case NationalStaff.ASSISTANT -> "nat_staff_role_assistant";
        case NationalStaff.TRAINER -> "nat_staff_role_trainer";
        case NationalStaff.PHYSIO -> "nat_staff_role_physio";
        case NationalStaff.DOCTOR -> "nat_staff_role_doctor";
        default -> "nat_staff_role_scout";
        };
    }

    private static String effectKey(String role) {
        return switch (role) {
        case NationalStaff.ASSISTANT -> "nat_staff_effect_assistant";
        case NationalStaff.TRAINER -> "nat_staff_effect_trainer";
        case NationalStaff.PHYSIO -> "nat_staff_effect_physio";
        case NationalStaff.DOCTOR -> "nat_staff_effect_doctor";
        default -> "nat_staff_effect_scout";
        };
    }

    private static String skillKey(Person man, String post) {
        return com.rndmodgames.futtoboru.data.Profession.TRAINER.equals(post) ? TrainerHiring.skillKey(man)
                : StaffPosts.skillKey(man, post);
    }

    private void shortlist(VisTable post, SaveGame save, NationalData.Posts row, String country,
            NationalStaff.Slot slot, String key, LocalDateTime now, RandomSource root, float wide, Runnable rebuild) {
        VisTextButton toggle = new VisTextButton(LanguageModLoader.getValue(
                open.contains(key) ? "staff_hire_hide" : "staff_hire_show"));
        toggle.setName(SHOW_NAME + key);
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!open.remove(key)) {
                    open.add(key);
                }
                answer = null;
                rebuild.run();
            }
        });
        post.add(toggle).left().row();
        if (!open.contains(key)) {
            return;
        }
        List<NationalStaff.Candidate> men = NationalStaff.candidates(save, row, country, slot.role(), slot.index(), now,
                root);
        if (men.isEmpty()) {
            post.add(Cards.prose(LanguageModLoader.getValue("staff_hire_nobody"), "text.secondary")).left().width(wide)
                    .minWidth(WrapLabel.narrowest()).row();
        }
        for (int i = 0; i < men.size(); i++) {
            NationalStaff.Candidate man = men.get(i);
            VisTable line = new VisTable(true);
            line.setName(CANDIDATE_NAME + key + "-" + i);
            line.add(Cards.heading(man.name(), "subheading")).left();
            line.add(PerceptionCard.stars(man.stars())).left().row();
            line.add(Cards.prose(man.why(), "text.primary")).left().colspan(2).width(wide)
                    .minWidth(WrapLabel.narrowest()).row();
            VisTextButton engage = new VisTextButton(LanguageModLoader.getValue("staff_hire_engage"));
            engage.setName(HIRE_NAME + key + "-" + i);
            engage.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    NationalStaff.Result out = NationalStaff.hire(save, row, country, slot.role(), slot.index(), man.id(),
                            now);
                    if (out == NationalStaff.Result.HIRED) {
                        open.remove(key);
                        answer = null;
                    } else {
                        answer = LanguageModLoader.getValue(out == NationalStaff.Result.OVER_BUDGET ? "nat_staff_hire_over"
                                : out == NationalStaff.Result.NOT_OPEN ? "nat_staff_hire_closed" : "nat_staff_hire_gone");
                    }
                    rebuild.run();
                }
            });
            line.add(engage).left().colspan(2).row();
            post.add(line).left().padBottom(UiTheme.space("xs")).row();
        }
    }
}
