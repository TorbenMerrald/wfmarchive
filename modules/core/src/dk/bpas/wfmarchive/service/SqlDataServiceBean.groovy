package dk.bpas.wfmarchive.service

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import dk.bpas.wfmarchive.config.ISeriesConfig
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.sql.Connection
import java.sql.SQLException;

@Service(SqlDataService.NAME)
public class SqlDataServiceBean implements SqlDataService {

    private static HikariConfig config = new HikariConfig()
    private static HikariDataSource ds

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

}