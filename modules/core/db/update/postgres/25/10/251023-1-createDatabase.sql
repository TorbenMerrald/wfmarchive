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
);