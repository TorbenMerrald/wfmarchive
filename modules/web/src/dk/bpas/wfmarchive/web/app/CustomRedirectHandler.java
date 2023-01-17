package dk.bpas.wfmarchive.web.app;

import com.haulmont.cuba.gui.navigation.NavigationState;
import com.haulmont.cuba.web.AppUI;
import com.haulmont.cuba.web.sys.RedirectHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public class CustomRedirectHandler extends RedirectHandler {

    private static final Logger log = LoggerFactory.getLogger(CustomRedirectHandler.class);

    public CustomRedirectHandler(AppUI ui) {
        super(ui);
    }

    @Override
    public void redirect() {

        log.info("Now in CustomRedirectHandler.redirect()");

        NavigationState currentState = ui.getUrlRouting().getState();
        if (Objects.equals(currentState.getRoot(), redirect.getRoot())) {
            super.redirect();
        } else {
            redirectToRoot();
        }
    }


    private void redirectToRoot() {

        log.info("Now in CustomRedirectHandler.redirectToRoot()");

        NavigationState newState = new NavigationState(redirect.getRoot(), "", "", redirect.getParams());

        ui.getUrlChangeHandler().getScreenNavigator()
                .handleScreenNavigation(newState);

        redirect = null;
    }
}
