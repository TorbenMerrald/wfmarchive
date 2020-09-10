alter table WFMARCHIVE_FOLDERTYPE add SORT varchar(50) ^
update WFMARCHIVE_FOLDERTYPE set SORT = 'D' where SORT is null ;
alter table WFMARCHIVE_FOLDERTYPE alter column SORT varchar(50) not null ;
