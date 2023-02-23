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
    public List<KeyValueEntity> getFolderKeys(String tenantId, Foldertype foldertype, int offset, int pageSize) {

        authentication.begin();

        Transaction tx = persistence.createTransaction();

        try {

            EntityManager em = persistence.getEntityManager();
            Query query = em.createNativeQuery("SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = ? AND K.FOLDERTYPE_ID = ? ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ? ROWS FETCH NEXT ? ROWS ONLY");
            query.setParameter(1, tenantId);
            query.setParameter(2, foldertype.getId());
            query.setParameter(3, offset);
            query.setParameter(4, pageSize);

            log.info(query.getQueryString())

            List<KeyValueEntity> keyValueEntityList = [];
            // Loop over the result set and create a KeyValueEntity for each row, by using the each() method

            def resultList = query.getResultList();
            log.info("After Query - now doing loop");
            resultList.each {def folderKeyObjects ->
                log.info(folderKeyObjects.toString())
                log.info(folderKeyObjects.dump())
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