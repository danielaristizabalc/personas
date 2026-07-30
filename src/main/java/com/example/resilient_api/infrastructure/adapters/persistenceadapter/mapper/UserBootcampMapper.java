package com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper;

import com.example.resilient_api.domain.model.UserBootcamp;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.UserBootcampEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserBootcampMapper {
    @Mapping(source = "userId", target = "userId")
    @Mapping(source = "bootcampId", target = "bootcampId")
    @Mapping(source = "createdAt", target = "createdAt")
    UserBootcamp toModel(UserBootcampEntity entity);

    @Mapping(source = "userId", target = "userId")
    @Mapping(source = "bootcampId", target = "bootcampId")
    @Mapping(source = "createdAt", target = "createdAt")
    UserBootcampEntity toEntity(UserBootcamp model);
}