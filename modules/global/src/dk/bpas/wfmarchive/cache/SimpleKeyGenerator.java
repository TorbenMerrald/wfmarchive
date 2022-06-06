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

    @Override
    public Object generate(Object target, Method method, Object... params) {

        User currentUser = userSessionSource.getUserSession().getCurrentOrSubstitutedUser();

        return target.getClass().getSimpleName() + "_"
                + method.getName() + "_"
                + currentUser.getLogin() + "_"
                + StringUtils.arrayToDelimitedString(params, "_");

    }
}
