package dk.bpas.wfmarchive.core.utilities

import groovy.json.JsonSlurper

class GenericTools {

/**
 * Handle returnvalues from stored procedure and set flowable variables accordingly
 * @param returnValues - From stored procedure
 * @param execution - Flowable instance
 * @return
 */
    static def ProcessReturnValues(returnValues, execution) {
        return returnValues.each {field ->

            if (field.key == 'wfmvalues' && (field.value)) {

                def jsonSlurper = new JsonSlurper()
                def obj = jsonSlurper.parseText(field.value)
                obj.each {object ->

                    switch (object.value.getClass().getName()) {
                        case "java.math.BigDecimal":
                            execution.setVariable(object.key, object.value.toDouble())
                            break
                        case "java.lang.String":
                            execution.setVariable(object.key, object.value)
                            break
                        case "java.lang.Integer":
                            execution.setVariable(object.key, object.value)
                            break
                    }

                }

            } else {
                execution.setVariable(field.key, field.value)
            }

        }
    }

}
