-- begin WFMARCHIVE_FOLDER_KEYS
create table WFMARCHIVE_FOLDER_KEYS (
    ID uuid,
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    VERSION integer not null,
    --
    TENANT_ID varchar(255),
    FOLDERTYPE_ID uuid not null,
    ORGANIZATION_ID uuid,
    KEY_ varchar(255) not null,
    DESCRIPTION varchar(255),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_FOLDER_KEYS
-- begin WFMARCHIVE_DOCUMENTS_FOR_DELETION
create table WFMARCHIVE_DOCUMENTS_FOR_DELETION (
    ID uuid,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    VERSION integer not null,
    --
    TENANT_ID varchar(255),
    DATABASE_ID uuid,
    DOCUMENT_ID varchar(255) not null,
    SORT_DATE date not null,
    DOCUMENT_TYPE varchar(255) not null,
    META_DATA text,
    DELETION_TYPE integer not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DOCUMENTS_FOR_DELETION
-- begin WFMARCHIVE_MIGRATION_STATUS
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
)^
-- end WFMARCHIVE_MIGRATION_STATUS
-- begin WFMARCHIVE_WORKFLOWS
create table WFMARCHIVE_WORKFLOWS (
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
    DATABASE_ID uuid not null,
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_WORKFLOWS
-- begin WFMARCHIVE_FOLDER_TYPE_FIELDS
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
)^
-- end WFMARCHIVE_FOLDER_TYPE_FIELDS
-- begin WFMARCHIVE_MAPPING_FIELDS
create table WFMARCHIVE_MAPPING_FIELDS (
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
    MAPPING_ID uuid not null,
    FIXED varchar(255),
    XMLTAG_ID uuid,
    DOCUMENTFIELD_ID uuid not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_MAPPING_FIELDS
-- begin WFMARCHIVE_DATABASE
create table WFMARCHIVE_DATABASE (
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
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    ISERIES_LIBRARY varchar(255),
    ISERIES_TENANT_LIBRARY varchar(255),
    ISERIES_IS_CONVERT_ALL_TIF_TO_PDF boolean,
    ISERIES_DOCUMENT_WORKFLOW_VALIDTYPES varchar(255),
    ISERIES_PREPROCESS varchar(255),
    ISERIES_WFM_WORKFLOW varchar(255),
    IS_RUN_MIGRATION_AGENTS boolean,
    IS_RUN_INTEGRATION_AGENTS boolean,
    IS_RUN_FOLDER_AGENTS boolean,
    IS_S3ENABLED boolean,
    IS_USE_SHARED_EMAIL boolean,
    SHARED_EMAIL_ADDRESS varchar(255),
    IS_KEYCLOAK_ENABLED boolean,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DATABASE
-- begin WFMARCHIVE_REST_FIELDS
create table WFMARCHIVE_REST_FIELDS (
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
    FIELD varchar(255) not null,
    TESTVALUE varchar(255),
    REST_ID uuid not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_REST_FIELDS
-- begin WFMARCHIVE_DOCUMENT_FIELDS
create table WFMARCHIVE_DOCUMENT_FIELDS (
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
    DOCUMENTTYPE_ID uuid not null,
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    FIELDTYPE varchar(50) not null,
    REQUIRED boolean,
    MANUAL boolean,
    MANUALSORT integer,
    ISARRAY boolean,
    FIELDVALIDATIONSCRIPT_ID uuid,
    SQL_LOOKUP_DEFINITION_ID uuid,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DOCUMENT_FIELDS
-- begin WFMARCHIVE_MAPPING
create table WFMARCHIVE_MAPPING (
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
    DATABASE_ID uuid not null,
    NAME varchar(255) not null,
    XML_ID uuid not null,
    DOCUMENTTYPE_ID uuid not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_MAPPING
-- begin WFMARCHIVE_DATABASE_ACCESS_ROLE
create table WFMARCHIVE_DATABASE_ACCESS_ROLE (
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
    DATABASE_ID uuid not null,
    ROLE_ID uuid not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DATABASE_ACCESS_ROLE
-- begin WFMARCHIVE_REST
create table WFMARCHIVE_REST (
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
    NAME varchar(255) not null,
    DATABASE_ID uuid not null,
    DESCRIPTION varchar(255),
    DECIMAL_FORMAT varchar(50) not null,
    DATE_FORMAT varchar(50) not null,
    ARRAY_FORMAT varchar(50),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_REST
-- begin WFMARCHIVE_SQL_LOOKUP_COLUMN_FIELDS
create table WFMARCHIVE_SQL_LOOKUP_COLUMN_FIELDS (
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
    SQLLOOKUPDEFINITION_ID uuid not null,
    NAME varchar(255) not null,
    FIELDTYPE varchar(50) not null,
    CAPTION varchar(255) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_SQL_LOOKUP_COLUMN_FIELDS
-- begin WFMARCHIVE_DELETION_LOG
create table WFMARCHIVE_DELETION_LOG (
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
    DATABASE_ID uuid not null,
    DELETION_METHOD varchar(50),
    DOCUMENT_TYPE_ID uuid not null,
    MONTH_ integer,
    DELETE_BEFORE date,
    ACTION_ varchar(255),
    COUNT_ integer,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DELETION_LOG
-- begin WFMARCHIVE_ARCHIVING_EVENTS
create table WFMARCHIVE_ARCHIVING_EVENTS (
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
    DOCUMENTTYPE_ID uuid not null,
    FOLDERTYPE_ID uuid not null,
    KEYFIELD_ID uuid,
    ISARRAY boolean,
    DESCFIELD_ID uuid,
    ORGFIELD_ID uuid,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_ARCHIVING_EVENTS
-- begin WFMARCHIVE_ORGANIZATION
create table WFMARCHIVE_ORGANIZATION (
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
    DATABASE_ID uuid not null,
    NAME varchar(255) not null,
    EXTERNALKEY varchar(255) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_ORGANIZATION
-- begin WFMARCHIVE_DOCUMENT_TYPE_ACCESS_ROLE
create table WFMARCHIVE_DOCUMENT_TYPE_ACCESS_ROLE (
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
    DOCUMENTTYPE_ID uuid not null,
    ROLE_ID uuid not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DOCUMENT_TYPE_ACCESS_ROLE
-- begin WFMARCHIVE_FIELD_VALIDATION_SCRIPT
create table WFMARCHIVE_FIELD_VALIDATION_SCRIPT (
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
    DATABASE_ID uuid not null,
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    SCRIPT text,
    PREFILL_SCRIPT text,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_FIELD_VALIDATION_SCRIPT
-- begin WFMARCHIVE_XML
create table WFMARCHIVE_XML (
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
    DATABASE_ID uuid not null,
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    FILE_ID uuid,
    DECIMAL_FORMAT varchar(50) not null,
    DATE_FORMAT varchar(50) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_XML
-- begin WFMARCHIVE_XML_TAGS
create table WFMARCHIVE_XML_TAGS (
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
    XML_ID uuid not null,
    TESTVALUE text,
    TAG varchar(255) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_XML_TAGS
-- begin WFMARCHIVE_REST_MAPPING_FIELDS
create table WFMARCHIVE_REST_MAPPING_FIELDS (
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
    RESTMAPPING_ID uuid not null,
    FIXED varchar(255),
    RESTFIELDS_ID uuid,
    DOCUMENTFIELD_ID uuid not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_REST_MAPPING_FIELDS
-- begin WFMARCHIVE_SQL_LOOKUP_DEFINITION
create table WFMARCHIVE_SQL_LOOKUP_DEFINITION (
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
    NAME varchar(255) not null,
    DATABASE_ID uuid not null,
    DESCRIPTION varchar(255),
    SQL_QUERY varchar(255) not null,
    RETURN_COLUMN varchar(255) not null,
    COLUMN_HEADER varchar(255),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_SQL_LOOKUP_DEFINITION
-- begin WFMARCHIVE_REST_MAPPING
create table WFMARCHIVE_REST_MAPPING (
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
    NAME varchar(255) not null,
    DATABASE_ID uuid not null,
    REST_ID uuid not null,
    DOCUMENTTYPE_ID uuid not null,
    DESCRIPTION varchar(255),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_REST_MAPPING
-- begin WFMARCHIVE_DOCUMENT_TYPE
create table WFMARCHIVE_DOCUMENT_TYPE (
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
    NAME varchar(255) not null,
    POSTPROCESSING varchar(255),
    DATABASE_ID uuid not null,
    DESCRIPTION varchar(255),
    DEMOFILE_ID uuid,
    ENABLED boolean,
    SECURED boolean,
    MANUAL boolean,
    DELETEOLDDOCS boolean,
    DELETEAFTERMONTHS integer,
    DELETEMETHOD varchar(50),
    --
    primary key (ID)
)^
-- end WFMARCHIVE_DOCUMENT_TYPE
-- begin WFMARCHIVE_USER_DATABASE
create table WFMARCHIVE_USER_DATABASE (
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
    USER_ID uuid not null,
    DATABASE_ID uuid not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_USER_DATABASE
-- begin WFMARCHIVE_FOLDERTYPE
create table WFMARCHIVE_FOLDERTYPE (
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
    DATABASE_ID uuid not null,
    DISPLAYINFOLDER boolean,
    NAME varchar(255) not null,
    SORT varchar(50) not null,
    CAPTIONKEY varchar(255),
    CAPTIONDESCRIPTION varchar(255),
    DESCRIPTION varchar(255),
    URLSEARCH text,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_FOLDERTYPE
-- begin WFMARCHIVE_FOLDER_POLLING
create table WFMARCHIVE_FOLDER_POLLING (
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
    DATABASE_ID uuid not null,
    NAME varchar(255),
    MAPPING_ID uuid not null,
    ENABLED boolean not null,
    FROM_FOLDER varchar(255) not null,
    --
    primary key (ID)
)^
-- end WFMARCHIVE_FOLDER_POLLING
-- begin WFMARCHIVE_EXT_USER_DATABASE_LINK
create table WFMARCHIVE_EXT_USER_DATABASE_LINK (
    EXT_USER_ID uuid,
    DATABASE_ID uuid,
    primary key (EXT_USER_ID, DATABASE_ID)
)^
-- end WFMARCHIVE_EXT_USER_DATABASE_LINK
-- begin SEC_USER
alter table SEC_USER add column KEYCLOAK_HASH integer ^
alter table SEC_USER add column KEYCLOAK_ID varchar(255) ^
-- end SEC_USER
