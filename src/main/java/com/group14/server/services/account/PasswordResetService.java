package com.group14.server.services.account;

import com.group14.server.dao.*;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.SQLException;
import java.time.*;
import java.security.SecureRandom;
import java.util.*;
import org.mindrot.jbcrypt.BCrypt;

/** Reserve -> SMTP (no DB lock) -> enable the exact reservation. Old password remains valid. */
public final class PasswordResetService {
    private final JdbcDatabase database;
    private final ResetMailer mailer;
    private final Clock clock;
    private final UserDao users = new UserDao();
    private final PasswordResetDao pending = new PasswordResetDao();
    private final Map<String,Instant> cooldowns = new HashMap<>();
    public PasswordResetService(JdbcDatabase database,ResetMailer mailer) { this(database,mailer,Clock.systemUTC()); }
    public PasswordResetService(JdbcDatabase database,ResetMailer mailer,Clock clock) {
        this.database=database; this.mailer=mailer; this.clock=clock;
    }
    public void request(String username,String email) throws SQLException {
        if (username==null || username.isBlank() || username.length()>100 || email==null || email.length()>254
            || username.indexOf('\0')>=0 || email.indexOf('\0')>=0)
            throw new IllegalArgumentException("Invalid reset fields");
        if (!admit(username)) return;
        UserDao.Credentials snapshot;
        try(var c=database.openConnection()) { snapshot=users.findByUsername(c,username.strip()).orElse(null); }
        deliver(snapshot, email.strip(), null);
    }

    /** The admin service supplies a transaction-scoped authorization and account lookup. */
    public boolean requestForAdmin(JdbcDatabase.SqlWork<UserDao.Credentials> authorizedTarget) throws SQLException {
        var account = database.inTransaction(Objects.requireNonNull(authorizedTarget));
        if (!admit(account.identity().username())) return false;
        return deliver(account, account.identity().email(), authorizedTarget);
    }

    private boolean admit(String username) {
        String normalized = username.strip().toLowerCase(Locale.ROOT);
        // Same admission behavior for existing and nonexistent names. Bounded across reconnects.
        synchronized(cooldowns) {
            Instant now=clock.instant(); cooldowns.values().removeIf(expiry -> !expiry.isAfter(now));
            if(cooldowns.containsKey(normalized) || cooldowns.size()>=4096) return false;
            cooldowns.put(normalized,now.plusSeconds(60));
            return true;
        }
    }

    private boolean deliver(UserDao.Credentials snapshot, String email,
                            JdbcDatabase.SqlWork<UserDao.Credentials> authorizedTarget) throws SQLException {
        // Equal BCrypt work for unknown identities; no password material returned or logged.
        byte[] random=new byte[24]; new SecureRandom().nextBytes(random);
        String generated=Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        String hash=BCrypt.hashpw(generated,BCrypt.gensalt(12));
        if(snapshot==null || snapshot.deleted() || !"ACTIVE".equals(snapshot.identity().status())
            || !snapshot.identity().email().equalsIgnoreCase(email)) return false;
        int id=snapshot.identity().userId(); UUID request=UUID.randomUUID();
        boolean reserved=database.inTransaction(c -> {
            var current=authorizedTarget==null ? users.findForPasswordChange(c,id,true).orElse(null)
                    : authorizedTarget.execute(c);
            if(current==null || current.deleted() || !"ACTIVE".equals(current.identity().status())
                || current.identity().userId()!=id || current.authVersion()!=snapshot.authVersion()
                || !current.identity().email().equals(snapshot.identity().email())
                || !current.identity().username().equals(snapshot.identity().username())) return false;
            pending.reserve(c,id,request,hash,current.authVersion(),clock.instant().plusSeconds(600)); return true;
        });
        if(!reserved) return false;
        try { mailer.send(snapshot.identity().email(),generated); }
        catch(Exception failure) {
            if(failure instanceof InterruptedException) Thread.currentThread().interrupt();
            // Ambiguous SMTP failure leaves the reservation disabled and preserves the old password.
            System.err.println("[WARN] Reset delivery unavailable; current password preserved."); return false;
        }
        return database.inTransaction(c -> {
            if (authorizedTarget!=null) authorizedTarget.execute(c);
            else users.findForPasswordChange(c,id,true);
            return pending.delivered(c,id,request);
        });
    }
}
