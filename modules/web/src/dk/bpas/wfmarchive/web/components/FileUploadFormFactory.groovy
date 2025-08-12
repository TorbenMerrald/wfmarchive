package dk.bpas.wfmarchive.web.components

import com.haulmont.chile.core.datatypes.Datatypes
import com.haulmont.cuba.core.global.Scripting
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.UiComponents
import com.haulmont.cuba.gui.components.*

import com.haulmont.cuba.gui.screen.FrameOwner
import com.haulmont.cuba.gui.screen.StandardOutcome
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.service.FieldComponentService
import dk.bpas.wfmarchive.web.screens.picklist.Picklist
import dk.bpas.wfmarchive.web.screens.picklist.PicklistOptions
import dk.bpas.wfmarchive.web.validation.ScriptValidator
import dk.bpas.wfmarchive.service.SqlDataService
import groovy.util.logging.Slf4j
import groovy.sql.Sql


import javax.inject.Inject
import java.time.LocalDate

@Slf4j
@org.springframework.stereotype.Component(FileUploadFormFactory.NAME)
class FileUploadFormFactory {

    public static final String NAME = "wfmarchive_FileUploadFormFactory"

    private static final String CAPTION_WIDTH = "200px"
    private static final String PICKER_FIELD_WIDTH = "300px"

    @Inject
    FieldComponentService fieldComponentService

    @Inject
    UiComponents uiComponents

    @Inject
    ScreenBuilders screenBuilders

    @Inject
    Scripting scripting
    
    @Inject
    SqlDataService sqlDataService

    /**
     * Creates a UI input component based on field configuration.
     * This method converts the service's configuration into actual UI components.
     */
    Component createInputComponent(DocumentFields field, boolean isFirst, FrameOwner frameOwner) {
        log.debug("Creating input component for field: {} (first: {})", field.name, isFirst)

        FieldComponentService.FieldComponentConfig config =
                fieldComponentService.createFieldComponentConfig(field, isFirst)

        if (config.hasSqlLookup) {
            return createSqlLookupComponent(config, frameOwner)
        } else {
            return createStandardComponent(config)
        }
    }

    /**
     * Creates a caption label for form fields
     */
    Label<String> createCaptionLabel(String caption) {
        Label<String> captionLabel = uiComponents.create(Label.TYPE_STRING)
        captionLabel.setValue(caption)
        captionLabel.setWidth(CAPTION_WIDTH)
        return captionLabel
    }

    /**
     * Creates SQL lookup field with search button
     */
    private createSqlLookupComponent(FieldComponentService.FieldComponentConfig config, FrameOwner frameOwner) {
        log.debug("Creating SQL lookup component for field: {}", config.fieldId)

        // Create the text field
        TextField<String> textField = uiComponents.create(TextField.TYPE_STRING)
        textField.setId(config.fieldId)
        textField.setRequired(config.required)
        textField.setWidth(PICKER_FIELD_WIDTH)

        // Add validation if configured
        if (config.validationScript) {
            def defaultParams = config.additionalProperties.findAll {
                it.key.endsWith("Id")
            }
            textField.addValidator(new ScriptValidator(scripting, config.validationScript, defaultParams))
        }

        // Execute prefill script if configured
        def prefillValue = executePrefillScript(config)
        if (prefillValue != null) {
            textField.setValue(prefillValue.toString())
            log.debug("Prefilled SQL lookup field {} with value: {}", config.fieldId, prefillValue)
        }

        // Handle focus for first field
        if (config.isFirst && textField instanceof Component.Focusable) {
            ((Component.Focusable) textField).focus()
        }

        // Create container for field and button
        HBoxLayout hBox = uiComponents.create(HBoxLayout)
        hBox.setWidthFull()
        hBox.add(textField)

        // Create search button
        Button searchButton = uiComponents.create(Button)
        searchButton.setIcon("font-icon:SEARCH")
        searchButton.setWidthAuto()

        searchButton.addClickListener {clickEvent ->
            log.debug("Opening picklist for SQL lookup field: {}", config.fieldId)
            screenBuilders.screen(frameOwner)
                    .withScreenClass(Picklist.class)
                    .withOptions(new PicklistOptions(config.sqlLookupDefinition))
                    .withAfterCloseListener {afterCloseEvent ->
                        Picklist screen = afterCloseEvent.getScreen()
                        if (afterCloseEvent.closedWith(StandardOutcome.COMMIT)) {
                            if (screen.getReturnValue()?.trim()) {
                                textField.setValue(screen.getReturnValue().trim())
                                log.debug("Selected value from picklist: {}", screen.getReturnValue())
                            }
                        }
                    }
                    .build()
                    .show()
        }

        hBox.add(searchButton)

        log.debug("Created SQL lookup component for field: {}", config.fieldId)
        return hBox
    }

