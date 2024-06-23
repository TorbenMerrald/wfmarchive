package dk.bpas.components.workflowmanager

import groovy.util.logging.Slf4j
import groovy.xml.MarkupBuilder
import okhttp3.*
import org.flowable.common.engine.api.FlowableException

@Slf4j
class StartDocumentOnProcess {

    ConnectionParameters connectionparameters

    // Input parameters
    String documentid
    String documenttype
    String process
    String taskdisplayname
    String attachmentcontrolname
    OkHttpClient client

    // Output parameters
    String requeststatus
    String errordescription
    String responseJson

    public def exec = {

        def xmlString = new StringWriter()
        def xml = new MarkupBuilder(xmlString)

        xml.startdocumentonprocess {
            domainname(connectionparameters.domain)
            documenttype(documenttype)
            documentid(documentid)
            process(process)
            taskdisplayname(taskdisplayname)
            attachmentcontrolname(attachmentcontrolname)
        }

        log.info("Domain: ${connectionparameters.domain}, Process: ${process}, Documenttype: ${documenttype}, Documentid: ${documentid}, Taskdisplayname: ${taskdisplayname}, Attachmentcontrolname: ${attachmentcontrolname}")

        MediaType mediaType = MediaType.parse('application/xml')
        Request request = new Request.Builder()
                .url("${connectionparameters.url}:${connectionparameters.port}/api/appdesigner/dms-webservice/startDocumentOnProcess")
                .post(RequestBody.create(mediaType, xmlString.toString()))
                .build()

        Response response = null

        try {
            response = client.newCall(request).execute()
            handleResponse(response)
        } catch (SocketTimeoutException e) {
            log.error("Socket timeout while starting document on process: ${e.message}", e)
            throw new FlowableException("Socket timeout while starting document on process", e)
        } catch (ConnectException e) {
            log.error("Connection timeout while starting document on process: ${e.message}", e)
            throw new FlowableException("Connection timeout while starting document on process", e)
        } catch (IOException e) {
            log.error("I/O error while starting document on process: ${e.message}", e)
            throw new FlowableException("I/O error while starting document on process", e)
        } finally {
            if (response != null) {
                response.close()
            }
        }

    }

    private void handleResponse(Response response) throws IOException {
        if (!response.isSuccessful()) {
            throw new IOException("Unexpected error: ${response}")
        }

        Node content = new XmlParser().parseText(response.body().string())
        this.responseJson = content
        this.requeststatus = content?.requeststatus?.text()
        this.documentid = content?.documentid?.text()
        this.errordescription = content?.errordescription?.text()

        if (this.requeststatus != 'true') {
            log.error("Error in response: ${this.errordescription}")
            throw new FlowableException(this.errordescription)
        } else {
            log.info("Document started successfully on process. The Mongo document id: ${this.documentid}")
        }
    }
}