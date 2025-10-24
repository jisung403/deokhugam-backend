package com.deokhugam.backend.service;

import com.deokhugam.backend.dto.cursor.CursorPageResponseReviewDto;
import com.deokhugam.backend.dto.review.ReviewCreateRequest;
import com.deokhugam.backend.dto.review.ReviewDto;
import com.deokhugam.backend.dto.review.ReviewLikeDto;
import com.deokhugam.backend.dto.review.ReviewUpdateRequest;

public class ReviewService {
    // 리뷰 목록 조회 (Cursor 기반)
    CursorPageResponseReviewDto findReviews(Long cursor, int size, Long productId) {
        return null;
    }

    // 리뷰 생성
    ReviewDto create(ReviewCreateRequest req) {
        return null;
    }

    // 인기 리뷰 목록 조회 (좋아요 순)
    CursorPageResponseReviewDto findPopularReviews(Long cursor, int size) {
        return null;
    }

    // 리뷰 상세 조회
    ReviewDto findById(Long reviewId) {
        return null;
    }

    // 리뷰 수정
    ReviewDto update(Long reviewId, ReviewUpdateRequest req) {
        return null;
    }

    // 리뷰 논리 삭제
    void softDelete(Long reviewId) {

    }

    // 리뷰 물리 삭제
    void hardDelete(Long reviewId) {

    }

    // 리뷰 좋아요
    ReviewLikeDto likeReview(Long reviewId) {
        return null;
    }
}
