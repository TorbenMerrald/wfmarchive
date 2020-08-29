package dk.bpas.wfmarchive.service

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import dk.bpas.wfmarchive.config.ISeriesConfig
import groovy.sql.Sql;
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.sql.Connection
import java.sql.SQLException;

@Service(SqlDataService.NAME)
public class SqlDataServiceBean implements SqlDataService {

    private static final HikariDataSource hikariDataSource = new HikariDataSource()

    @Inject
    ISeriesConfig ISeriesConfig

    @Override
    Connection getConnection() throws SQLException {

        if (!hikariDataSource.running) {

            hikariDataSource.setDriverClassName(ISeriesConfig.getJdbcDriverClassName())
            hikariDataSource.setJdbcUrl(ISeriesConfig.getJdbcUrl())
            hikariDataSource.setUsername(ISeriesConfig.getUserName())
            hikariDataSource.setPassword(ISeriesConfig.getPassword())
            hikariDataSource.setConnectionTestQuery("select 1 from sysibm.sysdummy1")
            hikariDataSource.setMaximumPoolSize(10)

        }

        return hikariDataSource.getConnection()
    }

}