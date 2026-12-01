import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.group.GroupService;
import java.util.*;

/** G02 check against a disposable V1 seed. */
public final class GroupCreateCheck {
 static int checks;static void check(boolean x,String message){if(!x)throw new AssertionError(message);checks++;}
 static int id(JdbcDatabase db,String name)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement("SELECT user_id FROM users WHERE username=?")){s.setString(1,name);try(var r=s.executeQuery()){r.next();return r.getInt(1);}}}
 static int count(JdbcDatabase db)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement("SELECT count(*) FROM chat_groups");var r=s.executeQuery()){r.next();return r.getInt(1);}}
 public static void main(String[]args)throws Exception{var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var service=new GroupService(db);int admin=id(db,"admin"),anh=id(db,"anh.demo"),minh=id(db,"minh.demo"),khoa=id(db,"khoa.demo"),locked=id(db,"locked.demo");int before=count(db);
  try{service.create(anh,"Invalid",List.of(minh,locked),false);throw new AssertionError("invalid member accepted");}catch(GroupService.Failure e){check(count(db)==before,"rollback invalid member");}
  try{service.create(anh,"Encrypted",List.of(minh),true);throw new AssertionError("unprovisioned encrypted group accepted");}catch(GroupService.Failure e){check(count(db)==before,"fail closed encryption");}
  // Test-only constraint fails the last insert, after group/member/conversation inserts.
  try(var c=db.openConnection();var st=c.createStatement()){st.execute("ALTER TABLE conversation_participants ADD CONSTRAINT m1_test_reject_participant CHECK(user_id<>"+minh+") NOT VALID");}
  try{service.create(anh,"Rollback probe",List.of(minh),false);throw new AssertionError("DB failure expected");}catch(java.sql.SQLException e){check("23514".equals(e.getSQLState())&&count(db)==before,"rollback after partial inserts");}finally{try(var c=db.openConnection();var st=c.createStatement()){st.execute("ALTER TABLE conversation_participants DROP CONSTRAINT m1_test_reject_participant");}}
  var g=service.create(anh,"M1 Group",List.of(minh,minh),false);check(count(db)==before+1,"group inserted once");var detail=service.detail(anh,g.groupId(),false);check(detail.members().size()==2,"dedupe members");check(detail.members().stream().anyMatch(m->m.userId()==anh&&m.role().equals("OWNER")),"owner");try(var c=db.openConnection();var s=c.prepareStatement("SELECT count(*) FROM conversation_participants WHERE conversation_id=?")){s.setLong(1,Long.parseLong(g.conversationId()));try(var r=s.executeQuery()){r.next();check(r.getInt(1)==2,"participants atomic");}}
  var renamed=service.rename(minh,g.groupId(),"M1 Renamed");check(renamed.groupId()==g.groupId()&&renamed.conversationId().equals(g.conversationId()),"stable IDs on rename");check(service.list(admin,true,"M1 Renamed","NAME_ASC",null,10).items().size()==1,"admin filter");try{service.detail(khoa,g.groupId(),false);throw new AssertionError("outsider detail");}catch(GroupService.Failure e){check(e.code().equals("FORBIDDEN"),"member required");}try{service.list(khoa,true,null,null,null,10);throw new AssertionError("USER admin list");}catch(GroupService.Failure e){check(e.code().equals("FORBIDDEN"),"admin role required");}System.out.println("PASS GroupCreateCheck: "+checks+" checks");}
}
