create table WFMARCHIVE_FOLDER_POLLING (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    DATABASE_ID uniqueidentifier not null,
    NAME varchar(255),
    MAPPING_ID uniqueidentifier not null,
    ENABLED tinyint not null,
    FROM_FOLDER varchar(255) not null,
    --
    primary key nonclustered (ID)
);