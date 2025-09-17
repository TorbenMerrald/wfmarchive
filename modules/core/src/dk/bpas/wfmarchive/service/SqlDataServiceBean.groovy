package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.entity.KeyValueEntity
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import dk.bpas.wfmarchive.config.ISeriesConfig
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.util.logging.Slf4j
import org.springframework.beans.factory.DisposableBean
import org.springframework.beans.factory.InitializingBean
import org.springframework.stereotype.Service

import javax.annotation.PreDestroy
import javax.inject.Inject
import java.sql.Connection
import java.sql.SQLException

@Slf4j
@Service(SqlDataService.NAME)
class SqlDataServiceBean implements SqlDataService, InitializingBean, DisposableBean {

    private HikariDataSource dataSource
    private final Object initLock = new Object()
    private volatile boolean initialized = false

    private List<Map<String, Class>> fieldDetails

    @Inject
    ISeriesConfig iSeriesConfig

    List<Map<String, Class>> getFieldDetails() {
        return fieldDetails
    }

    @Override
    void afterPropertiesSet() throws Exception {
        initializeDataSource()
    }

    @PreDestroy
    @Override
    void destroy() throws Exception {
        if (dataSource && !dataSource.isClosed()) {
            log.info("Shutting down HikariCP connection pool")
            dataSource.close()
        }
    }

    private void initializeDataSource() {
        if (!initialized) {
            synchronized (initLock) {
                if (!initialized) {
                    try {
                        log.info("Initializing HikariCP connection pool for iSeries")
                        
                        HikariConfig config = new HikariConfig()
                        config.setDriverClassName(iSeriesConfig.getJdbcDriverClassName())
                        config.setJdbcUrl(iSeriesConfig.getJdbcUrl())
                        config.setUsername(iSeriesConfig.getUserName())
                        config.setPassword(iSeriesConfig.getPassword())
                        config.setConnectionTestQuery("select 1 from sysibm.sysdummy1")
                        config.setMaximumPoolSize(20)  // More reasonable default
                        config.setMinimumIdle(5)
                        config.setConnectionTimeout(30000) // 30 seconds
                        config.setIdleTimeout(600000) // 10 minutes
                        config.setMaxLifetime(1800000) // 30 minutes
                        config.setLeakDetectionThreshold(300000) // 5 minutes - increased for long-running document migrations
                        config.setValidationTimeout(5000) // 5 seconds for connection validation
                        config.setInitializationFailTimeout(-1) // Disable fail-fast for graceful degradation
                        
                        dataSource = new HikariDataSource(config)
                        initialized = true
                        
                        log.info("HikariCP connection pool initialized successfully")
                    } catch (Exception e) {
                        log.warn("Failed to initialize HikariCP connection pool - iSeries may be unavailable. Service will operate in degraded mode.", e)
                        initialized = false
                        dataSource = null
                    }
                }
            }
        }
    }

    @Override
    Connection getConnection() throws SQLException {
        if (!initialized) {
            throw new SQLException("Data source not initialized")
        }
        return dataSource.getConnection()
    }

    @Override
    List<KeyValueEntity> getKeyValueEntities(String sqlQuery) {
        if (!sqlQuery?.trim()) {
            log.warn("Empty SQL query provided")
            return Collections.emptyList()
        }
        
        if (!initialized || dataSource == null) {
            log.warn("iSeries connection not available - returning empty result for query: {}", sqlQuery)
            return Collections.emptyList()
        }
        
        Connection connection = null
        Sql sql = null
        
        try {
            connection = getConnection()
            sql = new Sql(connection)

            log.debug("Executing SQL query: {}", sqlQuery)

            List<GroovyRowResult> resultList = sql.rows(sqlQuery)

            log.debug("Found {} rows", resultList.size())

            return resultList.collect { row ->
                new KeyValueEntity().tap { entity ->
                    row.each { colName, colValue ->
                        String columnName = colName.toString().toUpperCase()
                        String value = colValue?.toString() ?: ""
                        entity.setValue(columnName, value)
                        log.trace("Set column {} = {}", columnName, value)
                    }
                }
            } as List<KeyValueEntity>

        } catch (SQLException e) {
            log.error("SQL execution failed for query: {}", sqlQuery, e)
            throw new RuntimeException("Database query failed: " + e.getMessage(), e)
        } catch (Exception e) {
            log.error("Unexpected error executing query: {}", sqlQuery, e)
            throw new RuntimeException("Query execution failed: " + e.getMessage(), e)
        } finally {
            try {
                sql?.close()
            } catch (SQLException e) {
                log.warn("Failed to close SQL connection", e)
            }
        }
    }

}