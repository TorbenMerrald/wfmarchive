package dk.bpas.components.workflowmanager

import groovy.json.JsonSlurper
import groovy.util.logging.Slf4j
import okhttp3.*

@Slf4j
class CommonLogin {


    ConnectionParameters connectionparameters
    OkHttpClient client
    def responseJson

    public def exec = {

        validateparms()

        RequestBody formBody = new FormBody.Builder()

                .add("domainName", connectionparameters.domain)
                .add("userName", connectionparameters.user)
                .add("password", connectionparameters.password)
                .build()


        Request request = new Request.Builder()
                .header('Content-Type', 'application/x-www-form-urlencoded')
                .header('extraURLEncodedFormPara', 'false')
                .url(connectionparameters.url + ":" + connectionparameters.port + "/api/appdesigner/common/login")
                .post(formBody)
                .build();


        Response response = null

        try {
            response = client.newCall(request).execute()
            handleResponse(response)

        } catch (SocketTimeoutException e) {
            log.error("Socket timeout while logging in: ${e.message}", e)
            throw new RuntimeException("Socket timeout while logging in", e)

        } catch (ConnectException e) {
            log.error("Connection timeout while logging in: ${e.message}", e)
            throw new RuntimeException("Connection timeout while logging in", e)

        } catch (IOException e) {
            log.error("I/O error while logging in: ${e.message}", e)
            throw new RuntimeException("I/O error while logging in", e)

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

        JsonSlurper jsonSlurper = new JsonSlurper()
        this.responseJson = jsonSlurper.parseText(response.body().string())
    }


    private def validateparms = {

        if (!client) {
            throw new ParameterException("client is not specified")
        }
        if (!connectionparameters) {
            throw new ParameterException("connectionparameters is not specified")
        }

    }


}


