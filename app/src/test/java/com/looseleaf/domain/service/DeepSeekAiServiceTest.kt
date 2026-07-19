package com.looseleaf.domain.service

import org.junit.Assert.assertEquals
import org.junit.Test

class DeepSeekAiServiceTest {
    @Test
    fun `resolves chat and models endpoints from base or full completion URL`() {
        assertEquals(
            "https://example.test/v1/chat/completions",
            AiEndpointResolver.chatCompletionsUrl("https://example.test/v1")
        )
        assertEquals(
            "https://example.test/v1/models",
            AiEndpointResolver.modelsUrl("https://example.test/v1")
        )
        assertEquals(
            "https://example.test/v1/chat/completions",
            AiEndpointResolver.chatCompletionsUrl("https://example.test/v1/chat/completions")
        )
        assertEquals(
            "https://example.test/v1/models",
            AiEndpointResolver.modelsUrl("https://example.test/v1/chat/completions")
        )
    }
}
