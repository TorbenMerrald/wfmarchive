package dk.bpas.wfmarchive.core.utilities

import dk.bpas.wfmarchive.core.routes.KofaxFileRoutePolling
import groovy.util.logging.Slf4j
import org.apache.camel.component.properties.PropertiesComponent
import org.apache.camel.main.Main
import org.apache.camel.routepolicy.quartz2.CronScheduledRoutePolicy

/**
 * A Camel Application
 */
@Slf4j
class TestRoutes extends Main {
/*

    def TestRoutes() {

        super()
    }

*/
/**
 * A main() so we can easily run these routing rules in our IDE
 *//*


    public static void main(String... args) throws Exception {


        // Define a properties file to hold the sql select statements
        PropertiesComponent pc = new PropertiesComponent()


        pc.setLocation('file:C:\\Users\\tm.BPAS\\StudioProjects\\invita\\etc\\camel.properties')


        // Make sure that the properties will be reloaded
        pc.cache = false

        TestRoutes main = new TestRoutes()

        main.bind("properties", pc)

        def context = main.getOrCreateCamelContext()

        // Definition of a Quartz job for starting the routes - Look at http://quartz-scheduler.org/documentation/quartz-2.x/tutorials/tutorial-lesson-06
        CronScheduledRoutePolicy startPolicy = new CronScheduledRoutePolicy();
        // Every 15 second from 6 to 18 on all working days
//        startPolicy.setRouteStartTime(context.resolvePropertyPlaceholders("{{schedule}}"))


        def moveFromFolder = new KofaxFileRoutePolling()

        main.enableHangupSupport()
        main.addRouteBuilder(moveFromFolder)

        main.run(args)

    }

    def getClassPath() {
        def loaderUrls = this.class.classLoader.URLs
        def files = loaderUrls.collect { new URI(it.toString()).path - '/' }
        return files.join(File.pathSeparator)
    }

*/


}



