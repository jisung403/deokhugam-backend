package com.deokhugam.backend.service;

import com.deokhugam.backend.dto.book.BookCreateRequest;
import com.deokhugam.backend.dto.book.BookDto;
import com.deokhugam.backend.dto.book.BookUpdateRequest;
import com.deokhugam.backend.dto.book.NaverBookDto;
import com.deokhugam.backend.dto.cursor.CursorPageResponseBookDto;
import com.deokhugam.backend.entity.Book;
import com.deokhugam.backend.integration.naver.NaverBookClient;
import com.deokhugam.backend.mapper.BookMapper;
import com.deokhugam.backend.repository.BookRepository;
import com.deokhugam.backend.repository.query.BookQueryRepository;
import com.deokhugam.backend.storage.StoragePort;
import com.deokhugam.backend.support.IsbnUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class BookService {
    private final BookRepository bookRepository;
    private final StoragePort storagePort;
    private final BookMapper bookMapper;
    private final BookQueryRepository bookQueryRepository;
    private final NaverBookClient naverBookClient; // 네이버 클라이언트 의존성

    // 도서 등록
    @Transactional // 데이터 정합성을 보장하기 위한 트랜잭션 경계 선언
    public BookDto create(BookCreateRequest request, MultipartFile thumbnailImage) { // 도서 등록을 수행하는 서비스 메서드 선언
        String normalizedIsbn = IsbnUtils.normalizeOrNull(request.isbn()); // ISBN 값을 정규화하여 변수에 보관
        if (normalizedIsbn != null && bookRepository.existsByIsbn(normalizedIsbn)) { // 정규화된 ISBN이 존재하고 이미 저장소에 있다면
            throw new IllegalStateException("이미 존재하는 ISBN입니다: " + normalizedIsbn); // 중복 ISBN 예외를 던짐(글로벌 Advice에서 409로 매핑 권장)
        }

        String thumbnailUrl = null; // 업로드된 썸네일 URL을 보관할 변수를 null로 초기화
        if (thumbnailImage != null && !thumbnailImage.isEmpty()) { // 파일이 전달되었고 내용이 비어있지 않다면
            thumbnailUrl = storagePort.uploadImage(thumbnailImage, "books"); // 스토리지에 업로드하고 공개 URL을 받아 변수에 저장
        }

        Book entity = bookMapper.toEntity(request, thumbnailUrl); // 요청 DTO와 썸네일 URL을 이용해 엔티티를 생성
        Book saved = bookRepository.save(entity);
        return bookMapper.toDto(saved);
    }

    // 도서 상세 정보 조회
    @Transactional(readOnly = true) // 읽기 전용 트랜잭션
    public BookDto getById(UUID bookId) { // 도서 상세 조회 비즈니스 메서드
        Book book = bookRepository.findByIdAndDeletedAtIsNull(bookId) // 논리삭제 안 된 도서만 조회
                .orElseThrow(() -> new IllegalStateException("존재하지 않거나 삭제된 도서입니다.")); // 없으면 예외 발생
        return bookMapper.toDto(book); // 엔티티를 DTO로 변환해 반환
    }

    // 도서 수정
    @Transactional // 쓰기 트랜잭션
    public BookDto update(UUID bookId, BookUpdateRequest request, MultipartFile thumbnailImage) { // 도서 정보 수정 메서드
        Book book = bookRepository.findByIdAndDeletedAtIsNull(bookId) // 유효한 도서 엔티티 조회
                .orElseThrow(() -> new IllegalStateException("존재하지 않거나 삭제된 도서입니다.")); // 없으면 예외

        book.update(request); // 제목/저자/소개/출판사/출간일만 변경(엔티티 도메인 로직 사용)

        if (thumbnailImage != null && !thumbnailImage.isEmpty()) { // 썸네일 파일이 전달되었고 비어있지 않다면
            String newUrl = storagePort.uploadImage(thumbnailImage, "books"); // 스토리지에 업로드 후 공개 URL 획득
            book.updateThumbnailUrl(newUrl); // 엔티티에 새 썸네일 URL 반영
        }

        // JPA 더티체킹으로 변경사항 자동 플러시 → 별도 save 호출 불필요
        return bookMapper.toDto(book); // 변경된 엔티티를 DTO로 변환해 반환
    }

    @Transactional // 쓰기 트랜잭션 시작
    public void softDelete(UUID bookId) { // 도서 논리 삭제 메서드
        Book book = bookRepository.findByIdAndDeletedAtIsNull(bookId) // 논리삭제되지 않은 도서만 조회
                .orElseThrow(() -> new IllegalStateException("존재하지 않거나 이미 삭제된 도서입니다.")); // 없으면 예외
        book.softDelete(); // 엔티티의 논리 삭제 도메인 메서드 호출(deletedAt=now)
        // JPA 더티체킹으로 자동 반영되므로 save 호출 불필요
    }

    // 도서 물리 삭제 (하드)
    @Transactional // 쓰기 트랜잭션 경계를 지정
    public void hardDelete(UUID bookId) { // 물리 삭제를 수행하는 메서드 선언
        Book book = bookRepository.findById(bookId) // ID로 도서를 조회(논리삭제 포함)
                .orElseThrow(() -> new IllegalStateException("존재하지 않는 도서입니다.")); // 없으면 예외 발생

        try { // FK 제약 위반 등 삭제 실패 상황을 포착하기 위한 블록 시작
            bookRepository.delete(book); // JPA를 통해 엔티티를 물리 삭제 요청
            bookRepository.flush(); // 즉시 플러시하여 DB 레벨 제약 위반을 여기서 감지
        } catch (DataIntegrityViolationException e) { // 외래키 제약 등으로 삭제가 거부된 경우
            throw new IllegalStateException("연관 데이터(리뷰/댓글/좋아요 등)가 있어 물리 삭제할 수 없습니다.", e); // 의미있는 메시지로 감싸서 재던짐
        }
    }

    public CursorPageResponseBookDto list( // 도서 목록 조회 비즈니스 메서드
                                           String keyword, // 검색어
                                           String orderBy, // 정렬 기준
                                           Sort.Direction direction, // 정렬 방향
                                           String cursor, // 커서 문자열(UUID)
                                           Instant after, // 보조 커서
                                           Integer limit // 페이지 크기
    ) {
        UUID cursorId = (cursor == null || cursor.isBlank()) ? null : UUID.fromString(cursor); // 커서 문자열을 UUID로 변환
        int size = (limit == null) ? 50 : limit; // 기본 페이지 크기를 50으로 설정
        return bookQueryRepository.findByKeywordWithCursor( // 레포지토리에 위임
                keyword, // 검색어 전달
                orderBy, // 정렬 키 전달
                direction, // 정렬 방향 전달
                cursorId, // 변환된 커서 UUID 전달
                after, // 보조 커서 전달
                size // 페이지 크기 전달
        );
    }

    public NaverBookDto getByIsbn(String isbn) { // ISBN으로 도서 조회
        return naverBookClient.findByIsbn(isbn); // 네이버 클라이언트에 위임
    }


}
