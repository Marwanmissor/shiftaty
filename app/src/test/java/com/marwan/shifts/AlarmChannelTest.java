package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.media.AudioAttributes;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The alarm's two channels, both built here so both paths are read directly rather than through the phone's answer.
 *
 * His ruling of 1 January: one source of sound and no silent alarm. The ring screen plays the phone's alarm tone, so
 * the channel it posts on carries none; a phone that will not show the screen rings from the notification instead,
 * on a channel that does carry it. A channel's sound cannot be changed once it exists, so the silent one is a
 * channel of its own.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmChannelTest {

    @Test public void theScreenPathIsSilentAndTheNotificationPathIsNot() {
        NotificationChannel screen = Reminder.alarmChannelObject(true, "المنبه");
        NotificationChannel card = Reminder.alarmChannelObject(false, "المنبه");
        assertEquals("the silent channel has an id of its own", "pre_alarm_v2", screen.getId());
        assertEquals("and the sounding one keeps the channel he already has", "pre_alarm", card.getId());
        assertNull("the screen makes the sound on the first", screen.getSound());
        assertNotNull("the notification makes it on the second", card.getSound());
        assertEquals("on the alarm stream, which a phone on silent still plays",
                AudioAttributes.USAGE_ALARM, card.getAudioAttributes().getUsage());
        assertEquals("both at the importance an alarm needs",
                NotificationManager.IMPORTANCE_HIGH, screen.getImportance());
        assertEquals("both at the importance an alarm needs",
                NotificationManager.IMPORTANCE_HIGH, card.getImportance());
    }

    @Test public void theDecisionNamesTheSilentChannelOnlyWhenTheScreenCanRing() {
        assertEquals("pre_alarm_v2", Reminder.alarmChannel(true));
        assertEquals("pre_alarm", Reminder.alarmChannel(false));
    }
}
