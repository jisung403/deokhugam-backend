package com.deokhugam.backend.mapper;

import com.deokhugam.backend.dto.book.BookCreateRequest;
import com.deokhugam.backend.dto.book.BookDto;
import com.deokhugam.backend.entity.Book;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BookMapperTest {

    private final BookMapper bookMapper = Mappers.getMapper(BookMapper.class);

    private static final String S3_URL =
            "https://deokhugam-bucket.s3.ap-northeast-2.amazonaws.com/uploads/attachments/20251104_101010_ab12cd34.png";

    private final BookCreateRequest request = new BookCreateRequest(
            "C-언어 입문", "홍-길동", "설명-입니다", "한빛-미디어",
            LocalDate.of(2025, 11, 4), "978-89-6848-000-1");

    @Test
    @DisplayName("toEntity: ISBN만 하이픈이 제거되고 썸네일 URL과 다른 문자열 필드는 그대로 유지된다")
    void toEntityNormalizesOnlyIsbn() {
        Book book = bookMapper.toEntity(request, S3_URL);

        assertThat(book.getIsbn()).isEqualTo("9788968480001");
        assertThat(book.getThumbnailUrl()).isEqualTo(S3_URL);
        assertThat(book.getTitle()).isEqualTo("C-언어 입문");
        assertThat(book.getAuthor()).isEqualTo("홍-길동");
        assertThat(book.getDescription()).isEqualTo("설명-입니다");
        assertThat(book.getPublisher()).isEqualTo("한빛-미디어");
    }

    @Test
    @DisplayName("toDto: 엔티티 값을 바꾸지 않고 그대로 옮긴다")
    void toDtoKeepsValues() {
        Book book = bookMapper.toEntity(request, S3_URL);

        BookDto dto = bookMapper.toDto(book);

        assertThat(dto.thumbnailUrl()).isEqualTo(S3_URL);
        assertThat(dto.title()).isEqualTo("C-언어 입문");
        assertThat(dto.isbn()).isEqualTo("9788968480001");
    }
}
