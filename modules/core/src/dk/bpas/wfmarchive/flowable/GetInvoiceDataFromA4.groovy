package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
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

    @Override
    void execute(DelegateExecution execution) {

        PostProcessingService postProcessingService = AppBeans.get(PostProcessingService.class)

        def returnValues = [:]
        returnValues = postProcessingService.HentDataFraA4(
                (String) ARKIV.getValue(execution), (String) ITEMTYPE.getValue(execution), (String) ITEMNBR_NUM.getValue(execution),
                (String) KONCRN_NUM.getValue(execution), (String) FIRMA_NUM.getValue(execution), (String) BARCODE.getValue(execution),
                (String) WORKFLOW.getValue(execution), (String) AGREEMENTID.getValue(execution), (String) APPROVER.getValue(execution)
        )



        returnValues.each {field ->

            if (field.key == 'wfmvalues' && (field.value)) {

                def jsonSlurper = new JsonSlurper()
                def obj = jsonSlurper.parseText(field.value)
                obj.each { object ->

                    switch(object.value.getClass().getName()) {
                        case "java.math.BigDecimal":
                            execution.setVariable(object.key, object.value.toDouble())
                            break
                        case "java.lang.String":
                            execution.setVariable(object.key, object.value)
                            break
                        case "java.lang.Integer":
                            execution.setVariable(object.key, object.value)
                            break
                    }

                }


            } else {
                execution.setVariable(field.key, field.value)
            }


        }

    }
}
