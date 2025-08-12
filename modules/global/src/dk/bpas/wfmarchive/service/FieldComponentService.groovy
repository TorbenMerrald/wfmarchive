package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.entity.SqlLookupColumnFields

interface FieldComponentService {
    
    String NAME = "wfmarchive_FieldComponentService"
    
    /**
     * Creates a UI input component based on DocumentFields configuration.
     * This method returns component configuration data that can be used by 
     * web layer factories to create actual UI components.
     * 
     * @param field The DocumentFields entity defining the field configuration
     * @param isFirst Whether this is the first field (affects focus behavior)
     * @return FieldComponentConfig containing component type and configuration
     */
    FieldComponentConfig createFieldComponentConfig(DocumentFields field, boolean isFirst)
    
    /**
     * Creates configuration for DataGrid columns based on SqlLookupColumnFields.
     * Used by Picklist and other screens that display tabular data.
     * 
     * @param columnField The SqlLookupColumnFields entity
     * @return DataGridColumnConfig containing column configuration
     */
    DataGridColumnConfig createDataGridColumnConfig(SqlLookupColumnFields columnField)
    
    /**
     * Maps FieldType enum to appropriate component type name.
     * Centralizes the type mapping logic used across multiple screens.
     * 
     * @param fieldType The FieldType to map
     * @return String representing the component type name
     */
    String mapFieldTypeToComponentType(FieldType fieldType)
    
    /**
     * Configuration object containing component type and setup parameters.
     * This allows the service to be UI-agnostic while providing all necessary
     * configuration for web layer component factories.
     */
    static class FieldComponentConfig implements Serializable {
        private static final long serialVersionUID = 1L
        String componentType
        String fieldId
        String caption
        boolean required
        boolean isFirst
        Object defaultValue
        String validationScript
        String prefillScript
        Map<String, Object> additionalProperties = [:]
        
        // For SQL lookup fields
        boolean hasSqlLookup
        def sqlLookupDefinition
        
        FieldComponentConfig(String componentType, String fieldId) {
            this.componentType = componentType
            this.fieldId = fieldId
        }
    }
    
    /**
     * Configuration object for DataGrid columns.
     */
    static class DataGridColumnConfig implements Serializable {
        private static final long serialVersionUID = 1L
        String columnId
        String caption
        Class<?> dataType
        boolean sortable = true
        String format
        Map<String, Object> additionalProperties = [:]
        
        DataGridColumnConfig(String columnId, String caption, Class<?> dataType) {
            this.columnId = columnId
            this.caption = caption
            this.dataType = dataType
        }
    }
}