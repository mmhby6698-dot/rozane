package ir.roozaneh.app

import android.net.Uri
import ir.roozaneh.app.core.reminders.AlarmSound
import ir.roozaneh.app.core.reminders.Notifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class AlarmSoundTest {

    @Test fun bundledFallbackAlwaysAvailable() {
        val fallback = Uri.parse("android.resource://ir.roozaneh.app/" + R.raw.alarm_fallback)
        assertEquals(fallback, AlarmSound.fallbackUri(org.robolectric.RuntimeEnvironment.getApplication().also {
            // package name under test is ir.roozaneh.app
        }.let { org.robolectric.RuntimeEnvironment.getApplication() }))
        assertEquals("android.resource", fallback.scheme)
        assertTrue("bundled alarm tone missing", R.raw.alarm_fallback != 0)
    }

    @Test fun pickUriPrefersSystemAlarmThenRingtoneThenFallback() {
        val alarm = Uri.parse("content://media/alarm")
        val ringtone = Uri.parse("content://media/ringtone")
        val fallback = Uri.parse("android.resource://app/1")
        assertEquals(alarm, AlarmSound.pickUri(alarm, ringtone, fallback))
        assertEquals(ringtone, AlarmSound.pickUri(null, ringtone, fallback))
        assertEquals(fallback, AlarmSound.pickUri(null, null, fallback))
    }

    @Test fun alarmVolumeZeroIsNotAudible() {
        assertFalse(AlarmSound.volumeAudible(0, 15))
        assertTrue(AlarmSound.volumeAudible(3, 15))
        assertTrue(AlarmSound.volumeAudible(0, 0))
    }

    @Test fun ringingChannelHasAFreshId() {
        // Previous ids are deleted on startup because channel sound cannot be changed.
        assertEquals("alarm_ring_v3", Notifier.CHANNEL_ALARM)
        assertNotEquals("alarm_ringing_v2", Notifier.CHANNEL_ALARM)
    }
}
