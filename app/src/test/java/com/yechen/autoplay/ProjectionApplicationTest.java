package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class ProjectionApplicationTest {
    @Test public void onlyWebTvLiveRequiresPairing() {
        assertTrue(ProjectionApplication.WEBTV_LIVE.requiresPairing());
        assertFalse(ProjectionApplication.YANGSHIPIN.requiresPairing());
    }

    @Test public void unknownIdFallsBackToWebTvLive() {
        assertSame(ProjectionApplication.WEBTV_LIVE, ProjectionApplication.fromId("unknown"));
        assertSame(ProjectionApplication.YANGSHIPIN, ProjectionApplication.fromId("yangshipin"));
    }
}
