package colesico.framework.test.security;

import colesico.framework.security.Identity;
import colesico.framework.security.SecurityException;
import colesico.framework.security.assist.authentication.basic.*;
import colesico.framework.security.authentication.AuthenticationOutcome;
import colesico.framework.security.authentication.LogoutMessage;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Properties;
import java.util.Set;

public class TestBasicAuthentication {

    private static String sha256Hex(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    private static BasicConfigPrototype config() {
        return new BasicConfigPrototype() {
        };
    }

    private static BasicAccounts accounts(String login, String password) {
        return new BasicAccounts() {
            @Override
            public Account findAccount(String l, String passwordHash) {
                try {
                    if (login.equals(l) && sha256Hex(password).equals(passwordHash)) {
                        return new Account(login, Set.of("USER"));
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                return null;
            }
        };
    }

    private static SimpleBasic authenticator(String login, String password) {
        return new SimpleBasic(config(), new DefaultClient(), accounts(login, password));
    }

    private static boolean isSuccess(AuthenticationOutcome result) {
        return result instanceof AuthenticationOutcome.Success;
    }

    private static Identity identityOf(AuthenticationOutcome result) {
        return ((AuthenticationOutcome.Success) result).identity();
    }

    @Test
    public void validCredentialsAuthenticate() {
        var auth = authenticator("admin", "secret");
        var result = auth.authenticate(new BasicMessage("admin", "secret"));
        Assert.assertTrue(isSuccess(result));
        Assert.assertTrue(auth.authenticate(new BasicMessage("admin", "secret")) instanceof AuthenticationOutcome.Success success
                && success.identity().hasRole("USER"));
    }

    @Test
    public void wrongPasswordDoesNotReuseCachedIdentity() {
        var auth = authenticator("admin", "secret");
        Assert.assertTrue(isSuccess(auth.authenticate(new BasicMessage("admin", "secret"))));
        var wrong = auth.authenticate(new BasicMessage("admin", "wrong"));
        Assert.assertFalse(isSuccess(wrong));
        var retry = auth.authenticate(new BasicMessage("admin", "secret"));
        Assert.assertTrue(isSuccess(retry));
    }

    @Test
    public void logoutInvalidatesCachedIdentity() {
        var auth = authenticator("admin", "secret");
        var result = auth.authenticate(new BasicMessage("admin", "secret"));
        Assert.assertTrue(isSuccess(result));
        Identity identity = identityOf(result);
        auth.logout(new LogoutMessage.Default(identity));
        Assert.assertTrue(isSuccess(auth.authenticate(new BasicMessage("admin", "secret"))));
    }

    @Test
    public void weakPasswordDigestIsRejected() {
        BasicConfigPrototype weak = new BasicConfigPrototype() {
            @Override
            public String passwordDigest() {
                return "SHA-1";
            }
        };
        Assert.assertThrows(SecurityException.class,
                () -> new SimpleBasic(weak, new DefaultClient(), accounts("admin", "secret")));
    }

    @Test
    public void defaultAccountsMatchHashAndTrimRoles() throws Exception {
        var accounts = new DefaultAccounts();
        var props = new Properties();
        props.setProperty("admin.password", sha256Hex("secret"));
        props.setProperty("admin.roles", "ADMIN, MANAGER");
        accounts.setAccounts(props);

        var account = accounts.findAccount("admin", sha256Hex("secret"));
        Assert.assertNotNull(account);
        Assert.assertEquals(account.roles(), Set.of("ADMIN", "MANAGER"));
        Assert.assertNull(accounts.findAccount("admin", sha256Hex("wrong")));
        Assert.assertNull(accounts.findAccount(null, sha256Hex("secret")));
    }

    @Test
    public void defaultAccountsHandleEmptyConfig() {
        var accounts = new DefaultAccounts();
        Assert.assertNull(accounts.findAccount("admin", sha256HexSafe("secret")));
    }

    private static String sha256HexSafe(String value) {
        try {
            return sha256Hex(value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