    /**
     * Creates standard form field (text, number, date)
     */
    private createStandardComponent(FieldComponentService.FieldComponentConfig config) {
        log.debug("Creating standard component for field: {} ({})", config.fieldId, config.componentType)

        Component component = createComponentByType(config)

        // Set common properties
        if (component instanceof Field) {
            Field field = (Field) component
            field.setId(config.fieldId)
            field.setRequired(config.required)

            // Add validation if configured
            if (config.validationScript) {
                def defaultParams = config.additionalProperties.findAll {
                    it.key.endsWith("Id")
                }
                field.addValidator(new ScriptValidator(scripting, config.validationScript, defaultParams))
            }

            // Execute prefill script if configured
            def prefillValue = executePrefillScript(config)
            if (prefillValue != null) {
                setPrefillValue(field, prefillValue, config)
            }

            // Handle focus and cursor position for first field
            if (config.isFirst) {
                if (field instanceof TextInputField) {
                    ((TextInputField) field).setCursorPosition(0)
                }
                if (field instanceof Component.Focusable) {
                    ((Component.Focusable) field).focus()
                }
            }
        }

        log.debug("Created standard component for field: {}", config.fieldId)
        return component
    }

    /**
     * Creates the actual component based on type from config
     */
    private createComponentByType(FieldComponentService.FieldComponentConfig config) {
        switch (config.componentType) {
            case "TEXT_FIELD":
                return uiComponents.create(TextField.TYPE_STRING)

            case "DOUBLE_FIELD":
                TextField<Double> doubleField = uiComponents.create(TextField.TYPE_DOUBLE)
                doubleField.setDatatype(Datatypes.get(Double.class))
                return doubleField

            case "DATE_FIELD":
                DateField<LocalDate> dateField = uiComponents.create(DateField.TYPE_LOCALDATE)
                dateField.setResolution(DateField.Resolution.DAY)
                return dateField

            default:
                throw new IllegalArgumentException("Unsupported component type: " + config.componentType)
        }
    }

    /**
     * Sets the prefill value on a field, handling type conversion
     */
    private void setPrefillValue(Field field, Object prefillValue, FieldComponentService.FieldComponentConfig config) {
        try {
            log.debug("Setting prefill value for field {}: {} (type: {})", config.fieldId, prefillValue, config.componentType)
            
            switch (config.componentType) {
                case "TEXT_FIELD":
                    if (field instanceof TextField<String>) {
                        ((TextField<String>) field).setValue(prefillValue.toString())
                    }
                    break
                    
                case "DOUBLE_FIELD":
                    if (field instanceof TextField<Double>) {
                        Double doubleValue = null
                        if (prefillValue instanceof Number) {
                            doubleValue = ((Number) prefillValue).doubleValue()
                        } else if (prefillValue instanceof String) {
                            try {
                                doubleValue = Double.parseDouble(prefillValue.toString())
                            } catch (NumberFormatException ex) {
                                log.warn("Cannot convert prefill value '{}' to Double for field {}", prefillValue, config.fieldId)
                            }
                        }
                        if (doubleValue != null) {
                            ((TextField<Double>) field).setValue(doubleValue)
                        }
                    }
                    break
                    
                case "DATE_FIELD":
                    if (field instanceof DateField<LocalDate>) {
                        LocalDate dateValue = null
                        if (prefillValue instanceof LocalDate) {
                            dateValue = (LocalDate) prefillValue
                        } else if (prefillValue instanceof java.util.Date) {
                            dateValue = ((java.util.Date) prefillValue).toInstant()
                                    .atZone(java.time.ZoneId.systemDefault())
                                    .toLocalDate()
                        } else if (prefillValue instanceof String) {
                            try {
                                dateValue = LocalDate.parse(prefillValue.toString())
                            } catch (Exception ex) {
                                log.warn("Cannot convert prefill value '{}' to LocalDate for field {}", prefillValue, config.fieldId)
                            }
                        }
                        if (dateValue != null) {
                            ((DateField<LocalDate>) field).setValue(dateValue)
                        }
                    }
                    break
                    
                default:
                    log.warn("Unsupported component type for prefill: {} (field: {})", config.componentType, config.fieldId)
            }
            
            log.debug("Successfully prefilled field {} with value: {}", config.fieldId, prefillValue)
            
        } catch (Exception ex) {
            log.error("Error setting prefill value for field {}: {}", config.fieldId, ex.getMessage(), ex)
        }
    }

    /**
     * Executes prefill script and returns the prefilled value
     */
    private Object executePrefillScript(FieldComponentService.FieldComponentConfig config) {
        if (!config.prefillScript?.trim()) {
            log.debug("No prefill script configured for field: {}", config.fieldId)
            return null
        }

        try {
            log.debug("Executing prefill script for field: {}", config.fieldId)
            
            Binding binding = new Binding()
            Sql sql = new Sql(sqlDataService.getConnection())
            binding.setVariable("sql", sql)
            
            // Add tenant context if available
            def tenantId = config.additionalProperties.get("tenantId")
            if (tenantId) {
                binding.setVariable("tenant_Id", tenantId)
            }
            
            def result = scripting.evaluateGroovy(config.prefillScript, binding)
            log.debug("Prefill script result for field {}: {}", config.fieldId, result)
            
            return result
        } catch (Exception ex) {
            log.error("Error executing prefill script for field {}: {}", config.fieldId, ex.getMessage(), ex)
            return null
        }
    }
}