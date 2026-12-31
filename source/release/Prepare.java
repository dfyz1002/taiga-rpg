package taiga.setup;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import java.nio.file.*;
import java.util.zip.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import com.google.gson.*;

public final class Prepare implements PreLaunchEntrypoint {
 public void onPreLaunch(){run(FabricLoader.getInstance().getGameDir());}
 public static void main(String[] args){run(Path.of(args[0]));}
 static void run(Path root){
  try(var stream=Prepare.class.getResourceAsStream("/taiga-plan.json")){
   var plan=JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonArray();
   for(var item:plan){
    var job=item.getAsJsonObject();
    Path dst=root.resolve(job.get("out").getAsString());
    if(Files.exists(dst))continue;
    Files.createDirectories(dst.getParent());
    Path tmp=Files.createTempFile(dst.getParent(),"taiga",".tmp");
    try(var zip=new ZipFile(root.resolve(job.get("src").getAsString()).toFile());
        var file=Files.newOutputStream(tmp);
        var out=dst.toString().endsWith(".zip")?new ZipOutputStream(file):null){
     for(var e:job.getAsJsonObject("files").entrySet()){
      var rule=e.getValue().getAsJsonArray();
      byte[] data;
      if(rule.get(0).isJsonNull())data=rule.get(1).getAsString().getBytes(StandardCharsets.UTF_8);
      else{
       try(var in=zip.getInputStream(zip.getEntry(rule.get(0).getAsString()))){data=in.readAllBytes();}
       if(rule.size()>1){
        String text=new String(data,StandardCharsets.UTF_8);
        for(int i=1;i<rule.size();i+=2)text=text.replace(rule.get(i).getAsString(),rule.get(i+1).getAsString());
        if(e.getKey().contains("leviathan")){
         var json=JsonParser.parseString(text).getAsJsonObject();
         json.getAsJsonObject("animations").remove("testing");
         text=json.toString();
        }
        data=text.getBytes(StandardCharsets.UTF_8);
       }
      }
      if(out==null)file.write(data);
      else{out.putNextEntry(new ZipEntry(e.getKey()));out.write(data);out.closeEntry();}
     }
    }
    Files.move(tmp,dst);
   }
  }catch(IOException ex){throw new UncheckedIOException("Taiga resource setup failed",ex);}
 }
}
