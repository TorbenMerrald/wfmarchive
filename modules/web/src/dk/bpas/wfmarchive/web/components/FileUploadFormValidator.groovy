package dk.bpas.wfmarchive.web.components

import com.haulmont.cuba.gui.components.Field
import com.haulmont.cuba.gui.components.FileUploadField
import com.haulmont.cuba.gui.components.LookupField
import com.haulmont.cuba.gui.screen.ScreenValidation
import dk.bpas.wfmarchive.entity.DocumentType
import groovy.util.logging.Slf4j

import javax.inject.Inject

@Slf4j
@org.springframework.stereotype.Component(FileUploadFormValidator.NAME)
class FileUploadFormValidator {
    
    public static final String NAME = "wfmarchive_FileUploadFormValidator"
    
    @Inject
    ScreenValidation screenValidation

    /**
     * Validates the complete file upload form
     * @param documentTypeField The document type selection field
     * @param uploadField The file upload field
     * @param dynamicFields Collection of dynamically created form fields
     * @return FormValidationResult containing validation status and errors
     */
    FormValidationResult validateForm(LookupField<DocumentType> documentTypeField, 
                                    FileUploadField uploadField,
                                    Collection<Field> dynamicFields) {
        
        log.debug("Validating file upload form with {} dynamic fields", dynamicFields?.size() ?: 0)
        
        FormValidationResult result = new FormValidationResult()
        
        try {
            // Validate document type selection
            if (!isDocumentTypeSelected(documentTypeField)) {
                result.addError("Document type must be selected", documentTypeField)
            }
            
            // Validate file upload
            if (!isUploadFieldValid(uploadField)) {
                result.addError("A file must be uploaded", uploadField)
            }
            
            // Validate required dynamic fields
            if (dynamicFields) {
                validateRequiredFieldsInternal(dynamicFields, result)
            }
            
            // Perform individual field validations
            if (dynamicFields) {
                validateFieldValuesInternal(dynamicFields, result)
            }
            
            log.debug("Form validation completed - Valid: {}, Errors: {}", 
                     result.isValid(), result.getErrorCount())
            
        } catch (Exception e) {
            log.error("Error during form validation: {}", e.getMessage(), e)
            result.addError("Validation error: " + e.getMessage(), null)
        }
        
        return result
    }
    
    /**
     * Validates only required fields are filled
     */
    FormValidationResult validateRequiredFields(Collection<Field> fields) {
        log.debug("Validating required fields for {} fields", fields?.size() ?: 0)
        
        FormValidationResult result = new FormValidationResult()
        validateRequiredFieldsInternal(fields, result)
        
        log.debug("Required fields validation completed - Errors: {}", result.getErrorCount())
        return result
    }
    
    /**
     * Validates individual field values using their validators
     */
    FormValidationResult validateFieldValues(Collection<Field> fields) {
        log.debug("Validating field values for {} fields", fields?.size() ?: 0)
        
        FormValidationResult result = new FormValidationResult()
        validateFieldValuesInternal(fields, result)
        
        log.debug("Field values validation completed - Errors: {}", result.getErrorCount())
        return result
    }
    
    /**
     * Checks if document type is selected
     */
    private boolean isDocumentTypeSelected(LookupField<DocumentType> documentTypeField) {
        return documentTypeField?.getValue() != null
    }
    
    /**
     * Checks if file upload field has a valid file
     */
    private boolean isUploadFieldValid(FileUploadField uploadField) {
        return uploadField?.getFileName() != null && !uploadField.getFileName().trim().isEmpty()
    }
    
    /**
     * Validates that all required fields have values
     */
    private void validateRequiredFieldsInternal(Collection<Field> fields, FormValidationResult result) {
        fields?.each { field ->
            try {
                if (field.isRequired()) {
                    Object value = field.getValue()
                    if (value == null || (value instanceof String && value.toString().trim().isEmpty())) {
                        String fieldName = field.getId() ?: "Unknown field"
                        result.addError("${fieldName} is required", field)
                        log.debug("Required field validation failed for: {}", fieldName)
                    }
                }
            } catch (Exception e) {
                log.warn("Error checking required field {}: {}", field.getId(), e.getMessage())
                result.addError("Error validating required field: " + e.getMessage(), field)
            }
        }
    }
    
    /**
     * Validates individual field values using their configured validators
     */
    private void validateFieldValuesInternal(Collection<Field> fields, FormValidationResult result) {
        fields?.each { field ->
            try {
                // Try to validate the field using its validators
                if (field.getValue() != null) {
                    // Use screen validation to validate individual field
                    try {
                        field.validate()
                    } catch (com.haulmont.cuba.gui.components.ValidationException ve) {
                        result.addError(ve.getMessage(), field)
                        log.debug("Field validation failed for {}: {}", field.getId(), ve.getMessage())
                    }
                }
            } catch (Exception e) {
                log.warn("Error validating field value for {}: {}", field.getId(), e.getMessage())
                result.addError("Error validating field value: " + e.getMessage(), field)
            }
        }
    }
    
    /**
     * Result object for form validation operations
     */
    static class FormValidationResult {
        private List<ValidationError> errors = []
        private Field firstErrorField = null
        
        void addError(String message, Field field) {
            errors.add(new ValidationError(message, field))
            if (firstErrorField == null) {
                firstErrorField = field
            }
        }
        
        boolean isValid() {
            return errors.isEmpty()
        }
        
        int getErrorCount() {
            return errors.size()
        }
        
        List<ValidationError> getErrors() {
            return Collections.unmodifiableList(errors)
        }
        
        List<String> getErrorMessages() {
            return errors.collect { it.message }
        }
        
        Field getFirstErrorField() {
            return firstErrorField
        }
        
        String getAllErrorsAsString() {
            return errors.collect { it.message }.join("; ")
        }
    }
    
    /**
     * Individual validation error
     */
    static class ValidationError {
        final String message
        final Field field
        
        ValidationError(String message, Field field) {
            this.message = message
            this.field = field
        }
        
        @Override
        String toString() {
            return "${message} (Field: ${field?.getId() ?: 'unknown'})"
        }
    }
}