package dk.bpas.wfmarchive.web.screens.picklist

import com.haulmont.cuba.gui.screen.ScreenOptions
import dk.bpas.wfmarchive.entity.SqlLookupDefinition

class PicklistOptions implements ScreenOptions {

    SqlLookupDefinition sqlLookupDefinition

    public PicklistOptions(SqlLookupDefinition lookup) {
        this.sqlLookupDefinition = lookup
    }

}
