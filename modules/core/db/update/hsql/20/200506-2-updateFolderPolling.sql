alter table WFMARCHIVE_FOLDER_POLLING add column POLLINGTYPE varchar(50) ^
update WFMARCHIVE_FOLDER_POLLING set POLLINGTYPE = 'Kofax' where POLLINGTYPE is null ;
alter table WFMARCHIVE_FOLDER_POLLING alter column POLLINGTYPE set not null ;
