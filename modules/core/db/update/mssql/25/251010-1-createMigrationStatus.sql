create table WFMARCHIVE_MIGRATION_STATUS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    DATABASE_NAME varchar(255) not null,
    ENTITY_NAME varchar(100) not null,
    TOTAL_RECORDS bigint,
    MIGRATED_RECORDS bigint,
    FAILED_RECORDS bigint,
    LAST_MIGRATED_ID uniqueidentifier,
    START_TIME datetime2,
    END_TIME datetime2,
    STATUS varchar(50) not null,
    ERROR_MESSAGE varchar(max),
    --
    primary key nonclustered (ID)
);