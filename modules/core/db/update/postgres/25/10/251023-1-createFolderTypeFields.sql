create table WFMARCHIVE_FOLDER_TYPE_FIELDS (
    ID uuid,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    TEXT varchar(255) not null,
    FIELDNAME varchar(255) not null,
    COLUMNORDER integer not null,
    FIELDTYPE varchar(50) not null,
    FOLDERTYPE_ID uuid,
    --
    primary key (ID)
);