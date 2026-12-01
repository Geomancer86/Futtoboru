package com.rndmodgames.futtoboru.tables.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;

/** U-20 lane D: the colour token of an application's state chip. */
class StatusChipTest {

    @Test
    void anOfferIsGreenARefusalRedWaitingAmberTheRestMuted() {
        assertEquals("application.offer", StatusChip.token(ApplicationStatus.OFFER_RECEIVED));
        assertEquals("application.offer", StatusChip.token(ApplicationStatus.ACCEPTED));
        assertEquals("application.rejected", StatusChip.token(ApplicationStatus.REJECTED));
        assertEquals("state.warning", StatusChip.token(ApplicationStatus.PENDING));
        assertEquals("text.muted", StatusChip.token(ApplicationStatus.EXPIRED));
        assertEquals("text.muted", StatusChip.token(null));
    }
}
