package com.group14.server.services.social;

import com.group14.server.dao.FriendshipDao;
import com.group14.server.dao.UserDao;
import com.group14.server.models.FriendshipChange;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.*;
import java.util.Objects;
import static com.group14.server.services.social.FriendshipException.Code.*;

/** Owns the transaction. Network notifications happen only after this method returns committed. */
public final class FriendshipService {
    private final JdbcDatabase database;
    private final UserDao users=new UserDao();
    private final FriendshipDao friends=new FriendshipDao();
    public FriendshipService(JdbcDatabase database){this.database=Objects.requireNonNull(database);}

    public FriendshipChange send(int actor,long version,int target) throws SQLException {
        validateTarget(actor,target);
        return database.inTransaction(c->{
            var peer=lockPair(c,actor,version,target);
            requireAvailable(c,peer,actor,target);
            var row=friends.pair(c,actor,target);
            if(row!=null)return result(row,actor,false);
            return result(friends.create(c,actor,target),actor,true);
        });
    }
    public FriendshipChange accept(int actor,long version,int friendshipId) throws SQLException {
        return received(actor,version,friendshipId,true);
    }
    public FriendshipChange reject(int actor,long version,int friendshipId) throws SQLException {
        return received(actor,version,friendshipId,false);
    }
    private FriendshipChange received(int actor,long version,int id,boolean accept) throws SQLException {
        if(id<=0)throw new FriendshipException(VALIDATION_ERROR,"Mã lời mời không hợp lệ.");
        return database.inTransaction(c->{
            // Hint only: no row lock before acquiring users in global order. Re-read after locks.
            var hint=friends.byId(c,id,false);
            if(hint==null){validateActor(users.lockProfile(c,actor,true).orElse(null),version);
                if(accept)throw new FriendshipException(NOT_FOUND,"Lời mời không còn tồn tại.");
                return new FriendshipChange(0,null,"NONE",false);
            }
            if(!hint.contains(actor)||hint.requestedBy()==actor){
                validateActor(users.lockProfile(c,actor,true).orElse(null),version);throw forbidden();
            }
            int target=hint.peer(actor);
            var peer=lockPair(c,actor,version,target);
            var row=friends.byId(c,id,true);
            if(row==null){
                if(accept)throw new FriendshipException(NOT_FOUND,"Lời mời không còn tồn tại.");
                return new FriendshipChange(target,null,"NONE",false);
            }
            if(row.first()!=hint.first()||row.second()!=hint.second()||row.requestedBy()!=hint.requestedBy())
                throw new FriendshipException(CONFLICT,"Lời mời đã thay đổi. Vui lòng tải lại.");
            if(accept){
                requireAvailable(c,peer,actor,target);
                if(row.status().equals("ACCEPTED"))return result(row,actor,false);
                return result(friends.accept(c,id),actor,true);
            }
            if(!row.status().equals("PENDING"))throw new FriendshipException(CONFLICT,"Quan hệ đã được chấp nhận. Hãy dùng hủy kết bạn.");
            friends.delete(c,id);return new FriendshipChange(target,null,"NONE",true);
        });
    }
    public FriendshipChange remove(int actor,long version,int target) throws SQLException {
        validateTarget(actor,target);
        return database.inTransaction(c->{
            lockPair(c,actor,version,target);
            var row=friends.pair(c,actor,target);
            // A retry after removing friends must not delete a newer pending invitation.
            if(row==null)return new FriendshipChange(target,null,"NONE",false);
            if(!row.status().equals("ACCEPTED"))return result(row,actor,false);
            friends.delete(c,row.id());return new FriendshipChange(target,null,"NONE",true);
        });
    }
    private UserDao.ProfileSnapshot lockPair(Connection c,int actor,long version,int target) throws SQLException {
        UserDao.ProfileSnapshot self,peer;
        if(actor<target){self=users.lockProfile(c,actor,true).orElse(null);peer=users.lockProfile(c,target,true).orElse(null);}
        else {peer=users.lockProfile(c,target,true).orElse(null);self=users.lockProfile(c,actor,true).orElse(null);}
        validateActor(self,version);return peer;
    }
    private static void validateActor(UserDao.ProfileSnapshot self,long version){
        if(self==null||self.deleted()||!self.identity().status().equals("ACTIVE")||self.authVersion()!=version)
            throw new FriendshipException(SESSION_REVOKED,"Phiên đăng nhập đã kết thúc.");
    }
    private void requireAvailable(Connection c,UserDao.ProfileSnapshot peer,int actor,int target) throws SQLException {
        if(peer==null||peer.deleted()||!peer.identity().status().equals("ACTIVE")||friends.blocked(c,actor,target))throw forbidden();
    }
    private static FriendshipException forbidden(){return new FriendshipException(FORBIDDEN,"Không thể thực hiện thao tác quan hệ này.");}
    private static void validateTarget(int actor,int target){
        if(target<=0||target==actor)throw new FriendshipException(VALIDATION_ERROR,"Người dùng đích không hợp lệ.");
    }
    private static FriendshipChange result(FriendshipDao.Relation row,int actor,boolean changed){
        return new FriendshipChange(row.peer(actor),row.id(),row.relativeTo(actor),changed);
    }
}
