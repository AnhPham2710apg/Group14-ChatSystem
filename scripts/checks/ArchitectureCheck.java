import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** JDK-only bytecode dependency gate. Does not depend on import spelling or source formatting. */
public final class ArchitectureCheck {
    private static final String ROOT="com.group14.";
    private static boolean starts(String name,String... prefixes) {
        return Arrays.stream(prefixes).anyMatch(name::startsWith);
    }
    private static Set<String> violations(List<String> lines) {
        Set<String> failures=new TreeSet<>();
        for(String line:lines) {
            String[] words=line.strip().split("\\s+");
            if(words.length<3 || !words[1].equals("->") || !words[0].startsWith(ROOT))continue;
            String source=words[0],target=words[2];
            boolean server=source.startsWith(ROOT+"server.");
            boolean client=starts(source,ROOT+"user.",ROOT+"admin.",ROOT+"preview.",ROOT+"common.ui.");
            boolean pure=starts(source,ROOT+"common.protocol.",ROOT+"common.models.",ROOT+"server.models.");
            boolean ui=starts(target,"javafx.","java.awt.","javax.swing.",ROOT+"common.ui.",ROOT+"user.",ROOT+"admin.",ROOT+"preview.");
            boolean jdbc=starts(target,"java.sql.","javax.sql.","org.postgresql.");
            String reason=null;
            if(server && ui)reason="Backend depends on presentation";
            else if(client && (jdbc || starts(target,ROOT+"server.","org.mindrot.jbcrypt.")))reason="Client depends on server/JDBC/credential hashing";
            else if(pure && (ui || jdbc || starts(target,ROOT+"server.services.",ROOT+"server.dao.",ROOT+"server.network.",ROOT+"server.persistence.",ROOT+"server.session.")))reason="Data/protocol model depends on implementation";
            else if(source.startsWith(ROOT+"server.services.") && starts(target,ROOT+"server.network.",ROOT+"server.session."))reason="Business service depends on network/session implementation";
            else if(source.startsWith(ROOT+"server.dao.") && starts(target,ROOT+"server.network.",ROOT+"server.session."))reason="DAO depends on network/session implementation";
            else if(starts(target,"java.sql.DriverManager","java.sql.Statement","java.sql.PreparedStatement","java.sql.CallableStatement","java.sql.ResultSet")
                    && !starts(source,ROOT+"server.dao.",ROOT+"server.persistence."))reason="JDBC execution outside DAO/persistence";
            if(reason!=null)failures.add(reason+": "+source+" -> "+target);
        }
        return failures;
    }
    private static List<String> dependencies(Path classes,Path output) throws Exception {
        String executable=System.getProperty("os.name").startsWith("Windows")?"jdeps.exe":"jdeps";
        Path command=Path.of(System.getProperty("java.home"),"bin",executable);
        Process process=new ProcessBuilder(command.toString(),"--multi-release","21","--ignore-missing-deps",
                "-verbose:class","-filter:none",classes.toAbsolutePath().toString())
                .redirectErrorStream(true).redirectOutput(output.toFile()).start();
        if(!process.waitFor(60,TimeUnit.SECONDS)){process.destroyForcibly();throw new AssertionError("jdeps timed out");}
        var lines=Files.readAllLines(output,StandardCharsets.UTF_8);
        if(process.exitValue()!=0)throw new AssertionError("jdeps failed: "+String.join("\n",lines));
        return lines;
    }
    private static void negativeFixture(Path evidence) throws Exception {
        Path source=evidence.resolve("fixture/src/com/group14/user/FullyQualifiedJdbc.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source,"package com.group14.user; public final class FullyQualifiedJdbc { "
                +"public java.sql.Connection open() throws java.sql.SQLException { "
                +"return java.sql.DriverManager.getConnection(\"jdbc:fixture-only\"); }}",StandardCharsets.UTF_8);
        Path classes=evidence.resolve("fixture/classes");Files.createDirectories(classes);
        int result=javax.tools.ToolProvider.getSystemJavaCompiler().run(null,null,null,"--release","21","-d",classes.toString(),source.toString());
        if(result!=0)throw new AssertionError("Architecture negative fixture did not compile");
        var broken=violations(dependencies(classes,evidence.resolve("fixture-jdeps.txt")));
        if(broken.stream().noneMatch(s -> s.contains("Client depends on server/JDBC")))
            throw new AssertionError("Architecture check missed fully qualified JDBC in client bytecode");
        System.out.println("PASS negative architecture fixture: fully qualified client JDBC rejected");
    }
    private static void modelFixtures(Path evidence,Path projectClasses) throws Exception {
        Path root=evidence.resolve("dto-fixture/src"), classes=evidence.resolve("dto-fixture/classes");
        Files.createDirectories(classes);
        Map<String,String> fixtures=Map.of(
            "com/group14/common/protocol/ModelTouchesPersistence.java", "package com.group14.common.protocol; public record ModelTouchesPersistence(com.group14.server.persistence.JdbcDatabase database) {}",
            "com/group14/common/models/ModelTouchesSession.java", "package com.group14.common.models; public record ModelTouchesSession(com.group14.server.session.SessionRegistry sessions) {}",
            "com/group14/server/models/ServerModelTouchesPersistence.java", "package com.group14.server.models; public record ServerModelTouchesPersistence(com.group14.server.persistence.JdbcDatabase database) {}",
            "com/group14/common/protocol/ValidModel.java", "package com.group14.common.protocol; public record ValidModel(int userId, String name) {}");
        List<String> arguments=new ArrayList<>(List.of("--release","21","-classpath",projectClasses.toAbsolutePath().toString(),"-d",classes.toString()));
        for(var fixture:fixtures.entrySet()) {
            Path file=root.resolve(fixture.getKey());Files.createDirectories(file.getParent());
            Files.writeString(file,fixture.getValue(),StandardCharsets.UTF_8);arguments.add(file.toString());
        }
        int result=javax.tools.ToolProvider.getSystemJavaCompiler().run(null,null,null,arguments.toArray(String[]::new));
        if(result!=0)throw new AssertionError("DTO architecture fixtures did not compile against production classes");
        var broken=violations(dependencies(classes,evidence.resolve("dto-fixture-jdeps.txt")));
        for(String model:List.of("common.protocol.ModelTouchesPersistence","common.models.ModelTouchesSession","server.models.ServerModelTouchesPersistence"))
            if(broken.stream().noneMatch(s->s.contains("Data/protocol model depends on implementation")&&s.contains(ROOT+model+" -> ")))
                throw new AssertionError("Architecture check missed DTO dependency: "+model);
        if(broken.stream().anyMatch(s->s.contains(ROOT+"common.protocol.ValidModel -> ")))
            throw new AssertionError("Plain DTO was incorrectly rejected");
        System.out.println("PASS DTO architecture fixtures: 3 implementation dependencies rejected; plain DTO allowed");
    }
    public static void main(String[] args) throws Exception {
        if(args.length<1)throw new IllegalArgumentException("Usage: ArchitectureCheck <compiled-classes> [--self-test]");
        Path classes=Path.of(args[0]);
        if(!Files.isDirectory(classes))throw new IllegalArgumentException("Compiled classes directory missing: "+classes);
        Path evidence=Path.of("target/architecture-check");Files.createDirectories(evidence);
        var lines=dependencies(classes,evidence.resolve("dependencies.txt"));
        long count=lines.stream().filter(s -> s.strip().startsWith(ROOT) && s.contains(" -> ")).count();
        if(count==0)throw new AssertionError("No project dependencies analyzed");
        var broken=violations(lines);
        if(!broken.isEmpty())throw new AssertionError("Architecture violations:\n"+String.join("\n",broken));
        System.out.println("PASS ArchitectureCheck: "+count+" project dependency edges");
        if(Arrays.asList(args).contains("--self-test")){negativeFixture(evidence);modelFixtures(evidence,classes);}
    }
}
