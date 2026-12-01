import com.group14.user.services.AccountClient;
import com.group14.user.transport.ClientTransport;
import com.group14.common.protocol.Frames;
import java.io.*;
import java.net.*;
import java.lang.management.ManagementFactory;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Regression for EOF at construction, offline logout and callback/transport lock inversion. */
public final class AccountClientLifecycleCheck {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++; if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        try {
            if (args.length==0) immediateEof();
            callbackLockOrder();
            offlineLogout();
            System.out.println("PASS AccountClientLifecycleCheck: " + checks + " checks");
        } catch(Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }
    private static void immediateEof() throws Exception {
        var failures = new ConcurrentLinkedQueue<Throwable>();
        var original = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t,e) -> failures.add(e));
        try {
            for(int i=0;i<2000;i++) {
                try(var transport = new ClientTransport(new Socket() {
                    @Override public InputStream getInputStream() { return InputStream.nullInputStream(); }
                    @Override public OutputStream getOutputStream() { return OutputStream.nullOutputStream(); }
                }, Runnable::run, 100, 60000, 64, 64)) { Thread.yield(); }
                catch(Throwable e) { failures.add(e); }
            }
            Thread.sleep(200);
            check(failures.isEmpty(), "EOF during constructor must not race writer/pinger initialization: " + failures);
        } finally { Thread.setDefaultUncaughtExceptionHandler(original); }
    }
    private static void callbackLockOrder() throws Exception {
        try(var listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            var accepted = new CompletableFuture<Socket>();
            var firstRead = new CountDownLatch(1);
            Thread.ofVirtual().start(() -> {
                try {
                    Socket peer = listener.accept(); accepted.complete(peer);
                    Frames.read(new DataInputStream(peer.getInputStream())); firstRead.countDown();
                } catch(Exception e) { accepted.completeExceptionally(e); }
            });
            var reference = new AtomicReference<ClientTransport>();
            try(var account = new AccountClient(Runnable::run, ignored -> {}, callbacks -> {
                var transport = new ClientTransport(new Socket(InetAddress.getLoopbackAddress(), listener.getLocalPort()),
                        callbacks, 10000, 60000, 64, 64);
                reference.set(transport); return transport;
            })) {
                var first = account.request("TEST.WAIT", null);
                check(firstRead.await(5,TimeUnit.SECONDS), "First account request is pending");
                var transport = reference.get();
                var held = new CountDownLatch(1); var mayClose = new CountDownLatch(1);
                var closer = new Thread(() -> {
                    synchronized(transport) {
                        held.countDown();
                        try { mayClose.await(5,TimeUnit.SECONDS); transport.close(); }
                        catch(InterruptedException e) { Thread.currentThread().interrupt(); }
                    }
                }, "test-transport-lifecycle");
                closer.setDaemon(true); closer.start(); check(held.await(5,TimeUnit.SECONDS), "Transport lifecycle lock held");
                var second = new AtomicReference<CompletableFuture<?>>();
                var requester = new Thread(() -> second.set(account.request("TEST.WAIT",null)), "test-account-request");
                requester.setDaemon(true); requester.start();
                var bean = ManagementFactory.getThreadMXBean();
                long deadline = System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
                boolean blocked = false;
                while(System.nanoTime()<deadline) {
                    var info=bean.getThreadInfo(requester.threadId());
                    if(info!=null && info.getLockOwnerId()==closer.threadId()) { blocked=true; break; }
                    Thread.sleep(2);
                }
                check(blocked,"Second request reached transport admission while close was paused");
                mayClose.countDown(); closer.join(2000); requester.join(2000);
                // Exit directly on failure: the old code's monitors are deliberately deadlocked.
                if(closer.isAlive() || requester.isAlive()) { new AssertionError("Account/transport lock inversion on disconnect").printStackTrace(); System.exit(1); }
                check(first.isCompletedExceptionally(), "Disconnect completes existing account future");
                check(second.get().isCompletedExceptionally(), "Request queued at closed transport completes with error");
                accepted.get(2,TimeUnit.SECONDS).close();
            }
        }
    }
    private static void offlineLogout() throws Exception {
        var attempts = new AtomicInteger();
        try(var account = new AccountClient(Runnable::run, ignored -> {}, callbacks -> {
            attempts.incrementAndGet(); throw new IOException("offline");
        })) {
            check(account.logout().get(1,TimeUnit.SECONDS).get("loggedOut").getAsBoolean(), "Offline logout finishes immediately");
            check(attempts.get()==0,"Offline logout never opens a TLS socket");
        }
    }
}
