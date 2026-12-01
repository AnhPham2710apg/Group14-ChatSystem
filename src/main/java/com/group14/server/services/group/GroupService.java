package com.group14.server.services.group;

import com.group14.server.dao.*;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.SQLException;
import java.util.*;

/** G02. All members validated/locked before group/conversation/participants are inserted. */
public final class GroupService {
    public static final class Failure extends RuntimeException {private final String code;public Failure(String code,String message){super(message);this.code=code;}public String code(){return code;}}
    private final JdbcDatabase db;private final GroupDao groups=new GroupDao();private final ConversationDao conversations=new ConversationDao();
    public GroupService(JdbcDatabase db){this.db=db;}
    private static String name(String n){if(n==null||n.isBlank()||n.strip().codePointCount(0,n.strip().length())>100||n.indexOf(0)>=0)throw new IllegalArgumentException("Tên nhóm không hợp lệ.");return n.strip();}
    private void requireActor(java.sql.Connection c,int actor,boolean admin)throws SQLException{var a=groups.lockAccounts(c,List.of(actor)).get(actor);if(a==null||!a.available())throw new Failure("FORBIDDEN","Tài khoản không khả dụng.");if(admin&&!a.role().equals("ADMIN"))throw new Failure("FORBIDDEN","Cần quyền quản trị.");}
    public GroupDao.Group create(int actor,String n,List<Integer> members,boolean encrypted)throws SQLException{
        String label=name(n);if(members==null||members.isEmpty()||members.size()>100||members.stream().anyMatch(i->i==null||i<=0))throw new IllegalArgumentException("Danh sách thành viên không hợp lệ.");TreeSet<Integer> ids=new TreeSet<>(members);ids.remove(actor);if(ids.isEmpty())throw new IllegalArgumentException("Cần ít nhất một thành viên khác.");ids.add(actor);
        if(encrypted)throw new Failure("CONFLICT","Chế độ mã hóa cần contract E01 và cấp khóa trước khi mở nhóm mã hóa.");
        return db.inTransaction(c->{var locked=groups.lockAccounts(c,ids);if(locked.size()!=ids.size()||locked.values().stream().anyMatch(a->!a.available()))throw new Failure("VALIDATION_ERROR","Có thành viên không khả dụng.");int group=groups.createGroup(c,label,false);for(int id:ids)groups.addMember(c,group,id,id==actor?"OWNER":"MEMBER");long conversation=groups.createConversation(c,group);for(int id:ids)conversations.insertParticipant(c,conversation,id);return groups.get(c,group);});
    }
    public GroupDao.Group rename(int actor,int group,String n)throws SQLException{String label=name(n);return db.inTransaction(c->{requireActor(c,actor,false);if(!groups.lockGroup(c,group)||!groups.member(c,group,actor))throw new Failure("FORBIDDEN","Nhóm không khả dụng hoặc không có quyền.");groups.rename(c,group,label);return groups.get(c,group);});}
    public GroupDao.Detail detail(int actor,int group,boolean admin)throws SQLException{return db.inTransaction(c->{requireActor(c,actor,admin);if(!groups.lockGroupForRead(c,group))throw new Failure("NOT_FOUND","Không tìm thấy nhóm.");if(!admin&&!groups.member(c,group,actor))throw new Failure("FORBIDDEN","Không có quyền xem nhóm.");var g=groups.get(c,group);if(g==null)throw new Failure("NOT_FOUND","Không tìm thấy nhóm.");return new GroupDao.Detail(g,groups.members(c,group));});}
    public GroupDao.Page list(int actor,boolean admin,String q,String sort,String cursor,int size)throws SQLException{return db.inTransaction(c->{requireActor(c,actor,admin);return groups.list(c,admin?null:actor,q,sort,cursor,size);});}
}
