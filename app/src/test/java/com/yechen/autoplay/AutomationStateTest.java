package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class AutomationStateTest {
    @Test public void favoritesNavigateToMineAndCollectionBeforePlaying() {
        AutomationState state = new AutomationState(PlaybackSource.FAVORITES);
        assertEquals("我的", state.nextTarget());
        state.advance();
        assertEquals("收藏", state.nextTarget());
        state.advance();
        assertEquals("全部播放", state.nextTarget());
        state.advance();
        assertNull(state.nextTarget());
    }

    @Test public void daily30OpensHomeAndDailyCardBeforePlaying() {
        AutomationState state = new AutomationState(PlaybackSource.DAILY_30);
        assertEquals("首页", state.nextClickableTarget(false));
        state.advance();
        assertEquals("每日30首", state.nextTarget());
        state.advance();
        assertEquals("全部播放", state.nextTarget());
        state.advance();
        assertNull(state.nextTarget());
    }

    @Test public void daily30UsesRecommendTabWhenStartingFromFeed() {
        AutomationState state = new AutomationState(PlaybackSource.DAILY_30);
        assertEquals("推荐", state.nextClickableTarget(true));
        state.advance();
        assertEquals("每日30首", state.nextTarget());
    }

    @Test public void collectionTargetRequiresTextInsteadOfPlayerHeartDescription() {
        AutomationState state = new AutomationState(PlaybackSource.FAVORITES);
        state.advance();
        assertTrue(state.requiresTextFor("收藏"));
        assertFalse(state.requiresTextFor("全部播放"));
    }

    @Test public void bottomNavigationUsesNodeClickBeforeGesture() {
        AutomationState state = new AutomationState(PlaybackSource.FAVORITES);
        assertTrue(state.prefersNodeClick("我的"));
        assertTrue(state.prefersNodeClick("首页"));
        assertTrue(state.prefersNodeClick("刷歌"));
        assertFalse(state.prefersNodeClick("收藏"));
        assertFalse(state.prefersNodeClick("全部播放"));
    }

    @Test public void unknownStartupOrAdPageNeverTriggersBackNavigation() {
        AutomationState state = new AutomationState(PlaybackSource.FAVORITES);
        assertFalse(state.shouldNavigateBack(false, false));
        assertTrue(state.shouldNavigateBack(false, true));
        assertFalse(state.shouldNavigateBack(true, true));
    }

    @Test public void backButtonAloneDoesNotIdentifyAdAsDetailPage() {
        AutomationState state = new AutomationState(PlaybackSource.FAVORITES);
        assertFalse(state.isKnownDetailPage(false, true, false, false));
        assertTrue(state.isKnownDetailPage(true, false, false, false));
        assertTrue(state.isKnownDetailPage(false, true, true, true));
        assertFalse(state.isKnownPlayerPage(false, true, true));
        assertTrue(state.isKnownPlayerPage(true, true, true));
    }

    @Test public void sourceMarkersMatchRealQQPageTitles() {
        assertEquals("我的收藏", new AutomationState(PlaybackSource.FAVORITES).sourcePageMarker());
        assertEquals("每日30首", new AutomationState(PlaybackSource.DAILY_30).sourcePageMarker());
        assertEquals("刷歌", new AutomationState(PlaybackSource.RADIO).sourcePageMarker());
    }

    @Test public void playActionsRequireTheSelectedSourcePage() {
        AutomationState favorites = new AutomationState(PlaybackSource.FAVORITES);
        assertFalse(favorites.isSourcePageVisible("全部播放", false));
        assertTrue(favorites.isSourcePageVisible("全部播放", true));
        AutomationState daily = new AutomationState(PlaybackSource.DAILY_30);
        assertFalse(daily.isSourcePageVisible("全部播放", false));
        assertTrue(daily.isSourcePageVisible("全部播放", true));
        AutomationState radio = new AutomationState(PlaybackSource.RADIO);
        assertFalse(radio.isSourcePageVisible("播放", false));
        assertTrue(radio.isSourcePageVisible("播放", true));
        assertTrue(radio.isSourcePageVisible("首页", false));
    }

    @Test public void reportsApprovedProgressForEveryPlaybackSource() {
        AutomationState favorites = new AutomationState(PlaybackSource.FAVORITES);
        assertEquals("（3/6）QQ 音乐已打开，正在进入「我的」", favorites.progressMessage());
        favorites.advance();
        assertEquals("（4/6）正在打开《我的收藏》", favorites.progressMessage());
        favorites.advance();
        assertEquals("（5/6）已进入《我的收藏》，正在点击「全部播放」", favorites.progressMessage());

        AutomationState daily = new AutomationState(PlaybackSource.DAILY_30);
        daily.advance();
        assertEquals("（4/6）正在打开《每日30首》", daily.progressMessage());
        daily.advance();
        assertEquals("（5/6）已进入《每日30首》，正在点击「全部播放」", daily.progressMessage());

        AutomationState radio = new AutomationState(PlaybackSource.RADIO);
        assertEquals("（3/6）QQ 音乐已打开，正在进入「首页」", radio.progressMessage());
        radio.advance();
        assertEquals("（4/6）正在进入「刷歌」", radio.progressMessage());
        radio.advance();
        assertEquals("（5/6）已进入「刷歌」，正在点击「播放」", radio.progressMessage());
        radio.advance();
        assertNull(radio.progressMessage());
    }

    @Test public void radioOpensHomeAndFeedThenOffersPlayFallback() {
        AutomationState state = new AutomationState(PlaybackSource.RADIO);
        assertEquals("首页", state.nextTarget());
        state.advance();
        assertEquals("刷歌", state.nextTarget());
        state.advance();
        assertEquals("播放", state.nextTarget());
        state.advance();
        assertNull(state.nextTarget());
    }
}
