package dk.bpas.components.workflowmanager


import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

class ConnectionParameters {

    String url
    String port
    String user
    String password
    String domain
    String userdomain
    OkHttpClient client


    def getUserdomain() {
        this.userdomain = this.user + "@" + this.domain
    }

    def exec = {

        validateparms()
    }

    private def validateparms = {

        if (!client) {
            throw new ParameterException("client is not specified")
        }
        if (!url) {
            throw new ParameterException("url is not specified")
        }
        if (!port) {
            throw new ParameterException("port is not specified")
        }
        if (!user) {
            throw new ParameterException("user is not specified")
        }
        if (!password) {
            throw new ParameterException("passWord is not specified")
        }
        if (!domain) {
            throw new ParameterException("domain is not specified")
        }

        Response response = null

        try {
            Request request = new Request.Builder()
                    .url("${url}:${port}")
                    .build()

            response = client.newCall(request).execute()

            if (!response.isSuccessful()) {
                throw new ParameterException("host is not responding with status 200")
            }

        } catch (ParameterException pe) {
            throw new ParameterException(pe.getMessage())
        }
        catch (UnknownHostException e) {
            throw new UnknownHostException(e.getMessage())
        }
        finally {
            if (response != null) {
                response.close()
            }
        }

    }
}
