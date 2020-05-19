package dk.bpas.wfmarchive.core.utilities

import dk.bpas.camel.components.workflowmanager.utilities.AddDocument
import dk.bpas.camel.components.workflowmanager.utilities.ConnectionParameters
import dk.bpas.camel.components.workflowmanager.utilities.StartDocumentOnProcess
import dk.bpas.wfmarchive.config.MongoConfig
import dk.bpas.wfmarchive.entity.FolderPolling
import dk.bpas.wfmarchive.service.XmlService
import groovy.json.JsonSlurper

import groovy.util.logging.Slf4j
import org.apache.camel.Exchange
import org.apache.camel.Expression
import org.apache.camel.language.simple.SimpleLanguage
import org.apache.tika.Tika

import javax.inject.Inject


@Slf4j
class FileUpload {

    @Inject
    MongoConfig mongoConfig

    @Inject
    XmlService xmlService

    Exchange currentExchange

    public void main(Exchange exchange) throws Exception {

        currentExchange = exchange

        Tika tika = new Tika()

        // def fileName = exchange.getIn().getHeader("CamelFilePath").toString()
        def fileName = exchange.getIn().getHeader("pdfFilePath").toString()

        log.info("** Mongo **")
        log.info(mongoConfig.mongoUri)

        def folderPolling = exchange.getIn().getHeader("folderPolling")
        FolderPolling folderPollingInstance = xmlService.getFolderPollingInstance(UUID.fromString(folderPolling))
        log.info(folderPollingInstance.dump())

        def BPA_PORT = exchange.getIn().getHeader('workflowmanager.port')
        def BPA_ARCHIVEUSER = exchange.getIn().getHeader('workflowmanager.archiveuser')
        def BPA_ARCHIVEPASSWORD = exchange.getIn().getHeader('workflowmanager.archivepassword')

        // Getting the field values from the 2 hardcodet fields on the form
        // def virtualfoldername = exchange.getIn().getHeader('virtualfoldername').toString()
        // def parentfoldername = exchange.getIn().getHeader('parentfoldername').toString()
        def domainname = exchange.getIn().getHeader('workflowmanager.domainname')
        def documenttype = exchange.getIn().getHeader('workflowmanager.documenttype')
        def workflowfield = exchange.getIn().getHeader('workflowmanager.workflowfield')
        def fieldsmapping = new JsonSlurper().parseText((String) exchange.getIn().getHeader('workflowmanager.fieldsmapping'))

        def process = exchange.in.getHeader(workflowfield)

        if (!process) {
            throw new RuntimeException("The workflow field: ${workflowfield}, does not exist in the XML file.")
        } else {
            process = process.trim()
        }

        def taskdisplayname = exchange.getIn().getHeader('workflowmanager.taskdisplayname')
        def attachmentcontrolname = exchange.getIn().getHeader('workflowmanager.attachmentcontrolname')


        def addDocument = new AddDocument()
        addDocument.connectionparameters = new ConnectionParameters(url: BPA_URL, port: BPA_PORT, user: BPA_ARCHIVEUSER, password: BPA_ARCHIVEPASSWORD, domain: domainname)
        addDocument.documenttype = documenttype
        addDocument.domain = domainname

        log.info("Verifying the mimetype of the file: ${fileName}")

        addDocument.mimetype = tika.detect(fileName)

        def fieldmap = []

        fieldsmapping.each { workflowmanager_fieldname, value ->
            Expression expression = SimpleLanguage.expression(value)
            String eval = expression.evaluate(exchange, String.class)
            if (eval) {
                log.info("Fieldname: ${workflowmanager_fieldname}, value: ${eval} ")
                fieldmap.add(['name': workflowmanager_fieldname, 'value': eval])
            }
        }

        addDocument.fields = fieldmap
        addDocument.filePath = fileName
        addDocument.exec()

        if (addDocument.requeststatus == 'true') {

            log.info("Successfully archived the document - id is ${addDocument.documentid}")


            def startDocumentOnProcess = new StartDocumentOnProcess()
            startDocumentOnProcess.connectionparameters = new ConnectionParameters(url: BPA_URL, port: BPA_PORT, user: BPA_ARCHIVEUSER, password: BPA_ARCHIVEPASSWORD, domain: domainname)
            startDocumentOnProcess.documenttype = documenttype
            startDocumentOnProcess.documentid = addDocument.documentid
            startDocumentOnProcess.process = process
            startDocumentOnProcess.taskdisplayname = taskdisplayname
            startDocumentOnProcess.attachmentcontrolname = attachmentcontrolname

            log.info("Workflow is set to: ${process}")

            startDocumentOnProcess.exec()

            if (startDocumentOnProcess.requeststatus == 'true') {
                log.info("Successfully started the document on a process")
            } else {
                log.error(startDocumentOnProcess.errordescription)
                throw new RuntimeException(startDocumentOnProcess.errordescription)
            }

        } else {

            log.error(addDocument.errordescription)
            throw new RuntimeException(addDocument.errordescription)

        }


    }


}