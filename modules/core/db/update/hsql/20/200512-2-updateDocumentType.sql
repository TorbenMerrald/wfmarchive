-- alter table WFMARCHIVE_DOCUMENT_TYPE add column DATABASE_ID varchar(36) ^
-- update WFMARCHIVE_DOCUMENT_TYPE set DATABASE_ID = <default_value> ;
-- alter table WFMARCHIVE_DOCUMENT_TYPE alter column DATABASE_ID set not null ;
alter table WFMARCHIVE_DOCUMENT_TYPE add column DATABASE_ID varchar(36) not null ;
