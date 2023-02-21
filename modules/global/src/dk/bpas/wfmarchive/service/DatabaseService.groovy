package dk.bpas.wfmarchive.service


import dk.bpas.wfmarchive.entity.Database

public interface DatabaseService {
    String NAME = "wfmarchive_DatabaseService"

    Database getDatabase(UUID database_id)

    Database getDatabase(String tenant, String database)

    Database getFirstDatabase()

    Database getCurrentDatabase()

    def getValidDatabases()

    def isDatabaseValid(String tenant, String database)

    def createDatabaseRoles(String tenant, String database)

}