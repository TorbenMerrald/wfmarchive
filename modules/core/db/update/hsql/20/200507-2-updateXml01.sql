alter table WFMARCHIVE_XML add constraint FK_WFMARCHIVE_XML_ON_FILE foreign key (FILE_ID) references SYS_FILE(ID);
create index IDX_WFMARCHIVE_XML_ON_FILE on WFMARCHIVE_XML (FILE_ID);
