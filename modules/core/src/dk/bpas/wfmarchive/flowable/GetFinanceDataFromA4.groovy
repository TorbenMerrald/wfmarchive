package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans

import dk.bpas.wfmarchive.service.PostProcessingService
import dk.bpas.wfmarchive.core.utilities.GenericTools
import groovy.util.logging.Slf4j
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

@Slf4j
public class GetFinanceDataFromA4 implements JavaDelegate {

    private Expression ARKIV
    private Expression ITEMTYPE
    private Expression ITEMNBR_NUM
    private Expression KONCRN_NUM
    private Expression FIRMA_NUM
    private Expression BARCODE

    @Override
    void execute(DelegateExecution execution) {

        PostProcessingService postProcessingService = AppBeans.get(PostProcessingService.class)

        def returnValues = [:]
        returnValues = postProcessingService.HentFinansDataFraA4(
                (String) ARKIV.getValue(execution), (String) ITEMTYPE.getValue(execution), (String) ITEMNBR_NUM.getValue(execution),
                (String) KONCRN_NUM.getValue(execution), (String) FIRMA_NUM.getValue(execution), (String) BARCODE.getValue(execution)
        )

        GenericTools.ProcessReturnValues(returnValues, execution)

    }


}
