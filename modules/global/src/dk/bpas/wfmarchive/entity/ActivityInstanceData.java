package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.annotations.MetaClass;
import com.haulmont.chile.core.annotations.MetaProperty;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.BaseStringIdEntity;
import com.haulmont.cuba.core.entity.HasUuid;

import javax.persistence.Id;
import java.util.Date;
import java.util.UUID;

@MetaClass(name = "wfmarchive_ActivityInstanceData")
@NamePattern("%s|activityName")
public class ActivityInstanceData extends BaseStringIdEntity implements HasUuid {
    private static final long serialVersionUID = -2043465450533296394L;

    @Id
    @MetaProperty(mandatory = true)
    private String id;

    @MetaProperty
    private String activityId;

    @MetaProperty
    private String activityName;

    @MetaProperty
    private String activityType;

    @MetaProperty
    private String processDefinitionId;

    @MetaProperty
    private String processInstanceId;

    @MetaProperty
    private String executionId;

    @MetaProperty
    private String taskId;

    @MetaProperty
    private String assignee;

    @MetaProperty
    private Date startTime;

    @MetaProperty
    private Date endTime;

    @MetaProperty
    private Long durationInMillis;

    @MetaProperty
    private Integer processversion;

    @MetaProperty
    private Date time;

    @MetaProperty
    private String processDefinitionKey;

    @MetaProperty
    private String processDefinitionName;

    @MetaProperty
    private String businesskey;

    @MetaProperty
    private String archive;

    @MetaProperty
    private String invoicenumber;

    @MetaProperty
    private String vendornumber;

    private UUID uuid;

    public void setProcessversion(Integer processversion) {
        this.processversion = processversion;
    }

    public Integer getProcessversion() {
        return processversion;
    }

    public String getBusinesskey() {
        return businesskey;
    }

    public void setBusinesskey(String businesskey) {
        this.businesskey = businesskey;
    }

    public String getVendornumber() {
        return vendornumber;
    }

    public void setVendornumber(String vendornumber) {
        this.vendornumber = vendornumber;
    }

    public String getInvoicenumber() {
        return invoicenumber;
    }

    public void setInvoicenumber(String invoicenumber) {
        this.invoicenumber = invoicenumber;
    }

    public String getArchive() {
        return archive;
    }

    public void setArchive(String archive) {
        this.archive = archive;
    }

    public String getProcessDefinitionName() {
        return processDefinitionName;
    }

    public void setProcessDefinitionName(String processDefinitionName) {
        this.processDefinitionName = processDefinitionName;
    }

    public String getProcessDefinitionKey() {
        return processDefinitionKey;
    }

    public void setProcessDefinitionKey(String processDefinitionKey) {
        this.processDefinitionKey = processDefinitionKey;
    }

    public void setStartTime(Date startTime) {
        this.startTime = startTime;
    }

    public Date getStartTime() {
        return startTime;
    }

    public void setEndTime(Date endTime) {
        this.endTime = endTime;
    }

    public Date getEndTime() {
        return endTime;
    }

    public void setDurationInMillis(Long durationInMillis) {
        this.durationInMillis = durationInMillis;
    }

    public Long getDurationInMillis() {
        return durationInMillis;
    }

    public Date getTime() {
        return time;
    }

    public void setTime(Date time) {
        this.time = time;
    }

    public String getAssignee() {
        return assignee;
    }

    public void setAssignee(String assignee) {
        this.assignee = assignee;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getExecutionId() {
        return executionId;
    }

    public void setExecutionId(String executionId) {
        this.executionId = executionId;
    }

    public String getProcessInstanceId() {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId) {
        this.processInstanceId = processInstanceId;
    }

    public String getProcessDefinitionId() {
        return processDefinitionId;
    }

    public void setProcessDefinitionId(String processDefinitionId) {
        this.processDefinitionId = processDefinitionId;
    }

    public String getActivityType() {
        return activityType;
    }

    public void setActivityType(String activityType) {
        this.activityType = activityType;
    }

    public String getActivityName() {
        return activityName;
    }

    public void setActivityName(String activityName) {
        this.activityName = activityName;
    }

    public String getActivityId() {
        return activityId;
    }

    public void setActivityId(String activityId) {
        this.activityId = activityId;
    }

    public UUID getUuid() {
        return uuid;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

    @Override
    public void setId(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }
}