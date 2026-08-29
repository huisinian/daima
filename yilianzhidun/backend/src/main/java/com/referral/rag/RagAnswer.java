package com.referral.rag;
import java.util.Collections; import java.util.List;
public final class RagAnswer {
    private final String mode,answer; private final List<RagSearchResult> sources; private final long inputTokens,outputTokens;
    public RagAnswer(String mode,String answer,List<RagSearchResult> sources,long inputTokens,long outputTokens){this.mode=mode;this.answer=answer;this.sources=Collections.unmodifiableList(sources);this.inputTokens=inputTokens;this.outputTokens=outputTokens;}
    public String getMode(){return mode;} public String getAnswer(){return answer;} public List<RagSearchResult> getSources(){return sources;} public long getInputTokens(){return inputTokens;} public long getOutputTokens(){return outputTokens;}
}
