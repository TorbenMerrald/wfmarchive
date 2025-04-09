package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.entity.KeyValueEntity

import java.sql.Connection
import java.sql.SQLException;

public interface SqlDataService {
    String NAME = "wfmarchive_SqlDataService"

    Connection getConnection() throws SQLException

    List<KeyValueEntity> getKeyValueEntities(String sqlQuery)

    List<Map<String, Class>> getFieldDetails()

}