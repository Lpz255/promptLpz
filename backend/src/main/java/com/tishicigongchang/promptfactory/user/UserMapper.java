package com.tishicigongchang.promptfactory.user;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper {
    void insert(UserAccount user);
    UserAccount findByUsername(String username);
    UserAccount findById(Long id);
}
