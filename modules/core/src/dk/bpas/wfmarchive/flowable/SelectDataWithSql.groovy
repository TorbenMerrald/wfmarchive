package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.wfmarchive.core.utilities.GenericTools
import dk.bpas.wfmarchive.service.PostProcessingService
import groovy.json.JsonSlurper
import groovy.util.logging.Slf4j
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

@Slf4j
public class SelectDataWithSql implements JavaDelegate {

    private Expression SELECT

    @Override
    void execute(DelegateExecution execution) {

        PostProcessingService postProcessingService = AppBeans.get(PostProcessingService.class)

        def returnValues = [:]
        returnValues = postProcessingService.SelectSql((String) SELECT.getValue(execution))

        GenericTools.ProcessReturnValues(returnValues, execution)

    }
}

