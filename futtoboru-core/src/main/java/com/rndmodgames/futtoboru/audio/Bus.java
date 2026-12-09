package com.rndmodgames.futtoboru.audio;

/**
 * SND-02 (MATCH_SOUND §3): the mixer buses under master. The whistle has its own bus so it is never ducked, but it
 * follows the Effects slider.
 */
public enum Bus {
    CROWD,
    EFFECTS,
    WHISTLE,
    INTERFACE;

    /** The bus whose slider sets this bus's level (the whistle rides the Effects slider). */
    public Bus sliderBus() {
        return this == WHISTLE ? EFFECTS : this;
    }
}
