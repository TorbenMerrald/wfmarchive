package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.wfmarchive.core.utilities.GenericTools
import dk.bpas.wfmarchive.service.PostProcessingService
import groovy.json.JsonSlurper
import groovy.util.logging.Slf4j
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

import java.time.LocalDate

@Slf4j
public class GetBarcodeForEDIInvoice implements JavaDelegate {

    private Expression ARKIV
    private Expression KONCRN_NUM
    private Expression FIRMA_NUM
    private Expression KREDNR_NUM
    private Expression KREDFAKNR
    private Expression INVDATE_DATE

    @Override
    void execute(DelegateExecution execution) {

        PostProcessingService postProcessingService = AppBeans.get(PostProcessingService.class)

        def returnValues = [:]
        returnValues = postProcessingService.HentBarcodeForEDIFakturaer(
                (String) ARKIV.getValue(execution), (String) KONCRN_NUM.getValue(execution), (String) FIRMA_NUM.getValue(execution),
                (String) KREDNR_NUM.getValue(execution), (String) KREDFAKNR.getValue(execution), (LocalDate) INVDATE_DATE.getValue(execution)
        )

        GenericTools.ProcessReturnValues(returnValues, execution)
        
        // Ofte findes agreementid ikke, men så skal den oprettes med blank
        if (! execution.hasVariable("agreementid")) {
            execution.setVariable("agreementid", "")
        }

    }
}
