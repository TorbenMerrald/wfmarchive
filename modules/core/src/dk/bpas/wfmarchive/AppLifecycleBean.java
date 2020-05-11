package dk.bpas.wfmarchive;

import com.haulmont.cuba.core.global.Events;
import com.haulmont.cuba.core.sys.events.AppContextInitializedEvent;
import com.haulmont.cuba.core.sys.events.AppContextStartedEvent;
import com.haulmont.cuba.core.sys.events.AppContextStoppedEvent;
import dk.bpas.wfmarchive.service.CamelService;
import org.slf4j.Logger;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.inject.Inject;


@Component(AppLifecycleBean.NAME)
public class AppLifecycleBean {
    public static final String NAME = "flexicaptureinvoices_MyAppLifecycleBean";

    @Inject
    private Logger log;

    @Inject
    private CamelService camelService;

    // event type is defined by annotation parameter
    @EventListener(AppContextInitializedEvent.class)
    // run after all platform listeners
    @Order(Events.LOWEST_PLATFORM_PRECEDENCE + 100)
    protected void appInitialized() {
        log.info("Initialized");
        camelService.start();
    }

    // event type is defined by method parameter
    @EventListener
    protected void appStarted(AppContextStartedEvent event) {
    }

    @EventListener
    protected void appStopped(AppContextStoppedEvent event) {
        camelService.stop();
        log.info("Stopped");
    }
}