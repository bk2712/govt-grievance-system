package com.example.demo.mapper;

import com.example.demo.dto.user.UserResponse;
import com.example.demo.entity.Users;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "enabled", source = "enabled")
    UserResponse toResponse(Users entity);
}
