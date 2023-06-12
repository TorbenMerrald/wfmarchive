package dk.bpas.wfmarchive.core;

import com.haulmont.cuba.core.Persistence;
import com.haulmont.cuba.core.global.AppBeans;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.testsupport.TestContainer;
import dk.bpas.wfmarchive.WfmarchiveTestContainer;
import org.junit.Before;
import org.junit.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static org.junit.jupiter.api.Assertions.assertNotNull;
// See https://doc.cuba-platform.com/manual-7.2/integration_tests_mw.html

public class MyIntegrationTest {

    @RegisterExtension
    public static TestContainer container = WfmarchiveTestContainer.Common.INSTANCE;
    private DataManager dataManager;

    @Before
    public void setUp() throws Exception {
        dataManager = AppBeans.get(DataManager.class);
    }

    @Test
    public void persistenceAPI_canBeRetrieved_fromTheTestContainer() {

        Persistence persistence = container.persistence();

        assertNotNull(persistence);
    }
}