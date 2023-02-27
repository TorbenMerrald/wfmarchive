package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.security.app.Authentication
import dk.bpas.wfmarchive.entity.Foldertype
import groovy.sql.Sql
import groovy.util.logging.Slf4j
import org.springframework.stereotype.Service

import javax.inject.Inject

@Slf4j
@Service(FolderKeysService.NAME)
public class FolderKeysServiceBean implements FolderKeysService {

    @Inject
    protected Authentication authentication;

    @Inject
    private Persistence persistence;

    @Inject
    private Metadata metadata;

    @Override
    public List<KeyValueEntity> getFolderKeys(String tenantId, Foldertype foldertype, int offset, int pageSize, String keyField, String descField) {

        authentication.begin();

        Transaction tx = persistence.createTransaction();

        if (!keyField) {
            keyField = ""
        }

        if (!descField) {
            descField = ""
        }


        try {

            EntityManager em = persistence.getEntityManager();

            def connection = em.getConnection()

            def sql = Sql.newInstance(connection)

            String selectSql = ""

            if (!keyField?.isEmpty() && descField?.isEmpty()) {

                selectSql = "SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}' AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' AND K.KEY_ LIKE '%${keyField}%' ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY"

            } else if (keyField?.isEmpty() && !descField?.isEmpty()) {

                selectSql = "SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}'  AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' AND K.DESCRIPTION LIKE '%${descField}%' ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY";

            } else {

                selectSql = "SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}' AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY";

            }

            List<KeyValueEntity> keyValueEntityList = [];

            log.info(selectSql)

            sql.eachRow(selectSql) {row ->
                KeyValueEntity keyValueEntity = metadata.create(KeyValueEntity.class);

                if (row.getString("KEY_")) {
                    keyValueEntity.setValue("key", row.KEY_);
                }

                if (row.getString("DESCRIPTION")) {
                    keyValueEntity.setValue("description", row.DESCRIPTION)
                }

                keyValueEntityList.add(keyValueEntity);
            }

            return keyValueEntityList;


        } finally {

            tx.end();
            authentication.end();
        }

    }

    @Override
    public Long getFolderKeysCount(String tenantId, Foldertype foldertype, int offset, int pageSize, String keyField, String descField) {

        authentication.begin();

        Transaction tx = persistence.createTransaction();

        if (!keyField) {
            keyField = ""
        }

        if (!descField) {
            descField = ""
        }


        try {

            EntityManager em = persistence.getEntityManager();

            def connection = em.getConnection()

            def sql = Sql.newInstance(connection)

            String selectSql = ""

            if (!keyField?.isEmpty() && descField?.isEmpty()) {

                selectSql = "SELECT COUNT(*) as NUMBEROFROWS FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}' AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' AND K.KEY_ LIKE '%${keyField}%' ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY"

            } else if (keyField?.isEmpty() && !descField?.isEmpty()) {

                selectSql = "SELECT COUNT(*) as NUMBEROFROWS FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}'  AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' AND K.DESCRIPTION LIKE '%${descField}%' ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY";

            } else {

                selectSql = "SELECT COUNT(*) as NUMBEROFROWS FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}' AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY";

            }

            log.info(selectSql)

            def countRows = sql.firstRow(selectSql)

            return countRows.NUMBEROFROWS as Long;


        } finally {

            tx.end();
            authentication.end();
        }

    }
}