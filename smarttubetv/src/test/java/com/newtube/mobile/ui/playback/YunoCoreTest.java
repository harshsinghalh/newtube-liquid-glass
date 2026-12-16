package com.newtube.mobile.ui.playback;

import static org.junit.Assert.*;
import com.yuno.core.YunoCore;
import com.yuno.core.SpriteSheet;
import com.newtube.mobile.player.TrackLocale;
import java.util.Locale;
import org.junit.Test;

public class YunoCoreTest {
    @Test public void mediaPlanIsSharedAcrossJni() {
        assertEquals(1, YunoCore.route(1|2|4));
        assertEquals(2, YunoCore.route(1|2|4|8));
        assertEquals(3, YunoCore.route(128|32));
        assertEquals(5, YunoCore.route(512|32));
        assertEquals(7, YunoCore.route(128|16|32));
        assertEquals(0, YunoCore.seek(2000,-10000,3000));
        assertEquals(3000, YunoCore.seek(2000,10000,3000));
    }
    @Test public void englishOnlyAndAbstainsOnAmbiguity() {
        assertEquals("back:30000", YunoCore.request("command","rewind 30 seconds"));
        assertEquals("cc", YunoCore.request("command","show captions"));
        assertNull(YunoCore.request("command","turn captions on and off"));
        assertNull(YunoCore.request("command","buy stuff"));
    }
    @Test public void spritesUseTheIndexOfTheSelectedLevel() {
        SpriteSheet board=SpriteSheet.parse("https://i.ytimg.com/sb/test/L$L/$N.jpg?rs=key|48#27#100#10#10#0#default#id|160#90#93#5#5#2000#M$M#sign");
        assertNotNull(board);
        assertEquals(50000,board.getGroupDurationMS());
        assertEquals(93,board.frameCount());
        assertEquals("https://i.ytimg.com/sb/test/L1/M3.jpg?rs=key&sigh=sign",board.getGroupUrl(3));
        assertNull(SpriteSheet.parse("https://i.ytimg.com/|0#0#0#0#0#0#M$M#s"));
    }
    @Test public void localizedManifestNamesAndLanguageCodes() {
        Locale french = Locale.CANADA_FRENCH;
        assertTrue(TrackLocale.matches("French (auto-generated)*", french));
        assertTrue(TrackLocale.matches("français", french));
        assertTrue(TrackLocale.matches("fr-CA (dubbed)", french));
        assertFalse(TrackLocale.matches("Finnish", french));
        assertFalse(TrackLocale.matches(null, french));
    }

    @Test public void sponsorPrivacyAndDubSelection() {
        String url=YunoCore.request("sponsor-url","dQw4w9WgXcQ\nprimary\nsponsor");
        assertFalse(url.contains("dQw4w9WgXcQ"));
        assertTrue(url.contains("/5f6b?"));
        assertEquals("1",YunoCore.request("audio","fr-FR\nen (original)\nfr (dubbed-auto)"));
    }
}
