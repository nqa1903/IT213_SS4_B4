package com.example.stream;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
class IncidentStreamControllerTest {

    @MockBean
    ChatModel chatModel;

    @Test
    void contextLoads() {
    }
}
