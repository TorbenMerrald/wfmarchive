package dk.bpas.components.workflowmanager

import groovy.util.logging.Slf4j
import groovy.xml.MarkupBuilder
import okhttp3.*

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

        try {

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
                    .url(connectionparameters.url + ":" + connectionparameters.port + "/api/appdesigner/dms-webservice/startDocumentOnProcess")
                    .post(RequestBody.create(mediaType, xmlString.toString()))
                    .build()

            Response response

            try {

                response = client.newCall(request).execute()

                if (!response.isSuccessful()) throw new IOException("Unexpected error:" + response.dump())

                Node content

                content = new XmlParser().parseText(response.body().string())
                this.responseJson = content
                this.requeststatus = content?.requeststatus?.text()
                this.documentid = content?.documentid?.text()
                this.errordescription = content?.errordescription?.text()

                if (!response.isSuccessful()) {
                    throw new RuntimeException(content?.errordescription?.text())
                } else {
                    log.info("Document started successfully on process. The Mongo document id: ${this.documentid}")
                }

            }

            catch (RuntimeException e) {
                log.error(e.getMessage())
                throw new RuntimeException(e.getMessage())
            }

            finally {

                response.close()

            }


        }

        catch (RuntimeException e) {
            throw new RuntimeException(e.getMessage())
        }
    }

}


