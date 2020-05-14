-- alter table WFMARCHIVE_MAPPING add column DATABASE_ID varchar(36) ^
-- update WFMARCHIVE_MAPPING set DATABASE_ID = <default_value> ;
-- alter table WFMARCHIVE_MAPPING alter column DATABASE_ID set not null ;
alter table WFMARCHIVE_MAPPING add column DATABASE_ID varchar(36) not null ;
