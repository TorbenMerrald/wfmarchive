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
            //  parameters.put("workflowStatus", "in progress")
            //  parameters.put("taskStatus", "in progress")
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

                if (!response.isSuccessful()) {
                    this.requeststatus = "false"
                    this.errordescription = "Unexpected code " + response.toString()
                } else {

                    def jsonSlurper = new JsonSlurper()

                    def content
                    try {
                        content = jsonSlurper.parseText(response.body().string())

                        this.responseJson = content.toString()

                        def root = content?."#!#"

                        if (root == null) {
                            this.requeststatus = "true"
                            this.errordescription = "Not on workflow"
                        } else {
                            this.errordescription = "On workflow"
                            this.requeststatus = "true"
                            this.wfTaskName = root?."wfTaskName"
                            this.editorsResolved = root?."editorsResolved"
                            this.wfStatus = root?."wfstatus"
                            this.editorsLastModified = root?."editorsLastModified"
                        }

                    } catch (Exception e) {
                        this.requeststatus = "false"
                        this.errordescription = "Unexpected code " + response.body().toString()
                    }


                }

                return this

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
