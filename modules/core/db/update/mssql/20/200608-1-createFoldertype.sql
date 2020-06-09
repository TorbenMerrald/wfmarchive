create table WFMARCHIVE_FOLDERTYPE (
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
    NAME varchar(255) not null,
    SORTTYPE varchar(50) not null,
    DESCRIPTION varchar(255),
    URLSEARCH varchar(max),
    --
    primary key nonclustered (ID)
);