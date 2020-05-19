package dk.bpas.wfmarchive.core.utilities

import com.haulmont.cuba.core.global.DataManager
import dk.bpas.wfmarchive.service.XmlService;
import groovy.util.logging.Slf4j;
import org.apache.camel.Exchange;
import org.apache.camel.Expression;
import org.apache.camel.language.simple.SimpleLanguage

import javax.inject.Inject;

/**
 * Created by tm on 09-05-2017.
 */

public class FileUploadParameters {

    @Inject
    XmlService xmlService

    public void main(Exchange exchange) throws Exception {

        xmlService.toString()

        String text = exchange.getIn().getHeader("workflowmanager.fieldsmapping");

        Expression expression = SimpleLanguage.expression(text);
        String eval = expression.evaluate(exchange, String.class);

        exchange.getIn().setHeader("fieldsmapping", eval);

    }

}