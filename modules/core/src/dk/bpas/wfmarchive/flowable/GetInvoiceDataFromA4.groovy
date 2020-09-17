package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.wfmarchive.core.utilities.GenericTools
import dk.bpas.wfmarchive.service.PostProcessingService
import groovy.json.JsonParser
import groovy.json.JsonSlurper
import groovy.util.logging.Slf4j
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate;

@Slf4j
public class GetInvoiceDataFromA4 implements JavaDelegate {

    private Expression ARKIV
    private Expression ITEMTYPE
    private Expression ITEMNBR_NUM
    private Expression KONCRN_NUM
    private Expression FIRMA_NUM
    private Expression BARCODE
    private Expression WORKFLOW
    private Expression AGREEMENTID
    private Expression APPROVER
    private Expression FELTREKV

    @Override
    void execute(DelegateExecution execution) {

        PostProcessingService postProcessingService = AppBeans.get(PostProcessingService.class)

        def returnValues = [:]
        returnValues = postProcessingService.HentDataFraA4(
                (String) ARKIV.getValue(execution), (String) ITEMTYPE.getValue(execution), (String) ITEMNBR_NUM.getValue(execution),
                (String) KONCRN_NUM.getValue(execution), (String) FIRMA_NUM.getValue(execution), (String) BARCODE.getValue(execution),
                (String) WORKFLOW.getValue(execution), (String) AGREEMENTID.getValue(execution), (String) APPROVER.getValue(execution),
                (String) FELTREKV.getValue(execution)
        )

        GenericTools.ProcessReturnValues(returnValues, execution)

    }
}
