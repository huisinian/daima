package com.referral.rag;
public final class GeneratedAnswer {
    private final String text; private final long inputTokens,outputTokens;
    public GeneratedAnswer(String text,long inputTokens,long outputTokens){this.text=text;this.inputTokens=inputTokens;this.outputTokens=outputTokens;}
    public String getText(){return text;} public long getInputTokens(){return inputTokens;} public long getOutputTokens(){return outputTokens;}
}
