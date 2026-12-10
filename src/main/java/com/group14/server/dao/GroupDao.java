package com.group14.server.dao;

import java.sql.*;
import java.time.OffsetDateTime;
import java.util.*;

public final class GroupDao {
    public record Group(int groupId,String name,boolean encrypted,OffsetDateTime closedAt,OffsetDateTime createdAt,String conversationId) {}
    public record Member(int userId,String username,String fullName,String role,String status,boolean deleted,OffsetDateTime joinedAt) {}
    public record Detail(Group group,List<Member> members) {}
    public record Page(List<Group> items,boolean hasMore,String nextCursor) {}
    public record Account(int id,String role,boolean available,long authVersion) {}
    public Map<Integer,Account> lockAccounts(Connection c,Collection<Integer> ids)throws SQLException{
        Map<Integer,Account> result=new LinkedHashMap<>();
        try(var s=c.prepareStatement("SELECT user_id,role,status,deleted_at,auth_version FROM public.users WHERE user_id=ANY(?) ORDER BY user_id FOR SHARE")){
            var array=c.createArrayOf("integer",ids.toArray());try{s.setArray(1,array);try(var r=s.executeQuery()){while(r.next())result.put(r.getInt(1),new Account(r.getInt(1),r.getString(2),r.getString(3).equals("ACTIVE")&&r.getObject(4)==null,r.getLong(5)));}}finally{array.free();}
        }return result;
    }
    public int createGroup(Connection c,String name,boolean encrypted)throws SQLException {try(var s=c.prepareStatement("INSERT INTO public.chat_groups(group_name,is_encrypted) VALUES(?,?) RETURNING group_id")){s.setString(1,name);s.setBoolean(2,encrypted);try(var r=s.executeQuery()){r.next();return r.getInt(1);}}}
    public void addMember(Connection c,int group,int user,String role)throws SQLException{try(var s=c.prepareStatement("INSERT INTO public.group_members(group_id,user_id,role) VALUES(?,?,?)")){s.setInt(1,group);s.setInt(2,user);s.setString(3,role);s.executeUpdate();}}
    public long createConversation(Connection c,int group)throws SQLException{try(var s=c.prepareStatement("INSERT INTO public.conversations(type,group_id) VALUES('GROUP',?) RETURNING conversation_id")){s.setInt(1,group);try(var r=s.executeQuery()){r.next();return r.getLong(1);}}}
    public boolean lockGroup(Connection c,int group)throws SQLException{try(var s=c.prepareStatement("SELECT group_id FROM public.chat_groups WHERE group_id=? AND closed_at IS NULL FOR UPDATE")){s.setInt(1,group);try(var r=s.executeQuery()){return r.next();}}}
    public boolean lockGroupForRead(Connection c,int group)throws SQLException{try(var s=c.prepareStatement("SELECT group_id FROM public.chat_groups WHERE group_id=? FOR SHARE")){s.setInt(1,group);try(var r=s.executeQuery()){return r.next();}}}
    public boolean member(Connection c,int group,int actor)throws SQLException{try(var s=c.prepareStatement("SELECT 1 FROM public.group_members WHERE group_id=? AND user_id=?")){s.setInt(1,group);s.setInt(2,actor);try(var r=s.executeQuery()){return r.next();}}}
    public void rename(Connection c,int group,String name)throws SQLException{try(var s=c.prepareStatement("UPDATE public.chat_groups SET group_name=? WHERE group_id=?")){s.setString(1,name);s.setInt(2,group);s.executeUpdate();}}
    public void setEncryption(Connection connection, int groupId, boolean enabled) throws SQLException {
        try (var statement = connection.prepareStatement("UPDATE public.chat_groups SET is_encrypted=? WHERE group_id=?")) {
            statement.setBoolean(1, enabled);
            statement.setInt(2, groupId);
            statement.executeUpdate();
        }
    }

