package com.rndmodgames.futtoboru.engine.jobs;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Backgrounds;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-SUCCESSION-CHOICE: the extension point of the succession screen. The screen lists {@link Choice} cards from every
 * {@link Provider} in {@link #PROVIDERS}, in order, and always adds its own "end the career" button. Today one kind:
 * the committee's men ({@link Committee}). A later kind (an heir, a protégé, an old player of the club, a name from the
 * pools, a man off the job market) is one more {@code Provider} added to the list: the screen is not rewritten.
 * A choice is only ever taken by the player ({@link Choice#take}); nothing here runs on a day.
 */
public final class SuccessionChoices {

    /** One card on the succession screen: a man to carry on as, why he is offered, and the taking of him. */
    public interface Choice {
        /** a stable id for the card's button name and tests ({@code "committee-0"}) */
        String id();

        /** the man the career would go on as (not in the world until taken) */
        Person man();

        /** the card's first line: name, what he is, his age */
        String title(SaveGame save);

        /** the why line: why this man is offered */
        String why(SaveGame save);

        /** up to a few dim lines under the why line (what his background does) */
        List<String> details(SaveGame save);

        /**
         * SUCC-02: his successor kind ({@code Inheritance.KINDS}); null for the committee's plain man. A kinded card
         * takes him with {@code Succession.choose(save, root, man(), kind(), messages)}, and its card may show
         * {@code Inheritance.preview} (what passes and what is lost).
         */
        default String kind() {
            return null;
        }

        /** the player takes him: @return the new owner, or null when the offer is gone */
        Person take(SaveGame save, RandomSource root, MessageManager messages);
    }

    /** A source of succession cards for a pending offer (empty when it has none for it). */
    public interface Provider {
        List<Choice> choices(SaveGame save, RandomSource root);
    }

    /** The providers the screen asks, in order. Add a new succession kind here. */
    public static final List<Provider> PROVIDERS = List.of(new Committee(), new SuccessionKinds());

    private SuccessionChoices() {
    }

    /** @return every card for the pending offer, none when there is no offer or the career has ended */
    public static List<Choice> all(SaveGame save, RandomSource root) {
        List<Choice> out = new ArrayList<>();
        SuccessionOffer offer = save == null ? null : save.getSuccession();
        if (offer == null || offer.isEnded() || root == null) {
            return out;
        }
        for (Provider p : PROVIDERS) {
            out.addAll(p.choices(save, root));
        }
        return out;
    }

    /** CAREER-12: the committee's three men ({@link Succession#candidates}, taken by {@link Succession#choose}). */
    public static final class Committee implements Provider {

        @Override
        public List<Choice> choices(SaveGame save, RandomSource root) {
            List<Choice> out = new ArrayList<>();
            List<Person> men = Succession.candidates(save, root);
            for (int i = 0; i < men.size(); i++) {
                out.add(new CommitteeMan(men.get(i), i));
            }
            return out;
        }
    }

    private record CommitteeMan(Person man, int index) implements Choice {

        @Override
        public String id() {
            return "committee-" + index;
        }

        @Override
        public String title(SaveGame save) {
            return Succession.fullName(man) + ": " + Backgrounds.name(Backgrounds.of(man)) + ". "
                    + LanguageModLoader.format("succession_candidate_age", Succession.age(man, save.getGameDate()));
        }

        @Override
        public String why(SaveGame save) {
            SuccessionOffer offer = save.getSuccession();
            Club club = offer != null && offer.getClub() != null ? save.getClubById(offer.getClub()) : null;
            return LanguageModLoader.format("succession_choice_why", Backgrounds.description(Backgrounds.of(man)),
                    man.getCountry() != null && man.getCountry().getCommonName() != null ? man.getCountry().getCommonName() : "", club != null ? club.getName() : "-");
        }

        @Override
        public List<String> details(SaveGame save) {
            List<String> lines = Backgrounds.effectLines(Backgrounds.of(man));
            return lines.subList(0, Math.min(2, lines.size()));
        }

        @Override
        public Person take(SaveGame save, RandomSource root, MessageManager messages) {
            return Succession.choose(save, root, index, messages);
        }
    }
}
