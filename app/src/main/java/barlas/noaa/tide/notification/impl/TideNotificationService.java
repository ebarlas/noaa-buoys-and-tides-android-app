package barlas.noaa.tide.notification.impl;

import android.app.IntentService;
import android.content.Intent;

import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.tide.task.TideTask;
import barlas.noaa.tide.task.TideTaskLocator;

public class TideNotificationService extends IntentService {

    private TideTask tideTask;
    private Logger logger;

    public TideNotificationService() {
        super("tide-notifications");
    }

    @Override
    public void onCreate() {
        super.onCreate();
        tideTask = ((TideTaskLocator) getApplication()).tideTask();
        logger = ((LoggerLocator) getApplication()).logger();
    }

    @Override
    protected void onHandleIntent(Intent intent) {
        try {
            logger.info("started tide service");
            tideTask.start("TideNotificationService").get();
            logger.info("completed tide service");
        } catch (Exception e) {
            logger.error("error occurred executing tide service", e);
        }
    }

}
