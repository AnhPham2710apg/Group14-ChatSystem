import com.group14.server.services.llm.GeminiProvider;
import java.net.URI;
import java.time.Duration;
import java.util.*;

/** Production configuration boundary, using fake credentials and no network requests. */
public final class ProviderBoundaryCheck {
 public static void main(String[] args)throws Exception {
  if(args.length>0){
   try { GeminiProvider.fromConfig(); if(args[0].equals("reject"))throw new AssertionError("Untrusted endpoint accepted"); }
   catch(IllegalArgumentException expected){if(!args[0].equals("reject"))throw expected;}
   return;
  }
  String route="/v1beta/models/fixture-model:generateContent";
  var cases=new LinkedHashMap<String,String>();
  cases.put("https://generativelanguage.googleapis.com"+route,"allow");
  cases.put("https://generativelanguage.googleapis.com:443"+route,"allow");
  for(String uri:List.of("http://127.0.0.1"+route,"https://example.test"+route,"https://generativelanguage.googleapis.com.evil.test"+route,"https://generativelanguage.googleapis.com:444"+route,"https://user:pass@generativelanguage.googleapis.com"+route,"https://generativelanguage.googleapis.com"+route+"?key=fixture","https://generativelanguage.googleapis.com"+route+"#fragment","https://generativelanguage.googleapis.com/other","invalid endpoint"))cases.put(uri,"reject");
  for(var entry:cases.entrySet()){
   var pb=new ProcessBuilder(System.getProperty("java.home")+"/bin/java","-cp",System.getProperty("java.class.path"),"ProviderBoundaryCheck",entry.getValue()).inheritIO();
   pb.environment().put("CHAT_LLM_KEY","fixture-key-no-real-provider");pb.environment().put("CHAT_LLM_MODEL","fixture-model");pb.environment().put("CHAT_LLM_ENDPOINT",entry.getKey());
   pb.environment().remove("CHAT_SMTP_PASSWORD");
   var child=pb.start();if(!child.waitFor(20,java.util.concurrent.TimeUnit.SECONDS)){child.destroyForcibly();throw new AssertionError("Boundary child timed out");}
   if(child.exitValue()!=0)throw new AssertionError("Provider configuration boundary failed");
  }
  new GeminiProvider(URI.create("http://localhost:1234/test"),"fixture-key",Duration.ofSeconds(1));
  System.out.println("PASS ProviderBoundaryCheck: "+(cases.size()+1)+" (fixed production Google route; loopback allowed only through test injection; no network)");
 }
}
