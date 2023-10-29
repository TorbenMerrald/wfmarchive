package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.addon.sdbmt.core.tools.MultiTenancyHelperService
import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.security.app.Authentication
import com.haulmont.cuba.security.app.UserSettingService
import com.haulmont.cuba.security.entity.Role
import com.haulmont.cuba.security.entity.User
import dk.bpas.wfmarchive.config.WfmArchiveConfig
import dk.bpas.wfmarchive.config.WorkflowManagerConfig
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DatabaseAccessRole
import groovy.util.logging.Slf4j
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service

import javax.inject.Inject

@Slf4j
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
    @Inject
    UserSessionSource userSessionSource
    @Inject
    MultiTenancyHelperService multiTenancyHelperService

    @Inject
    TenantProvider tenantProvider

    @Autowired
    CacheManager cacheManager
    @Inject
    WorkflowManagerConfig workflowManagerConfig
    @Inject
    WfmArchiveConfig wfmArchiveConfig


    @Override
    @Cacheable(value = "getDatabaseUUID")
    Database getDatabase(UUID database_id) {

        authentication.begin()

        Transaction tx = persistence.createTransaction()

        try {

            // Forbindelse til CUBA
            EntityManager em = persistence.getEntityManager()

            Query query = em.createQuery('select e from wfmarchive_Database e where e.id=:database_id', Database.class)
            query.setParameter("database_id", database_id)
            query.setViewName("database-view")

            Database firstDatabase = query.getFirstResult()


        } catch (Exception ex) {

            throw ex

        } finally {

            tx.end()
            authentication.end()
        }
    }

    @Override
    @Cacheable(value = "getDatabaseName")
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
    def getValidDatabases() {

        authentication.begin()

        Transaction tx = persistence.createTransaction()

        try {

            EntityManager em = persistence.getEntityManager()

            // Get the current user, so that we only retrieve databases which this user has access to
            User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser

            def isGlobalUserAdmin = false
            currentUser.userRoles.each {
                if (it.roleName == "system-full-access") {
                    log.info("The user is member of the system-full-access role")
                    isGlobalUserAdmin = true
                }
            }


            def isTenantUserAdmin = false
            currentUser.userRoles.each {
                if (it.roleName == "TenantAdministrator") {
                    log.info("The user is member of the TenantAdministrator role")
                    isTenantUserAdmin = true
                }
            }

            Query query

            def currentUserTenant = tenantProvider.getCurrentUserTenantId()
            log.info("TenantId for current user: ${currentUserTenant}")

            if (isGlobalUserAdmin) {
                log.info("We are logged in using the global admin user - retrieve ALL databases")
                query = em.createQuery('SELECT d FROM wfmarchive_Database d order by d.name', Database.class)
            } else if (isTenantUserAdmin) {
                log.info("We are logged in using the tenant admin user - retrieve databases in the tenant")
                query = em.createQuery('SELECT d FROM wfmarchive_Database d order by d.name', Database.class)
            } else {
                if (wfmArchiveConfig.useArchiveRolesForAccess) {
                    log.info("Only retrieve databases which the current user has access to")
                    query = em.createQuery('SELECT DISTINCT d FROM sec$UserRole ur, sec$Role r, wfmarchive_DatabaseAccessRole ar, wfmarchive_Database d WHERE  ur.user=:currentUser and ur.role.id=r.id AND r.id=ar.role.id AND ar.database.id=d.id order by d.name', Database.class)
                    query.setParameter("currentUser", currentUser)
                } else {
                    log.info("Retrieve all databases in the tenant, as archiveroles has been configured not to be used")
                    query = em.createQuery('SELECT d FROM wfmarchive_Database d order by d.name', Database.class)
                }
            }

            def resultList = query.getResultList()
            log.info("Returning ${resultList.size().toString()} databases")

            return resultList


        } catch (Exception ex) {

            throw ex

        } finally {

            tx.end()
            authentication.end()
        }
    }


    @Override
    @Cacheable(cacheNames = "config", keyGenerator = "loggedInUserKeyGenerator")
    def isDatabaseValid(String tenant, String database) {

        // Get the current user, so that we only retrieve databases which this user has access to
        User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser

        log.info("Checking if database is valid for <${currentUser.login}> using: ${tenant}/${database}")

        // Trying to cache the result to improve performance
        //def cacheKey = [currentUser: currentUser, tenant: tenant, database: database]
        //if (cacheManager.getCache("isdatabasevalid").get(cacheKey) != null) {
        //    return cacheManager.getCache("isdatabasevalid").get(cacheKey).get();
        //}

        authentication.begin()

        Transaction tx = persistence.createTransaction()

        try {

            EntityManager em = persistence.getEntityManager()


            def isSuperUserAdmin = false
            def isTenantUserAdmin = false
            currentUser.userRoles.each {
                if (it.roleName == "system-full-access") {
                    log.info("The user is member of the system-full-access role")
                    isSuperUserAdmin = true
                }
                if (it.roleName == "TenantAdministrator") {
                    log.info("The user is member of the TenantAdministrator role")
                    isTenantUserAdmin = true
                }
            }

            Query query

            def currentUserTenant = tenantProvider.getCurrentUserTenantId()
            log.info("TenantId for current user: ${currentUserTenant}")

            if (isSuperUserAdmin) {
                log.info("We are logged in using the global admin user - retrieve ALL databases in the tenant <${tenant}>")
                query = em.createQuery('SELECT d FROM wfmarchive_Database d where d.tenantId=:tenant and d.name=:database', Database.class)
                query.setParameter("tenant", tenant)
                query.setParameter("database", database)
            } else if (isTenantUserAdmin) {
                log.info("We are logged in using the tenant admin user - retrieve ALL databases in the tenant <${currentUserTenant}>")
                query = em.createQuery('SELECT d FROM wfmarchive_Database d where d.name=:database', Database.class)
                query.setParameter("database", database)
            } else {
                log.info("Only retrieve databases which the current ordinary user has access to")
                query = em.createQuery('SELECT DISTINCT d FROM sec$UserRole ur, sec$Role r, wfmarchive_DatabaseAccessRole ar, wfmarchive_Database d WHERE  ur.user=:currentUser and ur.role.id=r.id AND r.id=ar.role.id AND ar.database.name=:database', Database.class)
                query.setParameter("database", database)
                query.setParameter("currentUser", currentUser)
            }

            def resultList = query.getResultList()

            // Cache the result
            // cacheManager.getCache("isdatabasevalid").put(cacheKey, resultList.size())

            return resultList.size() > 0


        }

        catch (Exception ex) {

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

            //  Database firstDatabase = new Database()

            Database firstDatabase = query.getFirstResult()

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

    @Override
    def createDatabaseRoles(String tenant, String database) {

        authentication.begin()

        Transaction tx = persistence.createTransaction()

        try {

            // Forbindelse til CUBA
            EntityManager em = persistence.getEntityManager()

            def roleName = tenant.toLowerCase() + "_" + database.toUpperCase() + "_access"
            createArchiveAccessRole(tenant, database, em, roleName, "")

            roleName = tenant.toLowerCase() + "_TOTAL_access"
            createArchiveAccessRole(tenant, database, em, roleName, "TOTAL")

            // Gem ændringer
            tx.commit()


        } catch (Exception ex) {

            throw ex

        } finally {

            tx.end()
            authentication.end()


        }
    }

    def createArchiveAccessRole(String tenant, String databaseName, EntityManager em, String roleName, String roleType) {

        Database db = getDatabase(tenant, databaseName)
        if (!db) {
            throw new RuntimeException("Archive ${databaseName} does not exist")
        }

        Query query = em.createQuery('select e from sec$Role e where e.sysTenantId=:tenant and e.name=:name', Role.class)
        query.setParameter("tenant", tenant)
        query.setParameter("name", roleName)

        def existRole = query.getFirstResult()
        if (existRole) {
            log.info("Role ${roleName} already exists")
            createDatabaseAccess(em, tenant, db, existRole, roleName)
        } else {
            log.info("Role ${roleName} does not exist - create it")
            Role role = metadata.create(Role.class)
            role.setSecurityScope("GENERIC_UI")
            role.sysTenantId = tenant
            role.name = roleName
            if (roleType == "TOTAL") {
                role.description = "Access to all archives in the tenant"
            } else {
                role.description = "Access to archive ${databaseName} in tenant ${tenant}"
            }
            createDatabaseAccess(em, tenant, db, role, roleName)
        }
    }

    def createDatabaseAccess(EntityManager em, String tenant, Database db, Role role, String roleName) {
        Query accessQuery = em.createQuery('select e from wfmarchive_DatabaseAccessRole e where e.tenantId=:tenant and e.database=:database and e.role=:role', DatabaseAccessRole.class)
        accessQuery.setParameter("tenant", tenant)
        accessQuery.setParameter("database", db)
        accessQuery.setParameter("role", role)
        em.persist(role)

        def existAccessRole = accessQuery.getFirstResult()
        if (existAccessRole) {
            log.info("Access role ${roleName} already exists")
        } else {
            log.info("Access role ${roleName} does not exist - create it")
            DatabaseAccessRole accessRole = metadata.create(DatabaseAccessRole.class)
            accessRole.tenantId = tenant
            accessRole.database = db
            accessRole.role = role
            em.persist(accessRole)
        }
    }

}