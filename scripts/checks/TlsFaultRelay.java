import com.google.gson.*;
import com.group14.common.protocol.Frames;
import com.group14.common.security.TLSUtil;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntSupplier;
import javax.net.ssl.SSLServerSocket;

/** TEST ONLY: TLS on both legs; forwards real AUTH and production responses, never invents actors/data. */
public final class TlsFaultRelay implements AutoCloseable {
    public enum Mode { CLOSE_BEFORE_REQUEST, CLOSE_AFTER_RESPONSE, HOLD_RESPONSE }
    public static final class Fault {
        final Mode mode;final String action;
        public final CountDownLatch hit=new CountDownLatch(1),release=new CountDownLatch(1);
        public volatile JsonObject frame;
        Fault(Mode mode,String action){this.mode=mode;this.action=action;}
        public void await()throws Exception{if(!hit.await(15,TimeUnit.SECONDS))throw new AssertionError("Fault did not observe "+action);}
    }
    private final SSLServerSocket listener;
    private final IntSupplier upstreamPort;
    private final AtomicReference<Fault> next=new AtomicReference<>();
    private final CopyOnWriteArrayList<Link> links=new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Fault> faults=new CopyOnWriteArrayList<>();
    private volatile boolean closed;
    public TlsFaultRelay(IntSupplier upstreamPort)throws IOException{
        this.upstreamPort=upstreamPort;listener=TLSUtil.createSSLServerSocket(0);
        Thread.ofVirtual().name("test-relay-accept").start(()->{
            while(!closed)try{
                Socket downstream=listener.accept();
                Thread.ofVirtual().start(()->{
                    try{var link=new Link(downstream,TLSUtil.createSSLSocket("localhost",upstreamPort.getAsInt()));links.add(link);if(closed){link.close();return;}link.start();}
                    catch(IOException e){try{downstream.close();}catch(IOException ignored){}}
                });
            }catch(IOException e){if(!closed)throw new UncheckedIOException(e);}
        });
    }
    public int port(){return listener.getLocalPort();}
    public Fault arm(Mode mode,String action){var fault=new Fault(mode,action);if(!next.compareAndSet(null,fault))throw new IllegalStateException("Fault already armed");faults.add(fault);return fault;}
    private final class Link implements AutoCloseable {
        private final Socket downstream,upstream;
        private volatile boolean ended;
        Link(Socket downstream,Socket upstream){this.downstream=downstream;this.upstream=upstream;}
        void start(){Thread.ofVirtual().start(()->forward(downstream,upstream,true));Thread.ofVirtual().start(()->forward(upstream,downstream,false));}
        private void forward(Socket source,Socket destination,boolean request){
            try{
                var in=new DataInputStream(new BufferedInputStream(source.getInputStream()));var out=new DataOutputStream(new BufferedOutputStream(destination.getOutputStream()));
                String frame;
                while(!ended&&(frame=Frames.read(in))!=null){
                    var value=JsonParser.parseString(frame).getAsJsonObject();var fault=next.get();
                    boolean match=fault!=null&&fault.action.equals(value.get("action").getAsString())
                        &&(request?fault.mode==Mode.CLOSE_BEFORE_REQUEST:"RESPONSE".equals(value.get("type").getAsString())&&fault.mode!=Mode.CLOSE_BEFORE_REQUEST);
                    if(match&&next.compareAndSet(fault,null)){
                        fault.frame=value.deepCopy();fault.hit.countDown();
                        if(fault.mode!=Mode.HOLD_RESPONSE){close();return;}
                        if(!fault.release.await(20,TimeUnit.SECONDS))throw new IOException("Test response hold exceeded bound");
                    }
                    Frames.write(out,frame);
                }
            }catch(IOException ignored){/* EOF/reset is the injected fault or test shutdown. */}
            catch(InterruptedException e){Thread.currentThread().interrupt();}
            finally{close();}
        }
        @Override public void close(){ended=true;try{downstream.close();}catch(IOException ignored){}try{upstream.close();}catch(IOException ignored){}links.remove(this);}
    }
    @Override public void close(){closed=true;faults.forEach(f->f.release.countDown());try{listener.close();}catch(IOException ignored){}links.forEach(Link::close);}
}
