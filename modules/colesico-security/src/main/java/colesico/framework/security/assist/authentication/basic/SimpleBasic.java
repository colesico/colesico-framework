package colesico.framework.security.assist.authentication.basic;

import colesico.framework.security.Identity;
import colesico.framework.security.SecurityException;
import colesico.framework.security.authentication.IssuedIdentity;
import colesico.framework.security.authentication.Authenticator;
import colesico.framework.security.authentication.AuthenticationOutcome;
import colesico.framework.security.authentication.LogoutMessage;
import colesico.framework.security.internal.BasicAuthProducer;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Simple basic authenticator
 *
 * @see BasicAuthProducer
 */
@Singleton
public class SimpleBasic implements Authenticator<BasicMessage, LogoutMessage> {

    private static final Set<String> ALLOWED_DIGESTS = Set.of(
            "SHA-256",
            "SHA-384",
            "SHA-512",
            "SHA-512/256",
            "SHA3-256",
            "SHA3-384",
            "SHA3-512"
    );

    /**
     * Authentication flow config
     */
    protected final BasicConfigPrototype config;

    /**
     * Accounts storage
     */
    protected final BasicAccounts accounts;

    /**
     * Client API
     */
    protected final BasicClient client;

    /**
     * Authenticated identities bound to the credential digest they were issued for
     */
    protected final Map<String, CachedIdentity> authenticated;

    private final String passwordDigest;

    @Inject
    public SimpleBasic(BasicConfigPrototype config,
                       BasicClient client,
                       BasicAccounts accounts) {

        this.config = Objects.requireNonNull(config, "Basic config is null");
        this.accounts = Objects.requireNonNull(accounts, "Basic accounts is null");
        this.client = Objects.requireNonNull(client, "Basic client is null");

        this.passwordDigest = resolveDigest(config.passwordDigest());

        Integer maxAuthenticated = config.maxAuthenticated();
        if (maxAuthenticated == null || maxAuthenticated < 1) {
            throw new SecurityException("maxAuthenticated must be positive: " + maxAuthenticated);
        }

        authenticated = Collections.synchronizedMap(
                new LinkedHashMap<>(100, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<String, CachedIdentity> eldest) {
                        return size() > maxAuthenticated;
                    }
                }
        );
    }

    protected String encodePassword(byte[] passwordHash) {
        return HexFormat.of().formatHex(passwordHash);
    }

    protected String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance(passwordDigest);
            return encodePassword(digest.digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new SecurityException("Password digest is not available: " + passwordDigest, ex);
        }
    }

    protected Identity performAuth(BasicMessage request) {
        if (request == null || isEmpty(request.login()) || request.password() == null) {
            return null;
        }
        return performAuth(request.login(), hashPassword(request.password()));
    }

    protected Identity performAuth(String login, String passwordEnc) {
        BasicAccounts.Account account = accounts.findAccount(login, passwordEnc);
        if (account == null) {
            return null;
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put(Identity.ROLES_CLAIM, account.roles());
        return IssuedIdentity.of(this, login, claims);
    }

    @Override
    public AuthenticationOutcome authenticate(BasicMessage message) {

        if (message == null) {
            message = client.message();
        }

        if (message == null) {
            var realm = config.realm();
            if (realm != null) {
                client.challenge(realm);
                return AuthenticationOutcome.stage("CredentialsRequired");
            } else {
                return AuthenticationOutcome.bypass("NoRealmProvided");
            }
        }

        String login = message.login();
        if (isEmpty(login) || message.password() == null) {
            return AuthenticationOutcome.failure("InvalidCredentials");
        }

        String passwordEnc = hashPassword(message.password());

        CachedIdentity cached = authenticated.get(login);
        if (cached != null) {
            if (constantTimeEquals(cached.passwordDigest(), passwordEnc)) {
                return AuthenticationOutcome.success(cached.identity());
            }
            authenticated.remove(login);
        }

        Identity identity = performAuth(login, passwordEnc);
        if (identity != null) {
            authenticated.put(login, new CachedIdentity(passwordEnc, identity));
            return AuthenticationOutcome.success(identity);
        }

        return AuthenticationOutcome.failure("InvalidCredentials");
    }

    @Override
    public void logout(LogoutMessage message) {
        if (message == null || message.identity() == null) {
            throw new SecurityException("Logout message is null");
        }
        authenticated.remove(message.identity().id());
        client.logout(message.identity());
    }

    private static String resolveDigest(String algorithm) {
        if (isEmpty(algorithm)) {
            throw new SecurityException("Password digest algorithm is not configured");
        }
        String normalized = algorithm.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_DIGESTS.contains(normalized)) {
            throw new SecurityException("Unsupported or weak password digest: " + algorithm + ". Allowed: " + ALLOWED_DIGESTS);
        }
        try {
            return MessageDigest.getInstance(normalized).getAlgorithm();
        } catch (NoSuchAlgorithmException ex) {
            throw new SecurityException("Unsupported password digest: " + normalized, ex);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }

    private record CachedIdentity(String passwordDigest, Identity identity) {
    }

}
