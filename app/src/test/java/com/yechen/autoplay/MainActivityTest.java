package com.yechen.autoplay;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MainActivityTest {
    @Test public void projectionPagesEnterFromRightAndLeaveToLeft() {
        assertTrue(MainActivity.incomingPageOffset(true, 1000) > 0);
        assertTrue(MainActivity.outgoingPageOffset(true, 1000) < 0);
    }

    @Test public void speakerPagesEnterFromLeftAndLeaveToRight() {
        assertTrue(MainActivity.incomingPageOffset(false, 1000) < 0);
        assertTrue(MainActivity.outgoingPageOffset(false, 1000) > 0);
    }

    @Test public void indicatorTravelsExactlyOneTabWidth() {
        assertEquals(0, MainActivity.indicatorOffset(false, 500), 0);
        assertEquals(500, MainActivity.indicatorOffset(true, 500), 0);
    }
}
