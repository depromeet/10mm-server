package com.depromeet.global.config.warmup;

import com.depromeet.domain.follow.cache.FollowSummaryCache;
import com.depromeet.domain.follow.dao.MemberRelationRepository;
import com.depromeet.domain.member.domain.MemberRole;
import com.depromeet.domain.mission.dao.MissionRepository;
import com.depromeet.domain.reaction.dao.ReactionRepository;
import com.depromeet.global.util.JwtUtil;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 트래픽이 적은 저사양 서버에서는 API마다 첫 호출이 클래스 로딩, 쿼리 컴파일, JIT 비용을 모두 떠안아 수 초씩 걸린다. 기동 직후 메인 화면 조회 경로를 한 번씩
 * 실행해 그 비용을 사용자 요청 전에 치른다.
 *
 * <p>존재하지 않는 회원 ID로만 호출하므로 실제 회원 데이터를 읽거나 쓰지 않는다. 워밍업이 실패해도 서비스에는 영향이 없다.
 */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class ApiWarmUpRunner {

    private static final long WARM_UP_MEMBER_ID = 0L;
    private static final List<String> GET_PATHS =
            List.of(
                    "/members/me",
                    "/missions",
                    "/missions/summary",
                    "/missions/summary-list?date=" + LocalDate.now(),
                    "/missions/finished",
                    "/missions/symbol/" + WARM_UP_MEMBER_ID,
                    "/follows/me",
                    "/follows/members",
                    "/feed/me/v2?visibility=FOLLOWING&size=5",
                    "/feed/me/v2?visibility=ALL&size=5",
                    "/feed/" + WARM_UP_MEMBER_ID,
                    "/reactions?missionRecordId=" + WARM_UP_MEMBER_ID);

    private final Environment environment;
    private final JwtUtil jwtUtil;
    private final PlatformTransactionManager transactionManager;
    private final MissionRepository missionRepository;
    private final MemberRelationRepository memberRelationRepository;
    private final ReactionRepository reactionRepository;
    private final FollowSummaryCache followSummaryCache;

    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        long startedAt = System.currentTimeMillis();
        try {
            warmUpQueries();
            warmUpHttpPaths();
            log.info("API 워밍업 완료: {}ms", System.currentTimeMillis() - startedAt);
        } catch (Exception e) {
            log.warn("API 워밍업 실패 (서비스에는 영향 없음): {}", e.toString());
        }
    }

    // 회원 조회에서 먼저 막히는 API의 쿼리를 직접 실행한다.
    private void warmUpQueries() {
        TransactionTemplate readOnly = new TransactionTemplate(transactionManager);
        readOnly.setReadOnly(true);
        readOnly.executeWithoutResult(
                status -> {
                    missionRepository.findInProgressMissions(WARM_UP_MEMBER_ID);
                    missionRepository.findMissionsWithRecords(WARM_UP_MEMBER_ID);
                    missionRepository.findMissionsWithRecordsByDate(
                            LocalDate.now(), WARM_UP_MEMBER_ID);
                    memberRelationRepository.findAllFollowedMemberResponses(WARM_UP_MEMBER_ID);
                    memberRelationRepository.findFollowCounts(WARM_UP_MEMBER_ID);
                    reactionRepository.countGroupByEmojiByMissionRecordIdIn(
                            List.of(WARM_UP_MEMBER_ID));
                });
        followSummaryCache.get(WARM_UP_MEMBER_ID);
    }

    // 필터 체인, JWT 검증, 컨트롤러, 예외 처리, 직렬화 경로를 실제 HTTP 요청으로 데운다.
    private void warmUpHttpPaths() throws InterruptedException {
        String baseUrl = "http://localhost:" + environment.getProperty("local.server.port");
        String accessToken = jwtUtil.generateAccessToken(WARM_UP_MEMBER_ID, MemberRole.USER);
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

        for (String path : GET_PATHS) {
            HttpRequest request =
                    HttpRequest.newBuilder(URI.create(baseUrl + path))
                            .timeout(Duration.ofSeconds(30))
                            .header("Authorization", "Bearer " + accessToken)
                            .GET()
                            .build();
            try {
                client.send(request, HttpResponse.BodyHandlers.discarding());
            } catch (IOException e) {
                log.debug("워밍업 요청 실패 {}: {}", path, e.toString());
            }
        }
    }
}
