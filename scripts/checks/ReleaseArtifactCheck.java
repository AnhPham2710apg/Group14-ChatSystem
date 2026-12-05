import java.nio.file.*;
import java.util.*;
import java.util.jar.*;

/** Release classifiers: main class, local manifest dependencies and application role boundaries. */
public final class ReleaseArtifactCheck {
    public static void main(String[]args)throws Exception{
        Path directory=Path.of(args[0]).toAbsolutePath().normalize();
        for(String role:List.of("Server","User","Admin")){
            Path path=directory.resolve("Chat"+role+"-"+role.toLowerCase(Locale.ROOT)+".jar");
            try(var jar=new JarFile(path.toFile())){
                var attributes=jar.getManifest().getMainAttributes();
                String expected=switch(role){case "Server"->"com.group14.server.ServerMain";case "User"->"com.group14.user.UserLauncher";default->"com.group14.admin.AdminLauncher";};
                if(!expected.equals(attributes.getValue(Attributes.Name.MAIN_CLASS)))throw new AssertionError("Wrong entrypoint: "+role);
                String dependencies=attributes.getValue(Attributes.Name.CLASS_PATH);
                if(dependencies==null||dependencies.isBlank())throw new AssertionError("Missing manifest dependencies");
                for(String dependency:dependencies.split(" +")){
                    var uri=path.toUri().resolve(dependency);
                    if(!"file".equals(uri.getScheme()))throw new AssertionError("Nonlocal classpath dependency");
                    Path resolved=Path.of(uri).normalize();
                    if(!resolved.startsWith(directory.resolve("lib"))||!Files.isRegularFile(resolved))throw new AssertionError("Missing/escaping dependency: "+dependency);
                }
                for(var entry:Collections.list(jar.entries())){
                    String name=entry.getName();
                    if(name.endsWith(".p12")||name.endsWith(".jks")||name.equals("config.properties")||name.endsWith("/config.properties"))throw new AssertionError("Embedded credential/config file: "+name);
                    if(!role.equals("Server")&&name.startsWith("com/group14/server/"))throw new AssertionError("Client contains server application");
                    if(role.equals("Server")&&(name.startsWith("com/group14/user/")||name.startsWith("com/group14/admin/")||name.startsWith("com/group14/preview/")||name.startsWith("com/group14/common/ui/")))throw new AssertionError("Server contains presentation classes");
                }
            }
        }
        System.out.println("PASS ReleaseArtifactCheck: 3 role JARs, entrypoints, manifest dependencies and boundaries");
    }
}
