package dk.bpas.wfmarchive.web.screens.sqllookupcolumnfields;

import com.haulmont.cuba.gui.screen.*;
import dk.bpas.wfmarchive.entity.SqlLookupColumnFields;

@UiController("wfmarchive_SqlLookupColumnFields.edit")
@UiDescriptor("sql-lookup-column-fields-edit.xml")
@EditedEntityContainer("sqlLookupColumnFieldsDc")
@LoadDataBeforeShow
public class SqlLookupColumnFieldsEdit extends StandardEditor<SqlLookupColumnFields> {
}