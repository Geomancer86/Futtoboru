package com.rndmodgames.futtoboru.tables.person;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.inbox.DelegationCatalog;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DELEG-01 (docs/design/INBOX_DELEGATION.md §7): the "Responsibilities" card on a staff man's page. What he answers for
 * the club now (his standing delegation policies), with <b>assign / revoke</b> controls, and his <b>judging stars</b>
 * (from his {@link StaffJudgement}) so the player picks the responsible man by the same rating form (D46). December
 * slice: shown on the club's trainer page (the one delegable person; the secretary is the player himself).
 *
 * <p>DELEG-02: committee men are not persons, so they have no page of their own — but a category may still be handed to
 * <b>the committee</b> as a role. Each row therefore offers, beside the trainer's assign/revoke, a <b>"Let the
 * committee"</b> control wherever the data allows a committee man (e.g. friendly invitations, which only the committee
 * may answer). The policy is stored by the {@code committee} role (no person id), resolved to the club's committee man
 * at answer time.
 */
public final class ResponsibilitiesCard {

    public static final String CARD_NAME = "responsibilities-card";
    public static final String ASSIGN_NAME = "resp-assign-";
    public static final String REVOKE_NAME = "resp-revoke-";
    /** DELEG-02: the "hand it to the committee" / "take it back from the committee" controls, + the rule key */
    public static final String ASSIGN_COMMITTEE_NAME = "resp-assign-committee-";
    public static final String REVOKE_COMMITTEE_NAME = "resp-revoke-committee-";
    /** DEL-01d: his eye-for-the-kind stars on a category's row, + the rule key */
    public static final String EYE_NAME = "resp-eye-";

    private ResponsibilitiesCard() {
    }

    /** @return the card for this man, or null when he is not a delegable man of his club */
    public static VisTable of(SaveGame save, Person person, RandomSource root, Runnable refresh) {
        if (save == null || person == null || person.getCurrentClubId() == null) {
            return null;
        }
        Club club = save.getClubById(person.getCurrentClubId());
        if (club == null) {
            return null;
        }
        String role = roleOf(save, club, person);
        if (role == null) {
            return null; // not a trainer (the only delegable person this month)
        }
        Observer self = observerOf(save, club, person, root);
        VisTable card = Cards.card("pd_responsibilities_title");
        card.setName(CARD_NAME);

        // his judging stars: the player picks the responsible man by the same rating form
        if (person.getJudgement() != null) {
            Cards.pair(card, LanguageModLoader.getValue("pd_responsibilities_judging"),
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(judgingStars(person.getJudgement())),
                    "tip_uxp17_judging");
        }

        Observer committee = firstCommitteeMan(save, club);
        boolean anyRow = false;
        for (DataRecord rule : DelegationCatalog.rules()) {
            if (!Boolean.TRUE.equals(rule.bool("delegable", false))) {
                continue;
            }
            java.util.List<String> eligible = rule.strs("eligible");
            boolean trainerEligible = eligible.contains(role); // "trainer" for the only delegable person today
            boolean committeeEligible = eligible.contains(DelegationPolicy.ROLE_COMMITTEE);
            if (!trainerEligible && !committeeEligible) {
                continue; // nothing this page can hand out for this category
            }
            String scope = rule.str("scope");
            String key = rule.str("key");
            DelegationPolicy policy = InboxDelegate.policyFor(save, club, scope, key);
            boolean handledByHim = policy != null && handledBy(policy, person, role);
            boolean handledByCommittee = policy != null && policy.getPersonId() == null
                    && DelegationPolicy.ROLE_COMMITTEE.equals(policy.getRole());

            card.add(new WrapLabel(categoryWord(key))).left().padRight(UiTheme.space("md"));
            VisTable controls = new VisTable(true);
            controls.left();
            if (trainerEligible && self != null) {
                // DEL-01d: his eye for this kind as the secretary sees it, after how his past picks turned out
                PerceptionStars.Rating eye = com.rndmodgames.futtoboru.engine.inbox.DeskRows.judging(save,
                        club.getId(), self, DelegationCatalog.idOf(rule));
                if (eye.seen()) {
                    StarRating stars = com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(eye);
                    stars.setName(EYE_NAME + key);
                    controls.add(stars).left().padRight(UiTheme.space("xs"));
                }
            }
            if (trainerEligible) {
                controls.add(trainerControl(save, club, person, self, scope, key, handledByHim, refresh)).left();
            }
            if (committeeEligible) {
                controls.add(committeeControl(save, club, committee, scope, key, handledByCommittee, refresh)).left()
                        .padLeft(UiTheme.space("sm"));
            }
            card.add(controls).left().row();
            anyRow = true;
        }
        if (!anyRow && person.getJudgement() == null) {
            card.add(new WrapLabel(LanguageModLoader.getValue("pd_responsibilities_none"))).left().row();
        }
        return card;
    }

