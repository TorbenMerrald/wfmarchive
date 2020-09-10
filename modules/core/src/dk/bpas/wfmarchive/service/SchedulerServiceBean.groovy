package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.app.ServerConfig;
import org.springframework.stereotype.Service

import javax.inject.Inject;

@Service(SchedulerService.NAME)
public class SchedulerServiceBean implements SchedulerService {

    @Inject
    ServerConfig serverConfig

    @Override
    def isSchedulingActive() {

        return serverConfig.schedulingActive

    }
}