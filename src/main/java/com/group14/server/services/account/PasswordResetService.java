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
        String normalized = username.strip().toLowerCase(Locale.ROOT);
        // Same admission behavior for existing and nonexistent names. Bounded across reconnects.
        synchronized(cooldowns) {
            Instant now=clock.instant(); cooldowns.values().removeIf(expiry -> !expiry.isAfter(now));
            if(cooldowns.containsKey(normalized) || cooldowns.size()>=4096) return;
            cooldowns.put(normalized,now.plusSeconds(60));
        }
        UserDao.Credentials snapshot;
        try(var c=database.openConnection()) { snapshot=users.findByUsername(c,username.strip()).orElse(null); }
        // Equal BCrypt work for unknown identities; no password material returned or logged.
        byte[] random=new byte[24]; new SecureRandom().nextBytes(random);
        String generated=Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        String hash=BCrypt.hashpw(generated,BCrypt.gensalt(12));
        if(snapshot==null || snapshot.deleted() || !"ACTIVE".equals(snapshot.identity().status())
            || !snapshot.identity().email().equalsIgnoreCase(email.strip())) return;
        int id=snapshot.identity().userId(); UUID request=UUID.randomUUID();
        boolean reserved=database.inTransaction(c -> {
            var current=users.findForPasswordChange(c,id,true).orElse(null);
            if(current==null || current.deleted() || !"ACTIVE".equals(current.identity().status())
                || current.authVersion()!=snapshot.authVersion() || !current.identity().email().equalsIgnoreCase(email.strip())) return false;
            pending.reserve(c,id,request,hash,current.authVersion(),clock.instant().plusSeconds(600)); return true;
        });
        if(!reserved) return;
        try { mailer.send(snapshot.identity().email(),generated); }
        catch(Exception failure) {
            if(failure instanceof InterruptedException) Thread.currentThread().interrupt();
            // Ambiguous SMTP failure leaves the reservation disabled and preserves the old password.
            System.err.println("[WARN] Reset delivery unavailable; current password preserved."); return;
        }
        database.inTransaction(c -> {
            users.findForPasswordChange(c,id,true); // same account -> pending lock order as login
            pending.delivered(c,id,request); return null;
        });
    }
}
