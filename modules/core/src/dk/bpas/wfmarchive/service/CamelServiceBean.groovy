package dk.bpas.wfmarchive.service


import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import dk.bpas.wfmarchive.core.routes.KofaxFileRoutePolling
import dk.bpas.wfmarchive.core.routes.WfmSendVendorDataToSubFolder
import dk.bpas.wfmarchive.entity.FolderPolling
import dk.bpas.wfmarchive.entity.PollingTypeEnum
import groovy.util.logging.Slf4j
import org.apache.camel.CamelContext
import org.springframework.stereotype.Service

import javax.inject.Inject

@Service(CamelService.NAME)
@Slf4j
public class CamelServiceBean implements CamelService {

    @Inject
    CamelContext camelContext

    @Inject
    Metadata metadata
    @Inject
    DataManager dataManager

    @Override
    def start() {

        log.info("Starting the CamelContext ..")

        def list = dataManager.load(FolderPolling.class)
        .query("select f from wfmarchive_FolderPolling f")
        .list()

        list.each {FolderPolling folderPolling ->

            if (folderPolling.enabled) {

                if (folderPolling.pollingtype == PollingTypeEnum.KOFAX) {
                    camelContext.addRoutes( new KofaxFileRoutePolling(camelContext, folderPolling.schedule, folderPolling.cleanupschedule, folderPolling.cleanupDays, folderPolling.fromFolder, folderPolling.toFolder))
                } else if (folderPolling.pollingtype == PollingTypeEnum.WFMTOVENDOR) {
                    camelContext.addRoutes( new WfmSendVendorDataToSubFolder(camelContext, folderPolling.schedule, folderPolling.fromFolder, folderPolling.toFolder))
                }

            }

        }

    }

    @Override
    def stop() {

        log.info("Stopping the CamelContext ..")
        camelContext.stop()

    }

    @Override
    def suspend() {

        log.info("Suspending CamelContext ..")
        camelContext.suspend()

    }

    @Override
    def resume() {

        log.info("Resuming the CamelContext ..")
        camelContext.resume()

    }
}