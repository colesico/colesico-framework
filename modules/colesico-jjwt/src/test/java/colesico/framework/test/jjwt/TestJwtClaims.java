package colesico.framework.test.jjwt;

import colesico.framework.jjwt.*;
import colesico.framework.security.Identity;
import colesico.framework.security.authentication.AuthenticationOutcome;
import io.jsonwebtoken.Claims;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class TestJwtClaims {

    private static class FakeClient implements JwtClient {
        String access;
        String refresh;
        boolean refreshRequested;
        boolean cleared;

        @Override
        public void populateTokens(String accessToken, String refreshToken) {
            this.access = accessToken;
            this.refresh = refreshToken;
        }

        @Override
        public String readAccessToken() {
            return access;
        }

        @Override
        public String readRefreshToken() {
            return refresh;
        }

        @Override
        public void askRefreshToken() {
            refreshRequested = true;
        }

        @Override
        public void clearTokens() {
            cleared = true;
            access = null;
            refresh = null;
        }
    }

    private static JwtConfigPrototype config() {
        return new JwtConfigPrototype() {
            @Override
            public String accessSecret() {
                return "access-secret-access-secret-access-secret";
            }

            @Override
            public String refreshSecret() {
                return "refresh-secret-refresh-secret-refresh-secret";
            }
        };
    }

    private static Map<String, Object> claims() {
        Map<String, Object> claims = new HashMap<>();
        claims.put(Identity.ROLES_CLAIM, Set.of("ADMIN", "USER"));
        return claims;
    }

    @Test
    public void rolesSurviveAccessTokenRoundTrip() {
        var utils = new JwtTokenUtils(config());
        var client = new FakeClient();
        JwtAuthenticator auth = new JwtAuthenticator(utils, client) {
        };

        var login = auth.authenticate(new JwtLoginMessage("alice", claims()));
        Assert.assertTrue(login instanceof AuthenticationOutcome.Success);
        Assert.assertTrue(((Identity) ((AuthenticationOutcome.Success) login).identity()).hasRole("ADMIN"));

        client.access = null; // emulate next request without credentials in message
        client.access = utils.createAccessToken("alice", claims());
        var authenticated = auth.authenticate(null);
        Assert.assertTrue(authenticated instanceof AuthenticationOutcome.Success);
        Identity identity = ((AuthenticationOutcome.Success) authenticated).identity();
        Assert.assertTrue(identity.hasRole("ADMIN"));
        Assert.assertTrue(identity.hasRole("USER"));

        Claims parsed = utils.parseAccessToken(client.access);
        Assert.assertNotNull(parsed.get(Identity.ROLES_CLAIM));
    }

    @Test
    public void rolesSurviveRefresh() {
        var utils = new JwtTokenUtils(config());
        var client = new FakeClient();
        JwtAuthenticator auth = new JwtAuthenticator(utils, client) {
        };

        Assert.assertTrue(auth.authenticate(new JwtLoginMessage("alice", claims())) instanceof AuthenticationOutcome.Success);

        // emulate expired access token removed by browser, refresh token remains
        client.access = null;
        var refreshed = auth.authenticate(null);
        Assert.assertTrue(refreshed instanceof AuthenticationOutcome.Success);
        Identity identity = ((AuthenticationOutcome.Success) refreshed).identity();
        Assert.assertTrue(identity.hasRole("ADMIN"));
        Assert.assertTrue(identity.hasRole("USER"));

        Claims parsed = utils.parseAccessToken(client.access);
        Assert.assertNotNull(parsed.get(Identity.ROLES_CLAIM));
    }
}
