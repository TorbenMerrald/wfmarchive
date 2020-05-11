create table WFMARCHIVE_FOLDER_TYPE_FIELDS (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    FOLDERTYPE_ID varchar(36) not null,
    TEXT varchar(255) not null,
    FIELDNAME varchar(255) not null,
    SORTORDER integer not null,
    FIELDTYPE varchar(50) not null,
    --
    primary key (ID)
);