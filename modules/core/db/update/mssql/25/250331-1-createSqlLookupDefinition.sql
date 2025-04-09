create table WFMARCHIVE_SQL_LOOKUP_DEFINITION (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    SQL_QUERY varchar(255) not null,
    DISPLAY_COLUMN varchar(255) not null,
    RETURN_COLUMN varchar(255) not null,
    COLUMN_HEADER varchar(255),
    --
    primary key nonclustered (ID)
);