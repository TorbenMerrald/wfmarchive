update ACT_HI_ACTINST
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_HI_PROCINST
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_HI_TASKINST
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_HI_TSK_LOG
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_RE_DEPLOYMENT
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_RE_MODEL
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_RE_PROCDEF
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_RU_ACTINST
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_RU_DEADLETTER_JOB
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_RU_EXECUTION
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update ACT_RU_TIMER_JOB
set TENANT_ID_ = 'default'
where TENANT_ID_ is null;
update BPROC_CONTENT_STORAGE
set SYS_TENANT_ID = 'default'
where SYS_TENANT_ID is null;