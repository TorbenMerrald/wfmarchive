package dk.bpas.camel.components.workflowmanager.utilities

class ConnectionParameters {

    String url
    String port
    String user
    String password
    String domain
    String userdomain


    def getUserdomain() {
        this.userdomain = this.user + "@" + this.domain
    }

    def exec = {
        validateparms()
    }

    private def validateparms = {

        if (!url) {throw new ParameterException("url is not specified")}
        if (!port) {throw new ParameterException("port is not specified")}
        if (!user) {throw new ParameterException("user is not specified")}
        if (!password) {throw new ParameterException("password is not specified")}
        if (!domain) {throw new ParameterException("domain is not specified")}

    }
}