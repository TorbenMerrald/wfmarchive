package dk.bpas.wfmarchive.web.screens

import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.gui.Dialogs
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.components.Frame
import com.haulmont.cuba.gui.components.HasValue
import com.haulmont.cuba.gui.components.Label
import com.haulmont.cuba.gui.components.LookupField
import com.haulmont.cuba.gui.components.TextField
import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.Screen
import com.haulmont.cuba.gui.screen.ScreenValidation
import com.haulmont.cuba.gui.screen.Subscribe
import com.haulmont.cuba.gui.screen.UiController
import com.haulmont.cuba.gui.screen.UiDescriptor
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.service.CopyDatabaseService

import javax.inject.Inject
import java.awt.TrayIcon


@UiController("wfmarchive_CopydatabaseScreen")
@UiDescriptor("copydatabase-screen.xml")
class CopydatabaseScreen extends Screen {

    @Inject
    CollectionLoader<Database> databaseDl
    @Inject
    CollectionLoader<Tenant> tenantDl
    @Inject
    LookupField<Database> fromDatabase
    @Inject
    LookupField<Tenant> fromTenant
    @Inject
    ScreenValidation screenValidation
    @Inject
    Button copy
    @Inject
    LookupField<Tenant> toTenant
    @Inject
    TextField<String> toDatabase
    @Inject
    Screens screens
    @Inject
    CopyDatabaseService copyDatabaseService
    @Inject
    Notifications notifications
    @Inject
    Messages messages
    @Inject
    Dialogs dialogs
    @Inject
    Label<String> helpText

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        tenantDl.load()
        copy.enabled = false
        fromDatabase.enabled = false
        toTenant.enabled = false
        toDatabase.enabled = false

        helpText.setValue(messages.getMessage(getClass(), "copyHelptext"))
    }

    @Subscribe("fromTenant")
    void onFromTenantValueChange(HasValue.ValueChangeEvent<Tenant> event) {
        if (event.getValue()) {
            databaseDl.setParameter("tenantId", event.value.getTenantId())
        }
        fromDatabase.enabled = true
        databaseDl.load();
    }

    @Subscribe("fromDatabase")
    void onFromDatabaseValueChange(HasValue.ValueChangeEvent<Database> event) {
        toTenant.enabled = true
    }

    @Subscribe("toTenant")
    void onToTenantValueChange(HasValue.ValueChangeEvent<Tenant> event) {
        toDatabase.enabled = true
    }

    @Subscribe("toDatabase")
    void onToDatabaseValueChange(HasValue.ValueChangeEvent<String> event) {
        copy.enabled = true
    }

    @Subscribe("cancel")
    void onCancelClick(Button.ClickEvent event) {
        closeWithDefaultAction()
    }

    @Subscribe("copy")
    void onCopyClick(Button.ClickEvent event) {

        try {

            copyDatabaseService.CopyDatabase(fromTenant.value.tenantId, fromDatabase.value.name, toTenant.value.tenantId, toDatabase.value)

            dialogs.createMessageDialog(Dialogs.MessageType.CONFIRMATION)
                    .withCaption(messages.getMessage(getClass(), "copySuccessCaption"))
                    .withMessage(messages.getMessage(getClass(), "copySuccessFull"))
                    .show()

            closeWithDefaultAction()


        } catch (RuntimeException e) {

            dialogs.createMessageDialog(Dialogs.MessageType.WARNING)
                    .withCaption(messages.getMessage(getClass(), "copyWarningCaption"))
                    .withMessage(e.getMessage())
                    .show()

            closeWithDefaultAction()

        }

    }

}