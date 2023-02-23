package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.TypedQuery
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.security.app.Authentication
import dk.bpas.wfmarchive.entity.FolderKeys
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
            TypedQuery query = em.createNativeQuery("SELECT * FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = ? AND K.FOLDERTYPE_ID = ? ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ? ROWS FETCH NEXT ? ROWS ONLY", FolderKeys.class);
            query.setParameter(1, tenantId);
            query.setParameter(2, foldertype.getId());
            query.setParameter(3, offset);
            query.setParameter(4, pageSize);

            List<KeyValueEntity> keyValueEntityList = [];
            // Loop over the result set and create a KeyValueEntity for each row, by using the each() method

            List<FolderKeys> resultList = query.getResultList();
            log.info(resultList.toString());
            resultList.each {FolderKeys folderKeyObjects ->
                log.info(folderKeyObjects.toString())
                log.info(folderKeyObjects.dump())
                KeyValueEntity keyValueEntity = metadata.create(KeyValueEntity.class);
                log.info(folderKeyObjects.key)
                keyValueEntity.setValue("key", folderKeyObjects.key)
                keyValueEntity.setValue("description", folderKeyObjects.description);
                log.info(folderKeyObjects.description)
                keyValueEntityList.add(keyValueEntity);
            }


            return keyValueEntityList;

        } finally {
            tx.end();
            authentication.end();
        }

    }
}