package com.referral.rag;
import java.io.*; import java.nio.charset.StandardCharsets; import java.nio.file.*; import java.util.*;
public final class KnowledgeBaseLoader {
 public List<RagDocument> load(Path dir) throws IOException {List<RagDocument> out=new ArrayList<>();if(!Files.isDirectory(dir))return out;try(java.util.stream.Stream<Path>s=Files.list(dir)){for(Path p:(Iterable<Path>)s.filter(x->{String n=x.getFileName().toString().toLowerCase();return n.endsWith(".md")||n.endsWith(".txt");})::iterator)out.add(parse(p));}return out;}
 private RagDocument parse(Path p)throws IOException{String raw=Files.readString(p,StandardCharsets.UTF_8);Map<String,String>m=new HashMap<>();String body=raw;if(raw.startsWith("---")){int end=raw.indexOf("\n---",3);if(end>0){for(String line:raw.substring(3,end).split("\\R")){int k=line.indexOf(':');if(k>0)m.put(line.substring(0,k).trim(),line.substring(k+1).trim());}body=raw.substring(end+4).trim();}}String id=p.getFileName().toString().replaceFirst("\\.[^.]+$","");return new RagDocument(id,m.getOrDefault("title",id),m.getOrDefault("source_organization","未注明"),m.getOrDefault("source_url",""),body,m.getOrDefault("audience","both"));}
}
