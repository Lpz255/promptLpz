package com.tishicigongchang.promptfactory.optimize;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tishicigongchang.promptfactory.auth.JwtTokenService;
import com.tishicigongchang.promptfactory.user.UserAccount;
import com.tishicigongchang.promptfactory.user.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OptimizeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Test
    void returnsVisibleConfigurationErrorWhenSelectedProviderIsNotConfigured() throws Exception {
        String username = "optuser" + System.nanoTime();
        userMapper.insert(new UserAccount(null, username, "hash-value"));
        UserAccount user = userMapper.findByUsername(username);
        String token = jwtTokenService.generateToken(user.id(), user.username());

        mockMvc.perform(post("/api/optimize")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "rawPrompt":"写一篇文章",
                      "contextNote":"面向产品经理，要求结构清晰",
                      "targetProvider":"CLAUDE"
                    }
                """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("LLM_CONFIGURATION_ERROR"))
            .andExpect(jsonPath("$.message").value("app.llm.claude.api-key is required"));
    }
}
