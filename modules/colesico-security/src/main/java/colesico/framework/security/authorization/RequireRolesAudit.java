/*
 * Copyright © 2014-2025 Vladlen V. Larionov and others as noted.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package colesico.framework.security.authorization;

import colesico.framework.security.Identity;
import colesico.framework.security.SecurityManager;
import colesico.framework.service.interception.InvocationContext;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Arrays;

/**
 * Checks that the current identity has at least one of the required roles.
 */
@Singleton
public final class RequireRolesAudit implements AuditInterceptor {

    private final SecurityManager securityManager;

    @Inject
    public RequireRolesAudit(SecurityManager securityManager) {
        this.securityManager = securityManager;
    }

    @Override
    public Object intercept(InvocationContext context, Object options) {
        Identity identity = securityManager.requireIdentity();

        String[] roles = options instanceof String[] value ? value : new String[0];
        for (String role : roles) {
            if (role != null && identity.hasRole(role)) {
                return context.proceed();
            }
        }

        throw new UnauthorizedException("None of required roles found: " + Arrays.toString(roles));
    }
}
