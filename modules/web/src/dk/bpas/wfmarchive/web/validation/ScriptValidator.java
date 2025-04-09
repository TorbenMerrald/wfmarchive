package dk.bpas.wfmarchive.web.validation;

import com.haulmont.cuba.core.global.Scripting;
import com.haulmont.cuba.gui.components.Field;
import com.haulmont.cuba.gui.components.ValidationException;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * A validator that executes a Groovy script to validate a field's value.
 * <p>
 * The script should return:
 * - null if the value is valid,
 * - a non-null String as an error message if invalid.
 */
public class ScriptValidator implements Field.Validator {

    private final Scripting scripting;
    private final String inlineScript;      // The actual Groovy code as a string
    private final Map<String, Object> defaultParams;

    /**
     * @param scripting    the Scripting bean (injected by your screen or service)
     * @param inlineScript a Groovy script text. Must return null if valid, or a string if invalid.
     */
    public ScriptValidator(Scripting scripting, String inlineScript) {
        this(scripting, inlineScript, Collections.emptyMap());
    }

    /**
     * @param scripting     the Scripting bean
     * @param inlineScript  a Groovy script text
     * @param defaultParams optional parameters to pass every time the script runs
     */
    public ScriptValidator(Scripting scripting, String inlineScript, Map<String, Object> defaultParams) {
        this.scripting = scripting;
        this.inlineScript = inlineScript;
        this.defaultParams = defaultParams != null ? defaultParams : Collections.emptyMap();
    }

    @Override
    public void validate(Object value) throws ValidationException {
        if (inlineScript == null || inlineScript.trim().isEmpty()) {
            // If no script is defined, skip any checks
            return;
        }

        // Merge the "defaultParams" with the current "value" param
        Map<String, Object> params = new HashMap<>(defaultParams);
        params.put("value", value);

        // Evaluate the script. Expect null (valid) or a string (error message).
        Object result = scripting.evaluateGroovy(inlineScript, params);

        // If the script returns anything non-null, we treat that as an error message
        if (result != null) {
            throw new ValidationException(result.toString());
        }
    }
}
