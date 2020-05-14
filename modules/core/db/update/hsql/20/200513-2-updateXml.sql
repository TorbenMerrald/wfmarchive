-- alter table WFMARCHIVE_XML add column DATABASE_ID varchar(36) ^
-- update WFMARCHIVE_XML set DATABASE_ID = <default_value> ;
-- alter table WFMARCHIVE_XML alter column DATABASE_ID set not null ;
alter table WFMARCHIVE_XML add column DATABASE_ID varchar(36) not null ;
