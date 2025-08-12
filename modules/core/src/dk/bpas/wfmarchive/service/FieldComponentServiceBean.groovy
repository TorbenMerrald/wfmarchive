package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.entity.SqlLookupColumnFields
import groovy.util.logging.Slf4j
import org.springframework.stereotype.Service

import javax.inject.Inject

@Slf4j
@Service(FieldComponentService.NAME)
class FieldComponentServiceBean implements FieldComponentService {

    @Inject
    DataManager dataManager

    @Override
    FieldComponentConfig createFieldComponentConfig(DocumentFields field, boolean isFirst) {
        log.debug("Creating field component config for field: {} ({})", field.name, field.fieldtype)
        
        // Reload field with validation view if needed
        def docField = dataManager.reload(field, "documentFieldsValidation-view")
        
        FieldComponentConfig config
        
        // Check if field has SQL lookup definition
        if (docField.sqlLookupDefinition) {
            log.debug("Field {} has SQL lookup definition", field.name)
            config = createSqlLookupFieldConfig(docField, isFirst)
        } else {
            log.debug("Field {} is standard field type: {}", field.name, field.fieldtype)
            config = createStandardFieldConfig(docField, isFirst)
        }
        
        // Set common properties
        config.fieldId = docField.name
        config.caption = docField.description
        config.required = docField.required
        config.isFirst = isFirst
        
        // Set validation script if present
        if (docField.fieldvalidationscript) {
            config.validationScript = docField.fieldvalidationscript.script
            config.prefillScript = docField.fieldvalidationscript.prefillScript
            config.additionalProperties.put("tenantId", docField.tenantId)
        }
        
        log.debug("Created config for field {} with component type {}", field.name, config.componentType)
        return config
    }
    
    private FieldComponentConfig createSqlLookupFieldConfig(DocumentFields field, boolean isFirst) {
        def config = new FieldComponentConfig("TEXT_FIELD", field.name)
        config.hasSqlLookup = true
        config.sqlLookupDefinition = field.sqlLookupDefinition
        config.additionalProperties.put("pickerFieldWidth", "300px")
        return config
    }
    
    private FieldComponentConfig createStandardFieldConfig(DocumentFields field, boolean isFirst) {
        String componentType = mapFieldTypeToComponentType(field.fieldtype)
        def config = new FieldComponentConfig(componentType, field.name)
        
        // Set field-type specific properties
        switch (field.fieldtype) {
            case FieldType.TEXT:
                // No additional properties needed for text fields
                break
                
            case FieldType.DOUBLE:
            case FieldType.AMOUNT:
                config.additionalProperties.put("datatype", "Double")
                break
                
            case FieldType.DATE:
                config.additionalProperties.put("resolution", "DAY")
                config.additionalProperties.put("localDate", true)
                break
                
            default:
                log.warn("Unsupported field type: {}", field.fieldtype)
                throw new IllegalArgumentException("Unsupported field type: " + field.fieldtype)
        }
        
        return config
    }

    @Override
    DataGridColumnConfig createDataGridColumnConfig(SqlLookupColumnFields columnField) {
        log.debug("Creating DataGrid column config for: {} ({})", columnField.name, columnField.fieldtype)
        
        Class<?> dataType = mapFieldTypeToDataClass(columnField.fieldtype)
        def config = new DataGridColumnConfig(
            columnField.name.toUpperCase(), 
            columnField.caption,
            dataType
        )
        
        // Set field-type specific properties
        switch (columnField.fieldtype) {
            case FieldType.DATE:
                config.format = "dd/MM/yyyy"
                break
            case FieldType.DOUBLE:
            case FieldType.AMOUNT:
                config.format = "#,##0.00"
                break
        }
        
        log.debug("Created column config for {} with data type {}", columnField.name, dataType.simpleName)
        return config
    }

    @Override
    String mapFieldTypeToComponentType(FieldType fieldType) {
        switch (fieldType) {
            case FieldType.TEXT:
                return "TEXT_FIELD"
            case FieldType.DOUBLE:
            case FieldType.AMOUNT:
                return "DOUBLE_FIELD"
            case FieldType.DATE:
                return "DATE_FIELD"
            default:
                throw new IllegalArgumentException("Unsupported field type: " + fieldType)
        }
    }
    
    // Component class mapping removed - core module should not reference GUI classes
    
    /**
     * Maps FieldType to appropriate data class for DataGrid columns
     */
    private Class<?> mapFieldTypeToDataClass(FieldType fieldType) {
        switch (fieldType) {
            case FieldType.TEXT:
                return String.class
            case FieldType.DOUBLE:
            case FieldType.AMOUNT:
                return Double.class
            case FieldType.DATE:
                return Date.class
            default:
                throw new IllegalArgumentException("Unsupported field type for DataGrid: " + fieldType)
        }
    }
}