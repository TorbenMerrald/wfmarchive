-- alter table WFMARCHIVE_FOLDER_POLLING add column DATABASE_ID varchar(36) ^
-- update WFMARCHIVE_FOLDER_POLLING set DATABASE_ID = <default_value> ;
-- alter table WFMARCHIVE_FOLDER_POLLING alter column DATABASE_ID set not null ;
alter table WFMARCHIVE_FOLDER_POLLING add column DATABASE_ID varchar(36) not null ;
