package dk.bpas.wfmarchive.web.screens;

import com.haulmont.cuba.core.global.GlobalConfig;
import com.haulmont.cuba.core.global.TimeSource;
import com.haulmont.cuba.gui.Notifications;
import com.haulmont.cuba.gui.Route;
import com.haulmont.cuba.gui.components.*;
import com.haulmont.cuba.gui.executors.BackgroundWorker;
import com.haulmont.cuba.gui.executors.UIAccessor;
import com.haulmont.cuba.gui.screen.Subscribe;
import com.haulmont.cuba.gui.screen.UiController;
import com.haulmont.cuba.gui.screen.UiDescriptor;
import com.haulmont.cuba.web.Connection;
import com.haulmont.cuba.web.app.login.LoginScreen;
import com.haulmont.cuba.web.controllers.ControllerUtils;
import com.haulmont.cuba.web.gui.screen.ScreenDependencyUtils;
import com.haulmont.cuba.web.security.ExternalUserCredentials;
import com.vaadin.server.*;
import com.vaadin.ui.Dependency;
import dk.bpas.wfmarchive.config.WfmArchiveConfig;
import dk.bpas.wfmarchive.entity.ExtUser;
import dk.bpas.wfmarchive.service.KeycloakRegistrationService;
import dk.bpas.wfmarchive.service.KeycloakService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.io.IOException;
import java.net.URI;
import java.util.Locale;


@Route(path = "login", root = true)
@UiController("mylogin")
@UiDescriptor("app-login-screen.xml")
public class AppLoginScreen extends LoginScreen {

    public static final String KEYCLOAK_REMEMBER_ME_EXP_COOKIE = "keycloak.rememberMe.exp";
    public static final String APPCODE = "ARC";

    private static final Logger log = LoggerFactory.getLogger(AppLoginScreen.class);

    private URI redirectUri;
    private UIAccessor uiAccessor;

    @Inject
    private KeycloakService keycloakService;

    @Inject
    private KeycloakRegistrationService keycloakRegistrationService;

    @Inject
    private GlobalConfig globalConfig;
    private final RequestHandler keycloakCallBackRequestHandler = this::handleKeycloakCallBackRequest;
    @Inject
    private BackgroundWorker backgroundWorker;
    @Inject
    private TimeSource timeSource;

    @Inject
    private GroupBoxLayout localLogin;
    @Inject
    private GroupBoxLayout keycloakLogin;
    @Inject
    private WfmArchiveConfig wfmArchiveConfig;

    @Subscribe
    public void onAppLoginScreenInit(InitEvent event) {
        loadStyles();
        //  initBottomPanel();
    }

    @Subscribe("submit")
    public void onSubmit(Action.ActionPerformedEvent event) {
        login();
        if (connection.isAuthenticated()) {
            // TODO - Hvorfor kommer der en fejl, når dette vindue lukkes
            //  close(WINDOW_CLOSE_ACTION);
        }
    }

    @Subscribe("keycloakBtn")
    public void onKeycloakBtnClick1(Button.ClickEvent event) {
        doKeycloakLogin();
    }

    @Override
    protected void onInit(InitEvent event) {

        if (wfmArchiveConfig.isUseKeyCloakToLogin()) {
            localLogin.setVisible(true);
            localLogin.setExpanded(false);
            keycloakLogin.setVisible(true);
            keycloakLogin.setExpanded(true);
        } else {
            localLogin.setVisible(true);
            localLogin.setExpanded(true);
            keycloakLogin.setVisible(false);
            keycloakLogin.setExpanded(false);
        }

        super.onInit(event);
        this.uiAccessor = backgroundWorker.getUIAccessor();
    }

    protected void loadStyles() {
        ScreenDependencyUtils.addScreenDependency(this,
                "vaadin://brand-login-screen/login.css", Dependency.Type.STYLESHEET);
    }

    private boolean isExpiredRefreshToken() {
        String value = app.getCookieValue(KEYCLOAK_REMEMBER_ME_EXP_COOKIE);

        long currentTimeSecs = timeSource.currentTimeMillis() / 1000;
        return value == null || Long.parseLong(value) < currentTimeSecs;
    }

