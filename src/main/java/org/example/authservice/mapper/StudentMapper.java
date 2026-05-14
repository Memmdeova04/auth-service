package org.example.authservice.mapper;

import org.example.authservice.dto.StudentResponse;
import org.example.authservice.entity.Student;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface StudentMapper {
    @Mapping(target = "firstName", source = "user.firstName")
    @Mapping(target = "lastName", source = "user.lastName")
    @Mapping(target = "fatherName", source = "user.fatherName")
    @Mapping(target = "birthDate", source = "user.birthDate")
    @Mapping(target = "birthPlace", source = "user.birthPlace")
    @Mapping(target = "phone", source = "user.phone")
    @Mapping(target = "address", source = "user.address")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "profileImageUrl", source = "user.profileImageUrl")

    StudentResponse mapToResponse(Student entity);
}