package com.group14.server.dao;

import java.sql.*;

/** Caller locks both users in ascending ID order before locking/mutating their relationship. */
public final class FriendshipDao {
    public record Relation(int id, int first, int second, int requestedBy, String status) {
        public boolean contains(int actor) { return actor == first || actor == second; }
        public int peer(int actor) { return actor == first ? second : first; }
        public String relativeTo(int actor) {
            return status.equals("ACCEPTED") ? "FRIEND" : requestedBy == actor ? "PENDING_OUT" : "PENDING_IN";
        }
    }
    private static Relation read(ResultSet r) throws SQLException {
        return new Relation(r.getInt("id"),r.getInt("user_id1"),r.getInt("user_id2"),r.getInt("requested_by"),r.getString("status"));
    }
    public Relation byId(Connection c,int id,boolean lock) throws SQLException {
        try(var s=c.prepareStatement("SELECT id,user_id1,user_id2,requested_by,status FROM public.friendships WHERE id=?"+(lock?" FOR UPDATE":""))) {
            s.setInt(1,id);try(var rows=s.executeQuery()){return rows.next()?read(rows):null;}
        }
    }
    public Relation pair(Connection c,int actor,int peer) throws SQLException {
        try(var s=c.prepareStatement("SELECT id,user_id1,user_id2,requested_by,status FROM public.friendships WHERE user_id1=? AND user_id2=? FOR UPDATE")) {
            s.setInt(1,Math.min(actor,peer));s.setInt(2,Math.max(actor,peer));
            try(var rows=s.executeQuery()){return rows.next()?read(rows):null;}
        }
    }
    public boolean blocked(Connection c,int actor,int peer) throws SQLException {
        try(var s=c.prepareStatement("SELECT 1 FROM public.user_blocks WHERE (blocker_id=? AND blocked_id=?) OR (blocker_id=? AND blocked_id=?)")) {
            s.setInt(1,actor);s.setInt(2,peer);s.setInt(3,peer);s.setInt(4,actor);
            try(var rows=s.executeQuery()){return rows.next();}
        }
    }
    public Relation create(Connection c,int actor,int peer) throws SQLException {
        try(var s=c.prepareStatement("INSERT INTO public.friendships(user_id1,user_id2,requested_by,status) VALUES(?,?,?,'PENDING') RETURNING id,user_id1,user_id2,requested_by,status")) {
            s.setInt(1,Math.min(actor,peer));s.setInt(2,Math.max(actor,peer));s.setInt(3,actor);
            try(var rows=s.executeQuery()){if(!rows.next())throw new SQLException("Friendship insert returned no row.");return read(rows);}
        }
    }
    public Relation accept(Connection c,int id) throws SQLException {
        try(var s=c.prepareStatement("UPDATE public.friendships SET status='ACCEPTED' WHERE id=? AND status='PENDING' RETURNING id,user_id1,user_id2,requested_by,status")) {
            s.setInt(1,id);try(var rows=s.executeQuery()){if(!rows.next())throw new SQLException("Locked pending relationship disappeared.");return read(rows);}
        }
    }
    public void delete(Connection c,int id) throws SQLException {
        try(var s=c.prepareStatement("DELETE FROM public.friendships WHERE id=?")) {
            s.setInt(1,id);if(s.executeUpdate()!=1)throw new SQLException("Locked relationship disappeared.");
        }
    }
}
