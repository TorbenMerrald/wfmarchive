package dk.bpas.wfmarchive.web.screens.fieldvalidationscript

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FieldValidationScript
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_FieldValidationScript.browse")
@UiDescriptor("field-validation-script-browse.xml")
@LookupComponent("fieldValidationScriptTable")
@LoadDataBeforeShow
class FieldValidationScriptBrowse extends StandardLookup<FieldValidationScript> {

    @Inject
    CollectionLoader<FieldValidationScript> fieldValidationScriptCollectionDl
    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        fieldValidationScriptCollectionDl.setParameter("database", databaseService.getCurrentDatabase())
        fieldValidationScriptCollectionDl.load()

    }

}