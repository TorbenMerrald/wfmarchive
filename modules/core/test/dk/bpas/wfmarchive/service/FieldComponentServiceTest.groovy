package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.testsupport.TestContainer
import dk.bpas.wfmarchive.WfmarchiveTestContainer
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.entity.SqlLookupColumnFields
import dk.bpas.wfmarchive.entity.SqlLookupDefinition
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import static org.junit.jupiter.api.Assertions.*
import static org.mockito.Mockito.*

class FieldComponentServiceTest {
    
    @RegisterExtension
    public static TestContainer container = WfmarchiveTestContainer.Common.INSTANCE
    
    FieldComponentServiceBean fieldComponentService
    DataManager dataManager
    
    @BeforeEach
    void setup() {
        fieldComponentService = new FieldComponentServiceBean()
        dataManager = mock(DataManager.class)
        fieldComponentService.dataManager = dataManager
    }
    
    @Test
    void shouldMapTextFieldTypeToTextFieldComponentType() {
        def result = fieldComponentService.mapFieldTypeToComponentType(FieldType.TEXT)
        assertEquals("TEXT_FIELD", result)
    }
    
    @Test
    void shouldMapDoubleFieldTypeToDoubleFieldComponentType() {
        def result = fieldComponentService.mapFieldTypeToComponentType(FieldType.DOUBLE)
        assertEquals("DOUBLE_FIELD", result)
    }
    
    @Test
    void shouldMapAmountFieldTypeToDoubleFieldComponentType() {
        def result = fieldComponentService.mapFieldTypeToComponentType(FieldType.AMOUNT)
        assertEquals("DOUBLE_FIELD", result)
    }
    
    @Test
    void shouldMapDateFieldTypeToDateFieldComponentType() {
        def result = fieldComponentService.mapFieldTypeToComponentType(FieldType.DATE)
        assertEquals("DATE_FIELD", result)
    }
    
    @Test
    void shouldThrowExceptionForNullFieldType() {
        try {
            fieldComponentService.mapFieldTypeToComponentType(null)
            fail("Expected IllegalArgumentException to be thrown")
        } catch (IllegalArgumentException e) {
            // Expected exception
        }
    }
    
    @Test
    void shouldCreateStandardTextFieldComponentConfig() {
        DocumentFields field = createDocumentField("testField", "Test Field", FieldType.TEXT, true, false)
        when(dataManager.reload(field, "documentFieldsValidation-view")).thenReturn(field)
        
        def config = fieldComponentService.createFieldComponentConfig(field, false)
        
        assertNotNull(config)
        assertEquals("TEXT_FIELD", config.componentType)
        assertEquals("testField", config.fieldId)
        assertEquals("Test Field", config.caption)
        assertTrue(config.required)
        assertFalse(config.isFirst)
        assertFalse(config.hasSqlLookup)
        assertNull(config.validationScript)
    }
    
    @Test
    void shouldCreateSqlLookupFieldComponentConfig() {
        SqlLookupDefinition sqlLookup = createSqlLookupDefinition()
        DocumentFields field = createDocumentField("lookupField", "Lookup Field", FieldType.TEXT, true, true)
        field.sqlLookupDefinition = sqlLookup
        when(dataManager.reload(field, "documentFieldsValidation-view")).thenReturn(field)
        
        def config = fieldComponentService.createFieldComponentConfig(field, true)
        
        assertNotNull(config)
        assertEquals("TEXT_FIELD", config.componentType)
        assertEquals("lookupField", config.fieldId)
        assertEquals("Lookup Field", config.caption)
        assertTrue(config.required)
        assertTrue(config.isFirst)
        assertTrue(config.hasSqlLookup)
        assertEquals(sqlLookup, config.sqlLookupDefinition)
        assertEquals("300px", config.additionalProperties.get("pickerFieldWidth"))
    }
    
