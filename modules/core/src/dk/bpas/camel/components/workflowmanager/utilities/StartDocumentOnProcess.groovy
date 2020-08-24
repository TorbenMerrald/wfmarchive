package dk.bpas.camel.components.workflowmanager.utilities

import groovy.util.logging.Slf4j
import groovyx.net.http.HTTPBuilder

import static groovyx.net.http.ContentType.URLENC
import static groovyx.net.http.ContentType.XML
import static groovyx.net.http.Method.POST

@Slf4j
class StartDocumentOnProcess {

    ConnectionParameters connectionparameters

    // Input parameters
    String documentid
    String documenttype
    String process
    String taskdisplayname
    String attachmentcontrolname

    // Output parameters
    String requeststatus
    String errordescription
    HTTPBuilder http

    public def exec = {

        try {


            http = new HTTPBuilder(connectionparameters.url + ":" + connectionparameters.port)

            log.debug(http.uri.toString())

            http.request(POST) {
                uri.path = '/api/appdesigner/common/login'
                requestContentType = URLENC
                body = [userName: connectionparameters.user, domainName: connectionparameters.domain, password: connectionparameters.password]

                response.success = { resp ->
                    log.debug('Succesfully logged in')
                }

                response.'404' = { resp ->
                    throw new RuntimeException('Tried to login - Incorrect hostname or endpoint path')
                }

            }

            def resp

            resp = http.post(path: '/api/appdesigner/dms-webservice/startDocumentOnProcess', contentType: XML, requestContentType: XML,
                    body:
                            {
                                startdocumentonprocess {
                                    domainname(connectionparameters.domain)
                                    documenttype(documenttype)
                                    documentid(documentid)
                                    process(process)
                                    taskdisplayname(taskdisplayname)
                                    attachmentcontrolname(attachmentcontrolname)

                                }
                            })

            this.requeststatus = resp.requeststatus
            this.documentid = resp.documentid


        } catch (all) {

            this.requeststatus = 'false'
            this.errordescription = all.getMessage()
            log.debug(all.getMessage())
            throw new RuntimeException(all.getMessage())

        } finally {

            if (http) {
                http.shutdown()
            }


        }


    }


}