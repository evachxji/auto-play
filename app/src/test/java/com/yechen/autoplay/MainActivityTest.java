package com.yechen.autoplay;

import org.junit.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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

    @Test public void automationResultsAndCancellationDoNotShowSystemToasts() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/MainActivity.java")), StandardCharsets.UTF_8);
        int callbacksStart = source.indexOf("coordinator = new StartCoordinator");
        int callbacksEnd = source.indexOf("handleAutoStart", callbacksStart);
        String callbacks = source.substring(callbacksStart, callbacksEnd);
        assertFalse(callbacks.contains("Toast.makeText"));
        assertFalse(callbacks.contains("showResult"));
        int cancelStart = source.indexOf("private void cancelAutomation");
        int cancelEnd = source.indexOf("onRequestPermissionsResult", cancelStart);
        String cancellation = source.substring(cancelStart, cancelEnd);
        assertFalse(cancellation.contains("Toast.makeText"));
        assertFalse(cancellation.contains("showStatus"));
    }
}
