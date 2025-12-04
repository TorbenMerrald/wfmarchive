create table WFMARCHIVE_EXT_USER_DATABASE_LINK (
    EXT_USER_ID uuid,
    DATABASE_ID uuid,
    primary key (EXT_USER_ID, DATABASE_ID)
);
