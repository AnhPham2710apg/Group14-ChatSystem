package com.group14.server.dao;

import java.sql.*;
import java.time.Instant;
import java.util.UUID;

public final class PasswordResetDao {
    public record Pending(UUID requestId, String hash, long version, Instant expiresAt, boolean delivered) {
        @Override public String toString() { return "Pending[redacted]"; }
    }
    public Pending find(Connection c, int userId) throws SQLException {
        try (var s = c.prepareStatement("SELECT * FROM public.password_reset_pending WHERE user_id=?")) {
            s.setInt(1,userId);
            try (var r = s.executeQuery()) {
                return r.next() ? new Pending(r.getObject("request_id",UUID.class),r.getString("password_hash"),
                    r.getLong("auth_version"),r.getTimestamp("expires_at").toInstant(),r.getBoolean("delivered")) : null;
            }
        }
    }
    public void reserve(Connection c,int userId,UUID request,String hash,long version,Instant expires) throws SQLException {
        try (var s = c.prepareStatement("INSERT INTO public.password_reset_pending(user_id,request_id,password_hash,auth_version,expires_at) VALUES(?,?,?,?,?) "
            + "ON CONFLICT(user_id) DO UPDATE SET request_id=excluded.request_id,password_hash=excluded.password_hash,auth_version=excluded.auth_version,expires_at=excluded.expires_at,delivered=false")) {
            s.setInt(1,userId); s.setObject(2,request); s.setString(3,hash); s.setLong(4,version); s.setTimestamp(5,Timestamp.from(expires)); s.executeUpdate();
        }
    }
    public boolean delivered(Connection c,int userId,UUID request) throws SQLException {
        try (var s = c.prepareStatement("UPDATE public.password_reset_pending SET delivered=true WHERE user_id=? AND request_id=? AND expires_at>clock_timestamp()")) {
            s.setInt(1,userId); s.setObject(2,request); return s.executeUpdate()==1;
        }
    }
}
