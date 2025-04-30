package dk.bpas.wfmarchive.web.validation

import com.haulmont.cuba.core.global.AppBeans
import com.haulmont.cuba.core.global.Scripting
import com.haulmont.cuba.gui.components.Field
import com.haulmont.cuba.gui.components.ValidationException
import dk.bpas.wfmarchive.service.SqlDataService
import groovy.util.logging.Slf4j

/**
 * A validator that executes a Groovy script to validate a field's value.
 * <p>
 * The script should return:
 * - null if the value is valid,
 * - a non-null String as an error message if invalid.
 */

@Slf4j
public class ScriptValidator implements Field.Validator {

    private final Scripting scripting;
    private final String inlineScript;      // The actual Groovy code as a string
    private final Map<String, Object> defaultParams;


    SqlDataService sqlDataService = AppBeans.get(SqlDataService.class);

    /**
     * @param scripting the Scripting bean (injected by your screen or service)
     * @param inlineScript a Groovy script text. Must return null if valid, or a string if invalid.
     */
    public ScriptValidator(Scripting scripting, String inlineScript) {
        this(scripting, inlineScript, Collections.emptyMap() as Map<String, Object>);
    }

    /**
     * @param scripting the Scripting bean
     * @param inlineScript a Groovy script text
     * @param defaultParams optional parameters to pass every time the script runs
     */
    public ScriptValidator(Scripting scripting, String inlineScript, Map<String, Object> defaultParams) {
        this.scripting = scripting;
        this.inlineScript = inlineScript;
        this.defaultParams = defaultParams != null ? defaultParams : Collections.emptyMap() as Map<String, Object>;
    }

    @Override
    public void validate(Object value) throws ValidationException {
        if (inlineScript == null || inlineScript.trim().isEmpty()) {
            // If no script is defined, skip any checks
            log.info("No validation script is defined for this field")
            return;
        }

        // Merge the "defaultParams" with the current "value" param
        Map<String, Object> params = new HashMap<>(defaultParams);
        params.put("sqlDataService", sqlDataService);
        params.put("value", value);

        try {
            def result = scripting.evaluateGroovy(inlineScript, params)

            // If result is null, do nothing (no exception is thrown)
            if (result == null) {
                log.info("result is null, so the validation is ok")
                return // Exit the block without throwing an exception
            }


            // If result is a String, display the string content in the exception
            if (result instanceof String) {
                log.info("result is: ${result.toString()}")
                throw new ValidationException(result)
            } else {
                log.info("result is not a string but: ${result.dump()}")
            }

        } catch (Exception e) {
            // Catch any exception during script evaluation and rethrow as ValidationException
            log.info("throwing the validation message back to the screen: ${e.getMessage()}")
            throw new ValidationException("${e.getMessage()}", e)
        }

    }
}
