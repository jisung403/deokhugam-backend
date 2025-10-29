package com.deokhugam.backend.repository;

import com.deokhugam.backend.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface BookRepository extends JpaRepository<Book, UUID> { // Book 엔티티용 JPA 리포지토리 인터페이스 선언
    boolean existsByIsbn(String isbn); // ISBN 중복 여부를 확인하는 메서드 시그니처 선언
    Optional<Book> findByIdAndDeletedAtIsNull(UUID id); // 논리 삭제되지 않은 도서를 조회하는 메서드 시그니처 선언
}
