package com.kyonggi.diet.controllerDocs;

import com.kyonggi.diet.member.CustomUserDetails;
import com.kyonggi.diet.member.DTO.UpdateNicknameRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

public interface MemberControllerDocs {

    @Operation(summary = "닉네임 유효 확인", description = "해당 닉네임이 유효한지 확인(2~15자의 대소문자 영어 및 한국어 및 숫자 가능), 비속어 불가능, 중복 체크")
    @Parameter(name = "nickname", description = "닉네임")
    ResponseEntity<?> checkNickname(
            @RequestParam String nickname
    );

    @Operation(summary = "닉네임 업데이트", description = "회원 닉네임 변경")
    ResponseEntity<?> updateNickname(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestBody UpdateNicknameRequest request

    );
}
