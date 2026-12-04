package com.group14.server.dao;

import com.group14.server.models.LlmContext;
import java.sql.*;
import java.util.*;

public final class LlmContextDao {
    /** Read eligibility and encryption together; locking follows users -> groups -> conversations. */
    public Boolean allowed(Connection c,int actor,long conversation) throws SQLException {
        Integer group;
        try(var s=c.prepareStatement("SELECT group_id FROM public.conversations WHERE conversation_id=?")) {
            s.setLong(1,conversation);
            try(var r=s.executeQuery()){if(!r.next())return null;group=r.getObject(1,Integer.class);}
        }
        // Membership mutations also take the group row lock through lock_member_groups.
        // Wait before reading authorization, then observe their committed state in the next statement.
        if(group!=null)try(var s=c.prepareStatement("SELECT group_id FROM public.chat_groups WHERE group_id=? FOR SHARE")){
            s.setInt(1,group);try(var r=s.executeQuery()){if(!r.next())return null;}
        }
        try(var s=c.prepareStatement("SELECT group_id FROM public.conversations WHERE conversation_id=? FOR SHARE")){
            s.setLong(1,conversation);
            try(var r=s.executeQuery()){if(!r.next() || !Objects.equals(group,r.getObject(1,Integer.class)))return null;}
        }
        try(var s=c.prepareStatement("SELECT user_id FROM public.conversation_participants WHERE conversation_id=? AND user_id=? FOR SHARE")){
            s.setLong(1,conversation);s.setInt(2,actor);try(var r=s.executeQuery()){if(!r.next())return null;}
        }
        try(var s=c.prepareStatement("SELECT g.is_encrypted FROM public.conversations v LEFT JOIN public.chat_groups g USING(group_id) "
            + "WHERE v.conversation_id=? AND EXISTS(SELECT 1 FROM public.eligible_senders e WHERE e.conversation_id=v.conversation_id AND e.user_id=?)")) {
            s.setLong(1,conversation);s.setInt(2,actor);
            try(var r=s.executeQuery()){return r.next()?r.getBoolean(1):null;}
        }
    }
    public List<LlmContext> recent(Connection c,int actor,long conversation) throws SQLException {
        try(var s=c.prepareStatement("SELECT message_id,sender_id,left(content,600) AS body FROM public.visible_messages(?,?) WHERE NOT is_encrypted ORDER BY message_id DESC LIMIT 10")) {
            s.setInt(1,actor);s.setLong(2,conversation);
            try(var r=s.executeQuery()){
                var rows=new ArrayList<LlmContext>();
                while(r.next())rows.add(new LlmContext(r.getLong(1),r.getInt(2),r.getString(3)));
                Collections.reverse(rows);return List.copyOf(rows);
            }
        }
    }
    public List<LlmContext> selected(Connection c,int actor,long conversation,List<Long> ids) throws SQLException {
        if(ids.isEmpty())return List.of();
        try(var s=c.prepareStatement("SELECT message_id,sender_id,left(content,600) FROM public.visible_messages(?,?) "
            + "WHERE NOT is_encrypted AND message_id=ANY(?) ORDER BY message_id")) {
            s.setInt(1,actor);s.setLong(2,conversation);
            Array array=c.createArrayOf("bigint",ids.toArray());
            try { s.setArray(3,array);
                try(var r=s.executeQuery()){
                    var rows=new ArrayList<LlmContext>();
                    while(r.next())rows.add(new LlmContext(r.getLong(1),r.getInt(2),r.getString(3)));
                    return List.copyOf(rows);
                }
            } finally { array.free(); }
        }
    }
}
