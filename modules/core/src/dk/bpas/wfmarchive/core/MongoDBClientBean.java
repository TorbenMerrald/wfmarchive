package dk.bpas.wfmarchive.core;

import org.springframework.stereotype.Component;

@Component(MongoDBClientBean.NAME)
public class MongoDBClientBean {
    public static final String NAME = "wfmarchive_MongoDBClientBean";
}