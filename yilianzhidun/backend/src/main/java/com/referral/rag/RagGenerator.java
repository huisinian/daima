package com.referral.rag;
import java.util.List;
@FunctionalInterface public interface RagGenerator { GeneratedAnswer generate(String question, List<RagSearchResult> evidence) throws Exception; }
