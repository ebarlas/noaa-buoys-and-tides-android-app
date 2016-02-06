package barlas.noaa.settings.impl;

import android.test.AndroidTestCase;

import junit.framework.Assert;

import java.text.SimpleDateFormat;
import java.util.Date;

public class SettingsManagerImplTest extends AndroidTestCase {

    public void testSettings() throws Exception {
        SettingsManagerImpl sm = new SettingsManagerImpl(getContext());
        Date date = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").parse("2016-02-05T11:00:00");
        sm.setSilentAfterHours(false);
        Assert.assertFalse(sm.isSilentAfterHours());
        sm.setSilentAfterHours(true);
        Assert.assertTrue(sm.isSilentAfterHours());
        sm.setSilentAfter(22, 30);
        sm.setSilentBefore(8, 30);
        Assert.assertFalse(sm.isSilentAfterHours(date.getTime()));
        sm.setSilentAfter(22, 30);
        sm.setSilentBefore(11, 30);
        Assert.assertTrue(sm.isSilentAfterHours(date.getTime()));
        sm.setSilentAfter(10, 30);
        sm.setSilentBefore(2, 15);
        Assert.assertTrue(sm.isSilentAfterHours(date.getTime()));
        sm.setSilentAfter(12, 30);
        sm.setSilentBefore(2, 15);
        Assert.assertFalse(sm.isSilentAfterHours(date.getTime()));
    }

}
