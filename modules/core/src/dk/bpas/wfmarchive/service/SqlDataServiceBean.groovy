package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.entity.KeyValueEntity
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import dk.bpas.wfmarchive.config.ISeriesConfig
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.util.logging.Slf4j
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.sql.Connection
import java.sql.SQLException;

@Slf4j
@Service(SqlDataService.NAME)
public class SqlDataServiceBean implements SqlDataService {

    private static HikariConfig config = new HikariConfig()
    private static HikariDataSource ds

    List<Map<String, Class>> getFieldDetails() {
        return fieldDetails
    }
    private List<Map<String, Class>> fieldDetails

    @Inject
    ISeriesConfig ISeriesConfig

    @Override
    Connection getConnection() throws SQLException {

        if (!ds) {

            config.setDriverClassName(ISeriesConfig.getJdbcDriverClassName())
            config.setJdbcUrl(ISeriesConfig.getJdbcUrl())
            config.setUsername(ISeriesConfig.getUserName())
            config.setPassword(ISeriesConfig.getPassword())
            config.setConnectionTestQuery("select 1 from sysibm.sysdummy1")
            config.setMaximumPoolSize(100)

            ds = new HikariDataSource(config)

        }

        return ds.getConnection()
    }

    @Override
    List<KeyValueEntity> getKeyValueEntities(String sqlQuery) {
        Sql sql = new Sql(getConnection())
        try {

            log.info(sqlQuery)

            List<GroovyRowResult> resultList = sql.rows(sqlQuery)

            log.info("Found ${resultList.size()} rows")

            // Extract the field names and field types from the first row (if available)
            if (!resultList.isEmpty()) {
                GroovyRowResult firstRow = resultList.first()
                fieldDetails = [] // Initialize as a list
                firstRow.each {colName, colValue ->
                    // Add a map of field details to the list
                    fieldDetails.add([fieldName: colName, fieldType: colValue?.getClass()] as Map<String, Class>)
                }
            }

            return resultList.collect {row ->
                new KeyValueEntity().tap {entity ->
                    row.each {colName, colValue ->
                        entity.setValue(colName as String, colValue)
                    }
                }
            }

        } catch (Exception e) {
            throw e
        }
        finally {
            sql.close()
        }
    }

}