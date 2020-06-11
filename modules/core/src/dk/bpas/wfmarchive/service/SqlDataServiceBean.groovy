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

    private static HikariDataSource hikariDataSource

    @Inject
    ISeriesConfig ISeriesConfig

    @Override
    Connection getConnection() throws SQLException {


        if (hikariDataSource == null) {

            hikariDataSource = new HikariDataSource()
            hikariDataSource.setDriverClassName(ISeriesConfig.getJdbcDriverClassName())
            hikariDataSource.setJdbcUrl(ISeriesConfig.getJdbcUrl())
            hikariDataSource.setUsername(ISeriesConfig.getUserName())
            hikariDataSource.setPassword(ISeriesConfig.getPassword())
            hikariDataSource.setConnectionTestQuery("select 1 from sysibm.sysdummy1")

        }

        return hikariDataSource.getConnection()
    }

}