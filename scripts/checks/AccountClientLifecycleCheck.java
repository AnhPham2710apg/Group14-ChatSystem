import com.group14.user.services.AccountClient;
import com.group14.user.transport.ClientTransport;
import com.group14.common.protocol.Frames;
import com.group14.common.protocol.Protocol;
import com.google.gson.JsonParser;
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
            loginTimeout();
            lateConnectionAfterReset();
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
    private static void loginTimeout() throws Exception {
        try (var listener = new ServerSocket(0, 2, InetAddress.getLoopbackAddress())) {
            var oldClosed = new CompletableFuture<Boolean>();
            var lateFinished = new CompletableFuture<Void>();
            var serverFinished = new CompletableFuture<Void>();
            Thread.ofVirtual().start(() -> {
                try {
                    Socket old = listener.accept();
                    Thread.ofVirtual().start(() -> {
                        try (old) {
                            old.setSoTimeout(5000);
                            var input = new DataInputStream(old.getInputStream());
                            var request = JsonParser.parseString(Frames.read(input)).getAsJsonObject();
                            oldClosed.complete(Frames.read(input) == null);
                            // A delayed successful login belongs to the retired socket only.
                            try { Frames.write(new DataOutputStream(old.getOutputStream()), Protocol.GSON.toJson(
                                    Protocol.ok(request.get("requestId").getAsString(), "AUTH.LOGIN", null))); }
                            catch (IOException expected) { /* peer is already closed */ }
                            lateFinished.complete(null);
                        } catch (Throwable e) { oldClosed.completeExceptionally(e); lateFinished.completeExceptionally(e); }
                    });
                    try (Socket fresh = listener.accept()) {
                        fresh.setSoTimeout(5000);
                        for (int i = 0; i < 2; i++) {
                            var request = JsonParser.parseString(Frames.read(new DataInputStream(fresh.getInputStream()))).getAsJsonObject();
                            String id = request.get("requestId").getAsString();
                            Frames.write(new DataOutputStream(fresh.getOutputStream()), Protocol.GSON.toJson(i == 0
                                    ? Protocol.error(id, "AUTH.LOGIN", "INVALID_CREDENTIALS", "Rejected")
                                    : Protocol.ok(id, "AUTH.LOGIN", null)));
                        }
                        // Keep the fresh socket alive until the account is disposed.
                        Frames.read(new DataInputStream(fresh.getInputStream()));
                    }
                    serverFinished.complete(null);
                } catch (Throwable e) { serverFinished.completeExceptionally(e); }
            });
            var connections = new AtomicInteger();
            try (var account = new AccountClient(Runnable::run, ignored -> {}, callbacks ->
                    new ClientTransport(new Socket(InetAddress.getLoopbackAddress(), listener.getLocalPort()), callbacks,
                            connections.incrementAndGet() == 1 ? 500 : 5000, 60000, 64, 64))) {
                try { account.request("AUTH.LOGIN", null).get(5, TimeUnit.SECONDS); throw new AssertionError("Missing timeout"); }
                catch (ExecutionException e) { check(e.getCause() instanceof TimeoutException, "First LOGIN times out"); }
                check(oldClosed.get(5, TimeUnit.SECONDS), "Timed-out LOGIN closes its physical socket");
                try { account.request("AUTH.LOGIN", null).get(5, TimeUnit.SECONDS); throw new AssertionError("Missing remote rejection"); }
                catch (ExecutionException e) { check(e.getCause() instanceof ClientTransport.RemoteError,
                        "Business error is preserved on retry"); }
                check(account.request("AUTH.LOGIN", null).get(5, TimeUnit.SECONDS) != null,
                        "Retry logs in on a fresh connection without stale-session CONFLICT");
                check(connections.get() == 2, "RemoteError reuses the fresh socket instead of resetting it");
                lateFinished.get(5, TimeUnit.SECONDS);
            }
            serverFinished.get(5, TimeUnit.SECONDS);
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

    /** A connector from a retired LOGIN finishes after a fresh generation is already in use. */
    private static void lateConnectionAfterReset() throws Exception {
        try(var listener=new ServerSocket(0,4,InetAddress.getLoopbackAddress())) {
            var firstStarted=new CountDownLatch(1);var releaseFirst=new CountDownLatch(1);
            var count=new AtomicInteger();var finished=new CompletableFuture<Void>();
            Thread.ofVirtual().start(()->{
                try(var fresh=listener.accept()) {
                    fresh.setSoTimeout(5000);
                    for(int i=0;i<2;i++) {
                        var request=JsonParser.parseString(Frames.read(new DataInputStream(fresh.getInputStream()))).getAsJsonObject();
                        Frames.write(new DataOutputStream(fresh.getOutputStream()),Protocol.GSON.toJson(
                            Protocol.ok(request.get("requestId").getAsString(),request.get("action").getAsString(),null)));
                    }
                    try(var retired=listener.accept()) { retired.setSoTimeout(5000);check(Frames.read(new DataInputStream(retired.getInputStream()))==null,"Late connector is closed before LOGIN can be written"); }
                    finished.complete(null);
                }catch(Throwable e){finished.completeExceptionally(e);}
            });
            try(var account=new AccountClient(Runnable::run,ignored->{},callbacks->{
                if(count.incrementAndGet()==1) {
                    firstStarted.countDown();
                    try { if(!releaseFirst.await(5,TimeUnit.SECONDS))throw new IOException("Connector barrier timeout"); }
                    catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}
                }
                return new ClientTransport(new Socket(InetAddress.getLoopbackAddress(),listener.getLocalPort()),callbacks,3000,60000,64,64);
            })) {
                var old=account.request("AUTH.LOGIN",null);check(firstStarted.await(5,TimeUnit.SECONDS),"Old LOGIN is waiting to connect");
                account.reset();check(account.request("AUTH.LOGIN",null).get(5,TimeUnit.SECONDS)!=null,"Fresh generation logs in");
                releaseFirst.countDown();
                try{old.get(5,TimeUnit.SECONDS);throw new AssertionError("Retired LOGIN succeeded");}catch(ExecutionException expected){check(true,"Retired LOGIN fails after fresh login");}
                check(account.request("SYSTEM.PING",null).get(5,TimeUnit.SECONDS)!=null && count.get()==2,"Late failure does not reset the fresh connection");
                finished.get(5,TimeUnit.SECONDS);
            } finally {releaseFirst.countDown();}
        }
    }
}
