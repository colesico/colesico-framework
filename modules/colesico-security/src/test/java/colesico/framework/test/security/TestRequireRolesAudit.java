package colesico.framework.test.security;

import colesico.framework.security.Identity;
import colesico.framework.security.SecurityManager;
import colesico.framework.security.authentication.*;
import colesico.framework.security.authorization.RequireRolesAudit;
import colesico.framework.security.authorization.UnauthorizedException;
import colesico.framework.service.interception.InterceptorsChain;
import colesico.framework.service.interception.InvocationContext;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;

public class TestRequireRolesAudit {

    private static SecurityManager manager(Identity identity) {
        return new SecurityManager() {
            @Override
            public <A extends AuthenticationMessage> AuthenticationResult authenticate(Authenticator<A, ?> auth, A message) {
                throw new UnsupportedOperationException();
            }

            @Override
            public AuthenticationResult authenticate(Iterable<Authenticator<?, ?>> authenticators) {
                throw new UnsupportedOperationException();
            }

            @Override
            public AuthenticationResult authenticate() {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<Identity> identity() {
                return Optional.ofNullable(identity);
            }

            @Override
            public <R> R callAs(Callable<R> callable, Identity identity) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void logout(Identity identity) {
            }

            @Override
            public void logout() {
            }
        };
    }

    private static InvocationContext context() {
        InterceptorsChain chain = new InterceptorsChain();
        chain.add((ctx, options) -> "NEXT");
        return new InvocationContext(null, "method", new Object[0], chain);
    }

    private static Identity identity(String... roles) {
        return IssuedIdentity.of("user", Map.of(Identity.ROLES_CLAIM, Set.of(roles)));
    }

    @Test
    public void grantsWhenAnyRoleMatches() {
        var audit = new RequireRolesAudit(manager(identity("USER")));
        Object result = audit.intercept(context(), new String[]{"ADMIN", "USER"});
        Assert.assertEquals(result, "NEXT");
    }

    @Test
    public void deniesWhenNoRoleMatches() {
        var audit = new RequireRolesAudit(manager(identity("USER")));
        Assert.assertThrows(UnauthorizedException.class,
                () -> audit.intercept(context(), new String[]{"ADMIN", "MANAGER"}));
    }

    @Test
    public void deniesWithoutIdentity() {
        var audit = new RequireRolesAudit(manager(null));
        Assert.assertThrows(UnauthorizedException.class,
                () -> audit.intercept(context(), new String[]{"ADMIN"}));
    }

    @Test
    public void deniesWhenNoRolesSpecified() {
        var audit = new RequireRolesAudit(manager(identity("ADMIN")));
        Assert.assertThrows(UnauthorizedException.class,
                () -> audit.intercept(context(), new String[0]));
    }
}
