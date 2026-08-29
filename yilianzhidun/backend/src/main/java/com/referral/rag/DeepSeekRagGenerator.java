package com.referral.rag;
import org.springframework.http.*; import org.springframework.web.client.RestTemplate; import java.util.*;
public final class DeepSeekRagGenerator implements RagGenerator {
 private final RestTemplate http;private final String key,base,model;
 public DeepSeekRagGenerator(RestTemplate http,String key,String base,String model){this.http=http;this.key=key;this.base=base;this.model=model;}
 @SuppressWarnings("unchecked") public GeneratedAnswer generate(String q,List<RagSearchResult> e){StringBuilder ctx=new StringBuilder();for(int i=0;i<e.size()&&ctx.length()<4800;i++)ctx.append("[来源").append(i+1).append("] ").append(e.get(i).getExcerpt()).append('\n');
  List<Map<String,String>> msgs=List.of(Map.of("role","system","content","你是急救信息检索助手。只能依据给定资料回答，每项医疗事实必须标注[来源N]；证据不足时明确说明；不得诊断或开药。"),Map.of("role","user","content","问题："+q+"\n资料：\n"+ctx));
  Map<String,Object> body=new HashMap<>();body.put("model",model);body.put("messages",msgs);body.put("max_tokens",512);body.put("temperature",0.2);body.put("stream",false);HttpHeaders h=new HttpHeaders();h.setContentType(MediaType.APPLICATION_JSON);h.setBearerAuth(key);
  Map<String,Object> r=http.postForObject(base+"/chat/completions",new HttpEntity<>(body,h),Map.class);List<Map<String,Object>> choices=(List<Map<String,Object>>)r.get("choices");Map<String,Object> msg=(Map<String,Object>)choices.get(0).get("message");Map<String,Object> usage=(Map<String,Object>)r.getOrDefault("usage",Collections.emptyMap());return new GeneratedAnswer(String.valueOf(msg.get("content")),num(usage.get("prompt_tokens")),num(usage.get("completion_tokens")));}
 private static long num(Object o){return o instanceof Number?((Number)o).longValue():0;}
}
