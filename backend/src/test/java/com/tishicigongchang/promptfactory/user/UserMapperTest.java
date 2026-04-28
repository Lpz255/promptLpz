package com.tishicigongchang.promptfactory.user;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class UserMapperTest {

    @Autowired
    private UserMapper userMapper;

    @Test
    void insertsAndReadsUserByUsername() {
        String username = "testuser" + System.nanoTime();
        UserAccount user = new UserAccount(null, username, "hash-value");
        userMapper.insert(user);

        UserAccount found = userMapper.findByUsername(username);
        assertThat(found).isNotNull();
        assertThat(found.username()).isEqualTo(username);
    }
}
