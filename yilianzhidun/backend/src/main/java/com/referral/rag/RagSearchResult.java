package com.referral.rag;
public final class RagSearchResult {
    private final RagSource source; private final String excerpt; private final double score;
    public RagSearchResult(RagSource source,String excerpt,double score){this.source=source;this.excerpt=excerpt;this.score=score;}
    public RagSource getSource(){return source;} public String getExcerpt(){return excerpt;} public double getScore(){return score;}
}
