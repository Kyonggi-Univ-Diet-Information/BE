package com.kyonggi.diet.favoriteFood.controller;

import com.kyonggi.diet.Food.eumer.RestaurantType;
import com.kyonggi.diet.auth.util.JwtTokenUtil;
import com.kyonggi.diet.favoriteFood.dto.FavoriteFoodDTO;
import com.kyonggi.diet.favoriteFood.dto.FavoriteFoodToggleResponse;
import com.kyonggi.diet.favoriteFood.service.FavoriteFoodService;
import com.kyonggi.diet.member.MemberEntity;
import com.kyonggi.diet.member.service.CustomMembersDetailService;
import com.kyonggi.diet.member.service.MemberService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping(value = "/api/my-page/favorite-foods", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "찜한 메뉴 API", description = "마이페이지 찜한 메뉴 관련 API")
public class FavoriteFoodController {

    private final JwtTokenUtil jwtTokenUtil;
    private final CustomMembersDetailService customMembersDetailService;
    private final MemberService memberService;
    private final List<FavoriteFoodService> favoriteFoodServices;

    private final Map<RestaurantType, FavoriteFoodService> serviceMap = new EnumMap<>(RestaurantType.class);

    @PostConstruct
    public void initServiceMap() {
        for (FavoriteFoodService service : favoriteFoodServices) {
            serviceMap.put(service.getRestaurantType(), service);
            log.info("Registered FavoriteFoodService for {}", service.getRestaurantType());
        }
    }

    /** 찜 토글 (등록/취소) */
    @PostMapping("/{restaurantType}/{foodId}")
    public ResponseEntity<?> toggle(
            @PathVariable RestaurantType restaurantType,
            @PathVariable Long foodId,
            @RequestHeader(value = "Authorization", required = false) String token) {

        String email = extractEmail(token);
        if (email == null) {
            return unauthorized();
        }

        FavoriteFoodService service = serviceMap.get(restaurantType);
        if (service == null) {
            return ResponseEntity.badRequest().body("지원하지 않는 식당 타입입니다: " + restaurantType);
        }

        MemberEntity member = memberService.getMemberByEmail(email);
        boolean favorited = service.toggle(member.getId(), foodId);
        return ResponseEntity.ok(new FavoriteFoodToggleResponse(favorited));
    }

    /** 찜한 메뉴 목록 조회 (전 식당 합산, 최신순, 페이지네이션) */
    @GetMapping
    public ResponseEntity<?> getFavoriteList(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestParam(defaultValue = "0") int page) {

        String email = extractEmail(token);
        if (email == null) {
            return unauthorized();
        }

        MemberEntity member = memberService.getMemberByEmail(email);
        List<FavoriteFoodDTO> all = new ArrayList<>();
        for (FavoriteFoodService service : serviceMap.values()) {
            all.addAll(service.findAllByMember(member.getId()));
        }

        all.sort(Comparator.comparing(FavoriteFoodDTO::getFavoritedAt).reversed());

        int pageSize = 10;
        int total = all.size();
        int fromIndex = page * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        List<FavoriteFoodDTO> content = fromIndex >= total ? Collections.emptyList() : all.subList(fromIndex, toIndex);
        Page<FavoriteFoodDTO> result = new PageImpl<>(content, PageRequest.of(page, pageSize), total);

        return ResponseEntity.ok(result);
    }

    /** 단건 찜 여부 조회 */
    @GetMapping("/{restaurantType}/{foodId}/status")
    public ResponseEntity<?> getStatus(
            @PathVariable RestaurantType restaurantType,
            @PathVariable Long foodId,
            @RequestHeader(value = "Authorization", required = false) String token) {

        String email = extractEmail(token);
        if (email == null) {
            return ResponseEntity.ok(new FavoriteFoodToggleResponse(false));
        }

        FavoriteFoodService service = serviceMap.get(restaurantType);
        if (service == null) {
            return ResponseEntity.badRequest().body("지원하지 않는 식당 타입입니다: " + restaurantType);
        }

        MemberEntity member = memberService.getMemberByEmail(email);
        boolean favorited = service.isFavorited(member.getId(), foodId);
        return ResponseEntity.ok(new FavoriteFoodToggleResponse(favorited));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> handleNoSuchElement(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    }

    private String extractEmail(String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            return null;
        }

        String jwt = token.substring(7);
        String email = jwtTokenUtil.getUsernameFromToken(jwt);

        try {
            UserDetails userDetails = customMembersDetailService.loadUserByUsername(email);
            boolean valid = jwtTokenUtil.validateToken(jwt, userDetails);
            return valid ? email : null;
        } catch (Exception e) {
            return null;
        }
    }

    private ResponseEntity<String> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");
    }
}
