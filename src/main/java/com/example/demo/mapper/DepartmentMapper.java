package com.example.demo.mapper;

import com.example.demo.dto.department.DepartmentResponse;
import com.example.demo.entity.Department;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DepartmentMapper {

    @Mapping(target = "active", source = "active")
    DepartmentResponse toResponse(Department entity);
}
