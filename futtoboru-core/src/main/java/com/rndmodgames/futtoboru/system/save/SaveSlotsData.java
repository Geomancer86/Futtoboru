package com.rndmodgames.futtoboru.system.save;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * F-22: the rows of the Load and Save screens, headless. Reads only each save's header ({@link SaveSummary}), never
 * the whole game; newest first. A save without a header (written before F-22) shows what can be read.
 */
public final class SaveSlotsData {

    /** One slot row: the header plus what the screen needs to decide how to draw it. */
    public static final class Slot {
        private final SaveSummary summary;

        Slot(SaveSummary summary) {
            this.summary = summary;
        }

        public SaveSummary summary() {
            return summary;
        }

        /** @return true when the save has a manager but no club (the manager is unemployed) */
        public boolean unemployed() {
            return summary.isLoadable() && summary.getManager() != null && summary.getClub() == null;
        }

        /** @return true when the save has no F-22 header fields (manager id, season): shown as "Older save" */
        public boolean olderSave() {
            return summary.isLoadable() && summary.getManagerId() == null && summary.getSeason() == null;
        }
    }

    private SaveSlotsData() {
    }

    /** @return the slot of one save already read (the Load window keeps its own newest-first list, U-20c) */
    public static Slot of(SaveSummary summary) {
        return new Slot(summary);
    }

    /** @return every save of the saves folder as a slot, newest first (unloadable ones included, marked) */
    public static List<Slot> list() {
        List<Slot> out = new ArrayList<>();
        for (SaveSummary s : SaveLoadSystem.listSaves()) {
            out.add(new Slot(s));
        }
        return out;
    }

    /** @return the slots the Save screen offers to overwrite: the loadable ones, never the autosave */
    public static List<Slot> overwritable() {
        List<Slot> out = new ArrayList<>();
        for (Slot s : list()) {
            if (s.summary().isLoadable() && !s.summary().isAutosave()) {
                out.add(s);
            }
        }
        return out;
    }

    /** Deletes a slot's save file. @return true when it is gone */
    public static boolean delete(Slot slot) {
        return slot != null && SaveSlots.delete(slot.summary());
    }
}
