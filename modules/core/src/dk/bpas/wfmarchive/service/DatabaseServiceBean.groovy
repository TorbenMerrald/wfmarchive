package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.security.app.Authentication
import com.haulmont.cuba.security.app.UserSettingService
import dk.bpas.wfmarchive.entity.Database;
import org.springframework.stereotype.Service

import javax.inject.Inject;

@Service(DatabaseService.NAME)
public class DatabaseServiceBean implements DatabaseService {

    @Inject
    protected Authentication authentication

    @Inject
    private Persistence persistence

    @Inject
    private Metadata metadata

    @Inject
    private UserSettingService userSettingService

    @Override
    Database getDatabase(UUID database_id) {

        authentication.begin()

        Transaction tx = persistence.createTransaction()

        try {

            // Forbindelse til CUBA
            EntityManager em = persistence.getEntityManager()

            Query query = em.createQuery('select e from wfmarchive_Database e where e.id=:database_id', Database.class)
            query.setParameter("database_id", database_id)
            query.setViewName("database-view")

            Database firstDatabase = metadata.create(Database.class)

            firstDatabase = query.getFirstResult()


        } catch (Exception ex) {

            throw ex

        } finally {

            tx.end()
            authentication.end()
        }
    }

    @Override
    Database getDatabase(String tenantName, String databaseName) {

        authentication.begin()

        Transaction tx = persistence.createTransaction()

        try {

            EntityManager em = persistence.getEntityManager()

            Query query = em.createQuery('select e from wfmarchive_Database e where e.tenantId = :tenant and e.name = :database', Database.class)
            query.setParameter("tenant", tenantName)
            query.setParameter("database", databaseName)
            query.setViewName("database-view")

            return query.getFirstResult()


        } catch (Exception ex) {

            throw ex

        } finally {

            tx.end()
            authentication.end()
        }
    }

    @Override
    Database getFirstDatabase() {
        authentication.begin()

        Transaction tx = persistence.createTransaction()

        try {

            // Forbindelse til CUBA
            EntityManager em = persistence.getEntityManager()

            Query query = em.createQuery('select e from wfmarchive_Database e', Database.class)

            Database firstDatabase = new Database()

            firstDatabase = query.getFirstResult()

            return firstDatabase

        } catch (Exception ex) {

            throw ex

        } finally {

            tx.end()
            authentication.end()
        }
    }

    @Override
    Database getCurrentDatabase() {

        String database_id = userSettingService.loadSetting("database_id")

        if (database_id) {

            UUID database_uuid = UUID.fromString(database_id)
            return this.getDatabase(database_uuid)

        } else {

            return null

        }


    }
}