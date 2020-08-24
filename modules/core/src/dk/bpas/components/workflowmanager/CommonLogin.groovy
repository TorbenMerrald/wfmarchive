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


        Response response


        try {

            response = client.newCall(request).execute()

            if (!response.isSuccessful()) throw new IOException("Unexpected error:" + response.dump())

            JsonSlurper jsonSlurper = new JsonSlurper()
            this.responseJson = jsonSlurper.parseText(response.body().string())

        }

        catch (RuntimeException e) {
            log.error(e.getMessage())
            throw new RuntimeException(e.getMessage())
        }

        finally {

            response?.close()

        }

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


