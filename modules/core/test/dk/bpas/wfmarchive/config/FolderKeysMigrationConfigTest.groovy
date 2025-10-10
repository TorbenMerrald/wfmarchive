package dk.bpas.wfmarchive.config

import com.haulmont.cuba.core.global.Configuration
import dk.bpas.wfmarchive.WfmarchiveTestContainer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

import static org.junit.jupiter.api.Assertions.*

/**
 * Tests for FolderKeysMigrationConfig configuration interface.
 * Validates configuration property loading, enum conversions, and default values.
 */
class FolderKeysMigrationConfigTest {

    @RegisterExtension
    public static WfmarchiveTestContainer cont = WfmarchiveTestContainer.Common.INSTANCE

    private FolderKeysMigrationConfig config

    @BeforeEach
    void setUp() {
        config = cont.getBean(Configuration.class).getConfig(FolderKeysMigrationConfig.class)
    }

    @Test
    void testDefaultValues() {
        // Test that default values match specification
        assertFalse(config.getEnabled(), "Migration should be disabled by default")
        assertEquals(ReadSource.SQL, config.getReadSource(), "Default read source should be SQL")
        assertEquals(WriteMode.SQL_ONLY, config.getWriteMode(), "Default write mode should be SQL_ONLY")
        assertEquals(10000, config.getBatchSize(), "Default batch size should be 10000")
        assertEquals(22, config.getStartHour(), "Default start hour should be 22 (10 PM)")
        assertEquals(6, config.getEndHour(), "Default end hour should be 6 (6 AM)")
        assertTrue(config.getPauseOnError(), "Default pause on error should be true")
        assertFalse(config.getVerifyAfterBatch(), "Default verify after batch should be false")
    }

    @Test
    void testReadSourceSwitching() {
        // Test switching between SQL and MongoDB read sources
        config.setReadSource(ReadSource.SQL)
        assertEquals(ReadSource.SQL, config.getReadSource(), "Read source should be SQL")

        config.setReadSource(ReadSource.MONGODB)
        assertEquals(ReadSource.MONGODB, config.getReadSource(), "Read source should be MONGODB")

        // Switch back
        config.setReadSource(ReadSource.SQL)
        assertEquals(ReadSource.SQL, config.getReadSource(), "Read source should be SQL again")
    }

    @Test
    void testWriteModeSwitching() {
        // Test switching between all write modes
        config.setWriteMode(WriteMode.SQL_ONLY)
        assertEquals(WriteMode.SQL_ONLY, config.getWriteMode(), "Write mode should be SQL_ONLY")

        config.setWriteMode(WriteMode.DUAL_WRITE)
        assertEquals(WriteMode.DUAL_WRITE, config.getWriteMode(), "Write mode should be DUAL_WRITE")

        config.setWriteMode(WriteMode.MONGODB_ONLY)
        assertEquals(WriteMode.MONGODB_ONLY, config.getWriteMode(), "Write mode should be MONGODB_ONLY")

        // Switch back to default
        config.setWriteMode(WriteMode.SQL_ONLY)
        assertEquals(WriteMode.SQL_ONLY, config.getWriteMode(), "Write mode should be SQL_ONLY again")
    }

    @Test
    void testEnabledToggle() {
        // Test enabling and disabling migration
        config.setEnabled(true)
        assertTrue(config.getEnabled(), "Migration should be enabled")

        config.setEnabled(false)
        assertFalse(config.getEnabled(), "Migration should be disabled")
    }

    @Test
    void testBatchSizeConfiguration() {
        // Test various batch sizes
        config.setBatchSize(5000)
        assertEquals(5000, config.getBatchSize(), "Batch size should be 5000")

        config.setBatchSize(20000)
        assertEquals(20000, config.getBatchSize(), "Batch size should be 20000")

        config.setBatchSize(1000)
        assertEquals(1000, config.getBatchSize(), "Batch size should be 1000")

        // Reset to default
        config.setBatchSize(10000)
        assertEquals(10000, config.getBatchSize(), "Batch size should be 10000")
    }

    @Test
    void testTimeWindowConfiguration() {
        // Test start hour
        config.setStartHour(20)
        assertEquals(20, config.getStartHour(), "Start hour should be 20")

        config.setStartHour(23)
        assertEquals(23, config.getStartHour(), "Start hour should be 23")

        // Test end hour
        config.setEndHour(7)
        assertEquals(7, config.getEndHour(), "End hour should be 7")

        config.setEndHour(8)
        assertEquals(8, config.getEndHour(), "End hour should be 8")

        // Reset to defaults
        config.setStartHour(22)
        config.setEndHour(6)
        assertEquals(22, config.getStartHour(), "Start hour should be 22")
        assertEquals(6, config.getEndHour(), "End hour should be 6")
    }

    @Test
    void testPauseOnErrorToggle() {
        // Test pause on error setting
        config.setPauseOnError(false)
        assertFalse(config.getPauseOnError(), "Pause on error should be false")

        config.setPauseOnError(true)
        assertTrue(config.getPauseOnError(), "Pause on error should be true")
    }

