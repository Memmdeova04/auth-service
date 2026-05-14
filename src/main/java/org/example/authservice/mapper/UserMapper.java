package org.example.authservice.mapper;

import org.example.authservice.dto.CreateUserRequest;
import org.example.authservice.dto.UserResponse;
import org.example.authservice.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper {
    User mapToEntity(CreateUserRequest request);
    UserResponse mapToResponse(User entity);
}
