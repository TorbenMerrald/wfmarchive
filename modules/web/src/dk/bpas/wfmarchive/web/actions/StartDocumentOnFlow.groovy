package dk.bpas.wfmarchive.actions

import com.haulmont.cuba.gui.components.ActionType
import com.haulmont.cuba.gui.components.actions.ItemTrackingAction

@ActionType("startDocumentOnFlow")
class StartDocumentOnFlow extends ItemTrackingAction {

    StartDocumentOnFlow(String id) {
        super(id)
    }
}
