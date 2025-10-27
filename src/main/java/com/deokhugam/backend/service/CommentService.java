package com.deokhugam.backend.service;

import com.deokhugam.backend.dto.comment.CommentCreateRequest;
import com.deokhugam.backend.dto.comment.CommentDto;
import com.deokhugam.backend.dto.comment.CommentUpdateRequest;
import com.deokhugam.backend.entity.Comment;
import com.deokhugam.backend.entity.Review;
import com.deokhugam.backend.entity.User;
import com.deokhugam.backend.mapper.CommentMapper;
import com.deokhugam.backend.repository.CommentRepository;
import com.deokhugam.backend.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RequiredArgsConstructor
@Service
public class CommentService {
    private final CommentRepository commentRepository;
    // private final ReviewRepository reviewRepository;   // <- 구현후 활성화 예정
    private final UserRepository userRepository;
    private final CommentMapper commentMapper;

    // 엔티티 매니저 (임시로 리뷰 관련 쿼리를 수행)
    @PersistenceContext
    private EntityManager em;

    /**
     * 댓글 생성
     * @param requesterId 요청 헤더의 사용자 ID(인증된 사용자)
     * @param request 생성 요청 바디
     * @return 생성된 댓글의 DTO
     * 구현나중에 해야함
     */
    @Transactional
    public CommentDto create(UUID requesterId, CommentCreateRequest request) {

        // 헤더의 사용자 ID와 바디의 userId가 동일해야 함 (보안상 이중 검증)
        if (!requesterId.equals(request.userId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "요청자와 작성자가 일치하지 않습니다."); // 403 반환
        }

        // 사용자 존재 + 논리삭제 아님 확인 (deleted_at is null 조건)
        User user = userRepository.findById(request.userId()) // 사용자 ID로 조회
                .filter(u -> u.getDeletedAt() == null)        // 논리삭제되지 않은 경우만 통과
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다.")); // 없으면 404

        // 리뷰 존재 + 논리삭제 아님 확인 (EntityManager로 직접 조회)
        Review review = em.find(Review.class, request.reviewId()); // 1차 캐시/DB에서 리뷰 로드
        if (review == null || review.getDeletedAt() != null) {     // 없거나 논리삭제면
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "리뷰를 찾을 수 없습니다."); // 404 반환
        }

        // 댓글 엔티티 생성 (Auditing 으로 createdAt/updatedAt 자동 세팅)
        Comment comment = Comment.builder()   // Lombok @SuperBuilder 사용
                .review(review)               // 연관 리뷰 설정
                .user(user)                   // 연관 사용자 설정
                .content(request.content())   // 댓글 내용 설정
                .build();                     // 인스턴스 생성

        // 저장
        Comment saved = commentRepository.save(comment); // DB에 insert

        // 리뷰의 comment_count 증가 (ReviewRepository 없이 JPQL로 업데이트)
        int updated = em.createQuery(
                        "update Review r set r.commentCount = r.commentCount + 1 where r.id = :id") // comment_count += 1
                .setParameter("id", review.getId()) // 파라미터 바인딩
                .executeUpdate();                   // 벌크 업데이트 실행

        // 업데이트가 1건이 아니면 비정상으로 판단
        if (updated != 1) { // 동시성/상태 이상 등
            throw new ResponseStatusException(HttpStatus.CONFLICT, "리뷰 집계 업데이트에 실패했습니다."); // 409 반환
        }

        // 엔티티 → DTO 변환 후 반환
        return commentMapper.toDto(saved); // CommentDto 생성하여 리턴
    }

    // 댓글 상세 정보 조회
    @Transactional(readOnly = true)
    public CommentDto getCommentById(UUID commentId) {
        Comment comment = commentRepository.findByIdAndDeletedAtIsNull(commentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."));
        return commentMapper.toDto(comment);
    }

    /**
     * 댓글 수정
     * - 본인 작성 댓글만 수정 가능
     * - 논리삭제된 댓글은 수정 불가
     */
    @Transactional
    public CommentDto updateComment(UUID commentId, UUID requesterId, CommentUpdateRequest request) {

        // 1) 활성 댓글만 조회
        Comment comment = commentRepository.findByIdAndDeletedAtIsNull(commentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."));

        // 2) 권한 체크 (작성자 본인만)
        if (!comment.getUser().getId().equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "댓글 수정 권한이 없습니다.");
        }

        // 3) 내용 정규화 + 유효성 검사 (엔티티는 그대로, 서비스에서 처리)
        String normalized = request.content() == null ? "" : request.content().trim();
        if (normalized.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "댓글 내용은 비어 있을 수 없습니다.");
        }

        // 4) 변경 없으면 no-op (updatedAt도 그대로 유지)
        if (normalized.equals(comment.getContent())) {
            return commentMapper.toDto(comment);
        }

        // 5) 엔티티의 기존 도메인 메서드 사용 (엔티티 수정 불필요)
        comment.update(new CommentUpdateRequest(normalized));

        // 더티체킹으로 content 변경됨 → Auditing이 updatedAt 자동 갱신
        return commentMapper.toDto(comment);
    }




}
