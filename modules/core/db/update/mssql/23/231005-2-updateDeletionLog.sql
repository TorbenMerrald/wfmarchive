-- alter table WFMARCHIVE_DELETION_LOG add DATABASE_ID uniqueidentifier ^
-- update WFMARCHIVE_DELETION_LOG set DATABASE_ID = <default_value> ;
-- alter table WFMARCHIVE_DELETION_LOG alter column DATABASE_ID uniqueidentifier not null ;
alter table WFMARCHIVE_DELETION_LOG add DATABASE_ID uniqueidentifier not null ;