    private static final String COLUMNS="g.group_id,g.group_name,g.is_encrypted,g.closed_at,g.created_at,c.conversation_id";
    private static Group map(ResultSet r)throws SQLException{return new Group(r.getInt("group_id"),r.getString("group_name"),r.getBoolean("is_encrypted"),r.getObject("closed_at",OffsetDateTime.class),r.getObject("created_at",OffsetDateTime.class),r.getString("conversation_id"));}
    public Group get(Connection c,int group)throws SQLException{try(var s=c.prepareStatement("SELECT "+COLUMNS+" FROM public.chat_groups g JOIN public.conversations c USING(group_id) WHERE g.group_id=?")){s.setInt(1,group);try(var r=s.executeQuery()){return r.next()?map(r):null;}}}
    public List<Member> members(Connection c,int group)throws SQLException{try(var s=c.prepareStatement("SELECT u.user_id,u.username,u.full_name,m.role,u.status,u.deleted_at,m.joined_at FROM public.group_members m JOIN public.users u USING(user_id) WHERE m.group_id=? ORDER BY CASE m.role WHEN 'OWNER' THEN 0 WHEN 'ADMIN' THEN 1 ELSE 2 END,m.joined_at,u.user_id")){s.setInt(1,group);List<Member> out=new ArrayList<>();try(var r=s.executeQuery()){while(r.next())out.add(new Member(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getObject(6)!=null,r.getObject(7,OffsetDateTime.class)));}return List.copyOf(out);}}
    public Page list(Connection c,Integer actor,String query,String sort,String cursor,int size)throws SQLException{
        if(size<1||size>100)throw new IllegalArgumentException("pageSize không hợp lệ");String order=sort==null?"NAME_ASC":sort;
        String expr=switch(order){case "NAME_ASC","NAME_DESC"->"lower(g.group_name)";case "CREATED_ASC","CREATED_DESC"->"g.created_at";default->throw new IllegalArgumentException("sort không hợp lệ");};boolean desc=order.endsWith("DESC");String type=order.startsWith("NAME")?"text":"timestamptz";
        List<String> w=new ArrayList<>();List<Object> a=new ArrayList<>();if(actor!=null){w.add("EXISTS (SELECT 1 FROM public.group_members m WHERE m.group_id=g.group_id AND m.user_id=?)");a.add(actor);}if(query!=null&&!query.isBlank()){if(query.length()>100)throw new IllegalArgumentException("query quá dài");w.add("g.group_name ILIKE ? ESCAPE '\\'");a.add("%"+query.replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"%");}
        if(cursor!=null&&!cursor.isBlank()){try{if(cursor.length()>2048)throw new IllegalArgumentException();String[] parts=cursor.split(":",3);if(parts.length!=3||!parts[0].equals(order))throw new IllegalArgumentException();int id=Integer.parseInt(parts[1]);if(id<=0)throw new IllegalArgumentException();String k=new String(Base64.getUrlDecoder().decode(parts[2]),java.nio.charset.StandardCharsets.UTF_8);if(type.equals("timestamptz"))OffsetDateTime.parse(k);w.add("("+expr+", g.group_id)"+(desc?"<":">")+"(CAST(? AS "+type+"),?)");a.add(k);a.add(id);}catch(RuntimeException e){throw new IllegalArgumentException("cursor không hợp lệ");}}
        String direction=desc?" DESC":" ASC";a.add(size+1);String sql="SELECT "+COLUMNS+", "+expr+" AS sort_key FROM public.chat_groups g JOIN public.conversations c USING(group_id)"+(w.isEmpty()?"":" WHERE "+String.join(" AND ",w))+" ORDER BY "+expr+direction+",g.group_id"+direction+" LIMIT ?";
        List<Group> rows=new ArrayList<>();boolean more=false;String next=null;try(var s=c.prepareStatement(sql)){for(int i=0;i<a.size();i++)s.setObject(i+1,a.get(i));try(var r=s.executeQuery()){while(r.next()){if(rows.size()>=size){more=true;break;}var g=map(r);rows.add(g);String k=type.equals("timestamptz")?r.getObject("sort_key",OffsetDateTime.class).toString():r.getString("sort_key");next=order+":"+g.groupId()+":"+Base64.getUrlEncoder().withoutPadding().encodeToString(k.getBytes(java.nio.charset.StandardCharsets.UTF_8));}}}return new Page(List.copyOf(rows),more,more?next:null);
    }
}