    private void doKeycloakLogin() {
        VaadinSession.getCurrent().addRequestHandler(keycloakCallBackRequestHandler);

        this.redirectUri = Page.getCurrent().getLocation();

        String loginUrl = keycloakService.getLoginUrl(globalConfig.getWebAppUrl(), KeycloakService.OAuth2ResponseType.CODE);
        Page.getCurrent().setLocation(loginUrl);
    }

    @Override
    protected void initLogoImage() {
        logoImage.setSource(RelativePathResource.class)
                .setPath("VAADIN/brand-login-screen/cuba-icon-login.svg");
    }

    public boolean handleKeycloakCallBackRequest(VaadinSession session,
                                                 VaadinRequest request,
                                                 VaadinResponse response) throws IOException {
        if (request.getParameter("code") != null) {
            uiAccessor.accessSynchronously(() -> {
                try {

                    String code = request.getParameter("code");

                    KeycloakService.KeycloakToken keycloakToken = keycloakService.getKeycloakToken(globalConfig.getWebAppUrl(), code);
                    KeycloakService.KeycloakAccessData userData = keycloakService.getAccessData(keycloakToken);
                    KeycloakService.KeycloakRefreshData refreshData = keycloakService.getRefreshData(keycloakToken);

                    if (userData.getApplications() != null && userData.getApplications().contains(APPCODE)) {

                        log.info("The keycloak user: '{}' has access to the archive application", userData.getPreferred_username());

                        // Long exp = refreshData.getExp();
                        // app.addCookie(KEYCLOAK_REMEMBER_ME_EXP_COOKIE, String.valueOf(exp));
                        ExtUser user = keycloakRegistrationService.findKeycloakUser(userData);
                        if (user == null) {
                            log.info("The user: '{}' was not found in the archive application", userData.getPreferred_username());
                            notifications.create()
                                    .withCaption(messages.formatMessage(AppLoginScreen.class, "UserWasUnableToLoginUsingKeycloak"))
                                    .withDescription(messages.formatMessage(AppLoginScreen.class, "KeycloakUserNotFound"))
                                    .withContentMode(ContentMode.HTML)
                                    .withHtmlSanitizer(true)
                                    .withType(Notifications.NotificationType.HUMANIZED)
                                    .show();
                        } else {
                            Connection connection = app.getConnection();
                            Locale defaultLocale = messages.getTools().getDefaultLocale();
                            connection.login(new ExternalUserCredentials(user.getKeycloakId(), defaultLocale));
                        }
                    } else {

                        log.warn("The user: '{}' does NOT have access to the archive application: 'Applications' property '{}'", userData.getPreferred_username(), userData.getApplications());

                        notifications.create()
                                .withCaption(messages.formatMessage(AppLoginScreen.class, "UserHasNoAccessToArchiveCaption"))
                                .withDescription(messages.formatMessage(AppLoginScreen.class, "UserHasNoAccessToArchiveDescription", userData.getPreferred_username()))
                                .withContentMode(ContentMode.HTML)
                                .withHtmlSanitizer(true)
                                .withType(Notifications.NotificationType.HUMANIZED)
                                .show();
                    }


                } catch (Exception e) {

                    String errorMsg = e.getMessage();
                    log.error("Unable to login using Keycloak - {}", errorMsg);
                    notifications.create()
                            .withCaption(messages.formatMessage(AppLoginScreen.class, "UserWasUnableToLoginUsingKeycloak"))
                            .withDescription(messages.formatMessage(AppLoginScreen.class, "UserWasUnableToLoginUsingKeycloakError", e.getMessage()))
                            .withContentMode(ContentMode.HTML)
                            .withHtmlSanitizer(true)
                            .withType(Notifications.NotificationType.HUMANIZED)
                            .show();

                    // We need to provoke a logout, so that we can try to login again
                    // Otherwise we will end in a loop
                    // app.removeCookie(KEYCLOAK_REMEMBER_ME_EXP_COOKIE);


                } finally {
                    session.removeRequestHandler(keycloakCallBackRequestHandler);
                }
            });

            ((VaadinServletResponse) response).getHttpServletResponse().
                    sendRedirect(ControllerUtils.getLocationWithoutParams(redirectUri));

            return true;
        }

        return false;
    }


}