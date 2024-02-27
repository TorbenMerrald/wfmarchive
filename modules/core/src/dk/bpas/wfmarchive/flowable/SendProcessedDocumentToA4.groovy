package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.wfmarchive.core.utilities.GenericTools
import dk.bpas.wfmarchive.service.PostProcessingService
import groovy.util.logging.Slf4j
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

@Slf4j
public class SendProcessedDocumentToA4 implements JavaDelegate {

    private Expression TENANT
    private Expression ARKIV
    private Expression KONCRN_NUM
    private Expression FIRMA_NUM
    private Expression BARCODE
    private Expression FLOWNAME
    private Expression DOCTYPE
    private Expression ORIGIN
    private Expression UNIQUEID_NUM
    private Expression AGREEMENTID
    private Expression GUID

    @Override
    void execute(DelegateExecution execution) {

        PostProcessingService postProcessingService = AppBeans.get(PostProcessingService.class)

        String agreementid

        def returnValues = [:]

        if (TENANT) {
            returnValues = postProcessingService.SendProcessedDocumentToA4(
                    (String) TENANT.getValue(execution),
                    (String) ARKIV.getValue(execution), (String) KONCRN_NUM.getValue(execution), (String) FIRMA_NUM.getValue(execution),
                    (String) BARCODE.getValue(execution), (String) FLOWNAME.getValue(execution), (String) DOCTYPE.getValue(execution),
                    (String) ORIGIN.getValue(execution), (String) UNIQUEID_NUM.getValue(execution), (String) AGREEMENTID.getValue(execution), (String) GUID.getValue(execution)
            )
        } else {
            returnValues = postProcessingService.SendProcessedDocumentToA4(
                    (String) ARKIV.getValue(execution), (String) KONCRN_NUM.getValue(execution), (String) FIRMA_NUM.getValue(execution),
                    (String) BARCODE.getValue(execution), (String) FLOWNAME.getValue(execution), (String) DOCTYPE.getValue(execution),
                    (String) ORIGIN.getValue(execution), (String) UNIQUEID_NUM.getValue(execution), (String) AGREEMENTID.getValue(execution)
            )
        }

        GenericTools.ProcessReturnValues(returnValues, execution)

    }
}
