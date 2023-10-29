package dk.bpas.wfmarchive.cache;

import com.haulmont.cuba.core.global.UserSessionSource;
import com.haulmont.cuba.security.entity.User;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.inject.Inject;
import java.lang.reflect.Method;

@Component
public class LoggedInUserKeyGenerator implements KeyGenerator {

    @Inject
    UserSessionSource userSessionSource;

    /**
     * Generates a unique identifier based on the target object, method, current user login, and parameters.
     *
     * @param target the object on which the method is being called
     * @param method the method being called
     * @param params the parameters passed to the method
     * @return a unique identifier generated using the target object, method, current user login, and parameters
     */
    @Override
    public Object generate(Object target, Method method, Object... params) {

        User currentUser = userSessionSource.getUserSession().getCurrentOrSubstitutedUser();

        return target.getClass().getSimpleName() + "_"
                + method.getName() + "_"
                + currentUser.getLogin() + "_"
                + StringUtils.arrayToDelimitedString(params, "_");

    }
}
