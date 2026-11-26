import javax.tools.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.io.*;
public final class Build {
    public static void main(String[]args)throws IOException{
        JavaCompiler compiler=ToolProvider.getSystemJavaCompiler();
        if(compiler==null)throw new IllegalStateException("Install JDK 21 (not only a runtime) and reopen your terminal.");
        Path classes=Path.of("build/classes");Files.createDirectories(classes);Files.createDirectories(Path.of("dist"));
        try(var old=Files.walk(classes)){for(Path p:old.filter(Files::isRegularFile).toList())Files.delete(p);}
        List<String> options=new ArrayList<>(List.of("--source","21","--target","21","-Xlint:all","-Werror","-encoding","UTF-8","-d",classes.toString()));
        try(var files=Files.walk(Path.of("src"))){files.filter(p->p.toString().endsWith(".java")).sorted().forEach(p->options.add(p.toString()));}
        if(compiler.run(null,null,null,options.toArray(String[]::new))!=0)throw new IllegalStateException("Compilation failed. Read the errors above.");
        Manifest manifest=new Manifest();Attributes attrs=manifest.getMainAttributes();attrs.putValue("Manifest-Version","1.0");attrs.putValue("Main-Class","bookbridge.ui.BookWindow");attrs.putValue("Class-Path","../lib/h2-2.3.232.jar");
        try(JarOutputStream jar=new JarOutputStream(Files.newOutputStream(Path.of("dist/BookBridge_Final.jar")),manifest);var files=Files.walk(classes)){
            for(Path p:files.filter(Files::isRegularFile).sorted().toList()){jar.putNextEntry(new JarEntry(classes.relativize(p).toString().replace(File.separatorChar,'/')));Files.copy(p,jar);jar.closeEntry();}
        }
        System.out.println("Clean build complete: dist/BookBridge_Final.jar");
    }
}
