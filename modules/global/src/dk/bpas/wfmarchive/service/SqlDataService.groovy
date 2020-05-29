package dk.bpas.wfmarchive.service

import java.sql.Connection
import java.sql.SQLException;

public interface SqlDataService {
    String NAME = "wfmarchive_SqlDataService"
    Connection getConnection() throws SQLException
}