package com.devotedtex.crm.prospects;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProspectLlmServiceTest {
    private final ObjectMapper json=new ObjectMapper();

    @Test
    void acceptsOnlySelectedProductsAndTheExactDraftShape()throws Exception{
        String valid="""
            {"fitScore":82,"fitReasons":["Relevant fabric category"],"productMatches":[{"productId":7,"reason":"Composition fits"}],"missingData":[],"riskFlags":["Confirm lead time"],"subject":"Fabric options","body":"Hello, please review these options."}
            """;

        ProspectLlmService.DraftResult result=ProspectLlmService.parseDraft(json,valid,Set.of(7L),"test-model");
        assertThat(result.fitScore()).isEqualTo(82);
        assertThat(result.productMatches()).extracting(ProspectLlmService.ProductMatch::productId).containsExactly(7L);

        assertThatThrownBy(()->ProspectLlmService.parseDraft(json,valid.replace("\"productId\":7","\"productId\":8"),Set.of(7L),"test-model"))
            .isInstanceOf(ResponseStatusException.class).hasMessageContaining("未选择的产品");
    }
}
