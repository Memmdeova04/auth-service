package org.example.authservice.mapper;

import org.example.authservice.dto.TeacherResponse;
import org.example.authservice.entity.Teacher;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface TeacherMapper {
    @Mapping(target = "firstName", source = "user.firstName")
    @Mapping(target = "lastName", source = "user.lastName")
    @Mapping(target = "fatherName", source = "user.fatherName")
    @Mapping(target = "birthDate", source = "user.birthDate")
    @Mapping(target = "birthPlace", source = "user.birthPlace")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "phone", source = "user.phone")
    @Mapping(target = "profileImageUrl", source = "user.profileImageUrl")

    TeacherResponse mapToResponse(Teacher entity);
}
