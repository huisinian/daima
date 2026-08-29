package com.referral.rag;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RagBehaviorTest {

    @Test
    void recallsStrokeEvidenceAndAddsSafetyNotice() {
        RagDocument stroke = new RagDocument(
                "stroke",
                "卒中 FAST 识别",
                "测试来源",
                "https://example.test/stroke",
                "突发口角歪斜、一侧肢体无力、言语不清，应立即拨打120。",
                "both"
        );

        RagAnswer answer = new RagAnswerService(
                LocalRagIndex.fromDocuments(List.of(stroke)),
                20,
                600_000L
        ).answer("突发口角歪斜和一侧无力怎么办", null);

        assertEquals("local-rag", answer.getMode());
        assertTrue(answer.getAnswer().contains("[来源1]"));
        assertTrue(answer.getAnswer().contains("拨打 120"));
    }
}
