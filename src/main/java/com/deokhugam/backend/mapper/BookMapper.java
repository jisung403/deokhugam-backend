package com.deokhugam.backend.mapper;

import com.deokhugam.backend.dto.book.BookCreateRequest;
import com.deokhugam.backend.dto.book.BookDto;
import com.deokhugam.backend.entity.Book;
import com.deokhugam.backend.support.IsbnUtils;
import org.mapstruct.*;

// ISBN 정규화는 매퍼 밖(IsbnUtils)에 둔다: 매퍼 안에 String → String 메서드가 있으면
// MapStruct가 그 메서드를 모든 String 필드(제목, 썸네일 URL 등)에 자동 적용한다.
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.WARN, imports = IsbnUtils.class) // 스프링 빈으로 등록 + 매핑 누락시 경고 표시
public interface BookMapper { // BookMapper 인터페이스 선언

    // 요청 DTO → 엔티티
    @Mapping(target = "id", ignore = true) // 기본키는 자동 생성되므로 매핑 제외
    @Mapping(target = "createdAt", ignore = true) // 생성 시각 자동 처리
    @Mapping(target = "updatedAt", ignore = true) // 수정 시각 자동 처리
    @Mapping(target = "deletedAt", ignore = true) // 논리삭제 컬럼 무시
    @Mapping(target = "reviewCount", constant = "0") // 리뷰 수 기본값 0 설정
    @Mapping(target = "rating", constant = "0.0") // 평점 기본값 0.0 설정
    @Mapping(target = "thumbnailUrl", source = "thumbnailUrl") // 썸네일 URL은 서비스 계층에서 주입
    @Mapping(target = "isbn", expression = "java(IsbnUtils.normalizeOrNull(request.isbn()))") // ISBN 정규화 처리
    Book toEntity(BookCreateRequest request, String thumbnailUrl); // 생성 요청 → 엔티티 매핑 메서드

    // 엔티티 → 응답 DTO
    BookDto toDto(Book book); // MapStruct가 동일 필드명을 자동 매핑
}
