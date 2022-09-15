package dk.bpas.wfmarchive.web.screens.documentfields

import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.gui.Dialogs
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.components.CheckBox
import com.haulmont.cuba.gui.components.DialogAction
import com.haulmont.cuba.gui.model.InstanceContainer
import com.haulmont.cuba.gui.model.InstanceLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.DocumentFields

import javax.inject.Inject

@UiController("wfmarchive_DocumentFields.edit")
@UiDescriptor("document-fields-edit.xml")
@EditedEntityContainer("documentFieldsDc")
@LoadDataBeforeShow
class DocumentFieldsEdit extends StandardEditor<DocumentFields> {

    @Inject
    DataManager dataManager
    @Inject
    Dialogs dialogs
    @Inject
    CheckBox requiredField

    Boolean required

    @Inject
    InstanceLoader<DocumentFields> documentFieldsDl
    @Inject
    Messages messages

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        required = requiredField.value
        documentFieldsDl.load()

    }


    @Subscribe
    void onBeforeCommitChanges(BeforeCommitChangesEvent event) {

        if (required && !getEditedEntity().required) {

            def docFieldUsed = dataManager.load(ArchivingEvents.class)
                    .query("select e from wfmarchive_ArchivingEvents e where e.keyfield.id=:keyfield")
                    .view("archivingEvents-view")
                    .parameter("keyfield", getEditedEntity().id)
            //   .parameter("orgfield", getEditedEntity().id)
                    .list()

            if (docFieldUsed) {
                dialogs.createMessageDialog().withCaption(messages.getMessage(getClass(), "fieldisused")).withMessage(messages.getMessage(getClass(), "fieldisusedmessage")).show()
                event.preventCommit()
            }

        }


    }


}