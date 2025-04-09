-- alter table WFMARCHIVE_SQL_LOOKUP_DEFINITION add DATABASE_ID uniqueidentifier ^
-- update WFMARCHIVE_SQL_LOOKUP_DEFINITION set DATABASE_ID = <default_value> ;
-- alter table WFMARCHIVE_SQL_LOOKUP_DEFINITION alter column DATABASE_ID uniqueidentifier not null ;
alter table WFMARCHIVE_SQL_LOOKUP_DEFINITION add DATABASE_ID uniqueidentifier not null ;
alter table WFMARCHIVE_SQL_LOOKUP_DEFINITION add TENANT_ID varchar(255) ;
