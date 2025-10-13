-- begin WFMARCHIVE_FOLDER_TYPE_FIELDS
create table WFMARCHIVE_FOLDER_TYPE_FIELDS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    TEXT varchar(255) not null,
    FIELDNAME varchar(255) not null,
    COLUMNORDER integer not null,
    FIELDTYPE varchar(50) not null,
    FOLDERTYPE_ID uniqueidentifier,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_FOLDER_TYPE_FIELDS
-- begin WFMARCHIVE_DATABASE
create table WFMARCHIVE_DATABASE (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    ISERIES_LIBRARY varchar(255),
    ISERIES_TENANT_LIBRARY varchar(255),
    ISERIES_IS_CONVERT_ALL_TIF_TO_PDF tinyint,
    ISERIES_DOCUMENT_WORKFLOW_VALIDTYPES varchar(255),
    ISERIES_PREPROCESS varchar(255),
    ISERIES_WFM_WORKFLOW varchar(255),
    IS_RUN_MIGRATION_AGENTS tinyint,
    IS_RUN_INTEGRATION_AGENTS tinyint,
    IS_RUN_FOLDER_AGENTS tinyint,
    IS_S3ENABLED tinyint,
    IS_USE_SHARED_EMAIL tinyint,
    SHARED_EMAIL_ADDRESS varchar(255),
    IS_KEYCLOAK_ENABLED tinyint,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_DATABASE
-- begin WFMARCHIVE_MAPPING_FIELDS
create table WFMARCHIVE_MAPPING_FIELDS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    MAPPING_ID uniqueidentifier not null,
    FIXED varchar(255),
    XMLTAG_ID uniqueidentifier,
    DOCUMENTFIELD_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_MAPPING_FIELDS
-- begin WFMARCHIVE_DOCUMENT_FIELDS
create table WFMARCHIVE_DOCUMENT_FIELDS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DOCUMENTTYPE_ID uniqueidentifier not null,
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    FIELDTYPE varchar(50) not null,
    REQUIRED tinyint,
    MANUAL tinyint,
    MANUALSORT integer,
    ISARRAY tinyint,
    FIELDVALIDATIONSCRIPT_ID uniqueidentifier,
    SQL_LOOKUP_DEFINITION_ID uniqueidentifier,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_DOCUMENT_FIELDS
-- begin WFMARCHIVE_MAPPING
create table WFMARCHIVE_MAPPING (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uniqueidentifier not null,
    NAME varchar(255) not null,
    XML_ID uniqueidentifier not null,
    DOCUMENTTYPE_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_MAPPING
-- begin WFMARCHIVE_ARCHIVING_EVENTS
create table WFMARCHIVE_ARCHIVING_EVENTS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DOCUMENTTYPE_ID uniqueidentifier not null,
    FOLDERTYPE_ID uniqueidentifier not null,
    KEYFIELD_ID uniqueidentifier,
    ISARRAY tinyint,
    DESCFIELD_ID uniqueidentifier,
    ORGFIELD_ID uniqueidentifier,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_ARCHIVING_EVENTS
-- begin WFMARCHIVE_XML
create table WFMARCHIVE_XML (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uniqueidentifier not null,
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    FILE_ID uniqueidentifier,
    DECIMAL_FORMAT varchar(50) not null,
    DATE_FORMAT varchar(50) not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_XML
-- begin WFMARCHIVE_XML_TAGS
create table WFMARCHIVE_XML_TAGS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    XML_ID uniqueidentifier not null,
    TESTVALUE varchar(max),
    TAG varchar(255) not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_XML_TAGS
-- begin WFMARCHIVE_FOLDER_KEYS
create table WFMARCHIVE_FOLDER_KEYS (
    ID uniqueidentifier,
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    VERSION integer not null,
    --
    TENANT_ID varchar(255),
    FOLDERTYPE_ID uniqueidentifier not null,
    ORGANIZATION_ID uniqueidentifier,
    KEY_ varchar(255) not null,
    DESCRIPTION varchar(255),
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_FOLDER_KEYS
-- begin WFMARCHIVE_DOCUMENT_TYPE
create table WFMARCHIVE_DOCUMENT_TYPE (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    NAME varchar(255) not null,
    POSTPROCESSING varchar(255),
    DATABASE_ID uniqueidentifier not null,
    DESCRIPTION varchar(255),
    DEMOFILE_ID uniqueidentifier,
    ENABLED tinyint,
    MANUAL tinyint,
    DELETEOLDDOCS tinyint,
    DELETEAFTERMONTHS integer,
    DELETEMETHOD varchar(50),
    SECURED tinyint,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_DOCUMENT_TYPE
-- begin WFMARCHIVE_FOLDERTYPE
create table WFMARCHIVE_FOLDERTYPE (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uniqueidentifier not null,
    DISPLAYINFOLDER tinyint,
    NAME varchar(255) not null,
    SORT varchar(50) not null,
    CAPTIONKEY varchar(255),
    CAPTIONDESCRIPTION varchar(255),
    DESCRIPTION varchar(255),
    URLSEARCH varchar(max),
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_FOLDERTYPE
-- begin WFMARCHIVE_FOLDER_POLLING
create table WFMARCHIVE_FOLDER_POLLING (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uniqueidentifier not null,
    NAME varchar(255),
    MAPPING_ID uniqueidentifier not null,
    ENABLED tinyint not null,
    FROM_FOLDER varchar(255) not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_FOLDER_POLLING
-- begin WFMARCHIVE_ORGANIZATION
create table WFMARCHIVE_ORGANIZATION (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uniqueidentifier not null,
    NAME varchar(255) not null,
    EXTERNALKEY varchar(255) not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_ORGANIZATION
-- begin WFMARCHIVE_WORKFLOWS
create table WFMARCHIVE_WORKFLOWS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uniqueidentifier not null,
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_WORKFLOWS
-- begin WFMARCHIVE_USER_DATABASE
create table WFMARCHIVE_USER_DATABASE (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    USER_ID uniqueidentifier not null,
    DATABASE_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_USER_DATABASE
-- begin WFMARCHIVE_EXT_USER_DATABASE_LINK
create table WFMARCHIVE_EXT_USER_DATABASE_LINK (
    EXT_USER_ID uniqueidentifier,
    DATABASE_ID uniqueidentifier,
    primary key (EXT_USER_ID, DATABASE_ID)
)^
-- end WFMARCHIVE_EXT_USER_DATABASE_LINK
-- begin WFMARCHIVE_DATABASE_ACCESS_ROLE
create table WFMARCHIVE_DATABASE_ACCESS_ROLE (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uniqueidentifier not null,
    ROLE_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_DATABASE_ACCESS_ROLE
-- begin WFMARCHIVE_REST
create table WFMARCHIVE_REST (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    NAME varchar(255) not null,
    DATABASE_ID uniqueidentifier not null,
    DESCRIPTION varchar(255),
    DECIMAL_FORMAT varchar(50) not null,
    DATE_FORMAT varchar(50) not null,
    ARRAY_FORMAT varchar(50),
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_REST
-- begin WFMARCHIVE_REST_FIELDS
create table WFMARCHIVE_REST_FIELDS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    FIELD varchar(255) not null,
    TESTVALUE varchar(255),
    REST_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_REST_FIELDS
-- begin WFMARCHIVE_REST_MAPPING_FIELDS
create table WFMARCHIVE_REST_MAPPING_FIELDS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    RESTMAPPING_ID uniqueidentifier not null,
    FIXED varchar(255),
    RESTFIELDS_ID uniqueidentifier,
    DOCUMENTFIELD_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_REST_MAPPING_FIELDS
-- begin WFMARCHIVE_REST_MAPPING
create table WFMARCHIVE_REST_MAPPING (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    DATABASE_ID uniqueidentifier not null,
    REST_ID uniqueidentifier not null,
    DOCUMENTTYPE_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_REST_MAPPING
-- begin WFMARCHIVE_DELETION_LOG
create table WFMARCHIVE_DELETION_LOG (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uniqueidentifier not null,
    DELETION_METHOD varchar(50),
    DOCUMENT_TYPE_ID uniqueidentifier not null,
    MONTH_ integer,
    DELETE_BEFORE datetime,
    ACTION_ varchar(255),
    COUNT_ integer,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_DELETION_LOG
-- begin WFMARCHIVE_DOCUMENTS_FOR_DELETION
create table WFMARCHIVE_DOCUMENTS_FOR_DELETION (
    ID uniqueidentifier,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    VERSION integer not null,
    --
    TENANT_ID varchar(255),
    DATABASE_ID uniqueidentifier,
    DOCUMENT_ID varchar(255) not null,
    SORT_DATE datetime2 not null,
    DOCUMENT_TYPE varchar(255) not null,
    META_DATA varchar(max),
    DELETION_TYPE integer not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_DOCUMENTS_FOR_DELETION
-- begin WFMARCHIVE_DOCUMENT_TYPE_ACCESS_ROLE
create table WFMARCHIVE_DOCUMENT_TYPE_ACCESS_ROLE (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DOCUMENTTYPE_ID uniqueidentifier not null,
    ROLE_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_DOCUMENT_TYPE_ACCESS_ROLE
-- begin SEC_USER
alter table SEC_USER add KEYCLOAK_HASH integer ^
alter table SEC_USER add KEYCLOAK_ID varchar(255) ^
-- end SEC_USER
-- begin WFMARCHIVE_FIELD_VALIDATION_SCRIPT
create table WFMARCHIVE_FIELD_VALIDATION_SCRIPT (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uniqueidentifier not null,
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    SCRIPT varchar(max),
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_FIELD_VALIDATION_SCRIPT
-- begin WFMARCHIVE_SQL_LOOKUP_DEFINITION
create table WFMARCHIVE_SQL_LOOKUP_DEFINITION (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    NAME varchar(255) not null,
    DATABASE_ID uniqueidentifier not null,
    DESCRIPTION varchar(255),
    SQL_QUERY varchar(255) not null,
    RETURN_COLUMN varchar(255) not null,
    COLUMN_HEADER varchar(255),
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_SQL_LOOKUP_DEFINITION
-- begin WFMARCHIVE_SQL_LOOKUP_COLUMN_FIELDS
create table WFMARCHIVE_SQL_LOOKUP_COLUMN_FIELDS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    SQLLOOKUPDEFINITION_ID uniqueidentifier not null,
    NAME varchar(255) not null,
    FIELDTYPE varchar(50) not null,
    CAPTION varchar(255) not null,
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_SQL_LOOKUP_COLUMN_FIELDS
-- begin WFMARCHIVE_MIGRATION_STATUS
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
    LAST_MIGRATED_TIMESTAMP datetime2,
    START_TIME datetime2,
    END_TIME datetime2,
    STATUS varchar(50) not null,
    ERROR_MESSAGE varchar(max),
    --
    primary key nonclustered (ID)
)^
-- end WFMARCHIVE_MIGRATION_STATUS
