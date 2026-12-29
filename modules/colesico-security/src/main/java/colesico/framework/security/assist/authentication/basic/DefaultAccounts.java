package colesico.framework.security.assist.authentication.basic;

import colesico.framework.config.Config;
import colesico.framework.config.FromSource;
import colesico.framework.config.UseFileSource;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Config
@UseFileSource(bindAll = false, file = "accounts.properties", optional = true)
public class DefaultAccounts implements BasicAccounts {

    protected static final String PASSWORD_SUFFIX = ".password";
    protected static final String ROLES_SUFFIX = ".roles";

    /**
     * Format:
     * <p>
     * admin.password=&lt;password hash in hex&gt;
     * admin.roles=ADMIN,MANAGER
     * <p>
     * user1.password=&lt;password hash in hex&gt;
     * user1.roles=USER,GUEST
     */
    @FromSource
    private volatile Properties accounts;

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    @Override
    public BasicAccounts.Account findAccount(String login, String passwordHash) {
        if (login == null || passwordHash == null) {
            return null;
        }
        var entry = getEntry(login);
        if (entry == null) {
            return null;
        }
        if (!constantTimeEquals(entry.password(), passwordHash)) {
            return null;
        }
        return new Account(login, entry.roles());
    }

    private Entry getEntry(String login) {
        var entry = entries.get(login);
        if (entry != null) {
            return entry;
        }
        Properties props = accounts;
        if (props == null) {
            return null;
        }
        String password = props.getProperty(login + PASSWORD_SUFFIX);
        if (password == null) {
            return null;
        }
        Set<String> roles;
        String rolesStr = props.getProperty(login + ROLES_SUFFIX);
        if (rolesStr != null) {
            roles = Arrays.stream(rolesStr.split(","))
                    .map(String::trim)
                    .filter(role -> !role.isEmpty())
                    .collect(Collectors.toUnmodifiableSet());
        } else {
            roles = Set.of();
        }
        entry = new Entry(login, password, roles);
        entries.put(login, entry);
        return entry;
    }

    public void setAccounts(Properties accounts) {
        this.accounts = accounts;
        entries.clear();
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    public record Entry(String login, String password, Set<String> roles) {
    }
}
