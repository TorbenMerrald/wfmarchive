package dk.bpas.camel.components.workflowmanager.utilities

import groovy.util.logging.Slf4j
import groovy.xml.MarkupBuilder
import org.apache.commons.codec.binary.Base64OutputStream
import org.apache.commons.io.FileUtils
import org.apache.commons.io.IOUtils
import org.apache.http.HttpResponse
import org.apache.http.StatusLine
import org.apache.http.client.entity.UrlEncodedFormEntity
import org.apache.http.client.methods.HttpPost
import org.apache.http.entity.InputStreamEntity
import org.apache.http.impl.client.CloseableHttpClient
import org.apache.http.impl.client.HttpClients
import org.apache.http.message.BasicNameValuePair
import org.apache.http.util.EntityUtils

import java.security.MessageDigest

import static groovyx.net.http.ContentType.XML

@Slf4j
class AddDocument {

    ConnectionParameters connectionparameters

    // Input parameters
    String documentid
    String documenttype
    List fields
    String filePath

    String md5
    String filename
    String mimetype
    FileReader base64

    // Output parameters
    String domain
    String requeststatus
    String errordescription

    CloseableHttpClient httpClient

    public def exec = {

        try {

            if (this.filePath != null || this.filePath != '') {
                processfile()
            }

            httpClient = HttpClients.createDefault()

            def form = []
            form.add(new BasicNameValuePair("domainName", connectionparameters.domain))
            form.add(new BasicNameValuePair("userName", connectionparameters.user))
            form.add(new BasicNameValuePair("password", connectionparameters.password))
            UrlEncodedFormEntity entity = new UrlEncodedFormEntity(form)

            HttpPost httpLoginpost = new HttpPost(connectionparameters.url + ":" + connectionparameters.port + "/api/appdesigner/common/login")
            httpLoginpost.setEntity(entity)

            HttpResponse responseLogin = httpClient.execute(httpLoginpost)

            try {

                StatusLine statusLine = responseLogin.getStatusLine()

                int status = statusLine.getStatusCode()

                if (status == 200) {
                    log.debug("Successfully logged in")
                } else {
                    throw new RuntimeException('Tried to login - Incorrect hostname or endpoint path')
                }


            } finally {

                httpLoginpost.releaseConnection()

            }


            File tempPath = FileUtils.getTempDirectory()
            log.debug(tempPath.toString())

            new File(tempPath, 'addDocument.xml').withWriter('UTF-8') { writer ->

                def builder = new MarkupBuilder(writer)

                builder.mkp.xmlDeclaration(version: "1.0", encoding: "utf-8")

                builder.adddocument {
                    domainname(connectionparameters.domain)
                    documenttype(documenttype)

                    fields {
                        this.fields.each {
                            field(name: it.name, it.value)
                        }
                    }

                    writer.write("<contentstream md5='${this.md5}' filename='${this.filename}' mimetype='${this.mimetype}'>")
                    IOUtils.copy(this.base64, writer)
                    mkp.yieldUnescaped("</contentstream>")

                }
            }

            File postFile = new File(tempPath, "addDocument.xml")

            HttpPost httpAddDocumentPost = new HttpPost(connectionparameters.url + ":" + connectionparameters.port + "/api/appdesigner/dms-webservice/addDocument")
            InputStreamEntity reqEntity = new InputStreamEntity(new FileInputStream(postFile), -1);
            reqEntity.setContentType(XML.toString());
            reqEntity.setChunked(true);
            httpAddDocumentPost.setEntity(reqEntity)


            def response = httpClient.execute(httpAddDocumentPost)

            Node content

            try {
                StatusLine statusLine = responseLogin.getStatusLine()

                int status = statusLine.getStatusCode()

                if (status != 200) {
                    throw new RuntimeException("The server returned with status: ${status}")
                }

                def responseText = EntityUtils.toString(response.getEntity())
                content = new XmlParser().parseText(responseText)

            } finally {

                httpAddDocumentPost.releaseConnection()
                IOUtils.closeQuietly(response)
            }


            this.requeststatus = content?.requeststatus?.text()
            this.documentid = content?.documentid?.text()

        }

        catch (all) {

            this.requeststatus = 'false'
            this.errordescription = all.getMessage()
            log.error(all.getMessage())
            // throw new RuntimeException(all.getMessage())

        } finally {

            IOUtils.closeQuietly(this.base64)
            IOUtils.closeQuietly(httpClient)

        }


    }

    private def processfile = {

        File file = new File(this.filePath)
        this.filename = file.getName()

        log.debug("Generating base64 for file")

        def tempFile = FileUtils.getTempDirectoryPath() + "\\base64.tmp"

        OutputStream os = new FileOutputStream(tempFile)
        encode(file, os)
        os.close()

        FileReader is = new FileReader(tempFile)
        this.base64 = is

        log.debug("Generating MD5 for file")
        this.md5 = generateMD5(file)
    }

    private def encode(File file, OutputStream base64OutputStream) {

        try {

            log.debug("Base64 encoding file")
            InputStream is = new FileInputStream(file);
            OutputStream out = new Base64OutputStream(base64OutputStream, true)
            IOUtils.copy(is, out);
            is.close();
            out.close();
            log.debug("Finished encoding file")

        } catch (RuntimeException e) {

            throw new RuntimeException(e)

        }

    }


    private def generateMD5(final file) {

        MessageDigest digest = MessageDigest.getInstance("MD5")
        file.withInputStream() { is ->
            byte[] buffer = new byte[8192]
            int read = 0
            while ((read = is.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        byte[] md5sum = digest.digest()
        BigInteger bigInt = new BigInteger(1, md5sum)
        return bigInt.toString(16)
    }

    private def validateparms = {
        if (!documenttype) {
            throw new ParameterException("documenttype is missing")
        }
    }

}