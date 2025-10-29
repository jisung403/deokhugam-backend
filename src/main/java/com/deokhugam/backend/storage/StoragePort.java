package com.deokhugam.backend.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StoragePort { // 스토리지 동작을 추상화한 포트 인터페이스 선언
    String uploadImage(MultipartFile file, String objectKeyPrefix); // 이미지를 업로드하고 공개 URL을 반환하는 메서드 시그니처 선언
}
