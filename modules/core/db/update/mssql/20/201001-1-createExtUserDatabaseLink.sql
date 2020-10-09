create table WFMARCHIVE_EXT_USER_DATABASE_LINK (
    EXT_USER_ID uniqueidentifier,
    DATABASE_ID uniqueidentifier,
    primary key (EXT_USER_ID, DATABASE_ID)
);
