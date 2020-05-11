package dk.bpas.wfmarchive.core.utilities

import groovy.util.logging.Slf4j
import org.apache.camel.Exchange
import org.apache.commons.io.FileUtils

@Slf4j
class CmdUtility {

    static def RunExec(Exchange exchange) throws Exception {

        try {

            def fromFile = exchange.getIn().getHeader("CamelFilePath").toString().replace('/','\\')
            String toFile = exchange.getIn().getHeader("ToFileName").toString().replace('/','\\')
            def convertCommand = exchange.getIn().getHeader("ConvertCommand")

            def command = "${convertCommand} \"${fromFile}\" \"${toFile}\""

            log.info(command)

            def proc = command.execute()
            proc.waitForOrKill(60000)

            log.info(proc.in.text)

            if (proc.exitValue() != 0) {
                throw new RuntimeException(proc.err.text)
            }

           // FileUtils.deleteQuietly(new File(toFile))
           // FileUtils.moveFile(new File(toFile.replace('TIF','tiff')), new File(toFile))

        } catch (Exception ex) {
            log.error(ex.getMessage())
            throw ex
        }

    }

}
