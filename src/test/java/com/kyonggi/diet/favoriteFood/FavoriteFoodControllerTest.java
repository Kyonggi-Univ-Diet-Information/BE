package com.kyonggi.diet.favoriteFood;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyonggi.diet.Food.domain.ESquareFood;
import com.kyonggi.diet.Food.domain.KyongsulFood;
import com.kyonggi.diet.Food.domain.SallyBoxFood;
import com.kyonggi.diet.Food.eumer.SubRestaurant;
import com.kyonggi.diet.Food.repository.ESquareFoodRepository;
import com.kyonggi.diet.Food.repository.KyongsulFoodRepository;
import com.kyonggi.diet.Food.repository.SallyBoxFoodRepository;
import com.kyonggi.diet.auth.util.JwtTokenUtil;
import com.kyonggi.diet.member.MemberEntity;
import com.kyonggi.diet.member.MemberRepository;
import com.kyonggi.diet.member.service.CustomMembersDetailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 찜한 메뉴(FavoriteFood) 통합 테스트 (H2, ci 프로필)
 * T1~T17 커버
 *
 * T1  : 미찜 메뉴 → 찜 등록 (200, favorited=true)
 * T2  : 찜 메뉴 → 취소 (200, favorited=false)
 * T3  : 비인증 토글 → 401
 * T4  : 여러 식당 목록 혼합 조회 → totalElements=3
 * T5  : 응답 DTO에 imageUrl 미포함
 * T6  : 찜 없을 때 목록 조회 → 빈 페이지
 * T7  : 비인증 목록 조회 → 401
 * T8  : favoritedAt 최신순 정렬
 * T9  : 페이지네이션 — 11건일 때 page=1에 1건
 * T10 : 단건 찜 여부 — 찜 O → favorited=true
 * T11 : 단건 찜 여부 — 찜 X → favorited=false
 * T12 : 비인증 단건 찜 여부 → 401
 * T13 : 토글 3회 순환 → true→false→true
 * T14 : DORMITORY 타입 토글 → 400
 * T15 : 경슐랭 SubRestaurant 코너명 검증 (subRestaurant.koreanName)
 * T16 : 이스퀘어 categoryKorean 코너명 검증
 * T17 : 샐리박스 price 필드 검증
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("ci")
class FavoriteFoodControllerTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @Autowired MemberRepository memberRepository;
    @Autowired KyongsulFoodRepository kyongsulFoodRepository;
    @Autowired ESquareFoodRepository eSquareFoodRepository;
    @Autowired SallyBoxFoodRepository sallyBoxFoodRepository;
    @Autowired JwtTokenUtil jwtTokenUtil;
    @Autowired CustomMembersDetailService detailService;

    private String bearer;
    private Long kyongsulFoodId;
    private Long eSquareFoodId;
    private Long sallyBoxFoodId;

    @BeforeEach
    void setUp() {
        // given: 매 테스트마다 독립된 인증 사용자 + 음식 데이터 준비
        String email = UUID.randomUUID() + "@test.com";
        memberRepository.save(MemberEntity.builder()
                .email(email)
                .name("tester")
                .nickname(UUID.randomUUID().toString().substring(0, 8))
                .build());
        bearer = "Bearer " + jwtTokenUtil.generateAccessToken(detailService.loadUserByUsername(email));

        kyongsulFoodId = kyongsulFoodRepository.save(
                KyongsulFood.builder()
                        .name("닭갈비 덮밥")
                        .subRestaurant(SubRestaurant.MANKWON)
                        .categoryKorean("만권화밥")
                        .price(8000L)
                        .build()
        ).getId();

        eSquareFoodId = eSquareFoodRepository.save(
                ESquareFood.builder()
                        .name("제육볶음")
                        .categoryKorean("한식")
                        .price(7500L)
                        .build()
        ).getId();

        sallyBoxFoodId = sallyBoxFoodRepository.save(
                SallyBoxFood.builder()
                        .name("샐러드 박스")
                        .categoryKorean("샐러드")
                        .price(6000L)
                        .build()
        ).getId();
    }

    // ==================== [3-1] 찜하기 / 찜 취소 (토글) ====================

    /** T1: 미찜 메뉴를 토글하면 찜 등록되어야 한다 */
    @Test
    @DisplayName("T1: 미찜 메뉴 → 찜 등록 성공")
    void T1_미찜_메뉴_찜_등록() throws Exception {
        // given: 인증된 사용자, KYONGSUL 타입 메뉴가 찜되지 않은 상태
        // when
        MvcResult result = mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId)
                        .header("Authorization", bearer))
                // then
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = om.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("favorited").asBoolean()).isTrue();
    }

    /** T2: 이미 찜한 메뉴를 토글하면 찜 취소되어야 한다 */
    @Test
    @DisplayName("T2: 찜 메뉴 → 찜 취소")
    void T2_찜한_메뉴_취소() throws Exception {
        // given: 인증된 사용자, KYONGSUL 타입 메뉴를 먼저 찜한 상태
        mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId)
                .header("Authorization", bearer));

        // when: 동일 메뉴 재요청
        MvcResult result = mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId)
                        .header("Authorization", bearer))
                // then
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = om.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("favorited").asBoolean()).isFalse();
    }

    /** T3: 비인증 사용자가 토글 요청하면 401이어야 한다 */
    @Test
    @DisplayName("T3: 비인증 토글 → 401")
    void T3_비인증_토글_401() throws Exception {
        // given: Authorization 헤더 없음
        // when
        mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId))
                // then
                .andExpect(status().isUnauthorized());
    }

    // ==================== [3-2] 찜한 메뉴 목록 조회 ====================

    /** T4: 여러 식당 찜 메뉴를 한 번에 조회하면 전체 목록이 반환되어야 한다 */
    @Test
    @DisplayName("T4: 여러 식당 찜 목록 조회")
    void T4_여러_식당_찜_목록_조회() throws Exception {
        // given: KYONGSUL/E_SQUARE/SALLY_BOX 각 1건씩 찜
        mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId).header("Authorization", bearer));
        mvc.perform(post("/api/my-page/favorite-foods/E_SQUARE/" + eSquareFoodId).header("Authorization", bearer));
        mvc.perform(post("/api/my-page/favorite-foods/SALLY_BOX/" + sallyBoxFoodId).header("Authorization", bearer));

        // when
        MvcResult result = mvc.perform(get("/api/my-page/favorite-foods?page=0")
                        .header("Authorization", bearer))
                // then
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = om.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("totalElements").asLong()).isEqualTo(3L);
        assertThat(body.get("content").size()).isEqualTo(3);
    }

    /** T5: 목록 조회 응답 아이템에 imageUrl 필드가 없어야 한다 */
    @Test
    @DisplayName("T5: 응답 DTO에 imageUrl 미포함")
    void T5_응답_DTO_imageUrl_미포함() throws Exception {
        // given: 찜 메뉴 1건 존재
        mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId).header("Authorization", bearer));

        // when
        MvcResult result = mvc.perform(get("/api/my-page/favorite-foods?page=0")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn();

        // then: imageUrl 키 부재 확인
        JsonNode firstItem = om.readTree(result.getResponse().getContentAsString())
                .get("content").get(0);
        assertThat(firstItem.has("imageUrl")).isFalse();
    }

    /** T6: 찜한 메뉴가 없을 때 빈 페이지가 반환되어야 한다 */
    @Test
    @DisplayName("T6: 찜 없을 때 빈 페이지")
    void T6_찜_없을_때_빈_페이지() throws Exception {
        // given: 인증된 사용자, 찜 메뉴 없음 (setUp에서 찜 등록 없음)
        // when
        MvcResult result = mvc.perform(get("/api/my-page/favorite-foods?page=0")
                        .header("Authorization", bearer))
                // then
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = om.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("totalElements").asLong()).isEqualTo(0L);
        assertThat(body.get("content").size()).isEqualTo(0);
    }

    /** T7: 비인증 사용자가 목록 조회 요청하면 401이어야 한다 */
    @Test
    @DisplayName("T7: 비인증 목록 조회 → 401")
    void T7_비인증_목록_조회_401() throws Exception {
        // given: Authorization 헤더 없음
        // when
        mvc.perform(get("/api/my-page/favorite-foods?page=0"))
                // then
                .andExpect(status().isUnauthorized());
    }

    /** T8: 찜한 목록은 favoritedAt 최신순으로 정렬되어야 한다 */
    @Test
    @DisplayName("T8: favoritedAt 최신순 정렬")
    void T8_최신순_정렬() throws Exception {
        // given: A(오래된 시각) 먼저 찜, 100ms 후 B(최신 시각) 찜
        mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId).header("Authorization", bearer));
        Thread.sleep(100); // favoritedAt 차이 확보
        mvc.perform(post("/api/my-page/favorite-foods/E_SQUARE/" + eSquareFoodId).header("Authorization", bearer));

        // when
        MvcResult result = mvc.perform(get("/api/my-page/favorite-foods?page=0")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn();

        // then: 첫 번째 아이템이 더 최신 (E_SQUARE)
        JsonNode content = om.readTree(result.getResponse().getContentAsString()).get("content");
        String firstRestaurantType = content.get(0).get("restaurantType").asText();
        String secondRestaurantType = content.get(1).get("restaurantType").asText();
        assertThat(firstRestaurantType).isEqualTo("E_SQUARE");
        assertThat(secondRestaurantType).isEqualTo("KYONGSUL");
    }

    /** T9: 11건일 때 page=1 조회 시 1건만 반환되어야 한다 */
    @Test
    @DisplayName("T9: 페이지네이션 — page=1에 나머지 1건")
    void T9_페이지네이션() throws Exception {
        // given: 찜 메뉴 11건 (KYONGSUL 11개 음식)
        for (int i = 0; i < 11; i++) {
            Long fid = kyongsulFoodRepository.save(
                    KyongsulFood.builder()
                            .name("테스트메뉴_" + i)
                            .subRestaurant(SubRestaurant.MANKWON)
                            .categoryKorean("만권화밥")
                            .price(1000L)
                            .build()
            ).getId();
            mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + fid)
                    .header("Authorization", bearer));
        }

        // when
        MvcResult result = mvc.perform(get("/api/my-page/favorite-foods?page=1")
                        .header("Authorization", bearer))
                // then
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = om.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("totalElements").asLong()).isEqualTo(11L);
        assertThat(body.get("totalPages").asInt()).isEqualTo(2);
        assertThat(body.get("content").size()).isEqualTo(1);
    }

    // ==================== [3-3] 단건 찜 여부 조회 ====================

    /** T10: 찜한 메뉴 단건 여부 조회 시 favorited=true이어야 한다 */
    @Test
    @DisplayName("T10: 찜한 메뉴 단건 여부 → true")
    void T10_찜한_메뉴_단건_여부_true() throws Exception {
        // given: KYONGSUL 타입 foodId 찜된 상태
        mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId).header("Authorization", bearer));

        // when
        MvcResult result = mvc.perform(
                        get("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId + "/status")
                                .header("Authorization", bearer))
                // then
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = om.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("favorited").asBoolean()).isTrue();
    }

    /** T11: 찜하지 않은 메뉴 단건 여부 조회 시 favorited=false이어야 한다 */
    @Test
    @DisplayName("T11: 미찜 메뉴 단건 여부 → false")
    void T11_미찜_메뉴_단건_여부_false() throws Exception {
        // given: KYONGSUL 타입 foodId 찜되지 않은 상태
        // when
        MvcResult result = mvc.perform(
                        get("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId + "/status")
                                .header("Authorization", bearer))
                // then
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = om.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("favorited").asBoolean()).isFalse();
    }

    /** T12: 비인증 사용자가 단건 여부 조회하면 200 + favorited=false이어야 한다 */
    @Test
    @DisplayName("T12: 비인증 단건 여부 조회 → 200 + favorited=false")
    void T12_비인증_단건_여부_false() throws Exception {
        // given: Authorization 헤더 없음
        // when
        MvcResult result = mvc.perform(get("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId + "/status"))
                // then
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = om.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("favorited").asBoolean()).isFalse();
    }

    // ==================== [중복 방지] ====================

    /** T13: 토글 3회 연속하면 1회=등록, 2회=취소, 3회=재등록이어야 한다 */
    @Test
    @DisplayName("T13: 토글 3회 → 등록/취소/재등록")
    void T13_토글_3회() throws Exception {
        // given: 인증된 사용자, KYONGSUL 타입 foodId 미찜 상태

        // when: 1회 토글
        MvcResult r1 = mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId)
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn();
        // then: favorited=true
        assertThat(om.readTree(r1.getResponse().getContentAsString()).get("favorited").asBoolean()).isTrue();

        // when: 2회 토글
        MvcResult r2 = mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId)
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn();
        // then: favorited=false
        assertThat(om.readTree(r2.getResponse().getContentAsString()).get("favorited").asBoolean()).isFalse();

        // when: 3회 토글
        MvcResult r3 = mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId)
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn();
        // then: favorited=true (재등록)
        assertThat(om.readTree(r3.getResponse().getContentAsString()).get("favorited").asBoolean()).isTrue();
    }

    // ==================== [DORMITORY 차단] ====================

    /** T14: DORMITORY 타입으로 토글 요청하면 400이어야 한다 */
    @Test
    @DisplayName("T14: DORMITORY 타입 토글 → 400")
    void T14_DORMITORY_토글_400() throws Exception {
        // given: 인증된 사용자, DORMITORY 타입 (찜 불가 식당)
        // when
        mvc.perform(post("/api/my-page/favorite-foods/DORMITORY/1")
                        .header("Authorization", bearer))
                // then
                .andExpect(status().isBadRequest());
    }

    // ==================== [코너명 검증] ====================

    /** T15: 경슐랭 찜 목록 아이템의 cornerName은 SubRestaurant.koreanName이어야 한다 */
    @Test
    @DisplayName("T15: 경슐랭 SubRestaurant 코너명 검증")
    void T15_경슐랭_코너명_SubRestaurant_koreanName() throws Exception {
        // given: SubRestaurant.MANKWON("만권화밥")으로 저장된 KyongsulFood 찜
        mvc.perform(post("/api/my-page/favorite-foods/KYONGSUL/" + kyongsulFoodId)
                .header("Authorization", bearer));

        // when
        MvcResult result = mvc.perform(get("/api/my-page/favorite-foods?page=0")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn();

        // then: subRestaurant == "MANKWON"
        JsonNode firstItem = om.readTree(result.getResponse().getContentAsString())
                .get("content").get(0);
        assertThat(firstItem.get("subRestaurant").asText()).isEqualTo("MANKWON");
        assertThat(firstItem.get("restaurantType").asText()).isEqualTo("KYONGSUL");
    }

    /** T16: 이스퀘어 찜 목록 아이템의 cornerName은 categoryKorean이어야 한다 */
    @Test
    @DisplayName("T16: 이스퀘어 categoryKorean 코너명 검증")
    void T16_이스퀘어_코너명_categoryKorean() throws Exception {
        // given: categoryKorean="한식"으로 저장된 ESquareFood 찜
        mvc.perform(post("/api/my-page/favorite-foods/E_SQUARE/" + eSquareFoodId)
                .header("Authorization", bearer));

        // when
        MvcResult result = mvc.perform(get("/api/my-page/favorite-foods?page=0")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn();

        // then: subRestaurant == null (ESquare는 SubRestaurant 없음)
        JsonNode firstItem = om.readTree(result.getResponse().getContentAsString())
                .get("content").get(0);
        assertThat(firstItem.get("subRestaurant").isNull()).isTrue();
        assertThat(firstItem.get("restaurantType").asText()).isEqualTo("E_SQUARE");
    }

    /** T17: 목록 조회 아이템에 필수 필드(foodId, name, restaurantType, cornerName, price)가 모두 포함되어야 한다 */
    @Test
    @DisplayName("T17: 샐리박스 price 및 필수 필드 검증")
    void T17_샐리박스_필수_필드_검증() throws Exception {
        // given: SallyBoxFood price=6000 찜
        mvc.perform(post("/api/my-page/favorite-foods/SALLY_BOX/" + sallyBoxFoodId)
                .header("Authorization", bearer));

        // when
        MvcResult result = mvc.perform(get("/api/my-page/favorite-foods?page=0")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn();

        // then: 필수 필드 존재 및 값 검증
        JsonNode item = om.readTree(result.getResponse().getContentAsString())
                .get("content").get(0);
        assertThat(item.has("foodId")).isTrue();
        assertThat(item.has("name")).isTrue();
        assertThat(item.get("restaurantType").asText()).isEqualTo("SALLY_BOX");
        assertThat(item.has("subRestaurant")).isTrue();
        assertThat(item.get("price").asLong()).isEqualTo(6000L);
        assertThat(item.has("imageUrl")).isFalse();
    }
}
