package dk.bpas.wfmarchive.core;

import com.haulmont.cuba.core.sys.events.AppContextStartedEvent;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import dk.bpas.wfmarchive.config.MongoConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;  // Import for SLF4J
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.inject.Inject;
import java.util.concurrent.atomic.AtomicReference;

@Component(MongoDBClientBean.NAME)
public class MongoDBClientBean {
    public static final String NAME = "wfmarchive_MongoDBClientBean";

    private static final Logger log = LoggerFactory.getLogger(MongoDBClientBean.class);

    @Inject
    private MongoConfig mongoConfig;

    public AtomicReference<MongoClient> mongoClientReference = new AtomicReference<>();
    public AtomicReference<ClientSession> clientSessionReference = new AtomicReference<>();

    public AtomicReference<MongoClient> mongoClientFromReference = new AtomicReference<>();
    public AtomicReference<ClientSession> clientSessionFromReference = new AtomicReference<>();

    public AtomicReference<MongoClient> mongoClientReadOnlyReference = new AtomicReference<>();
    public AtomicReference<ClientSession> clientSessionReadOnlyReference = new AtomicReference<>();

    @EventListener
    public void initMongoDbClient(AppContextStartedEvent event) {
        log.info("Initializing MongoDb client");  // Using log
        refreshMongoDbClient();
    }

    public void refreshMongoDbClient() {
        try {
            initClient(mongoConfig.getMongoUri(), mongoClientReference, clientSessionReference, "primary");
            initClient(mongoConfig.getMongoUri(), mongoClientFromReference, clientSessionFromReference, "from");
            initClient(mongoConfig.getMongoReadOnlyUri(), mongoClientReadOnlyReference, clientSessionReadOnlyReference, "readonly");
        } catch (RuntimeException e) {
            log.error("Error refreshing MongoDB clients", e);  // Using log
        }
    }

    private void initClient(String uri, AtomicReference<MongoClient> clientRef, AtomicReference<ClientSession> sessionRef, String clientType) {
        log.info("Refreshing MongoDb {} client with endpoint URL {}", clientType, uri);  // Using log
        MongoClient client = MongoClients.create(uri);
        clientRef.set(client);
        sessionRef.set(client.startSession());
        log.info("MongoDb {} client created successfully", clientType);  // Using log
    }
}
