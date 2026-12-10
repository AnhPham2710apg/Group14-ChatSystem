import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import com.google.gson.*;
public class ProviderStatusProbe {
 public static void main(String[] args) throws Exception {
  String key=System.getenv("CHAT_LLM_KEY"),model=System.getenv("CHAT_LLM_MODEL");
  if(key==null||model==null||!model.matches("[A-Za-z0-9._-]{1,100}"))throw new IllegalStateException("Missing validated model/key");
  var request=HttpRequest.newBuilder(URI.create("https://generativelanguage.googleapis.com/v1beta/models/"+model+":generateContent"))
   .timeout(Duration.ofSeconds(20)).header("Content-Type","application/json").header("x-goog-api-key",key)
   .POST(HttpRequest.BodyPublishers.ofString("{\"contents\":[{\"parts\":[{\"text\":\"Reply OK to this synthetic connectivity check.\"}]}]}")).build();
  try {
   var response=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build().send(request,HttpResponse.BodyHandlers.ofString());
   System.out.println("PROBE model="+model+" HTTP="+response.statusCode());
   var parsed=JsonParser.parseString(response.body()).getAsJsonObject();
   if(parsed.has("error")) {
    var error=parsed.getAsJsonObject("error");
    if(error.has("status")){String status=error.get("status").getAsString();if(status.matches("[A-Z_]+"))System.out.println("ERROR_STATUS="+status);}
    if(error.has("details"))for(var detail:error.getAsJsonArray("details"))if(detail.isJsonObject()&&detail.getAsJsonObject().has("reason")){
     String reason=detail.getAsJsonObject().get("reason").getAsString();if(reason.matches("[A-Z_]+"))System.out.println("ERROR_REASON="+reason);
    }
   } else if(parsed.has("candidates")) for(var item:parsed.getAsJsonArray("candidates")) {
    var candidate=item.getAsJsonObject();if(candidate.has("finishReason")){String reason=candidate.get("finishReason").getAsString();if(reason.matches("[A-Z_]+"))System.out.println("FINISH_REASON="+reason);}
   }
  } catch(java.io.IOException failure) {
   System.out.println("PROBE transport="+failure.getClass().getSimpleName());
   for(Throwable cause=failure.getCause();cause!=null;cause=cause.getCause())System.out.println("CAUSE_TYPE="+cause.getClass().getSimpleName());
  }
 }
}
