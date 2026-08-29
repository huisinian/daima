package com.referral.rag;
import java.util.*;
public final class LocalRagIndex {
    private final List<RagDocument> documents;
    private LocalRagIndex(List<RagDocument> documents){this.documents=new ArrayList<>(documents);}
    public static LocalRagIndex empty(){return new LocalRagIndex(Collections.emptyList());}
    public static LocalRagIndex fromDocuments(List<RagDocument> documents){return new LocalRagIndex(documents==null?Collections.emptyList():documents);}
    public List<RagSearchResult> search(String question,int limit){
        if(question==null||question.trim().length()<2||limit<1)return Collections.emptyList();
        Set<String> q=tokens(question); List<RagSearchResult> out=new ArrayList<>();
        for(RagDocument d:documents){Set<String> body=tokens(d.getContent());Set<String> title=tokens(d.getTitle());double score=0;
            for(String t:q){if(body.contains(t))score+=1;if(title.contains(t))score+=2.5;}
            if(score>=2){String excerpt=d.getContent().length()>360?d.getContent().substring(0,360)+"…":d.getContent();out.add(new RagSearchResult(new RagSource(d.getId(),d.getTitle(),d.getOrganization(),d.getUrl()),excerpt,score));}}
        out.sort((a,b)->Double.compare(b.getScore(),a.getScore())); return out.size()>limit?new ArrayList<>(out.subList(0,limit)):out;
    }
    private static Set<String> tokens(String value){String s=value.toLowerCase(Locale.ROOT).replaceAll("[^\\p{IsHan}a-z0-9]+","");Set<String> out=new HashSet<>();for(int i=0;i+1<s.length();i++)out.add(s.substring(i,i+2));for(String w:value.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))if(w.length()>1)out.add(w);return out;}
}
