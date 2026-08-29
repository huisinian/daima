package com.referral.rag;
import java.util.*; import java.util.regex.*;
public final class RagAnswerService {
    private static final String SAFETY="\n\n⚠️ 仅供急救信息参考，不能替代医生诊断；如出现意识障碍、呼吸困难、持续胸痛或大量出血，请立即拨打 120。";
    private final LocalRagIndex index; private final int perMinute; private long windowStart; private int calls;
    private final Map<String,Cache> cache=new LinkedHashMap<String,Cache>(128,.75f,true){protected boolean removeEldestEntry(Map.Entry<String,Cache> e){return size()>100;}}; private final long ttl;
    public RagAnswerService(LocalRagIndex index,int perMinute,long ttl){this.index=index;this.perMinute=perMinute;this.ttl=ttl;this.windowStart=System.currentTimeMillis();}
    public synchronized RagAnswer answer(String question,RagGenerator generator){
        List<RagSearchResult> evidence=index.search(question,4); if(evidence.isEmpty())return new RagAnswer("insufficient-evidence","知识库暂无足够依据，建议咨询医务人员。"+SAFETY,evidence,0,0);
        long now=System.currentTimeMillis();Cache c=cache.get(question);if(c!=null&&now-c.at<ttl)return c.value;
        RagAnswer local=local(evidence); if(generator==null||!allow(now)){cache.put(question,new Cache(now,local));return local;}
        try{GeneratedAnswer g=generator.generate(question,evidence);if(valid(g.getText(),evidence.size())){RagAnswer a=new RagAnswer("deepseek-rag",g.getText()+sources(evidence)+SAFETY,evidence,g.getInputTokens(),g.getOutputTokens());cache.put(question,new Cache(now,a));return a;}}catch(Exception ignored){}
        cache.put(question,new Cache(now,local));return local;
    }
    private boolean allow(long now){if(now-windowStart>=60000){windowStart=now;calls=0;}if(calls>=perMinute)return false;calls++;return true;}
    private RagAnswer local(List<RagSearchResult> e){StringBuilder b=new StringBuilder("根据本地知识库检索结果：\n");for(int i=0;i<e.size();i++)b.append(i+1).append(". ").append(e.get(i).getExcerpt()).append(" [来源").append(i+1).append("]\n");b.append(sources(e)).append(SAFETY);return new RagAnswer("local-rag",b.toString(),e,0,0);}
    private static String sources(List<RagSearchResult> e){StringBuilder b=new StringBuilder("\n资料来源：\n");for(int i=0;i<e.size();i++){RagSource s=e.get(i).getSource();b.append("[来源").append(i+1).append("] ").append(s.getOrganization()).append("：《").append(s.getTitle()).append("》 ").append(s.getUrl()).append("\n");}return b.toString();}
    private static boolean valid(String text,int n){if(text==null||text.trim().isEmpty())return false;Matcher m=Pattern.compile("\\[来源(\\d+)]").matcher(text);boolean any=false;while(m.find()){any=true;int i=Integer.parseInt(m.group(1));if(i<1||i>n)return false;}return any;}
    private static final class Cache{final long at;final RagAnswer value;Cache(long at,RagAnswer value){this.at=at;this.value=value;}}
}
