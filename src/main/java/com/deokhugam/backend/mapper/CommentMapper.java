package com.deokhugam.backend.mapper;

import com.deokhugam.backend.dto.comment.CommentDto;
import com.deokhugam.backend.entity.Comment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;


@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.WARN) // 스프링 빈 등록 + 누락 매핑은 화면 표시만
public interface CommentMapper {

    @Mapping(target = "reviewId", source = "review.id")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "userNickname", source = "user.nickname")
    CommentDto toDto(Comment comment);
}
