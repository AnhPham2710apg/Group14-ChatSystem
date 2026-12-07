package com.group14.server.dao;

import java.sql.*;
import java.util.*;

/** SQL for regular group sends; lock order is users -> group -> conversation. */
public final class GroupMessageDao {
    public record State(int groupId,boolean encrypted,boolean closed,boolean ownerActive,boolean member,boolean participant) {}
    public Integer groupId(Connection c,long conversation)throws SQLException{
        try(var s=c.prepareStatement("SELECT group_id FROM conversations WHERE conversation_id=? AND type='GROUP'")){s.setLong(1,conversation);try(var r=s.executeQuery()){return r.next()?r.getInt(1):null;}}
    }
    public List<Integer> users(Connection c,int group,int actor)throws SQLException{
        try(var s=c.prepareStatement("SELECT user_id FROM group_members WHERE group_id=? UNION SELECT ? ORDER BY user_id")){s.setInt(1,group);s.setInt(2,actor);var out=new ArrayList<Integer>();try(var r=s.executeQuery()){while(r.next())out.add(r.getInt(1));}return out;}
    }
    public boolean lockGroup(Connection c,int group)throws SQLException{
        try(var s=c.prepareStatement("SELECT group_id FROM chat_groups WHERE group_id=? FOR SHARE")){s.setInt(1,group);try(var r=s.executeQuery()){return r.next();}}
    }
    public State lockConversation(Connection c,long conversation,int group,int actor)throws SQLException{
        try(var s=c.prepareStatement("SELECT conversation_id FROM conversations WHERE conversation_id=? AND group_id=? FOR SHARE")){s.setLong(1,conversation);s.setInt(2,group);try(var r=s.executeQuery()){if(!r.next())return null;}}
        try(var s=c.prepareStatement("""
            SELECT g.is_encrypted,g.closed_at IS NOT NULL,
              EXISTS(SELECT 1 FROM group_members m JOIN users u USING(user_id) WHERE m.group_id=g.group_id AND m.role='OWNER' AND u.status='ACTIVE' AND u.deleted_at IS NULL),
              EXISTS(SELECT 1 FROM group_members m WHERE m.group_id=g.group_id AND m.user_id=?),
              EXISTS(SELECT 1 FROM conversation_participants p WHERE p.conversation_id=? AND p.user_id=? AND p.history_visible_through_message_id IS NULL)
            FROM chat_groups g WHERE g.group_id=?
            """)){s.setInt(1,actor);s.setLong(2,conversation);s.setInt(3,actor);s.setInt(4,group);try(var r=s.executeQuery()){return r.next()?new State(group,r.getBoolean(1),r.getBoolean(2),r.getBoolean(3),r.getBoolean(4),r.getBoolean(5)):null;}}
    }
}
