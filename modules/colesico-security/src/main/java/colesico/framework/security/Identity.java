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

package colesico.framework.security;

import colesico.framework.security.authentication.IssuedIdentity;

import java.util.*;

/**
 * Represents a verified security subject.
 * <p>
 * An Identity is the final result of the authentication process. It encapsulates
 * the subject's unique identifier and a set of claims (attributes and permissions)
 * describing the entity's properties and authorities.
 * <p>
 * The framework provides a default implementation: {@link IssuedIdentity}
 */
public sealed interface Identity permits IssuedIdentity {

    /**
     * The claim key for the roles' holder.
     */
    String ROLES_CLAIM = "roles";

    /**
     * The claim key for the permissions' holder.
     */
    String PERMISSIONS_CLAIM = "permissions";

    /**
     * Returns the unique identifier of this identity (e.g., UUID, strategy, or numeric ID).
     */
    String id();

    default String getId() {
        return id();
    }

    default Long longId() {
        if (id() == null || id().isEmpty()) {
            return null;
        }

        return Long.valueOf(id().trim());
    }

    /**
     * Returns a map of all claims associated with this identity.
     */
    Map<String, Object> claims();

    default Map<String, Object> getClaims() {
        return claims();
    }

    /**
     * Retrieves a claim by its key and casts it to the specified type.
     */
    default <C> Optional<C> claim(String key, Class<C> clazz) {
        return Optional.ofNullable((C) claims().get(key));
    }

    /**
     * Provides built-in support for Roles (RBAC).
     */
    default Set<String> roles() {
        var rolesClaim = claims().get(ROLES_CLAIM);
        if (rolesClaim == null) {
            return Collections.emptySet();
        }
        return rolesClaim instanceof Set<?> set
                ? (Set<String>) set
                : new HashSet<>((Collection<String>) rolesClaim);
    }

    /**
     * Checks if the identity has the specified role.
     */
    default boolean hasRole(String role) {
        return roles().contains(role);
    }

}