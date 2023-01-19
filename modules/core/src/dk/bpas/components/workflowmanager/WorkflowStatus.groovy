package dk.bpas.components.workflowmanager


import groovy.json.JsonSlurper
import groovy.util.logging.Slf4j
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

@Slf4j
class WorkflowStatus {

    ConnectionParameters connectionparameters

    // Input parameters
    String applicationid
    String barcode

    OkHttpClient client

    // Output parameters
    String requeststatus
    String wfTaskName
    def editorsResolved
    String wfStatus
    Date editorsLastModified
    String errordescription
    String responseJson


    static def getFullUrl(String url, Map<String, String> params) {
        HttpUrl.Builder httpBuilder = HttpUrl.parse(url).newBuilder();
        if (params != null) {
            for (Map.Entry<String, String> param : params.entrySet()) {
                httpBuilder.addQueryParameter(param.getKey(), param.getValue());
            }
        }
        return httpBuilder.build().toString();
    }

    public def exec = {

        try {

            Map<String, String> parameters = new HashMap<String, String>()
            parameters.put("appAlias4AppId", "true")
            parameters.put("documentType", "all")
            parameters.put("userAccessLevel", "all")
            parameters.put("botype", "text")
            parameters.put("search", "false")
            parameters.put("workflowStatus", "in progress")
            parameters.put("taskStatus", "in progress")
            parameters.put("taskIsEndNode", "false")
            parameters.put("counttotaldocs", "false")
            parameters.put("resultFormat", "fullres")
            parameters.put("boFields", "wfTaskName, editors, wfstatus")
            parameters.put("useADNames", "false")
            // Vi ønsker kun at få returneret det første dokument
            parameters.put("no", "1")

            // Der kan forekomme flere med samme barcode
            parameters.put("boFilter", "[barcode] [${barcode}] [text]")

            String fullUrl = getFullUrl(connectionparameters.url + ":" + connectionparameters.port + "/api/appdesigner/applications/" + applicationid + "/documents", parameters)

            Request request = new Request.Builder()
                    .url(fullUrl)
                    .build()

            Response response

            try {

                response = client.newCall(request).execute()

                if (!response.isSuccessful()) throw new IOException("Unexpected error:" + response.dump())

                def jsonSlurper = new JsonSlurper()

                def content = jsonSlurper.parseText(response.body().string())

                log.info("JSON content: ${content}")

                this.responseJson = content

                this.wfTaskName = content?."#!#"[0]?.wfTaskName
                this.editorsResolved = content?."#!#"[0]?.editorsResolved
                this.wfStatus = content?."#!#"[0]?.wfstatus
                this.editorsLastModified = new Date(content?."#!#"[0]?.editorsLastModified)

                if (!response.isSuccessful()) {
                    throw new RuntimeException(response.dump())
                } else {
                    log.info("Workflow status was retrieved successfully from workflowmanager")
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
