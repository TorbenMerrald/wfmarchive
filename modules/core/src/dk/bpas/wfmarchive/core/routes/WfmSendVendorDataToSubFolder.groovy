package dk.bpas.wfmarchive.core.routes

import dk.bpas.wfmarchive.core.utilities.CleanFolders
import org.apache.camel.CamelContext
import org.apache.camel.builder.RouteBuilder
import org.apache.camel.spring.SpringRouteBuilder

public class WfmSendVendorDataToSubFolder extends RouteBuilder {

    def fromFolder
    def toSubFolder
    def schedule
    def cleanupSchedule
    def cleanupDays

    public WfmSendVendorDataToSubFolder(CamelContext context, String schedule, String cleanupSchedule, Integer cleanupDays,  String fromFolder, String toSubFolder) {
        super(context);
        this.schedule = schedule
        this.cleanupSchedule = cleanupSchedule
        this.cleanupDays = cleanupDays
        this.fromFolder = fromFolder
        this.toSubFolder = toSubFolder
    }

    @Override
    void configure() throws Exception {

        def ct = getContext()
        ct.setUseMDCLogging(true)
        // ct.setTracing(true)
        ct.setHandleFault(true)

        from('file://'+ fromFolder + '?scheduler=quartz2&scheduler.cron=' + schedule + '&readLock=changed&readLockMinAge=15s&moveFailed=.error&include=.*.xml' + '&move=.camel/${date:now:yyyyMMdd}/${file:name}')
                .log('Found ${file:name}')
                .setHeader('org1', xpath('/senddata/fields/field[@name="org1"]', String.class))
                .choice()
                .when(simple('${header.org1} == ""'))
                .throwException(new RuntimeException("Org1 does not exist in this XML file"))
                .otherwise()
                .to('file://' + toSubFolder + '?fileName=${in.header.org1}/${file:name}')

        from('quartz2://cleanupfolder?cron=' + cleanupSchedule)
                .bean(CleanFolders.class, "main(*, ${fromFolder}, ${cleanupDays.toString()} )");

    }

}