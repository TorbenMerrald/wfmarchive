package dk.bpas.wfmarchive.jmx

import dk.bpas.wfmarchive.WfmarchiveTestContainer
import dk.bpas.wfmarchive.config.ReadSource
import dk.bpas.wfmarchive.config.WriteMode
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

import static org.junit.jupiter.api.Assertions.*

/**
 * Tests for FolderKeysMigrationConfigMBean JMX interface.
 * Validates JMX operations, validations, and helper methods.
 */
class FolderKeysMigrationConfigMBeanTest {

    @RegisterExtension
    public static WfmarchiveTestContainer cont = WfmarchiveTestContainer.Common.INSTANCE

    private FolderKeysMigrationConfig jmxBean

    @BeforeEach
    void setUp() {
        jmxBean = cont.getBean(FolderKeysMigrationConfig.class)
        // Reset to defaults before each test
        jmxBean.setEnabled(false)
        jmxBean.setReadSource("SQL")
        jmxBean.setWriteMode("SQL_ONLY")
        jmxBean.setBatchSize(10000)
        jmxBean.setStartHour(22)
        jmxBean.setEndHour(6)
        jmxBean.setPauseOnError(true)
        jmxBean.setVerifyAfterBatch(false)
    }

    @Test
    void testGettersAndSetters() {
        // Test basic getters and setters
        jmxBean.setEnabled(true)
        assertTrue(jmxBean.getEnabled())

        jmxBean.setReadSource("MONGODB")
        assertEquals("MONGODB", jmxBean.getReadSource())

        jmxBean.setWriteMode("DUAL_WRITE")
        assertEquals("DUAL_WRITE", jmxBean.getWriteMode())

        jmxBean.setBatchSize(5000)
        assertEquals(5000, jmxBean.getBatchSize())

        jmxBean.setStartHour(20)
        assertEquals(20, jmxBean.getStartHour())

        jmxBean.setEndHour(7)
        assertEquals(7, jmxBean.getEndHour())

        jmxBean.setPauseOnError(false)
        assertFalse(jmxBean.getPauseOnError())

        jmxBean.setVerifyAfterBatch(true)
        assertTrue(jmxBean.getVerifyAfterBatch())
    }

    @Test
    void testInvalidReadSource() {
        // Test that invalid read source throws exception
        assertThrows(IllegalArgumentException.class) {
            jmxBean.setReadSource("INVALID")
        }

        assertThrows(IllegalArgumentException.class) {
            jmxBean.setReadSource("")
        }
    }

    @Test
    void testInvalidWriteMode() {
        // Test that invalid write mode throws exception
        assertThrows(IllegalArgumentException.class) {
            jmxBean.setWriteMode("INVALID")
        }

        assertThrows(IllegalArgumentException.class) {
            jmxBean.setWriteMode("")
        }
    }

    @Test
    void testInvalidBatchSize() {
        // Test that invalid batch size throws exception
        assertThrows(IllegalArgumentException.class) {
            jmxBean.setBatchSize(0)
        }

        assertThrows(IllegalArgumentException.class) {
            jmxBean.setBatchSize(-100)
        }

        // Large batch size should succeed but log warning
        jmxBean.setBatchSize(150000)
        assertEquals(150000, jmxBean.getBatchSize())
    }

    @Test
    void testInvalidHours() {
        // Test that invalid hours throw exceptions
        assertThrows(IllegalArgumentException.class) {
            jmxBean.setStartHour(-1)
        }

        assertThrows(IllegalArgumentException.class) {
            jmxBean.setStartHour(24)
        }

        assertThrows(IllegalArgumentException.class) {
            jmxBean.setEndHour(-5)
        }

        assertThrows(IllegalArgumentException.class) {
            jmxBean.setEndHour(25)
        }

        // Valid boundary hours should succeed
        jmxBean.setStartHour(0)
        assertEquals(0, jmxBean.getStartHour())

        jmxBean.setStartHour(23)
        assertEquals(23, jmxBean.getStartHour())

        jmxBean.setEndHour(0)
        assertEquals(0, jmxBean.getEndHour())

        jmxBean.setEndHour(23)
        assertEquals(23, jmxBean.getEndHour())
    }

    @Test
    void testGetConfigurationSummary() {
        // Test configuration summary generation
        String summary = jmxBean.getConfigurationSummary()

        assertNotNull(summary)
        assertTrue(summary.contains("FolderKeys Migration Configuration"))
        assertTrue(summary.contains("Enabled:"))
        assertTrue(summary.contains("Read Source:"))
        assertTrue(summary.contains("Write Mode:"))
        assertTrue(summary.contains("Batch Size:"))
        assertTrue(summary.contains("Execution Window:"))
        assertTrue(summary.contains("Pause On Error:"))
        assertTrue(summary.contains("Verify After Batch:"))

        // Verify values in summary
        assertTrue(summary.contains("false")) // Enabled is false by default
        assertTrue(summary.contains("SQL")) // Read source
        assertTrue(summary.contains("SQL_ONLY")) // Write mode
        assertTrue(summary.contains("10000")) // Batch size
        assertTrue(summary.contains("22:00")) // Start hour
        assertTrue(summary.contains("6:00")) // End hour
    }