    @Test
    void shouldCreateDoubleFieldComponentConfigWithCorrectDatatype() {
        DocumentFields field = createDocumentField("doubleField", "Double Field", FieldType.DOUBLE, false, false)
        when(dataManager.reload(field, "documentFieldsValidation-view")).thenReturn(field)
        
        def config = fieldComponentService.createFieldComponentConfig(field, false)
        
        assertNotNull(config)
        assertEquals("DOUBLE_FIELD", config.componentType)
        assertEquals("doubleField", config.fieldId)
        assertEquals("Double Field", config.caption)
        assertFalse(config.required)
        assertEquals("Double", config.additionalProperties.get("datatype"))
    }
    
    @Test
    void shouldCreateDateFieldComponentConfigWithCorrectResolution() {
        DocumentFields field = createDocumentField("dateField", "Date Field", FieldType.DATE, true, false)
        when(dataManager.reload(field, "documentFieldsValidation-view")).thenReturn(field)
        
        def config = fieldComponentService.createFieldComponentConfig(field, true)
        
        assertNotNull(config)
        assertEquals("DATE_FIELD", config.componentType)
        assertEquals("dateField", config.fieldId)
        assertEquals("Date Field", config.caption)
        assertTrue(config.required)
        assertTrue(config.isFirst)
        assertEquals("DAY", config.additionalProperties.get("resolution"))
        assertTrue((Boolean)config.additionalProperties.get("localDate"))
    }
    
    @Test
    void shouldCreateDataGridColumnConfigForTextField() {
        SqlLookupColumnFields columnField = createSqlLookupColumnField("TEXT_COL", "Text Column", FieldType.TEXT)
        
        def config = fieldComponentService.createDataGridColumnConfig(columnField)
        
        assertNotNull(config)
        assertEquals("TEXT_COL", config.columnId)
        assertEquals("Text Column", config.caption)
        assertEquals(String.class, config.dataType)
        assertTrue(config.sortable)
        assertNull(config.format)
    }
    
    @Test
    void shouldCreateDataGridColumnConfigForDoubleFieldWithFormat() {
        SqlLookupColumnFields columnField = createSqlLookupColumnField("DOUBLE_COL", "Double Column", FieldType.DOUBLE)
        
        def config = fieldComponentService.createDataGridColumnConfig(columnField)
        
        assertNotNull(config)
        assertEquals("DOUBLE_COL", config.columnId)
        assertEquals("Double Column", config.caption)
        assertEquals(Double.class, config.dataType)
        assertEquals("#,##0.00", config.format)
    }
    
    @Test
    void shouldCreateDataGridColumnConfigForDateFieldWithFormat() {
        SqlLookupColumnFields columnField = createSqlLookupColumnField("DATE_COL", "Date Column", FieldType.DATE)
        
        def config = fieldComponentService.createDataGridColumnConfig(columnField)
        
        assertNotNull(config)
        assertEquals("DATE_COL", config.columnId)
        assertEquals("Date Column", config.caption)
        assertEquals(Date.class, config.dataType)
        assertEquals("dd/MM/yyyy", config.format)
    }
    
    // Helper methods for creating test data
    private DocumentFields createDocumentField(String name, String description, FieldType fieldType, boolean required, boolean hasSqlLookup) {
        DocumentFields field = new DocumentFields()
        field.name = name
        field.description = description
        field.fieldtype = fieldType
        field.required = required
        field.tenantId = "test-tenant"
        
        if (hasSqlLookup) {
            field.sqlLookupDefinition = createSqlLookupDefinition()
        }
        
        return field
    }
    
    private SqlLookupDefinition createSqlLookupDefinition() {
        SqlLookupDefinition sqlLookup = new SqlLookupDefinition()
        sqlLookup.returnColumn = "VALUE"
        sqlLookup.sqlQuery = "SELECT VALUE, DESCRIPTION FROM TEST_TABLE WHERE NAME LIKE '%:searchParam%'"
        return sqlLookup
    }
    
    private SqlLookupColumnFields createSqlLookupColumnField(String name, String caption, FieldType fieldType) {
        SqlLookupColumnFields columnField = new SqlLookupColumnFields()
        columnField.name = name
        columnField.caption = caption
        columnField.fieldtype = fieldType
        return columnField
    }
}