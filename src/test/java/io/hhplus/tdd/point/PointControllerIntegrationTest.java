package io.hhplus.tdd.point;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PointControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("포인트 조회 API 통합 테스트")
    void getPoint_integration() throws Exception {
        // given
        long userId = 1L;

        // when & then
        mockMvc.perform(get("/point/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.point").exists());
    }

    @Test
    @DisplayName("포인트 충전 API 통합 테스트")
    void chargePoint_integration() throws Exception {
        // given
        long userId = 2L;
        long chargeAmount = 1000L;

        // when & then
        mockMvc.perform(patch("/point/{id}/charge", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.valueOf(chargeAmount)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.point").value(chargeAmount));
    }

    @Test
    @DisplayName("포인트 사용 API 통합 테스트")
    void usePoint_integration() throws Exception {
        // given
        long userId = 3L;
        long chargeAmount = 1000L;
        long useAmount = 300L;

        // 먼저 충전
        mockMvc.perform(patch("/point/{id}/charge", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.valueOf(chargeAmount)))
                .andExpect(status().isOk());

        // when & then - 사용
        mockMvc.perform(patch("/point/{id}/use", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.valueOf(useAmount)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.point").value(chargeAmount - useAmount));
    }

    @Test
    @DisplayName("포인트 내역 조회 API 통합 테스트")
    void getHistory_integration() throws Exception {
        // given
        long userId = 4L;
        long chargeAmount = 1000L;
        long useAmount = 300L;

        // 충전
        mockMvc.perform(patch("/point/{id}/charge", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.valueOf(chargeAmount)))
                .andExpect(status().isOk());

        // 사용
        mockMvc.perform(patch("/point/{id}/use", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.valueOf(useAmount)))
                .andExpect(status().isOk());

        // when & then - 내역 조회
        mockMvc.perform(get("/point/{id}/histories", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("CHARGE"))
                .andExpect(jsonPath("$[0].amount").value(chargeAmount))
                .andExpect(jsonPath("$[1].type").value("USE"))
                .andExpect(jsonPath("$[1].amount").value(useAmount));
    }

    @Test
    @DisplayName("잔액 부족 시 예외 처리 통합 테스트")
    void usePoint_insufficientBalance_integration() throws Exception {
        // given
        long userId = 5L;
        long useAmount = 1000L;

        // when & then
        mockMvc.perform(patch("/point/{id}/use", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.valueOf(useAmount)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").exists()); // 에러 메시지 존재 확인
    }

    @Test
    @DisplayName("음수 ID로 조회 시 예외 처리 통합 테스트")
    void getPoint_withNegativeId_integration() throws Exception {
        // given
        long invalidId = -1L;

        // when & then
        mockMvc.perform(get("/point/{id}", invalidId))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").exists()); // 에러 메시지 존재 확인
    }
}