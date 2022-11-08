package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.wfmarchive.service.ArchiveService
import org.flowable.common.engine.api.FlowableException
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

class UpdateFolderOnTheDocument implements JavaDelegate {

    private Expression tenant
    private Expression database
    private Expression documentId

    @Override
    void execute(DelegateExecution execution) {

        try {

            ArchiveService archiveService = AppBeans.get(ArchiveService.class)

            String tenant = tenant.getValue(execution)
            String database = database.getValue(execution)
            String documentid = documentId.getValue(execution)

            // Update the folders on this document
            archiveService.UpdateFolder(tenant, database, documentid)


        } catch (RuntimeException ex) {
            throw new FlowableException(ex.getMessage())
        }


    }
}
