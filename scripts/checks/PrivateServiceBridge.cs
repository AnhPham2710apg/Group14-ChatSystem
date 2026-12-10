using System;
using System.Diagnostics;
using System.IO;
using System.Threading.Tasks;
// Server stdout contains private reset material. It is routed directly to User stdin, never to a file.
public static class RcPrivateServiceBridge {
    public static Process Start(string java,string args,string directory,bool server) {
        var start=new ProcessStartInfo(java,args);
        start.WorkingDirectory=directory;start.UseShellExecute=false;start.CreateNoWindow=true;start.WindowStyle=ProcessWindowStyle.Hidden;
        start.RedirectStandardOutput=true;start.RedirectStandardInput=true;start.RedirectStandardError=true;
        start.StandardOutputEncoding=System.Text.Encoding.UTF8;start.StandardErrorEncoding=System.Text.Encoding.UTF8;
        foreach(string name in Environment.GetEnvironmentVariables().Keys) {
            if(name.StartsWith("PG")||name.StartsWith("JDBC_")||name=="JAVA_TOOL_OPTIONS"||name=="JDK_JAVA_OPTIONS"||name=="_JAVA_OPTIONS"||(!server&&name.StartsWith("CHAT_")))start.EnvironmentVariables.Remove(name);
        }
        start.EnvironmentVariables["RC_PRIVATE_SERVICE_IPC"]="1";
        var p=new Process();p.StartInfo=start;p.Start();return p;
    }
    public static async Task PrivatePipe(Process server,Process user) {
        string line;
        try {while((line=await server.StandardOutput.ReadLineAsync())!=null){if(user.HasExited)break;await user.StandardInput.WriteLineAsync(line);await user.StandardInput.FlushAsync();}}
        catch(IOException){if(!user.HasExited)throw;}
        finally {try{user.StandardInput.Close();}catch(IOException){}}
    }
    public static async Task PublicPipe(Process user,Process server,string file) {
        using(var writer=new StreamWriter(file,false,new System.Text.UTF8Encoding(false))) {
            string line;
            while((line=await user.StandardOutput.ReadLineAsync())!=null){
                if(line.StartsWith("RC_TO_SERVER ")){await server.StandardInput.WriteLineAsync(line.Substring(13));await server.StandardInput.FlushAsync();}
                else {await writer.WriteLineAsync(line);await writer.FlushAsync();}
            }
        }
        server.StandardInput.Close();
    }
    public static async Task ErrorLog(Process process,string file) {
        using(var writer=new StreamWriter(file,false,new System.Text.UTF8Encoding(false))){await writer.WriteAsync(await process.StandardError.ReadToEndAsync());}
    }
    public static void Finish(Process server,Process user,string root) {
        var privatePipe=PrivatePipe(server,user);var publicPipe=PublicPipe(user,server,Path.Combine(root,"services-user.out"));
        var serverErrors=ErrorLog(server,Path.Combine(root,"services-server.err"));var userErrors=ErrorLog(user,Path.Combine(root,"services-user.err"));
        try {
            if(!user.WaitForExit(240000))throw new Exception("Services User watchdog");
            user.WaitForExit();publicPipe.GetAwaiter().GetResult();
            if(!server.WaitForExit(10000))throw new Exception("Services Server watchdog");server.WaitForExit();
            Task.WhenAll(privatePipe,serverErrors,userErrors).GetAwaiter().GetResult();
            if(user.ExitCode!=0||server.ExitCode!=0)throw new Exception("Services role process failed; inspect sanitized logs");
        } finally {if(!user.HasExited)user.Kill();if(!server.HasExited)server.Kill();}
    }
}
