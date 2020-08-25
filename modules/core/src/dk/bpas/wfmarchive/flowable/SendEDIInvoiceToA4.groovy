package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.wfmarchive.service.PostProcessingService
import groovy.util.logging.Slf4j
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

import java.time.LocalDate;

@Slf4j
public class SendEDIInvoiceToA4 implements JavaDelegate {

    private Expression ARKIV
    private Expression ITEMTYPE
    private Expression ITEMNBR_NUM
    private Expression KREDNR_NUM
    private Expression KREDFAKNR
    private Expression INVDATE_DATE

    @Override
    void execute(DelegateExecution execution) {

        PostProcessingService postProcessingService = AppBeans.get(PostProcessingService.class)

        // log.warn(INVDATE_DATE.getValue(execution).dump())

        def returnValues = [:]
        returnValues = postProcessingService.SendEDIDataToA4(
                (String) ARKIV.getValue(execution), (String) ITEMTYPE.getValue(execution), (String) ITEMNBR_NUM.getValue(execution),
                (String) KREDNR_NUM.getValue(execution), (String) KREDFAKNR.getValue(execution), (LocalDate) INVDATE_DATE.getValue(execution)
        )

        returnValues.each {field ->
            execution.setVariable(field.key, field.value)

        }

    }
}
