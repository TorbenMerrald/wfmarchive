package dk.bpas.wfmarchive.core.routes

import dk.bpas.wfmarchive.core.utilities.CleanFolders
import dk.bpas.wfmarchive.core.utilities.PdfUtilities
import org.apache.camel.builder.RouteBuilder

public class RouteStartOnFlow extends RouteBuilder {

    def startPolicy

    @Override
    void configure() throws Exception {

        def ct = getContext()
        ct.setUseMDCLogging(true)
        // ct.setTracing(true)
        ct.setHandleFault(true)

        from('file://{{fromFolder}}?scheduler=quartz2&scheduler.cron={{schedule}}&doneFileName=${file:name}.done&moveFailed=.error&sortBy=${file:name}&minDepth=4&maxDepth=4&recursive=true&include=.*.xml' + '&move=.camel/${date:now:yyyyMMdd}/${file:name}').routeId('FromFolder')
                .log('Found ${file:name}')
        // Easier to handle a string in the body
                .convertBodyTo(String.class, "iso-8859-1")
                .setHeader("origInBody", body())
        // Get property values from the XML path
                .bean(GetProperties.class)
        // Save field values as header fields
                .bean(PdfUtilities.class, 'StoreXmlTagsAsHeaders')
        // Verify PDF file and store as base64 string
                .bean(PdfUtilities.class, 'ReadPdfFile')
        // Flytter den dannede XML fil
                .setBody(simple('${in.header.origInBody}'))
                .to('direct:ToWorkflowManager')


        from("direct:ToWorkflowManager").routeId("toWorkflowManager")
                .to("log:mylog?showHeaders=true")
                .bean(FileUploadParameters.class)
                .to("log:mylog?showHeaders=true")
                .bean(FileUpload.class)
                .log("Dokumentet er arkiveret i WorkflowManager og sendt på flow");

        from("quartz2://cleanupfolder?cron={{cleanupschedule}}").routeId('cleanupFolder')
                .bean(CleanFolders.class, 'main(*, {{fromFolder}}, {{cleanupdays}} )')


        /*   from("file:{{routeStartOnFlow.pdf.backupfolder}}?scheduler=quartz2&noop=true&recursive=true&idempotent=false&scheduler.cron={{routeStartOnFlow.pdf.backupfolder.cleanupschedule}}").routeId("cleanupfolder")
                   .log("Now cleaning up folders")
                   .bean(CleanFolders.class);*/

    }

}