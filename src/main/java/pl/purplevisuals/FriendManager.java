package pl.purplevisuals;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class FriendManager {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("purplevisuals-friends.txt");
    private static final Set<String> FRIENDS=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    public static void load(){
        FRIENDS.clear();
        try{if(Files.exists(FILE)) for(String line:Files.readAllLines(FILE)) if(!line.isBlank()) FRIENDS.add(line.trim());}
        catch(IOException ignored){}
    }
    public static boolean add(String name){if(name==null||name.isBlank())return false;boolean changed=FRIENDS.add(name.trim());save();return changed;}
    public static boolean remove(String name){boolean changed=FRIENDS.remove(name);save();return changed;}
    public static boolean isFriend(String name){return name!=null&&FRIENDS.contains(name);}
    public static List<String> all(){return List.copyOf(FRIENDS);}
    private static void save(){
        try{Files.createDirectories(FILE.getParent());Files.write(FILE,FRIENDS);}
        catch(IOException ignored){}
    }
    private FriendManager(){}
}
