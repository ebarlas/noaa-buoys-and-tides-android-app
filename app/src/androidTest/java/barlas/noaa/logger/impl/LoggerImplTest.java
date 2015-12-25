package barlas.noaa.logger.impl;

import android.test.AndroidTestCase;

import junit.framework.Assert;

import java.util.List;

public class LoggerImplTest extends AndroidTestCase {

    public void testLogger() {
        LoggerImpl logger = new LoggerImpl(getContext(), 3);
        logger.debug("one");
        logger.info("two");
        logger.warn("three");

        List<String> list = logger.logs();
        Assert.assertEquals(3, list.size());
        Assert.assertTrue(list.get(0).contains("one"));
        Assert.assertTrue(list.get(0).contains("DEBUG"));
        Assert.assertTrue(list.get(1).contains("two"));
        Assert.assertTrue(list.get(1).contains("INFO"));
        Assert.assertTrue(list.get(2).contains("three"));
        Assert.assertTrue(list.get(2).contains("WARN"));

        logger.error("four");
        list = logger.logs();
        Assert.assertEquals(3, list.size());
        Assert.assertTrue(list.get(0).contains("two"));
        Assert.assertTrue(list.get(0).contains("INFO"));
        Assert.assertTrue(list.get(1).contains("three"));
        Assert.assertTrue(list.get(1).contains("WARN"));
        Assert.assertTrue(list.get(2).contains("four"));
        Assert.assertTrue(list.get(2).contains("ERROR"));
    }

}
