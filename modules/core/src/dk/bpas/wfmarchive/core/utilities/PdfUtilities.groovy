package dk.bpas.wfmarchive.core.utilities

import groovy.util.logging.Slf4j
import org.apache.camel.Exchange
import org.apache.commons.io.FileUtils
import org.apache.commons.io.FilenameUtils

import java.io.File;
import java.util.Base64;

/**
 * Created by tm on 21-04-2017.
 */
@Slf4j
class PdfUtilities {

    static def ReadPdfFile(Exchange exchange) {
        String sFileToArchive = exchange.getIn().getHeader('tifFile')
        File file = new File(sFileToArchive)
        if (file.exists() && file.isFile()) {
            log.info("The file '${sFileToArchive}' exists - converting to base64 format")
            exchange.getIn().setHeader('pdfFile', sFileToArchive)
            // Preparing for creation of base64 representation of PDF file
            String base64 = Base64.getEncoder().encodeToString(file.getBytes());
            // Setting the base64 value in the header - to be used as a parameter when the stylesheet is used
            exchange.getOut().setHeader("base64string", base64)
        } else {
            throw new Exception("The file ${sFileToArchive} does not exist")
        }

    }

    static def MovePdfFile(Exchange exchange, String folder) {

        try {

            String pdfFile = exchange.getIn().getHeader('pdfFile')
            // Now move the PDF file to ".camel"
            File file = new File(pdfFile)
            File toDir = new File(FilenameUtils.getFullPath(pdfFile) + "/" + folder)
            log.info("Now trying to move ${file.absolutePath} to ${toDir}")
            if (file.exists()) {
                FileUtils.moveFileToDirectory(file, toDir, true)
            }

            File doneFile = new File(pdfFile + ".done")
            if (doneFile.exists()) {
                log.info("Deleting .done file ${doneFile.absolutePath}")
                doneFile.delete()
            }


        } catch (Exception e) {

            log.error(e.message)
            throw new RuntimeException(e.message)
        }

    }

    static def ReadResultSet(Exchange exchange) {
        def filitm = exchange.getIn().getHeader("filitm")
        exchange.getIn().setHeader('RETURKODE', filitm['#result-set-1'][0]['RETURKODE'])
        exchange.getIn().setHeader('ITMREFNO', filitm['#result-set-1'][0]['ITMREFNO'])
        exchange.getIn().setHeader('FEJLTEXT', filitm['#result-set-1'][0]['FEJLTEXT'].toString().trim())
        exchange.getIn().setHeader('SECLVL', filitm['#result-set-1'][0]['SECLVL'].toString().trim())
    }

    static def AddItmRef_ReadResultSet(Exchange exchange) {
        def additmref = exchange.getIn().getHeader("additmref")
        exchange.getIn().setHeader('RETURKODE', additmref['#result-set-1'][0]['RETURKODE'])
        exchange.getIn().setHeader('FEJLTEXT', additmref['#result-set-1'][0]['FEJLTEXT'].toString().trim())
        exchange.getIn().setHeader('SECLVL', additmref['#result-set-1'][0]['SECLVL'].toString().trim())
    }

    static def ThrowError(Exchange exchange) {
        String errorMsg = exchange.getIn().getHeader("FEJLTEXT")
        throw new RuntimeException(errorMsg)
    }

}
