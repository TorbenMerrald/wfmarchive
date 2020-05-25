-- begin WFMARCHIVE_FOLDER_TYPE_FIELDS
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
    TEXT varchar(255) not null,
    FIELDNAME varchar(255) not null,
    COLUMNORDER integer not null,
    SORTORDER integer,
    FIELDTYPE varchar(50) not null,
    FOLDERTYPE_ID varchar(36),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_FOLDER_TYPE_FIELDS
-- begin WFMARCHIVE_FOLDERTYPE
create table WFMARCHIVE_FOLDERTYPE (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DATABASE_ID varchar(36) not null,
    NAME varchar(255) not null,
    SORTTYPE varchar(50) not null,
    DESCRIPTION varchar(255),
    URLSEARCH longvarchar,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_FOLDERTYPE
-- begin WFMARCHIVE_FOLDER_POLLING
create table WFMARCHIVE_FOLDER_POLLING (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DATABASE_ID varchar(36) not null,
    NAME varchar(255),
    MAPPING_ID varchar(36) not null,
    ENABLED boolean not null,
    FROM_FOLDER varchar(255) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_FOLDER_POLLING
-- begin WFMARCHIVE_DOCUMENT_FIELDS
create table WFMARCHIVE_DOCUMENT_FIELDS (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DOCUMENTTYPE_ID varchar(36) not null,
    NAME varchar(255) not null,
    FIELDTYPE varchar(50) not null,
    REQUIRED boolean,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DOCUMENT_FIELDS
-- begin WFMARCHIVE_DOCUMENT_TYPE
create table WFMARCHIVE_DOCUMENT_TYPE (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    NAME varchar(255) not null,
    DATABASE_ID varchar(36) not null,
    DESCRIPTION varchar(255),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DOCUMENT_TYPE
-- begin WFMARCHIVE_XML
create table WFMARCHIVE_XML (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DATABASE_ID varchar(36) not null,
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    FILE_ID varchar(36),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_XML
-- begin WFMARCHIVE_XML_TAGS
create table WFMARCHIVE_XML_TAGS (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    XML_ID varchar(36) not null,
    TESTVALUE longvarchar,
    TAG varchar(255) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_XML_TAGS

-- begin WFMARCHIVE_MAPPING_FIELDS
create table WFMARCHIVE_MAPPING_FIELDS (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    MAPPING_ID varchar(36) not null,
    FIXED varchar(255),
    XMLTAG_ID varchar(36),
    DOCUMENTFIELD_ID varchar(36) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_MAPPING_FIELDS
-- begin WFMARCHIVE_MAPPING
create table WFMARCHIVE_MAPPING (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DATABASE_ID varchar(36) not null,
    NAME varchar(255) not null,
    XML_ID varchar(36) not null,
    DOCUMENTTYPE_ID varchar(36) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_MAPPING

-- begin WFMARCHIVE_ARCHIVING_EVENTS
create table WFMARCHIVE_ARCHIVING_EVENTS (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DOCUMENTTYPE_ID varchar(36) not null,
    FOLDERTYPE_ID varchar(36) not null,
    KEYFIELD_ID varchar(36) not null,
    DESCFIELD_ID varchar(36) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_ARCHIVING_EVENTS
-- begin WFMARCHIVE_DATABASE
create table WFMARCHIVE_DATABASE (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DATABASE
-- begin WFMARCHIVE_PROCESS_STEPS
create table WFMARCHIVE_PROCESS_STEPS (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    PROCESS_ID varchar(36) not null,
    ORDER_ integer not null,
    NAME varchar(255) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_PROCESS_STEPS
-- begin WFMARCHIVE_PROCESS_INSTANCE
create table WFMARCHIVE_PROCESS_INSTANCE (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DATABASE_ID varchar(36) not null,
    OBJECTID varchar(255) not null,
    PROCESS_ID varchar(36),
    PROCESSSTEP_ID varchar(36),
    LASTCALL longvarchar,
    LASTRESULT longvarchar,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_PROCESS_INSTANCE
-- begin WFMARCHIVE_PROCESS
create table WFMARCHIVE_PROCESS (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DATABASE_ID varchar(36) not null,
    NAME varchar(255) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_PROCESS
-- begin WFMARCHIVE_FOLDER_KEYS
create table WFMARCHIVE_FOLDER_KEYS (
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
    KEY_ varchar(255) not null,
    DESCRIPTION varchar(255),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_FOLDER_KEYS
