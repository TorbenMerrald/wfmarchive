package dk.bpas.wfmarchive.web.controllers;

import com.haulmont.cuba.core.global.Configuration;
import com.haulmont.cuba.core.sys.AppContext;
import com.haulmont.cuba.core.sys.SecurityContext;
import com.haulmont.cuba.security.app.TrustedClientService;
import com.haulmont.cuba.security.global.UserSession;
import com.haulmont.cuba.web.auth.WebAuthConfig;
import dk.bpas.wfmarchive.pojos.GetDocumentFields;
import dk.bpas.wfmarchive.pojos.GetDocumentFieldsReply;
import dk.bpas.wfmarchive.pojos.UpdateFolderOnDocument;
import dk.bpas.wfmarchive.pojos.UpdateFolderOnDocumentReply;
import dk.bpas.wfmarchive.service.CustomControllerService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.inject.Inject;

@RestController
@RequestMapping("/api")
class CustomRestController {


    @Inject
    protected TrustedClientService trustedClientService;

    @Inject
    protected Configuration configuration;

    @Inject
    protected CustomControllerService customControllerService;

    @PostMapping(value = "/getDocumentFields", consumes = MediaType.APPLICATION_XML_VALUE, produces = MediaType.APPLICATION_XML_VALUE)
    public GetDocumentFieldsReply getDocumentFields(@RequestBody GetDocumentFields getDocumentFields) {

        String trustedClientPassword = configuration.getConfig(WebAuthConfig.class).getTrustedClientPassword();
        UserSession systemSession = trustedClientService.getSystemSession(trustedClientPassword);
        SecurityContext securityContext = new SecurityContext(systemSession);
        SecurityContext previousSecurityContext = AppContext.getSecurityContext();
        AppContext.setSecurityContext(securityContext);

        try {

            return customControllerService.GetDocumentFields(getDocumentFields);

        } finally {
            AppContext.setSecurityContext(previousSecurityContext);
        }

    }


    @PostMapping(value = "/updateFolderOnDocument", consumes = MediaType.APPLICATION_XML_VALUE, produces = MediaType.APPLICATION_XML_VALUE)
    public UpdateFolderOnDocumentReply updateFolderOnDocument(@RequestBody UpdateFolderOnDocument updateFolderOnDocument) {

        String trustedClientPassword = configuration.getConfig(WebAuthConfig.class).getTrustedClientPassword();
        UserSession systemSession = trustedClientService.getSystemSession(trustedClientPassword);
        SecurityContext securityContext = new SecurityContext(systemSession);
        SecurityContext previousSecurityContext = AppContext.getSecurityContext();
        AppContext.setSecurityContext(securityContext);

        try {

            return customControllerService.UpdateFolderOnDocument(updateFolderOnDocument);

        } finally {
            AppContext.setSecurityContext(previousSecurityContext);
        }

    }


}
