-- alter table WFMARCHIVE_FOLDERTYPE add column DATABASE_ID varchar(36) ^
-- update WFMARCHIVE_FOLDERTYPE set DATABASE_ID = <default_value> ;
-- alter table WFMARCHIVE_FOLDERTYPE alter column DATABASE_ID set not null ;
alter table WFMARCHIVE_FOLDERTYPE add column DATABASE_ID varchar(36) not null ;
