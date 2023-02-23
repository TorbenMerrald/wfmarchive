package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.security.app.Authentication
import dk.bpas.wfmarchive.entity.Foldertype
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

            Query query

            if (!keyField?.isEmpty() && descField?.isEmpty()) {

                query = em.createNativeQuery("SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = ? AND K.FOLDERTYPE_ID = ? AND K.KEY_ LIKE ? ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ? ROWS FETCH NEXT ? ROWS ONLY");
                query.setParameter(1, tenantId);
                query.setParameter(2, foldertype.getId());
                query.setParameter(3, "%" + keyField + "%");
                query.setParameter(4, offset);
                query.setParameter(5, pageSize);

            } else if (keyField?.isEmpty() && !descField?.isEmpty()) {

                query = em.createNativeQuery("SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = ? AND K.FOLDERTYPE_ID = ? AND K.DESCRIPTION LIKE ? ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ? ROWS FETCH NEXT ? ROWS ONLY");
                query.setParameter(1, tenantId);
                query.setParameter(2, foldertype.getId());
                query.setParameter(3, "%" + descField + "%");
                query.setParameter(4, offset);
                query.setParameter(5, pageSize);


            } else {

                query = em.createNativeQuery("SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = ? AND K.FOLDERTYPE_ID = ? ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ? ROWS FETCH NEXT ? ROWS ONLY");
                query.setParameter(1, tenantId);
                query.setParameter(2, foldertype.getId());
                query.setParameter(3, offset);
                query.setParameter(4, pageSize);

            }

            List<KeyValueEntity> keyValueEntityList = [];

            def resultList = query.getResultList();

            resultList.each {def folderKeyObjects ->
                KeyValueEntity keyValueEntity = metadata.create(KeyValueEntity.class);

                if (folderKeyObjects[2] != null) {
                    keyValueEntity.setValue("key", folderKeyObjects[2].toString());
                }

                if (folderKeyObjects[3] != null) {
                    keyValueEntity.setValue("description", folderKeyObjects[3].toString())
                }

                keyValueEntityList.add(keyValueEntity);
            }


            return keyValueEntityList;

        } finally {
            tx.end();
            authentication.end();
        }

    }
}