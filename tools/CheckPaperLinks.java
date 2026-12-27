import java.io.*;
import java.util.*;
import java.util.jar.*;
import java.lang.classfile.*;
import java.lang.classfile.constantpool.*;
/** Run with JDK 25 and one Paper API plus dependencies on the classpath.
 * Uses the JDK class-file API, without initializing Paper's live server registries.
 * Example: java -cp "<api-and-dependencies>" tools/CheckPaperLinks.java target/MyItem-5.0.jar
 */
public class CheckPaperLinks {
 static Map<String,ClassModel> types = new HashMap<>();
 static ClassFile cf = ClassFile.of();
 static ClassModel model(String name) throws Exception {
  if(types.containsKey(name)) return types.get(name);
  try(var in=ClassLoader.getSystemResourceAsStream(name+".class")){
   var type = in==null?null:cf.parse(in.readAllBytes());types.put(name,type);return type;
  }
 }
 static boolean has(ClassModel c,String n,String desc,boolean field,Set<String> seen)throws Exception {
  if(c==null||!seen.add(c.thisClass().asInternalName()))return false;
  if(field){for(var m:c.fields())if(m.fieldName().equalsString(n)&&m.fieldType().equalsString(desc))return true;}
  else {for(var m:c.methods())if(m.methodName().equalsString(n)&&m.methodType().equalsString(desc))return true;}
  if(n.equals("<init>"))return false;
  for(var p:c.interfaces())if(has(model(p.asInternalName()),n,desc,field,seen))return true;
  return c.superclass().isPresent()&&has(model(c.superclass().get().asInternalName()),n,desc,field,seen);
 }
 public static void main(String[] args)throws Exception {
  if (args.length == 0 || model("org/bukkit/Bukkit") == null) throw new IllegalArgumentException("Supply a plugin jar and a Paper API classpath");
  for(String path:args){Map<String,Set<String>> problems=new TreeMap<>();int count=0;
  try(var jar=new JarFile(path)) {
   String descriptor = new String(jar.getInputStream(jar.getJarEntry("plugin.yml")).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
   if (!descriptor.contains("api-version: '1.21'") || jar.getEntry("org/bukkit/Bukkit.class")!=null) throw new AssertionError("Invalid plugin packaging");
   for(var e:Collections.list(jar.entries())){
    if(!e.getName().startsWith("org/ThienNguyen/")||!e.getName().endsWith(".class"))continue;
    var caller=cf.parse(jar.getInputStream(e).readAllBytes());
    if(caller.majorVersion()>65)throw new AssertionError("Class needs Java >21: "+e);
    for(var x:caller.constantPool()){
     var owner=x instanceof MemberRefEntry r?r.owner().asInternalName():x instanceof ClassEntry cls?cls.asInternalName():"";
     if(!owner.startsWith("org/bukkit/")&&!owner.startsWith("io/papermc/")&&!owner.startsWith("com/destroystokyo/")&&!owner.startsWith("net/kyori/"))continue;
     count++;
     var c=model(owner);String reason=null;
     if(c==null)reason="missing class "+owner;
     else if(x instanceof MemberRefEntry ref){
      var n=ref.name().stringValue();var desc=ref.type().stringValue();
      boolean field=x instanceof FieldRefEntry;
      if(!field && (x instanceof InterfaceMethodRefEntry)!=c.flags().has(java.lang.reflect.AccessFlag.INTERFACE))reason="kind "+owner+"."+n+desc;
      if(!has(c,n,desc,field,new HashSet<>()))reason="missing "+owner+"."+n+desc;
      // This signature links successfully but throws UnsupportedOperationException on Paper 1.21.8.
      if(n.equals("getCategory") && desc.equals("()Lorg/bukkit/entity/EntityCategory;"))
          reason="unsupported at runtime: "+owner+"."+n+desc;
     }
     if(reason!=null)problems.computeIfAbsent(reason,k->new TreeSet<>()).add(e.getName().replaceAll(".*/|\\.class$",""));
    }
   }
  }
  System.out.println(count+" refs, "+problems.size()+" problems");problems.forEach((k,v)->System.out.println(k+" : "+v.stream().limit(7).toList()+" ("+v.size()+")"));
  if(count == 0 || !problems.isEmpty()) throw new AssertionError("Paper API binary linkage check failed");
  }
 }
}
