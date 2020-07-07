create table WFMARCHIVE_ACTIVITY_INSTANCE_DATA (
    ID varchar,
    --
    ACTIVITYID varchar(max),
    ACTIVITYNAME varchar(max),
    ACTIVITYTYPE varchar(max),
    PROCESSDEFINITIONID varchar(max),
    PROCESSINSTANCEID varchar(max),
    EXECUTIONID varchar(max),
    TASKID varchar(max),
    ASSIGNEE varchar(max),
    STARTTIME datetime2,
    ENDTIME datetime2,
    DURATIONINMILLIS bigint,
    TIME_ datetime2,
    PROCESSDEFINITIONKEY varchar(max),
    PROCESSDEFINITIONNAME varchar(max),
    --
    primary key (ID)
);