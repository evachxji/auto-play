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
}
