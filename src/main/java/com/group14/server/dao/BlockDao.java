package com.group14.server.dao;

import com.group14.server.models.BlockDirectory.Entry;
import java.sql.*;
import java.util.*;

/** Ownership predicates never accept a client-supplied blocker ID. Caller owns user locks/transaction. */
public final class BlockDao {
    public boolean owned(Connection c,int actor,int target) throws SQLException {
        try(var s=c.prepareStatement("SELECT 1 FROM public.user_blocks WHERE blocker_id=? AND blocked_id=?")) {
            s.setInt(1,actor);s.setInt(2,target);try(var r=s.executeQuery()){return r.next();}
        }
    }
    /** Authorization callers must hold ordered user locks through the protected write. */
    public boolean blockedEitherWay(Connection c,int a,int b) throws SQLException {
        try(var s=c.prepareStatement("SELECT 1 FROM public.user_blocks WHERE (blocker_id=? AND blocked_id=?) OR (blocker_id=? AND blocked_id=?)")) {
            s.setInt(1,a);s.setInt(2,b);s.setInt(3,b);s.setInt(4,a);try(var r=s.executeQuery()){return r.next();}
        }
    }
    public void add(Connection c,int actor,int target) throws SQLException {
        // Existing V1 function deletes friendship + inserts this direction in the same transaction.
        try(var s=c.prepareStatement("SELECT public.block_user(?,?)")){s.setInt(1,actor);s.setInt(2,target);s.execute();}
    }
    public boolean remove(Connection c,int actor,int target) throws SQLException {
        try(var s=c.prepareStatement("DELETE FROM public.user_blocks WHERE blocker_id=? AND blocked_id=?")) {
            s.setInt(1,actor);s.setInt(2,target);return s.executeUpdate()==1;
        }
    }
    public List<Entry> list(Connection c,int actor,String query,int after,int limit) throws SQLException {
        String sql="SELECT u.user_id,u.username,u.full_name FROM public.user_blocks b JOIN public.users u ON u.user_id=b.blocked_id "
                +"WHERE b.blocker_id=? AND b.blocked_id>? AND (strpos(lower(u.username),lower(?))>0 OR strpos(lower(u.full_name),lower(?))>0) ORDER BY b.blocked_id LIMIT ?";
        try(var s=c.prepareStatement(sql)) {
            s.setInt(1,actor);s.setInt(2,after);s.setString(3,query);s.setString(4,query);s.setInt(5,limit);
            List<Entry> result=new ArrayList<>();try(var r=s.executeQuery()){while(r.next())result.add(new Entry(r.getInt(1),r.getString(2),r.getString(3)));}return result;
        }
    }
}
