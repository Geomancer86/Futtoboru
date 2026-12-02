package com.rndmodgames.futtoboru.tables.person;

import com.badlogic.gdx.scenes.scene2d.Actor;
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
 * slice: shown for the club's trainer (the one delegable person; committee men are not persons, and the secretary is
 * the player himself).
 */
public final class ResponsibilitiesCard {

    public static final String CARD_NAME = "responsibilities-card";
    public static final String ASSIGN_NAME = "resp-assign-";
    public static final String REVOKE_NAME = "resp-revoke-";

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
                    new StarRating(judgingStars(person.getJudgement())));
        }

        boolean anyRow = false;
        for (DataRecord rule : DelegationCatalog.rules()) {
            if (!Boolean.TRUE.equals(rule.bool("delegable", false)) || !rule.strs("eligible").contains(role)) {
                continue;
            }
            String scope = rule.str("scope");
            String key = rule.str("key");
            DelegationPolicy policy = InboxDelegate.policyFor(save, club, scope, key);
            boolean handledByHim = policy != null && handledBy(policy, person, role);
            card.add(new VisLabel(categoryWord(key))).left().padRight(UiTheme.space("md"));
            if (handledByHim) {
                VisTextButton revoke = new VisTextButton(LanguageModLoader.getValue("pd_responsibilities_revoke"));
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
                card.add(revoke).left().row();
            } else {
                VisTextButton assign = new VisTextButton(LanguageModLoader.getValue("pd_responsibilities_assign"));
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
                card.add(assign).left().row();
            }
            anyRow = true;
        }
        if (!anyRow && person.getJudgement() == null) {
            card.add(new VisLabel(LanguageModLoader.getValue("pd_responsibilities_none"))).left().row();
        }
        return card;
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
        return key;
    }
}