    @Test
    void testVerifyAfterBatchToggle() {
        // Test verify after batch setting
        config.setVerifyAfterBatch(true)
        assertTrue(config.getVerifyAfterBatch(), "Verify after batch should be true")

        config.setVerifyAfterBatch(false)
        assertFalse(config.getVerifyAfterBatch(), "Verify after batch should be false")
    }

    @Test
    void testReadSourceEnumConversion() {
        // Test ReadSource enum conversion
        assertEquals("SQL", ReadSource.SQL.getId())
        assertEquals("MONGODB", ReadSource.MONGODB.getId())

        assertEquals(ReadSource.SQL, ReadSource.fromId("SQL"))
        assertEquals(ReadSource.MONGODB, ReadSource.fromId("MONGODB"))
        assertNull(ReadSource.fromId("INVALID"))
        assertNull(ReadSource.fromId(null))
    }

    @Test
    void testWriteModeEnumConversion() {
        // Test WriteMode enum conversion
        assertEquals("SQL_ONLY", WriteMode.SQL_ONLY.getId())
        assertEquals("DUAL_WRITE", WriteMode.DUAL_WRITE.getId())
        assertEquals("MONGODB_ONLY", WriteMode.MONGODB_ONLY.getId())

        assertEquals(WriteMode.SQL_ONLY, WriteMode.fromId("SQL_ONLY"))
        assertEquals(WriteMode.DUAL_WRITE, WriteMode.fromId("DUAL_WRITE"))
        assertEquals(WriteMode.MONGODB_ONLY, WriteMode.fromId("MONGODB_ONLY"))
        assertNull(WriteMode.fromId("INVALID"))
        assertNull(WriteMode.fromId(null))
    }

    @Test
    void testMigrationPhaseTransitions() {
        // Test typical migration phase transitions

        // Phase 1: Preparation - SQL only (default)
        config.setEnabled(false)
        config.setReadSource(ReadSource.SQL)
        config.setWriteMode(WriteMode.SQL_ONLY)
        assertFalse(config.getEnabled())
        assertEquals(ReadSource.SQL, config.getReadSource())
        assertEquals(WriteMode.SQL_ONLY, config.getWriteMode())

        // Phase 2: Data Migration - Dual write, read from SQL
        config.setEnabled(true)
        config.setReadSource(ReadSource.SQL)
        config.setWriteMode(WriteMode.DUAL_WRITE)
        assertTrue(config.getEnabled())
        assertEquals(ReadSource.SQL, config.getReadSource())
        assertEquals(WriteMode.DUAL_WRITE, config.getWriteMode())

        // Phase 3: Read Cutover - Dual write, read from MongoDB
        config.setReadSource(ReadSource.MONGODB)
        config.setWriteMode(WriteMode.DUAL_WRITE)
        assertEquals(ReadSource.MONGODB, config.getReadSource())
        assertEquals(WriteMode.DUAL_WRITE, config.getWriteMode())

        // Phase 4: Write Cutover - MongoDB only
        config.setReadSource(ReadSource.MONGODB)
        config.setWriteMode(WriteMode.MONGODB_ONLY)
        assertEquals(ReadSource.MONGODB, config.getReadSource())
        assertEquals(WriteMode.MONGODB_ONLY, config.getWriteMode())

        // Phase 5: Cleanup - Migration complete, disable
        config.setEnabled(false)
        assertFalse(config.getEnabled())

        // Reset to defaults
        config.setReadSource(ReadSource.SQL)
        config.setWriteMode(WriteMode.SQL_ONLY)
    }

    @Test
    void testRollbackScenario() {
        // Test configuration changes during rollback from MongoDB to SQL

        // Assume we're in Phase 3 (reading from MongoDB, dual write)
        config.setReadSource(ReadSource.MONGODB)
        config.setWriteMode(WriteMode.DUAL_WRITE)

        // Rollback: Switch back to SQL reads
        config.setReadSource(ReadSource.SQL)
        assertEquals(ReadSource.SQL, config.getReadSource())
        // Dual write still active for safety
        assertEquals(WriteMode.DUAL_WRITE, config.getWriteMode())

        // If rollback is permanent, disable dual write
        config.setWriteMode(WriteMode.SQL_ONLY)
        assertEquals(WriteMode.SQL_ONLY, config.getWriteMode())
    }

    @Test
    void testConfigurationChangeEvents() {
        // Test that configuration changes are persisted
        def originalBatchSize = config.getBatchSize()
        def newBatchSize = originalBatchSize + 5000

        config.setBatchSize(newBatchSize)
        assertEquals(newBatchSize, config.getBatchSize(), "Batch size change should be persisted")

        // Test multiple changes
        config.setEnabled(true)
        config.setReadSource(ReadSource.MONGODB)
        config.setPauseOnError(false)

        assertTrue(config.getEnabled())
        assertEquals(ReadSource.MONGODB, config.getReadSource())
        assertFalse(config.getPauseOnError())

        // Reset
        config.setEnabled(false)
        config.setReadSource(ReadSource.SQL)
        config.setPauseOnError(true)
        config.setBatchSize(originalBatchSize)
    }
}
