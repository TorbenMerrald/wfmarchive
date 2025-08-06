package dk.bpas.wfmarchive.web.components

import com.haulmont.chile.core.datatypes.Datatypes
import com.haulmont.cuba.core.global.Scripting
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.UiComponents
import com.haulmont.cuba.gui.components.*
import com.haulmont.cuba.gui.screen.FrameOwner
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.service.FieldComponentService
import dk.bpas.wfmarchive.web.screens.picklist.Picklist
import dk.bpas.wfmarchive.web.screens.picklist.PicklistOptions
import dk.bpas.wfmarchive.web.validation.ScriptValidator
import groovy.util.logging.Slf4j
import org.springframework.stereotype.Component as SpringComponent

import javax.inject.Inject
import java.time.LocalDate

@Slf4j
@SpringComponent("wfmarchive_FileUploadFormFactory")
class FileUploadFormFactory {
    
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
    private Component createSqlLookupComponent(FieldComponentService.FieldComponentConfig config, FrameOwner frameOwner) {
        log.debug("Creating SQL lookup component for field: {}", config.fieldId)
        
        // Create the text field
        TextField<String> textField = uiComponents.create(TextField.TYPE_STRING)
        textField.setId(config.fieldId)
        textField.setRequired(config.required)
        textField.setWidth(PICKER_FIELD_WIDTH)
        
        // Add validation if configured
        if (config.validationScript) {
            def defaultParams = config.additionalProperties.findAll { it.key.endsWith("Id") }
            textField.addValidator(new ScriptValidator(scripting, config.validationScript, defaultParams))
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
        
        searchButton.addClickListener { clickEvent ->
            log.debug("Opening picklist for SQL lookup field: {}", config.fieldId)
            screenBuilders.screen(frameOwner)
                .withScreenClass(Picklist.class)
                .withOptions(new PicklistOptions(config.sqlLookupDefinition))
                .withAfterCloseListener { afterCloseEvent ->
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
    private Component createStandardComponent(FieldComponentService.FieldComponentConfig config) {
        log.debug("Creating standard component for field: {} ({})", config.fieldId, config.componentType)
        
        Component component = createComponentByType(config)
        
        // Set common properties
        if (component instanceof Field) {
            Field field = (Field) component
            field.setId(config.fieldId)
            field.setRequired(config.required)
            
            // Add validation if configured
            if (config.validationScript) {
                def defaultParams = config.additionalProperties.findAll { it.key.endsWith("Id") }
                field.addValidator(new ScriptValidator(scripting, config.validationScript, defaultParams))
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
    private Component createComponentByType(FieldComponentService.FieldComponentConfig config) {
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
}