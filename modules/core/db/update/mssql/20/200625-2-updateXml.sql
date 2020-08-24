alter table WFMARCHIVE_XML add DATE_FORMAT varchar(50) ^
update WFMARCHIVE_XML set DATE_FORMAT = 'yyyyMMdd' where DATE_FORMAT is null ;
alter table WFMARCHIVE_XML alter column DATE_FORMAT varchar(50) not null ;
alter table WFMARCHIVE_XML add DECIMAL_FORMAT varchar(50) ^
update WFMARCHIVE_XML set DECIMAL_FORMAT = ',' where DECIMAL_FORMAT is null ;
alter table WFMARCHIVE_XML alter column DECIMAL_FORMAT varchar(50) not null ;
