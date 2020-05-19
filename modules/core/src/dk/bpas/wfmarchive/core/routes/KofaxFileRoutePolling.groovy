package dk.bpas.wfmarchive.core.routes

import dk.bpas.wfmarchive.core.utilities.FileUpload
import dk.bpas.wfmarchive.core.utilities.PdfUtilities
import dk.bpas.wfmarchive.entity.FolderPolling
import org.apache.camel.CamelContext
import org.apache.camel.builder.RouteBuilder

public class KofaxFileRoutePolling extends RouteBuilder {

    private String fromFolder
    private FolderPolling folderPolling

    public KofaxFileRoutePolling(CamelContext context, FolderPolling folPolling) {
        super(context)
        folderPolling = folPolling
    }

    @Override
    public void configure() throws Exception {

        CamelContext ct = getContext();

        ct.setUseMDCLogging(true);
        ct.setHandleFault(true);

        from('file://' + folderPolling.fromFolder + '?scheduler=quartz2&scheduler.cron=' + folderPolling.schedule + '&doneFileName=${file:name}.done&moveFailed=.error&sortBy=${file:name}&minDepth=1&maxDepth=1&include=.*.xml' + '&move=.camel/${date:now:yyyyMMdd}/${file:name}')
                .log('Found ${file:name}')
        // Easier to handle a string in the body
                .setHeader("folderPolling").simple(folderPolling.id.toString())
                .convertBodyTo(String.class, "iso-8859-1")
                .setHeader("origInBody", body())
        // Get property values from the XML path
        //        .bean(GetProperties.class)
        // Save field values as header fields
                .bean(PdfUtilities.class, 'StoreXmlTagsAsHeaders')
        // Verify PDF file and store as base64 string
                .bean(PdfUtilities.class, 'ReadPdfFile')
        // Flytter den dannede XML fil
                .setBody(simple('${in.header.origInBody}'))
                .to('direct:ToWorkflowManager')


        from("direct:ToWorkflowManager").routeId("toWorkflowManager")
                .to("log:mylog?showHeaders=true")
        //  .bean(FileUploadParameters.class)
                .to("log:mylog?showHeaders=true")
                .bean(FileUpload.class)
                .log("Dokumentet er arkiveret i WorkflowManager og sendt på flow");

/*
        from("quartz2://cleanupfolderText?cron={{cleanupschedule}}").routeId("cleanupTextFolder")
                .bean(CleanFolders.class, 'main(*, {{cleanupFolder}}, {{cleanupdays}} )');

        from("quartz2://cleanupfolderTif?cron={{cleanupschedule}}").routeId("cleanupTifFolder")
                .bean(CleanFolders.class, 'main(*, {{cleanupFolder}}, {{cleanupdays}} )');*/


    }
}