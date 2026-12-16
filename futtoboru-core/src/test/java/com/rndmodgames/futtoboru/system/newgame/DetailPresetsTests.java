package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** LD-01 (D73, docs/design/LEAGUE_DETAIL.md): the Detail words and their aliases, detail/presets.json loads and checks. */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class DetailPresetsTests {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");
    private static final String FILE = "core/detail/presets.json";

    @Test
    void sixWordsWithStarsTopToBottom() {
        assertEquals(6, Detail.values().length);
        int[] stars = { 5, 4, 3, 2, 1, 0 };
        String[] ids = { "full", "quick", "squads", "scores", "names", "off" };
        for (int i = 0; i < stars.length; i++) {
            Detail d = Detail.values()[i];
            assertEquals(ids[i], d.id());
            assertEquals(stars[i], d.stars());
            assertEquals("league_detail_" + ids[i], d.wordKey());
            assertEquals("league_detail_" + ids[i] + "_why", d.whyKey());
            assertEquals(d, Detail.parse(ids[i]));
            assertEquals(d, Detail.parse(ids[i].toUpperCase()));
            assertFalse(Detail.isAlias(ids[i]));
        }
        assertEquals(10, Detail.FULL.rating().hi());
        assertFalse(Detail.OFF.rating().seen());
        assertTrue(Detail.FULL.canBePlayable());
        assertTrue(Detail.QUICK.canBePlayable());
        for (Detail d : List.of(Detail.SQUADS, Detail.SCORES, Detail.NAMES, Detail.OFF)) {
            assertFalse(d.canBePlayable(), d.id());
        }
    }

    @Test
    void oldNamesReadAsAliases() {
        assertEquals(Detail.SCORES, Detail.parse("L0"));
        assertEquals(Detail.SQUADS, Detail.parse("L1"));
        assertEquals(Detail.FULL, Detail.parse("L2"));
        assertEquals(Detail.SCORES, Detail.parse(" digest "));
        assertTrue(Detail.isAlias("L1"));
        assertNull(Detail.parse("L3"));
        assertNull(Detail.parse(null));
        assertFalse(Detail.isAlias(null));
    }

    @Test
    void shippedPresetsLoadWithTodaysWorldAsDefault() {
        GameData data = GameData.loadDefault();
        assertEquals("", data.getReport().errorsText());
        DetailPresets presets = DetailPresets.from(data);
        assertEquals(List.of("tiers", "home", "deep"), presets.all().stream().map(DetailPresets.Preset::id).toList());
        assertEquals(1, presets.all().stream().filter(DetailPresets.Preset::isDefault).count());
        DetailPresets.Preset tiers = presets.defaultPreset();
        assertEquals(DetailPresets.TIERS, tiers.id());
        assertEquals("league_detail_preset_tiers", tiers.textKey());

        DetailPresets.Country england = tiers.country("england", 1);
        assertEquals(Detail.FULL, england.detail());
        assertTrue(england.playable());
        DetailPresets.Country scotland = tiers.country("scotland", 1);
        assertEquals(Detail.FULL, scotland.detail());
        assertTrue(scotland.playable(), "FIX-LDSTART: playable, as before LD-05");
        DetailPresets.Country argentina = tiers.country("argentina", 2);
        assertEquals(Detail.SCORES, argentina.detail());
        assertFalse(argentina.playable());
        assertNull(tiers.country("uruguay", 1));

        for (DetailPresets.Preset p : presets.all()) {
            for (DetailPresets.Rule r : p.rules()) {
                assertNotNull(r.detail(), p.id());
                assertTrue(!r.playable() || r.detail().canBePlayable(), p.id() + " " + r);
            }
        }
        DetailPresets.Preset deep = presets.get("deep");
        assertTrue(deep.rules().contains(new DetailPresets.Rule("T2", DetailPresets.Levels.LOWER, Detail.QUICK, true)));
    }

    @Test
    void loaderRejectsAPlayableScoresLevelAndAMissingTier() {
        GameData playable = GameData.load(patched(t -> t.replace(
                "{\"country\": \"argentina\", \"detail\": \"scores\", \"playable\": false",
                "{\"country\": \"argentina\", \"detail\": \"scores\", \"playable\": true")));
        assertTrue(playable.getReport().errorsText().contains("playable needs `quick` or `full`"),
                playable.getReport().errorsText());

        GameData noT4 = GameData.load(patched(t -> t.replace("{\"scope\": \"T4\", \"levels\": \"all\", \"detail\": \"off\", \"playable\": false}", "")
                .replace("\"playable\": false},\n     \n   ]", "\"playable\": false}\n   ]")));
        assertTrue(noT4.getReport().errorsText().contains("no rule for T4"), noT4.getReport().errorsText());

        GameData alias = GameData.load(patched(t -> t.replace(
                "{\"scope\": \"T1\", \"levels\": \"all\", \"detail\": \"full\"",
                "{\"scope\": \"T1\", \"levels\": \"all\", \"detail\": \"L2\"")));
        assertTrue(alias.getReport().errorsText().contains("rules[0].detail"), alias.getReport().errorsText());
    }

    /** The shipped data with the presets file changed by text replacement. */
    private static GameData.Source patched(UnaryOperator<String> edit) {
        return new GameData.Source() {
            @Override
            public String read(String path) {
                String text = BASE.read(path);
                return text != null && path.endsWith(FILE) ? edit.apply(text) : text;
            }

            @Override
            public List<String> listJson(String folder) {
                return BASE.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return BASE.listFolders();
            }
        };
    }
}
