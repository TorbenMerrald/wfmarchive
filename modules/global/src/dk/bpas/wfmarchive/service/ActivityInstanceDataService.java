package dk.bpas.wfmarchive.service;

import dk.bpas.wfmarchive.entity.ActivityInstanceData;

import java.util.List;

public interface ActivityInstanceDataService {
    String NAME = "wfmarchive_ActivityInstanceDataService";

    List<ActivityInstanceData> getActivityInstances();
}