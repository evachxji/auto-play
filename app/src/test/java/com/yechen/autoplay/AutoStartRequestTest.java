package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class AutoStartRequestTest {
    @Test public void quickSettingsActionStartsPlayback() {
        assertTrue(AutoStartRequest.shouldStart(AutoStartRequest.ACTION, false));
    }

    @Test public void launcherActionDoesNotStartPlayback() {
        assertFalse(AutoStartRequest.shouldStart("android.intent.action.MAIN", false));
        assertFalse(AutoStartRequest.shouldStart(null, false));
    }

    @Test public void recreationDoesNotStartPlaybackAgain() {
        assertFalse(AutoStartRequest.shouldStart(AutoStartRequest.ACTION, true));
    }

    @Test public void projectionQuickSettingsActionStartsSavedProjection() {
        assertTrue(AutoStartRequest.shouldStartProjection(AutoStartRequest.PROJECTION_ACTION, false));
        assertFalse(AutoStartRequest.shouldStart(AutoStartRequest.PROJECTION_ACTION, false));
    }

    @Test public void projectionRecreationDoesNotStartAgain() {
        assertFalse(AutoStartRequest.shouldStartProjection(AutoStartRequest.PROJECTION_ACTION, true));
        assertFalse(AutoStartRequest.shouldStartProjection(AutoStartRequest.ACTION, false));
        assertFalse(AutoStartRequest.shouldStartProjection(null, false));
    }
}
