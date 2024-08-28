package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.security.app.Authentication
import com.haulmont.cuba.security.entity.Role
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service

import javax.inject.Inject

@Service(ApplicationRolesService.NAME)
public class ApplicationRolesServiceBean implements ApplicationRolesService {

    @Inject
    protected Authentication authentication

    @Inject
    private Persistence persistence

    @Inject
    private Metadata metadata


    @Override
    @Cacheable(value = "getApplicationRole")
    Role getApplicationRole(String roleName) {

        authentication.begin()

        Transaction tx = persistence.createTransaction()

        try {

            // Forbindelse til CUBA
            EntityManager em = persistence.getEntityManager()

            Query query = em.createQuery('select e from sec$Role e where e.name=:name', Role.class)
            query.setParameter("name", roleName)
            Role firstRole = query.getFirstResult()

        } catch (Exception ex) {

            throw ex

        } finally {

            tx.end()
            authentication.end()
        }
    }

}