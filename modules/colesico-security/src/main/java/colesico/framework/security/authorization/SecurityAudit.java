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

import java.lang.annotation.*;

/**
 * Defines a security auditor to check authorities on method invocation.
 * <p>
 * The annotation is repeatable: several auditors can be declared on the same
 * method or class, each in its own {@code @SecurityAudit} annotation.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
@Inherited
@Documented
@Repeatable(SecurityAudits.class)
public @interface SecurityAudit {

    /**
     * Auditor to be invoked
     */
    Class<? extends AuditInterceptor> value();

    /**
     * Parameters to be passed to the auditor
     */
    String[] params() default {};
}
