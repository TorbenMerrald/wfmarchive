create table WFMARCHIVE_MIGRATION_STATUS (
    ID uuid,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DATABASE_NAME varchar(255) not null,
    ENTITY_NAME varchar(100) not null,
    TOTAL_RECORDS bigint,
    MIGRATED_RECORDS bigint,
    FAILED_RECORDS bigint,
    LAST_MIGRATED_TIMESTAMP timestamp,
    LAST_MIGRATED_ID varchar(36),
    START_TIME timestamp,
    END_TIME timestamp,
    STATUS varchar(50) not null,
    ERROR_MESSAGE text,
    --
    primary key (ID)
);