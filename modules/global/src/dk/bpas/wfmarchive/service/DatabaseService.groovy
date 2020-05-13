package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.Database;

public interface DatabaseService {
    String NAME = "wfmarchive_DatabaseService"

    Database getDatabase(UUID database_id)
    Database getFirstDatabase()
    Database getCurrentDatabase()

}