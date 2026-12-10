import java.sql.Connection;
import java.util.concurrent.TimeUnit;

/** TEST ONLY: follow live lock queues, including tuple waiters queued behind other waiters. */
public final class DatabaseBarriers {
    private DatabaseBarriers() {}
    public static void lockUsers(Connection c,int a,int b)throws Exception {
        c.setAutoCommit(false);
        try(var s=c.prepareStatement("SELECT user_id FROM users WHERE user_id IN(?,?) ORDER BY user_id FOR UPDATE")) {
            s.setInt(1,a);s.setInt(2,b);try(var r=s.executeQuery()){while(r.next()){} }
        }
    }
    public static void waiters(Connection blocker,int count)throws Exception {
        long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);int actual=0;
        while(System.nanoTime()<until) {
            try(var s=blocker.createStatement();var r=s.executeQuery("WITH RECURSIVE waiting(pid) AS (SELECT DISTINCT pid FROM pg_locks WHERE NOT granted AND pid<>pg_backend_pid() AND pg_backend_pid()=ANY(pg_blocking_pids(pid)) UNION SELECT l.pid FROM pg_locks l JOIN waiting w ON w.pid=ANY(pg_blocking_pids(l.pid)) WHERE NOT l.granted) SELECT count(*) FROM waiting")) {r.next();actual=r.getInt(1);}
            if(actual>=count)return;Thread.sleep(10);
        }
        throw new AssertionError("Expected "+count+" lock waiters; observed "+actual);
    }
}
