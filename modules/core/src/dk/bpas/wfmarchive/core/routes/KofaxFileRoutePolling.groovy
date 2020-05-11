package dk.bpas.wfmarchive.core.routes

import dk.bpas.wfmarchive.core.utilities.CleanFolders
import dk.bpas.wfmarchive.core.utilities.CmdUtility
import org.apache.camel.CamelContext
import org.apache.camel.builder.RouteBuilder

public class KofaxFileRoutePolling extends RouteBuilder {

    private String fromFolder
    private String toFolder
    private String schedule
    private String cleanupSchedule
    private Integer cleanupDays

    public KofaxFileRoutePolling(CamelContext context, String schedule, String cleanupschedule, Integer cleanupDays, String fromFolder, String toFolder) {
        super(context);
        this.fromFolder = fromFolder
        this.toFolder = toFolder
        this.schedule = schedule
        this.cleanupSchedule = cleanupschedule
        this.cleanupDays = cleanupDays
    }

    @Override
    public void configure() throws Exception {

        CamelContext ct = getContext();

        ct.setUseMDCLogging(true);
        ct.setHandleFault(true);

        from('file://' + fromFolder + '?doneFileName=${file:name}.done&moveFailed=.error&sortBy=${file:name}&minDepth=1&maxDepth=1&recursive=true&include=.*.xml' + "&move=.camel")

                .log('Fandt ${file:name} i folderen ' + fromFolder)
        // Konvertering af filens indhold til byte - husk charset da æøå ellers giver problemer
         //       .convertBodyTo(byte[].class, "iso-8859-1")
        // XML filen skal lige have et stylesheet på
        //        .log("Konverterer til CSV format via {{xsl}}")
        //        .to("xslt:file:{{xsl}}?saxon=true")
        // Flytter den dannede CSV fil
        //        .log("Danner txt fil i {{toTextFolder}}")
                .to('file://' + toFolder + '?tempFileName=${file:onlyname}.tmp&fileName=${file:onlyname.noext}.txt&charset=iso-8859-1');

/*
        from("quartz2://cleanupfolderText?cron={{cleanupschedule}}").routeId("cleanupTextFolder")
                .bean(CleanFolders.class, 'main(*, {{cleanupFolder}}, {{cleanupdays}} )');

        from("quartz2://cleanupfolderTif?cron={{cleanupschedule}}").routeId("cleanupTifFolder")
                .bean(CleanFolders.class, 'main(*, {{cleanupFolder}}, {{cleanupdays}} )');*/


    }
}