package com.tishicigongchang.promptfactory.history;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtTokenService jwtTokenService;

    private UserAccount insertUser(String prefix) {
        String username = prefix + System.nanoTime();
        userMapper.insert(new UserAccount(null, username, "hash-value"));
        return userMapper.findByUsername(username);
    }

    @Test
    void listsHistoryAfterOptimization() throws Exception {
        UserAccount user = insertUser("histuser");
        String token = jwtTokenService.generateToken(user.id(), user.username());

        mockMvc.perform(post("/api/optimize")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "rawPrompt":"写文章", "contextNote":"面向产品经理", "targetProvider":"GPT" }
                    """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/history")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].finalPrompt").isNotEmpty())
                .andExpect(jsonPath("$[0].targetProvider").value("GPT"));
    }

    @Test
    void returnsDetailForOwnRecord() throws Exception {
        UserAccount user = insertUser("detuser");
        String token = jwtTokenService.generateToken(user.id(), user.username());

        MvcResult result = mockMvc.perform(post("/api/optimize")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "rawPrompt":"翻译", "contextNote":"中译英", "targetProvider":"CLAUDE" }
                    """))
                .andExpect(status().isOk())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        int requestId = com.jayway.jsonpath.JsonPath.read(body, "$.requestId");

        mockMvc.perform(get("/api/history/" + requestId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(requestId))
                .andExpect(jsonPath("$.finalPrompt").isNotEmpty())
                .andExpect(jsonPath("$.targetProvider").value("CLAUDE"));
    }

    @Test
    void rejectsAccessToOtherUsersRecord() throws Exception {
        UserAccount owner = insertUser("owner");
        UserAccount other = insertUser("other");
        String ownerToken = jwtTokenService.generateToken(owner.id(), owner.username());
        String otherToken = jwtTokenService.generateToken(other.id(), other.username());

        MvcResult result = mockMvc.perform(post("/api/optimize")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "rawPrompt":"测试", "contextNote":"", "targetProvider":"GEMINI" }
                    """))
                .andExpect(status().isOk())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        int requestId = com.jayway.jsonpath.JsonPath.read(body, "$.requestId");

        mockMvc.perform(get("/api/history/" + requestId)
                .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isBadRequest());
    }
}