    @Test
    void testReloadConfiguration() {
        // Test configuration reload
        String result = jmxBean.reloadConfiguration()

        assertNotNull(result)
        assertTrue(result.contains("Configuration reloaded successfully"))
        assertTrue(result.contains("Current settings:"))
    }

    @Test
    void testSwitchToSqlReadMode() {
        // Set to MongoDB first
        jmxBean.setReadSource("MONGODB")
        assertEquals("MONGODB", jmxBean.getReadSource())

        // Switch to SQL
        String result = jmxBean.switchToSqlReadMode()

        assertNotNull(result)
        assertTrue(result.contains("Successfully switched to SQL read mode"))
        assertEquals("SQL", jmxBean.getReadSource())
    }

    @Test
    void testSwitchToMongoDbReadMode() {
        // Start with SQL
        assertEquals("SQL", jmxBean.getReadSource())

        // Switch to MongoDB
        String result = jmxBean.switchToMongoDbReadMode()

        assertNotNull(result)
        assertTrue(result.contains("Successfully switched to MongoDB read mode"))
        assertEquals("MONGODB", jmxBean.getReadSource())
    }

    @Test
    void testEnableDualWrite() {
        // Start with SQL_ONLY
        assertEquals("SQL_ONLY", jmxBean.getWriteMode())

        // Enable dual write
        String result = jmxBean.enableDualWrite()

        assertNotNull(result)
        assertTrue(result.contains("Successfully enabled dual-write mode"))
        assertEquals("DUAL_WRITE", jmxBean.getWriteMode())
    }

    @Test
    void testSwitchToMongoDbOnlyWrite() {
        // Start with SQL_ONLY
        assertEquals("SQL_ONLY", jmxBean.getWriteMode())

        // Switch to MongoDB only
        String result = jmxBean.switchToMongoDbOnlyWrite()

        assertNotNull(result)
        assertTrue(result.contains("Successfully switched to MongoDB-only write mode"))
        assertEquals("MONGODB_ONLY", jmxBean.getWriteMode())
    }

    @Test
    void testHelperMethodsSequence() {
        // Test typical migration sequence using helper methods

        // Phase 2: Enable dual write
        String result1 = jmxBean.enableDualWrite()
        assertTrue(result1.contains("Successfully"))
        assertEquals("DUAL_WRITE", jmxBean.getWriteMode())

        // Phase 3: Switch to MongoDB reads
        String result2 = jmxBean.switchToMongoDbReadMode()
        assertTrue(result2.contains("Successfully"))
        assertEquals("MONGODB", jmxBean.getReadSource())
        assertEquals("DUAL_WRITE", jmxBean.getWriteMode())

        // Phase 4: Switch to MongoDB-only writes
        String result3 = jmxBean.switchToMongoDbOnlyWrite()
        assertTrue(result3.contains("Successfully"))
        assertEquals("MONGODB", jmxBean.getReadSource())
        assertEquals("MONGODB_ONLY", jmxBean.getWriteMode())
    }

    @Test
    void testRollbackSequence() {
        // Set up post-cutover state
        jmxBean.setReadSource("MONGODB")
        jmxBean.setWriteMode("DUAL_WRITE")

        // Rollback to SQL
        String result = jmxBean.switchToSqlReadMode()
        assertTrue(result.contains("Successfully"))
        assertEquals("SQL", jmxBean.getReadSource())
        // Dual write remains active during rollback
        assertEquals("DUAL_WRITE", jmxBean.getWriteMode())
    }

    @Test
    void testMultipleConfigurationChanges() {
        // Test multiple rapid configuration changes
        jmxBean.setEnabled(true)
        jmxBean.setBatchSize(5000)
        jmxBean.setStartHour(20)
        jmxBean.setEndHour(8)
        jmxBean.enableDualWrite()

        // Verify all changes persisted
        assertTrue(jmxBean.getEnabled())
        assertEquals(5000, jmxBean.getBatchSize())
        assertEquals(20, jmxBean.getStartHour())
        assertEquals(8, jmxBean.getEndHour())
        assertEquals("DUAL_WRITE", jmxBean.getWriteMode())

        // Verify in summary
        String summary = jmxBean.getConfigurationSummary()
        assertTrue(summary.contains("true")) // Enabled
        assertTrue(summary.contains("5000")) // Batch size
        assertTrue(summary.contains("20:00")) // Start hour
        assertTrue(summary.contains("8:00")) // End hour
        assertTrue(summary.contains("DUAL_WRITE")) // Write mode
    }
}
