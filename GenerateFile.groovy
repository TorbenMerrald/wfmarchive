String tenant = "<your tenant id>"
String folderTypeId = "<your Foldertype Id>"
String key = "<your Key>"
String org = "<your Organization Id>"

// Using Groovy String Interpolation
String selectSql = """SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION, ORGANIZATION_ID 
                      FROM WFMARCHIVE_FOLDER_KEYS 
                      WHERE TENANT_ID = '${tenant}' 
                      AND FOLDERTYPE_ID = '${folderTypeId}' 
                      AND KEY_ = '${key}'"""

if (org == null) {
    selectSql += " AND ORGANIZATION_ID IS NULL"
} else {
    selectSql += " AND ORGANIZATION_ID = '${org}'"
}

def result = sql.firstRow(selectSql)