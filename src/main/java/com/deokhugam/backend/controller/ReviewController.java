package com.deokhugam.backend.controller;

import com.deokhugam.backend.dto.cursor.CursorPageResponseReviewDto;
import com.deokhugam.backend.dto.review.ReviewDto;
import com.deokhugam.backend.dto.review.ReviewLikeDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("api/reviews")
public class ReviewController {

    // 리뷰 목록 조회
    @GetMapping
    public ResponseEntity<CursorPageResponseReviewDto> findReviews () {
        return null;
    }

    // 리뷰 등록
    @PostMapping
    public ResponseEntity<CursorPageResponseReviewDto> create () {
        return null;
    }

    // 리뷰 좋아요
    @PostMapping("/{reviewId}/like")
    public ResponseEntity<ReviewLikeDto> likeReview () {
        return null;
    }

    // 리뷰 상세 정보 조회
    @GetMapping("/{reviewId}")
    public ResponseEntity<ReviewDto> findById () {
        return null;
    }

    // 리뷰 논리 삭제
    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Void> delete () {
        return null;
    }

    // 리뷰 수정
    @PatchMapping("/{reviewId}")
    public ResponseEntity<ReviewDto> update () {
        return null;
    }

    // 인기 리뷰 목록 조회
    @GetMapping("/popular")
    public ResponseEntity<CursorPageResponseReviewDto> findPopularReviews () {
        return null;
    }

    // 리뷰 물리 삭제
    @DeleteMapping("/{reviewId}/hard")
    public ResponseEntity<Void> hardDelete () {
        return null;
    }

}
