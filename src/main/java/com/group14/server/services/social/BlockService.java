package com.group14.server.services.social;

import com.group14.server.dao.*;
import com.group14.server.models.BlockDirectory.*;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.*;
import java.util.Objects;
import static com.group14.server.services.social.BlockException.Code.*;

public final class BlockService {
    private final JdbcDatabase database;
    private final UserDao users=new UserDao();
    private final BlockDao blocks=new BlockDao();
    private final FriendshipDao friends=new FriendshipDao();
    public BlockService(JdbcDatabase database){this.database=Objects.requireNonNull(database);}

    public Change add(int actor,long version,int target) throws SQLException {return mutate(actor,version,target,true);}
    public Change remove(int actor,long version,int target) throws SQLException {return mutate(actor,version,target,false);}
    private Change mutate(int actor,long version,int target,boolean add) throws SQLException {
        if(target<=0||target==actor)throw invalid();
        return database.inTransaction(c->{
            UserDao.ProfileSnapshot self,peer;
            if(actor<target){self=users.lockProfile(c,actor,true).orElse(null);peer=users.lockProfile(c,target,true).orElse(null);}
            else {peer=users.lockProfile(c,target,true).orElse(null);self=users.lockProfile(c,actor,true).orElse(null);}
            validateActor(self,version);
            if(add&&peer==null)throw new BlockException(FORBIDDEN,"Không thể chặn người dùng này.");
            boolean owned=blocks.owned(c,actor,target);
            if(add){
                var relation=friends.pair(c,actor,target);
                if(owned&&relation==null)return new Change(target,true,false);
                blocks.add(c,actor,target);return new Change(target,true,true);
            }
            if(!owned)return new Change(target,false,false);
            // Defense for legacy inconsistent rows: unblocking must never revive an old friendship.
            var relation=friends.pair(c,actor,target);if(relation!=null)friends.delete(c,relation.id());
            return new Change(target,false,blocks.remove(c,actor,target));
        });
    }
    public Page list(int actor,long version,String query,String cursor,int size) throws SQLException {
        String filter=query==null?"":query.strip();
        if(size<1||size>100||filter.codePointCount(0,filter.length())>100||filter.codePoints().anyMatch(ch->ch==0||ch>=0xD800&&ch<=0xDFFF))throw invalid();
        int after;
        try{after=SocialDirectoryService.decodeCursor(cursor,actor,"BLOCKS",filter,false);}
        catch(SocialDirectoryException e){throw invalid();}
        return database.inTransaction(c->{
            validateActor(users.lockProfile(c,actor,false).orElse(null),version);
            var rows=blocks.list(c,actor,filter,after,size+1);boolean more=rows.size()>size;
            var items=more?rows.subList(0,size):rows;
            return new Page(items,more,more?SocialDirectoryService.encodeCursor(actor,"BLOCKS",filter,false,items.getLast().userId()):null);
        });
    }
    private static void validateActor(UserDao.ProfileSnapshot self,long version){
        if(self==null||self.deleted()||!self.identity().status().equals("ACTIVE")||self.authVersion()!=version)
            throw new BlockException(SESSION_REVOKED,"Phiên đăng nhập đã kết thúc.");
    }
    private static BlockException invalid(){return new BlockException(VALIDATION_ERROR,"Người dùng hoặc bộ lọc không hợp lệ.");}
}
