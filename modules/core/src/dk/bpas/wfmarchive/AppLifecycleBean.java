package dk.bpas.wfmarchive;

import com.haulmont.addon.bproc.core.BeforeProcessEngineInitEvent;
import com.haulmont.cuba.core.global.Events;
import com.haulmont.cuba.core.sys.events.AppContextInitializedEvent;
import com.haulmont.cuba.core.sys.events.AppContextStartedEvent;
import com.haulmont.cuba.core.sys.events.AppContextStoppedEvent;
import org.flowable.engine.ProcessEngineConfiguration;
import org.flowable.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.slf4j.Logger;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.inject.Inject;


@Component(AppLifecycleBean.NAME)
public class AppLifecycleBean {
    public static final String NAME = "flexicaptureinvoices_MyAppLifecycleBean";

    @Inject
    private Logger log;


    // event type is defined by annotation parameter
    @EventListener(AppContextInitializedEvent.class)
    // run after all platform listeners
    @Order(Events.LOWEST_PLATFORM_PRECEDENCE + 100)
    protected void appInitialized() {
        log.info("Initialized");
    }

    // event type is defined by method parameter
    @EventListener
    protected void appStarted(AppContextStartedEvent event) {
    }

    @EventListener
    protected void appStopped(AppContextStoppedEvent event) {

        log.info("Stopped");
    }

    @EventListener
    public void onBeforeProcessEngineInit(BeforeProcessEngineInitEvent event) {
        ProcessEngineConfiguration processEngineConfiguration = event.getProcessEngineConfiguration();
        ((ProcessEngineConfigurationImpl) processEngineConfiguration).setAsyncExecutorNumberOfRetries(3);
        ((ProcessEngineConfigurationImpl) processEngineConfiguration).setAsyncFailedJobWaitTime(120);
        ((ProcessEngineConfigurationImpl) processEngineConfiguration).setAsyncExecutorCorePoolSize(1);
        ((ProcessEngineConfigurationImpl) processEngineConfiguration).setAsyncExecutorMaxPoolSize(1);
        // Delete processed tasks
        // ((ProcessEngineConfigurationImpl) processEngineConfiguration).setEnableHistoryCleaning(true);
        ((ProcessEngineConfigurationImpl) processEngineConfiguration).setCleanInstancesEndedAfterNumberOfDays(5);
    }
}