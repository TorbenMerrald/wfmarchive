package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.wfmarchive.core.utilities.GenericTools
import dk.bpas.wfmarchive.service.PostProcessingService
import groovy.util.logging.Slf4j
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

import java.time.LocalDate;

@Slf4j
public class SendInvoiceToA4 implements JavaDelegate {

    private Expression ARKIV
    private Expression ITEMTYPE
    private Expression ITEMNBR_NUM
    private Expression KONCRN_NUM
    private Expression FIRMA_NUM
    private Expression KREDNR_NUM
    private Expression KREDFAKNR
    private Expression INVDATE_DATE
    private Expression PURNO_NUM
    private Expression TOTAL_NUM
    private Expression APPROVER
    private Expression FIKART
    private Expression FIKID

    @Override
    void execute(DelegateExecution execution) {

        PostProcessingService postProcessingService = AppBeans.get(PostProcessingService.class)

        def returnValues = [:]
        returnValues = postProcessingService.SendDataToA4(
                (String) ARKIV.getValue(execution), (String) ITEMTYPE.getValue(execution), (String) ITEMNBR_NUM.getValue(execution),
                (String) KONCRN_NUM.getValue(execution), (String) FIRMA_NUM.getValue(execution), (String) KREDNR_NUM.getValue(execution),
                (String) KREDFAKNR.getValue(execution), (LocalDate) INVDATE_DATE.getValue(execution), (String) PURNO_NUM.getValue(execution),
                (String) TOTAL_NUM.getValue(execution), (String) APPROVER.getValue(execution), (String) FIKART.getValue(execution),
                (String) FIKID.getValue(execution)
        )

        GenericTools.ProcessReturnValues(returnValues, execution)


    }
}
