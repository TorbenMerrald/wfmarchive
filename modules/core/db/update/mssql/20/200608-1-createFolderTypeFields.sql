create table WFMARCHIVE_FOLDER_TYPE_FIELDS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    TEXT varchar(255) not null,
    FIELDNAME varchar(255) not null,
    COLUMNORDER integer not null,
    SORTORDER integer,
    FIELDTYPE varchar(50) not null,
    FOLDERTYPE_ID uniqueidentifier,
    --
    primary key nonclustered (ID)
);