    /** The trainer (this person) assign/revoke control for a category. */
    private static VisTextButton trainerControl(SaveGame save, Club club, Person person, Observer self, String scope,
            String key, boolean handledByHim, Runnable refresh) {
        if (handledByHim) {
            VisTextButton revoke = new VisTextButton(LanguageModLoader.getValue("pd_responsibilities_revoke"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(revoke, "tip_ux_resp_revoke");
            revoke.setName(REVOKE_NAME + key);
            revoke.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    InboxDelegate.clearPolicy(save, club, scope, key);
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            return revoke;
        }
        VisTextButton assign = new VisTextButton(LanguageModLoader.getValue("pd_responsibilities_assign"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(assign, "tip_ux_resp_assign");
        assign.setName(ASSIGN_NAME + key);
        assign.setDisabled(self == null);
        assign.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (self != null) {
                    InboxDelegate.setPolicy(save, club, scope, key, self, save.getGameDate());
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            }
        });
        return assign;
    }

    /** DELEG-02: the "let the committee answer it" control — a role policy, no person (committee men are not persons). */
    private static VisTextButton committeeControl(SaveGame save, Club club, Observer committee, String scope, String key,
            boolean handledByCommittee, Runnable refresh) {
        if (handledByCommittee) {
            VisTextButton revoke = new VisTextButton(LanguageModLoader.getValue("pd_responsibilities_revoke"));
            revoke.setName(REVOKE_COMMITTEE_NAME + key);
            revoke.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    InboxDelegate.clearPolicy(save, club, scope, key);
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            return revoke;
        }
        VisTextButton assign = new VisTextButton(LanguageModLoader.getValue("pd_responsibilities_assign_committee"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(assign, "tip_ux_resp_assign_committee");
        assign.setName(ASSIGN_COMMITTEE_NAME + key);
        assign.setDisabled(committee == null);
        assign.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (committee != null) {
                    InboxDelegate.setPolicy(save, club, scope, key, committee, save.getGameDate());
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            }
        });
        return assign;
    }

    /** @return the club's first committee man as an observer (the role resolves to him at answer time), or null */
    private static Observer firstCommitteeMan(SaveGame save, Club club) {
        for (Observer o : Observers.committee(club)) {
            if (DelegationPolicy.ROLE_COMMITTEE.equals(InboxDelegate.roleOf(o))) {
                return o;
            }
        }
        return null;
    }

    /** @return the delegable role of this person at this club ({@code trainer}), or null */
    static String roleOf(SaveGame save, Club club, Person person) {
        Person trainer = StaffRoles.trainerOf(save, club);
        if (trainer != null && trainer.getId() != null && trainer.getId().equals(person.getId())) {
            return DelegationPolicy.ROLE_TRAINER;
        }
        return null;
    }

    private static boolean handledBy(DelegationPolicy policy, Person person, String role) {
        if (policy.getPersonId() != null) {
            return policy.getPersonId().equals(person.getId());
        }
        return role.equals(policy.getRole());
    }

    private static Observer observerOf(SaveGame save, Club club, Person person, RandomSource root) {
        String key = "p" + person.getId();
        for (Observer o : Observers.of(save, club, root)) {
            if (key.equals(o.key())) {
                return o;
            }
        }
        return null;
    }

    /** @return his overall eye for a man: the mean of his four judging skills as exact stars */
    static PerceptionStars.Rating judgingStars(StaffJudgement j) {
        float mean = (j.getPhysical() + j.getTechnical() + j.getMental() + j.getKeeper()) / 4f;
        return PerceptionStars.exact(mean);
    }

    private static String categoryWord(String key) {
        if ("RECRUITMENT".equals(key)) {
            return LanguageModLoader.getValue("inbox_category_recruitment");
        }
        if ("FRIENDLY_INVITATION".equals(key)) {
            return LanguageModLoader.getValue("inbox_category_match");
        }
        if (com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.MSG_CASE.equals(key)) {
            return LanguageModLoader.getValue("inbox_deleg_category_discipline"); // DEL-01a
        }
        if (com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.MSG_PETITION.equals(key)) {
            return LanguageModLoader.getValue("inbox_deleg_category_petition"); // DEL-01a
        }
        if (com.rndmodgames.futtoboru.engine.morale.UnrestRequests.MSG_REQUEST.equals(key)) {
            return LanguageModLoader.getValue("inbox_deleg_category_unrest"); // DEL-01b
        }
        if (com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.MSG_APPLICANTS.equals(key)) {
            return LanguageModLoader.getValue("inbox_deleg_category_trainer"); // DEL-01b
        }
        if (com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate.KEY.equals(key)) {
            return LanguageModLoader.getValue("inbox_deleg_category_training"); // TRAIN-AUTO
        }
        if (com.rndmodgames.futtoboru.engine.finances.AdmissionDelegate.KEY.equals(key)) {
            return LanguageModLoader.getValue("inbox_deleg_category_admission"); // PRICE-AI
        }
        String deskKey = com.rndmodgames.futtoboru.engine.inbox.DeskRows.categoryKey(key); // QOL-DESK
        return deskKey.equals(key) ? key : LanguageModLoader.getValue(deskKey);
    }
}
