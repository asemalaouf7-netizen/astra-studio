package com.astra.launcher;
import java.util.*;
import java.nio.charset.StandardCharsets;
/** Named local app groups. Folder IDs are ordinary desktop shortcuts, so drag/grid code is unchanged. */
public final class FolderLayout {
 public static final String KEY="desktop_folders_v1",PREFIX="folder:";
 public static final int MAX_FOLDERS=100,MAX_MEMBERS=64;
 public static final class Folder{
  public final String id;public String name;private final ArrayList<String> members=new ArrayList<>();
  Folder(String id,String name,Collection<String> apps){this.id=id;this.name=validName(name);setMembers(apps);}
  public List<String> members(){return Collections.unmodifiableList(members);}
  public void setMembers(Collection<String> apps){members.clear();if(apps!=null){for(String app:apps)if(validApp(app)&&!members.contains(app)&&members.size()<MAX_MEMBERS)members.add(app);}}
 }
 private final LinkedHashMap<String,Folder> folders=new LinkedHashMap<>();
 public FolderLayout(){}
 public FolderLayout(String encoded){if(encoded==null)return;for(String line:encoded.split("\\n")){try{String[] f=line.split(",",-1);if(f.length<2||!isFolder(f[0])||folders.containsKey(f[0])||folders.size()>=MAX_FOLDERS)continue;ArrayList<String> apps=new ArrayList<>();for(int i=2;i<f.length;i++)apps.add(decode(f[i]));folders.put(f[0],new Folder(f[0],decode(f[1]),apps));}catch(IllegalArgumentException ignored){}}}
 private static boolean validApp(String s){return s!=null&&!s.startsWith(PREFIX)&&s.contains("/")&&s.length()<=800&&s.indexOf('\n')<0&&s.indexOf('\r')<0;}
 private static String validName(String name){if(name==null)return "Folder";String n=name.trim().replace('\n',' ').replace('\r',' ');if(n.isEmpty())return "Folder";return n.length()>40?n.substring(0,40):n;}
 public static boolean isFolder(String id){return id!=null&&id.matches("folder:[1-9][0-9]{0,5}");}
 public Folder get(String id){return folders.get(id);}
 public Collection<Folder> all(){return Collections.unmodifiableCollection(folders.values());}
 public Folder create(String name,Collection<String> apps){if(folders.size()>=MAX_FOLDERS)return null;int count=1;while(folders.containsKey(PREFIX+count))count++;Folder f=new Folder(PREFIX+count,name,apps);folders.put(f.id,f);return f;}
 public boolean rename(String id,String name){Folder f=get(id);if(f==null)return false;f.name=validName(name);return true;}
 public boolean remove(String id){return folders.remove(id)!=null;}
 public String encode(){StringBuilder s=new StringBuilder();for(Folder f:folders.values()){s.append(f.id).append(',').append(encodeText(f.name));for(String app:f.members)s.append(',').append(encodeText(app));s.append('\n');}return s.toString();}
 private static String encodeText(String s){return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));}
 private static String decode(String s){return new String(Base64.getUrlDecoder().decode(s),StandardCharsets.UTF_8);}
}
