package com.deokhugam.backend.controller;

import com.deokhugam.backend.dto.comment.CommentCreateRequest;
import com.deokhugam.backend.dto.comment.CommentDto;
import com.deokhugam.backend.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/comments")
public class CommentController {

    public final CommentService commentService;

    /**
     * 댓글 등록
     *   - Request body: { reviewId, userId, content }
     *   - Response body: { id, reviewId, userId, userNickname, content, createdAt, updatedAt }
     *   - Status: 201 Created
     */
    @PostMapping // POST /api/comments
    public ResponseEntity<CommentDto> create(
            // 요구사항명세: 로그인에 성공한 사용자의 모든 요청 헤더(Deokhugam-Request-User-ID)에 사용자의 ID가 포함됩니다.
            @RequestHeader("Deokhugam-Request-User-ID") UUID requesterId,
            @Valid @RequestBody CommentCreateRequest request
    ) {

        CommentDto saved = commentService.create(requesterId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
